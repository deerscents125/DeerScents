package com.example.data.remote

import com.example.data.model.AdminSessionState
import com.example.data.model.BootstrapStatus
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
    private val bootstrapRef get() = db.collection("adminSecurity").document("bootstrap_status")
    private val superAdminRef get() = db.collection("adminSecurity").document("super_admin")

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Owner Google Sign-In required.")

    fun observeBootstrapStatus(): Flow<BootstrapStatus> = flow {
        val uid = requireUserId()
        emitAll(
            bootstrapRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(BootstrapStatus::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: BootstrapStatus(id = snap.id, claimed = snap.getBoolean("claimed") ?: false)
                    } else {
                        BootstrapStatus(id = "bootstrap_status", claimed = false)
                    }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fs != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(fs, OperationType.GET, "adminSecurity/bootstrap_status")
                    }
                    emit(BootstrapStatus(id = "bootstrap_status", claimed = true))
                }
        )
    }

    suspend fun claimInitialSuperAdmin(pin: CharArray): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Sign in first.")
            require(user.isEmailVerified) { "Verified email required to claim Super Admin ownership." }
            require(pin.size in 4..8 && pin.all { it.isDigit() }) { "Master PIN must be 4 to 8 digits." }

            val bootstrapSnap = bootstrapRef.get().await()
            val superSnap = superAdminRef.get().await()
            val metaSnap = metaRef.get().await()
            if (bootstrapSnap.exists() || superSnap.exists() || metaSnap.exists()) {
                return Result.failure(IllegalStateException("Super Admin has already been initialized for this app."))
            }

            val saltHex = generateSaltHex16Bytes()
            val derivedProof = derivePbkdf2Hex(pin, saltHex)
            val serverHash = sha256Hex(derivedProof)
            val safeEmail = (user.email ?: "").trim().ifBlank { "${user.uid}@verified.user" }.take(160)

            val batch = db.batch()
            batch.set(
                superAdminRef,
                mapOf(
                    "superAdminUid" to user.uid,
                    "email" to safeEmail,
                    "roleLabel" to "Super Admin",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                bootstrapRef,
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admins").document(user.uid),
                mapOf(
                    "userId" to user.uid,
                    "email" to safeEmail,
                    "roleLabel" to "Super Admin",
                    "permissions" to listOf(
                        "all", "master_control", "coin_economy",
                        "transfers", "rewards", "catalog", "orders", "users"
                    ),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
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
                    "ownerUid" to user.uid,
                    "pinServerHash" to serverHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            val unlockOutcome = verifyAndUnlockPinInternal(derivedProof, saltHex)
            if (unlockOutcome is PinVerifyOutcome.Unlocked) {
                runCatching {
                    db.collection("adminAuditLogs").document().set(
                        mapOf(
                            "adminUid" to user.uid,
                            "adminEmail" to safeEmail,
                            "action" to "CLAIM_INITIAL_SUPER_ADMIN",
                            "targetPath" to "adminSecurity/super_admin",
                            "details" to "Initial verified owner claimed Super Admin & configured 2FA Master PIN",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Super Admin claimed; please verify your Master PIN."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "adminSecurity/super_admin")
            Result.failure(e)
        } finally {
            pin.fill('\u0000')
        }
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
            val uid = requireUserId()
            require(pin.size in 4..8 && pin.all { it.isDigit() }) { "PIN must be 4 to 8 digits." }
            val existingMeta = metaRef.get().await()
            if (existingMeta.exists()) {
                return Result.failure(IllegalStateException("Owner PIN is already configured. Please enter your PIN."))
            }

            val saltHex = generateSaltHex16Bytes()
            val derivedProof = derivePbkdf2Hex(pin, saltHex)
            val serverHash = sha256Hex(derivedProof)

            metaRef.set(
                mapOf(
                    "initialized" to true,
                    "kdfSalt" to saltHex,
                    "attemptCount" to 0L,
                    "failedAttempts" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            secretRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "pinServerHash" to serverHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Immediately verify & unlock session on server via standard rate-limited challenge
            val unlockOutcome = verifyAndUnlockPinInternal(derivedProof, saltHex)
            if (unlockOutcome is PinVerifyOutcome.Unlocked) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("PIN created, please sign in with your new PIN."))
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
        saltHex: String
    ): PinVerifyOutcome {
        val uid = requireUserId()
        val metaSnap = metaRef.get().await()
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
            val freshMeta = runCatching { metaRef.get().await() }.getOrNull()
            val freshLocked = freshMeta?.getTimestamp("lockedUntil")
            if (freshLocked != null && freshLocked.seconds > (System.currentTimeMillis() / 1000L)) {
                return PinVerifyOutcome.LockedOut(freshLocked.seconds)
            }
            return PinVerifyOutcome.RateLimited("Rate limit active. Wait 2 seconds before trying again.")
        }

        // Step 2: Server-side SHA-256 verification on /adminSessions/{uid}
        val sessionExpires = Timestamp(java.util.Date(System.currentTimeMillis() + 2L * 60L * 60L * 1000L))
        return try {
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

            // Step 3: Clear failedAttempts = 0 (only permitted by server after unlocked session matches attemptCount)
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
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                if (nextFailed >= 5L && lockOutTarget != null) {
                    PinVerifyOutcome.LockedOut(lockOutTarget.seconds)
                } else {
                    PinVerifyOutcome.InvalidPin(attemptsRemaining = (5L - nextFailed).coerceAtLeast(0L).toInt())
                }
            } else {
                PinVerifyOutcome.Error(e.message ?: "Verification error")
            }
        } catch (e: Exception) {
            PinVerifyOutcome.Error(e.message ?: "Verification error")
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
