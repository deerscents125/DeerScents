package com.example.data.remote

import com.example.data.model.AdminSessionState
import com.example.data.model.OwnerPinMeta
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

sealed interface PinVerifyOutcome {
    data object Unlocked : PinVerifyOutcome
    data class InvalidPin(val attemptsRemaining: Int) : PinVerifyOutcome
    data class LockedOut(val lockedUntilEpochSec: Long) : PinVerifyOutcome
    data class RateLimited(val message: String) : PinVerifyOutcome
    data class Error(val message: String) : PinVerifyOutcome
}

class AdminSecurityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val metaRef get() = db.collection("adminSecurity").document("owner_meta")
    private val secretRef get() = db.collection("adminSecurity").document("owner_secret")

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Owner Google Sign-In required.")

    private fun formatPathError(path: String, opType: OperationType, error: Throwable): String {
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val codePrefix = if (fs != null) "${fs.code.name} " else ""
        val detail = fs?.message ?: error.message ?: error.toString()
        return if (detail.contains(path)) detail else "${codePrefix}at $path (${opType.value}): $detail"
    }

    fun observeOwnerPinMeta(): Flow<OwnerPinMeta?> = flow {
        val uid = requireUserId()
        emitAll(
            metaRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(OwnerPinMeta::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(fs, OperationType.GET, "adminSecurity/owner_meta")
                    }
                    throw error
                }
        )
    }

    fun observeAdminSession(userId: String): Flow<AdminSessionState?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session user mismatch" }
        emitAll(
            db.collection("adminSessions").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminSessionState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(fs, OperationType.GET, "adminSessions/$uid")
                    }
                    throw error
                }
        )
    }

    suspend fun setupOwnerPin(pin: CharArray): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Owner Google Sign-In required.")
            val uid = user.uid
            require(pin.size in 4..8 && pin.all { it.isDigit() }) { "PIN must be 4 to 8 digits." }
            runCatching { user.getIdToken(true).await() }

            val existingMeta = metaRef.get().await()
            if (existingMeta.exists()) {
                return Result.failure(
                    IllegalStateException(
                        "An owner_meta document already exists. Enter your existing PIN, or delete adminSecurity/owner_meta and adminSecurity/owner_secret in the Firebase Console to create a new PIN."
                    )
                )
            }

            val saltHex = generateSaltHex16Bytes()
            val derivedProof = derivePbkdf2Hex(pin, saltHex)
            val serverHash = sha256Hex(derivedProof)

            val batch = db.batch()
            batch.set(
                metaRef,
                mapOf(
                    "initialized" to true,
                    "kdfSalt" to saltHex,
                    "attemptCount" to 0L,
                    "failedAttempts" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                secretRef,
                mapOf(
                    "ownerUid" to uid,
                    "pinServerHash" to serverHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            try {
                batch.commit().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseFirestoreException) {
                handleFirestoreError(e, OperationType.CREATE, "batch[adminSecurity/owner_meta, adminSecurity/owner_secret]")
                val msg = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    "PIN setup was blocked by an old adminSecurity/owner_meta or adminSecurity/owner_secret document. Delete both documents in the Firebase Console (adminSecurity collection) and try again."
                } else {
                    formatPathError("batch[adminSecurity/owner_meta, adminSecurity/owner_secret]", OperationType.CREATE, e)
                }
                return Result.failure(IllegalStateException(msg, e))
            }

            // Immediately verify & unlock session on server via standard rate-limited challenge
            val unlockOutcome = verifyAndUnlockPinInternal(derivedProof, saltHex)
            if (unlockOutcome is PinVerifyOutcome.Unlocked) {
                Result.success(Unit)
            } else {
                val detail = when (unlockOutcome) {
                    is PinVerifyOutcome.Error -> unlockOutcome.message
                    is PinVerifyOutcome.RateLimited -> unlockOutcome.message
                    else -> "PIN created, please enter your new PIN to unlock."
                }
                Result.failure(IllegalStateException(detail))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminSecurity")
            Result.failure(e)
        } finally {
            pin.fill('\u0000')
        }
    }

    suspend fun verifyAndUnlockPin(pin: CharArray): PinVerifyOutcome {
        return try {
            requireUserId()
            if (pin.size !in 4..8 || !pin.all { it.isDigit() }) {
                return PinVerifyOutcome.Error("Enter your 4–8 digit PIN.")
            }
            val metaSnap = metaRef.get().await()
            if (!metaSnap.exists()) {
                return PinVerifyOutcome.Error("Owner PIN not initialized yet.")
            }
            val lockedUntil = metaSnap.getTimestamp("lockedUntil")
            val nowSec = System.currentTimeMillis() / 1000L
            if (lockedUntil != null && lockedUntil.seconds > nowSec) {
                return PinVerifyOutcome.LockedOut(lockedUntil.seconds)
            }
            val lastAttempt = metaSnap.getTimestamp("lastAttemptAt")
            if (lastAttempt != null && (nowSec - lastAttempt.seconds) < 2L) {
                return PinVerifyOutcome.RateLimited("Rate limit active. Wait 2 seconds before trying again.")
            }

            val saltHex = metaSnap.getString("kdfSalt").orEmpty()
            if (saltHex.length != 32) {
                return PinVerifyOutcome.Error("Security metadata corrupted.")
            }
            val derivedProof = derivePbkdf2Hex(pin, saltHex)
            verifyAndUnlockPinInternal(derivedProof, saltHex)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PinVerifyOutcome.Error(e.message ?: "PIN verification failed")
        } finally {
            pin.fill('\u0000')
        }
    }

    private suspend fun verifyAndUnlockPinInternal(
        derivedProof: String,
        saltHex: String,
        isInitialClaim: Boolean = false
    ): PinVerifyOutcome {
        val uid = requireUserId()
        val sessionPath = "adminSessions/$uid"
        val metaSnap = try {
            metaRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "adminSecurity/owner_meta")
            return PinVerifyOutcome.Error(formatPathError("adminSecurity/owner_meta", OperationType.GET, e))
        }
        val prevAttempt = metaSnap.getLong("attemptCount") ?: 0L
        val prevFailed = metaSnap.getLong("failedAttempts") ?: 0L
        val prevLockedUntil = metaSnap.getTimestamp("lockedUntil")
        val nowMs = System.currentTimeMillis()
        val nowSec = nowMs / 1000L
        val lockoutExpired = prevLockedUntil != null && nowSec > prevLockedUntil.seconds

        val nextAttempt = prevAttempt + 1L
        val nextFailed = if (lockoutExpired) 1L else (prevFailed + 1L)
        val lockOutTarget = if (nextFailed >= 5L) {
            Timestamp(java.util.Date(nowMs + 15L * 60L * 1000L))
        } else null

        // Step 1: Server-side rate limit + attempt counter + lockout enforcement
        val tickUpdates = mutableMapOf<String, Any>(
            "initialized" to true,
            "kdfSalt" to saltHex,
            "attemptCount" to nextAttempt,
            "failedAttempts" to nextFailed,
            "lastAttemptAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (lockoutExpired) {
            tickUpdates["lockedUntil"] = FieldValue.delete()
        } else if (lockOutTarget != null) {
            tickUpdates["lockedUntil"] = lockOutTarget
        }

        try {
            metaRef.update(tickUpdates).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "adminSecurity/owner_meta")
            val freshMeta = runCatching { metaRef.get().await() }.getOrNull()
            val freshLocked = freshMeta?.getTimestamp("lockedUntil")
            if (freshLocked != null && freshLocked.seconds > (System.currentTimeMillis() / 1000L)) {
                return PinVerifyOutcome.LockedOut(freshLocked.seconds)
            }
            val freshLast = freshMeta?.getTimestamp("lastAttemptAt")
            if (freshLast != null && ((System.currentTimeMillis() / 1000L) - freshLast.seconds) < 2L) {
                return PinVerifyOutcome.RateLimited("Rate limit active at adminSecurity/owner_meta. Wait 2 seconds before trying again.")
            }
            return PinVerifyOutcome.Error(formatPathError("adminSecurity/owner_meta", OperationType.UPDATE, e))
        }

        // Step 2: Server-side SHA-256 verification on /adminSessions/{uid}
        val sessionExpires = Timestamp(java.util.Date(System.currentTimeMillis() + 2L * 60L * 60L * 1000L))
        try {
            db.collection("adminSessions").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "sessionNonce" to nextAttempt,
                    "unlocked" to true,
                    "verifierProof" to derivedProof,
                    "expiresAt" to sessionExpires,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, sessionPath)
            return if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && !isInitialClaim) {
                if (nextFailed >= 5L && lockOutTarget != null) {
                    PinVerifyOutcome.LockedOut(lockOutTarget.seconds)
                } else {
                    PinVerifyOutcome.InvalidPin(attemptsRemaining = (5L - nextFailed).coerceAtLeast(0L).toInt())
                }
            } else {
                PinVerifyOutcome.Error(formatPathError(sessionPath, OperationType.CREATE, e))
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, sessionPath)
            return PinVerifyOutcome.Error(formatPathError(sessionPath, OperationType.CREATE, e))
        }

        // Step 3: Clear failedAttempts = 0 (only permitted by server after unlocked session matches attemptCount)
        return try {
            metaRef.update(
                mapOf(
                    "failedAttempts" to 0L,
                    "lockedUntil" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            PinVerifyOutcome.Unlocked
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "adminSecurity/owner_meta")
            PinVerifyOutcome.Error(formatPathError("adminSecurity/owner_meta", OperationType.UPDATE, e))
        }
    }

    suspend fun changeOwnerPin(currentPin: CharArray, newPin: CharArray): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(newPin.size in 4..8 && newPin.all { it.isDigit() }) { "New PIN must be 4 to 8 digits." }
            val verifyOutcome = verifyAndUnlockPin(currentPin)
            if (verifyOutcome !is PinVerifyOutcome.Unlocked) {
                val msg = when (verifyOutcome) {
                    is PinVerifyOutcome.InvalidPin -> "Current PIN incorrect (${verifyOutcome.attemptsRemaining} attempts left)."
                    is PinVerifyOutcome.LockedOut -> "Temporarily locked due to repeated incorrect attempts."
                    is PinVerifyOutcome.RateLimited -> verifyOutcome.message
                    is PinVerifyOutcome.Error -> verifyOutcome.message
                    else -> "Verification failed."
                }
                return Result.failure(IllegalStateException(msg))
            }

            val metaSnap = metaRef.get().await()
            val curAttempt = metaSnap.getLong("attemptCount") ?: 0L
            val newSalt = generateSaltHex16Bytes()
            val newProof = derivePbkdf2Hex(newPin, newSalt)
            val newServerHash = sha256Hex(newProof)

            metaRef.update(
                mapOf(
                    "kdfSalt" to newSalt,
                    "attemptCount" to (curAttempt + 1L),
                    "failedAttempts" to 0L,
                    "lockedUntil" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            secretRef.update(
                mapOf(
                    "pinServerHash" to newServerHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("adminAuditLogs").document().set(
                mapOf(
                    "adminUid" to uid,
                    "adminEmail" to (auth.currentUser?.email ?: "owner@deerscents.pk").take(160),
                    "action" to "CHANGE_OWNER_PIN",
                    "targetPath" to "adminSecurity/owner_secret",
                    "details" to "Owner rotated private PIN and server KDF salt",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "adminSecurity")
            Result.failure(e)
        } finally {
            currentPin.fill('\u0000')
            newPin.fill('\u0000')
        }
    }

    suspend fun lockAdminSession(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("adminSessions").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun generateSaltHex16Bytes(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun derivePbkdf2Hex(pin: CharArray, saltHex: String): String {
        val saltBytes = saltHex.toByteArray(Charsets.UTF_8)
        val spec = PBEKeySpec(pin, saltBytes, 65_536, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return derived.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
