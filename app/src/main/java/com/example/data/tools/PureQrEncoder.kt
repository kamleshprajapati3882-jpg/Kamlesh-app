package com.example.data.tools

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Lightweight zero-dependency deterministic QR matrix generator (Version 2-L, 25x25 byte mode)
 * supporting up to 32 UTF-8 bytes with valid GF(256) Reed-Solomon ECC level L and format info.
 */
object PureQrEncoder {
    private const val SIZE = 25 // Version 2
    private const val DATA_CODEWORDS = 34
    private const val ECC_CODEWORDS = 10

    fun encodeToBitmap(text: String, pixelSize: Int = 512): Bitmap? {
        val matrix = encodeToMatrix(text) ?: return null
        val quiet = 4
        val totalModules = SIZE + quiet * 2
        val scale = (pixelSize / totalModules).coerceAtLeast(1)
        val dim = totalModules * scale
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        val pixels = IntArray(dim * dim) { Color.WHITE }
        for (r in 0 until SIZE) {
            for (c in 0 until SIZE) {
                if (matrix[r][c]) {
                    val startX = (c + quiet) * scale
                    val startY = (r + quiet) * scale
                    for (dy in 0 until scale) {
                        val rowOffset = (startY + dy) * dim
                        for (dx in 0 until scale) {
                            pixels[rowOffset + startX + dx] = Color.BLACK
                        }
                    }
                }
            }
        }
        bmp.setPixels(pixels, 0, dim, 0, 0, dim, dim)
        return bmp
    }

    fun encodeToMatrix(text: String): Array<BooleanArray>? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > 32) return null

        val bits = StringBuilder()
        bits.append("0100") // Byte mode indicator
        bits.append(bytes.size.toString(2).padStart(8, '0'))
        for (b in bytes) {
            bits.append((b.toInt() and 0xFF).toString(2).padStart(8, '0'))
        }
        // Terminator
        val maxDataBits = DATA_CODEWORDS * 8
        repeat(minOf(4, maxDataBits - bits.length)) { bits.append('0') }
        while (bits.length % 8 != 0) bits.append('0')

        val data = IntArray(DATA_CODEWORDS)
        var idx = 0
        var pos = 0
        while (pos + 8 <= bits.length && idx < DATA_CODEWORDS) {
            data[idx++] = bits.substring(pos, pos + 8).toInt(2)
            pos += 8
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var p = 0
        while (idx < DATA_CODEWORDS) {
            data[idx++] = padBytes[p % 2]
            p++
        }

        val ecc = computeReedSolomon(data, ECC_CODEWORDS)
        val full = IntArray(DATA_CODEWORDS + ECC_CODEWORDS)
        System.arraycopy(data, 0, full, 0, DATA_CODEWORDS)
        System.arraycopy(ecc, 0, full, DATA_CODEWORDS, ECC_CODEWORDS)

        val stream = buildString {
            for (cw in full) append(cw.toString(2).padStart(8, '0'))
            append("0000000") // 7 remainder bits for Version 2
        }

        val modules = Array(SIZE) { BooleanArray(SIZE) }
        val isFunc = Array(SIZE) { BooleanArray(SIZE) }

        placeFinder(modules, isFunc, 0, 0)
        placeFinder(modules, isFunc, SIZE - 7, 0)
        placeFinder(modules, isFunc, 0, SIZE - 7)
        placeAlignment(modules, isFunc, 18, 18)

        // Timing patterns
        for (i in 8 until SIZE - 8) {
            val dark = i % 2 == 0
            modules[6][i] = dark; isFunc[6][i] = true
            modules[i][6] = dark; isFunc[i][6] = true
        }
        // Dark module
        modules[SIZE - 8][8] = true; isFunc[SIZE - 8][8] = true
        // Reserve format info
        for (i in 0..8) {
            isFunc[8][i] = true
            isFunc[i][8] = true
        }
        for (i in SIZE - 8 until SIZE) {
            isFunc[8][i] = true
            isFunc[i][8] = true
        }

        // Place data bits in zig-zag columns
        var bitIdx = 0
        var col = SIZE - 1
        while (col >= 1) {
            if (col == 6) col--
            val upward = ((SIZE - 1 - col) / 2) % 2 == 0
            val rows = if (upward) (SIZE - 1 downTo 0) else (0 until SIZE)
            for (row in rows) {
                for (dx in 0..1) {
                    val c = col - dx
                    if (!isFunc[row][c] && bitIdx < stream.length) {
                        val bit = stream[bitIdx++] == '1'
                        // Mask pattern 0: (row + c) % 2 == 0
                        modules[row][c] = if ((row + c) % 2 == 0) !bit else bit
                    }
                }
            }
            col -= 2
        }

        // Format info for ECC Level L (01) + Mask 0 (000) -> 0x77C4 (15 bits)
        val formatBits = 0x77C4.toString(2).padStart(15, '0')
        for (i in 0 until 6) modules[8][i] = formatBits[i] == '1'
        modules[8][7] = formatBits[6] == '1'
        modules[8][8] = formatBits[7] == '1'
        modules[7][8] = formatBits[8] == '1'
        for (i in 9 until 15) modules[14 - i][8] = formatBits[i] == '1'

        for (i in 0 until 8) modules[8][SIZE - 1 - i] = formatBits[i] == '1'
        for (i in 8 until 15) modules[SIZE - 15 + i][8] = formatBits[i] == '1'
        modules[SIZE - 8][8] = true

        return modules
    }

    private fun placeFinder(m: Array<BooleanArray>, f: Array<BooleanArray>, top: Int, left: Int) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val r = top + dy
                val c = left + dx
                if (r in 0 until SIZE && c in 0 until SIZE) {
                    val inBox = dy in 0..6 && dx in 0..6
                    val dark = inBox && (
                        dy == 0 || dy == 6 || dx == 0 || dx == 6 || (dy in 2..4 && dx in 2..4)
                        )
                    m[r][c] = dark
                    f[r][c] = true
                }
            }
        }
    }

    private fun placeAlignment(m: Array<BooleanArray>, f: Array<BooleanArray>, centerR: Int, centerC: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val r = centerR + dy
                val c = centerC + dx
                val dist = maxOf(kotlin.math.abs(dy), kotlin.math.abs(dx))
                m[r][c] = (dist == 0 || dist == 2)
                f[r][c] = true
            }
        }
    }

    private fun computeReedSolomon(data: IntArray, degree: Int): IntArray {
        val gen = IntArray(degree)
        gen[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                gen[j] = gfMul(gen[j], root)
                if (j + 1 < degree) gen[j] = gen[j] xor gen[j + 1]
            }
            root = gfMul(root, 2)
        }
        val rem = IntArray(degree)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (i in 0 until degree) {
                rem[i] = rem[i] xor gfMul(gen[i], factor)
            }
        }
        return rem
    }

    private fun gfMul(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z and 0xFF
    }
}
