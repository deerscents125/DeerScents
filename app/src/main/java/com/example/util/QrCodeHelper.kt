package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level M, Versions 1..4).
 * Encodes Deer IDs and payment URIs (up to ~62 UTF-8 bytes) with zero external dependencies.
 */
object QrCodeHelper {

    data class QrMatrix(val size: Int, val modules: BooleanArray) {
        fun get(x: Int, y: Int): Boolean = modules[y * size + x]
    }

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val alignCenters: IntArray
    )

    // Standard QR specs for ECC Level M, Versions 1..4 (total capacity up to 64 bytes)
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 16, 10, 1, intArrayOf()),
        VersionSpec(2, 25, 28, 16, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 44, 26, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 64, 18, 2, intArrayOf(6, 26))
    )

    // GF(256) with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeEc(data: IntArray, ecCount: Int): IntArray {
        val gen = rsGeneratorPoly(ecCount)
        val remainder = IntArray(ecCount)
        for (b in data) {
            val factor = b xor remainder[0]
            System.arraycopy(remainder, 1, remainder, 0, ecCount - 1)
            remainder[ecCount - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecCount) {
                    remainder[j] = remainder[j] xor gfMul(gen[j + 1], factor)
                }
            }
        }
        return remainder
    }

    fun buildPaymentPayload(deerId: String): String {
        val clean = deerId.trim().uppercase()
        return "deerscents://pay?id=$clean"
    }

    fun extractDeerId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.contains("id=", ignoreCase = true)) {
            val after = trimmed.substringAfter("id=").substringBefore("&").substringBefore("#").trim()
            if (after.isNotBlank()) return after.uppercase()
        }
        return trimmed
    }

    fun encode(content: String): QrMatrix? {
        val bytes = content.toByteArray(StandardCharsets.UTF_8)
        // Byte mode header: 4 bits mode (0100) + 8 bits length
        val spec = VERSION_SPECS.firstOrNull { bytes.size + 2 <= it.dataCodewords } ?: return null

        val bits = ArrayList<Boolean>(spec.dataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add(((value ushr i) and 1) == 1)
            }
        }

        appendBits(0b0100, 4)
        appendBits(bytes.size, 8)
        for (b in bytes) appendBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.dataCodewords * 8
        val termBits = minOf(4, capacityBits - bits.size)
        appendBits(0, termBits)
        while (bits.size % 8 != 0) bits.add(false)

        val dataCw = IntArray(spec.dataCodewords)
        val rawBytes = bits.size / 8
        for (i in 0 until rawBytes) {
            var v = 0
            for (j in 0 until 8) {
                v = (v shl 1) or if (bits[i * 8 + j]) 1 else 0
            }
            dataCw[i] = v
        }
        var padIdx = 0
        for (i in rawBytes until spec.dataCodewords) {
            dataCw[i] = if (padIdx % 2 == 0) 0xEC else 0x11
            padIdx++
        }

        // Split into RS blocks & interleave
        val blockSize = spec.dataCodewords / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { b ->
            dataCw.copyOfRange(b * blockSize, (b + 1) * blockSize)
        }
        val ecBlocks = Array(spec.numBlocks) { b ->
            rsComputeEc(dataBlocks[b], spec.ecCodewordsPerBlock)
        }

        val allCodewords = ArrayList<Int>(spec.dataCodewords + spec.numBlocks * spec.ecCodewordsPerBlock)
        for (i in 0 until blockSize) {
            for (b in 0 until spec.numBlocks) allCodewords.add(dataBlocks[b][i])
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (b in 0 until spec.numBlocks) allCodewords.add(ecBlocks[b][i])
        }

        val size = spec.size
        val isFunc = BooleanArray(size * size)
        val modules = BooleanArray(size * size)

        fun setFunc(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                isFunc[y * size + x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunc(x, y, dark)
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            setFunc(i, 6, i % 2 == 0)
            setFunc(6, i, i % 2 == 0)
        }

        // Alignment patterns (skip corners where finder lives)
        for (ay in spec.alignCenters) {
            for (ax in spec.alignCenters) {
                val overlapsFinder =
                    (ax <= 8 && ay <= 8) ||
                        (ax >= size - 9 && ay <= 8) ||
                        (ax <= 8 && ay >= size - 9)
                if (overlapsFinder) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFunc(ax + dx, ay + dy, dist != 1)
                    }
                }
            }
        }

        // Reserve format info + dark module
        for (i in 0..8) {
            if (i != 6) {
                setFunc(8, i, false)
                setFunc(i, 8, false)
            }
        }
        for (i in 0..7) {
            setFunc(size - 1 - i, 8, false)
            setFunc(8, size - 1 - i, false)
        }
        setFunc(8, size - 8, true)

        // Place data bits (zigzag upward/downward from bottom-right)
        var bitIndex = 0
        val totalBits = allCodewords.size * 8
        var up = true
        var rightCol = size - 1
        while (rightCol >= 1) {
            if (rightCol == 6) rightCol -= 1
            for (step in 0 until size) {
                val y = if (up) size - 1 - step else step
                for (offset in 0..1) {
                    val x = rightCol - offset
                    if (isFunc[y * size + x]) continue
                    val dark = if (bitIndex < totalBits) {
                        val cw = allCodewords[bitIndex ushr 3]
                        ((cw ushr (7 - (bitIndex and 7))) and 1) == 1
                    } else false
                    modules[y * size + x] = dark
                    bitIndex++
                }
            }
            up = !up
            rightCol -= 2
        }

        // Apply Mask 0 ((x + y) % 2 == 0) with ECC Level M (00) + mask (000) -> BCH format bits
        val mask = 0
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunc[y * size + x] && ((x + y) % 2 == 0)) {
                    modules[y * size + x] = !modules[y * size + x]
                }
            }
        }
        writeFormatBits(modules, size, eccFormatBits = 0b00, mask = mask)
        return QrMatrix(size, modules)
    }

    private fun writeFormatBits(modules: BooleanArray, size: Int, eccFormatBits: Int, mask: Int) {
        val data = (eccFormatBits shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor (((rem ushr 9) and 1) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        fun getBit(i: Int): Boolean = ((bits ushr i) and 1) == 1

        // Around top-left finder
        for (i in 0..5) modules[8 * size + i] = getBit(14 - i)
        modules[8 * size + 7] = getBit(8)
        modules[8 * size + 8] = getBit(7)
        modules[7 * size + 8] = getBit(6)
        for (i in 0..5) modules[(5 - i) * size + 8] = getBit(5 - i)

        // Bottom-left and top-right
        for (i in 0..6) modules[(size - 1 - i) * size + 8] = getBit(14 - i)
        for (i in 0..7) modules[8 * size + (size - 8 + i)] = getBit(7 - i)
    }

    fun renderLuxuryBitmap(
        deerId: String,
        sizePx: Int = 640
    ): Bitmap? {
        val matrix = encode(buildPaymentPayload(deerId)) ?: return null
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD4AF37.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF061238.toInt() }

        canvas.drawRoundRect(RectF(6f, 6f, sizePx - 6f, sizePx - 6f), 28f, 28f, bgPaint)
        canvas.drawRoundRect(RectF(6f, 6f, sizePx - 6f, sizePx - 6f), 28f, 28f, borderPaint)

        val quiet = 4
        val total = matrix.size + quiet * 2
        val cell = (sizePx - 32f) / total.toFloat()
        val offset = 16f
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.get(x, y)) {
                    val left = offset + (x + quiet) * cell
                    val top = offset + (y + quiet) * cell
                    canvas.drawRect(left, top, left + cell + 0.5f, top + cell + 0.5f, darkPaint)
                }
            }
        }
        return bmp
    }
}
