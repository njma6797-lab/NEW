package com.example.util

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Pure Kotlin offline ISO/IEC 18004 QR Code generator (Byte mode, Versions 1..8, EC Level M, Mask 0).
 * Produces crisp scannable Bitmaps with zero external dependencies or network tracking.
 */
object NegmQrGenerator {

    private data class Spec(
        val size: Int,
        val data: Int,
        val ecPerBlock: Int,
        val b1: Int,
        val d1: Int,
        val b2: Int,
        val d2: Int,
        val align: IntArray
    )

    private val VER_SPECS = arrayOf(
        Spec(0, 0, 0, 0, 0, 0, 0, intArrayOf()),
        Spec(21, 16, 10, 1, 16, 0, 0, intArrayOf()),
        Spec(25, 28, 16, 1, 28, 0, 0, intArrayOf(6, 18)),
        Spec(29, 44, 26, 1, 44, 0, 0, intArrayOf(6, 22)),
        Spec(33, 64, 18, 2, 32, 0, 0, intArrayOf(6, 26)),
        Spec(37, 86, 24, 2, 43, 0, 0, intArrayOf(6, 30)),
        Spec(41, 108, 16, 4, 27, 0, 0, intArrayOf(6, 34)),
        Spec(45, 124, 18, 4, 31, 0, 0, intArrayOf(6, 22, 38)),
        Spec(49, 154, 22, 2, 38, 2, 39, intArrayOf(6, 24, 42))
    )

    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            LOG[x] = i
            x = x shl 1
            if ((x and 256) != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) EXP[i] = EXP[i - 255]
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else EXP[LOG[a] + LOG[b]]

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsEncode(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val res = IntArray(data.size + ecLen)
        System.arraycopy(data, 0, res, 0, data.size)
        for (i in data.indices) {
            val coef = res[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    res[i + j] = res[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return res.copyOfRange(data.size, res.size)
    }

    private fun formatInfoBits(ecLevelBits: Int, maskId: Int): Int {
        val data = (ecLevelBits shl 3) or maskId
        var rem = data shl 10
        val gen = 0x537
        for (i in 14 downTo 10) {
            if (((rem shr i) and 1) != 0) rem = rem xor (gen shl (i - 10))
        }
        return ((data shl 10) or rem) xor 0x5412
    }

    private fun versionInfoBits(version: Int): Int {
        if (version < 7) return 0
        var rem = version shl 12
        val gen = 0x1f25
        for (i in 17 downTo 12) {
            if (((rem shr i) and 1) != 0) rem = rem xor (gen shl (i - 12))
        }
        return (version shl 12) or rem
    }

    private fun buildCodewords(bytes: ByteArray, spec: Spec): IntArray {
        val bits = ArrayList<Int>(spec.data * 8)
        fun pushBits(value: Int, len: Int) {
            for (i in len - 1 downTo 0) bits.add((value shr i) and 1)
        }
        val maxLen = spec.data - 2
        val payloadLen = minOf(bytes.size, maxLen)
        pushBits(0b0100, 4) // Byte mode
        pushBits(payloadLen, 8)
        for (i in 0 until payloadLen) pushBits(bytes[i].toInt() and 0xFF, 8)
        val totalBits = spec.data * 8
        pushBits(0, minOf(4, totalBits - bits.size))
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = IntArray(spec.data)
        val fullBytes = bits.size / 8
        for (b in 0 until fullBytes) {
            var v = 0
            for (k in 0 until 8) v = (v shl 1) or bits[b * 8 + k]
            dataBytes[b] = v
        }
        val pads = intArrayOf(0xec, 0x11)
        var pIdx = 0
        for (i in fullBytes until spec.data) {
            dataBytes[i] = pads[pIdx % 2]
            pIdx++
        }

        val blocks = ArrayList<IntArray>(spec.b1 + spec.b2)
        val ecBlocks = ArrayList<IntArray>(spec.b1 + spec.b2)
        var off = 0
        repeat(spec.b1) {
            val blk = dataBytes.copyOfRange(off, off + spec.d1)
            off += spec.d1
            blocks.add(blk)
            ecBlocks.add(rsEncode(blk, spec.ecPerBlock))
        }
        repeat(spec.b2) {
            val blk = dataBytes.copyOfRange(off, off + spec.d2)
            off += spec.d2
            blocks.add(blk)
            ecBlocks.add(rsEncode(blk, spec.ecPerBlock))
        }

        val out = ArrayList<Int>(spec.data + (spec.b1 + spec.b2) * spec.ecPerBlock)
        val maxD = maxOf(spec.d1, spec.d2)
        for (c in 0 until maxD) {
            for (blk in blocks) {
                if (c < blk.size) out.add(blk[c])
            }
        }
        for (ec in 0 until spec.ecPerBlock) {
            for (blk in ecBlocks) out.add(blk[ec])
        }
        return out.toIntArray()
    }

    fun encodeMatrix(text: String): Array<IntArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        var version = VER_SPECS.lastIndex
        for (v in 1 until VER_SPECS.size) {
            if (bytes.size <= VER_SPECS[v].data - 2) {
                version = v
                break
            }
        }
        val spec = VER_SPECS[version]
        val n = spec.size
        val mat = Array(n) { IntArray(n) { -1 } }
        val isFunc = Array(n) { BooleanArray(n) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r !in 0 until n || c !in 0 until n) return
            mat[r][c] = if (dark) 1 else 0
            isFunc[r][c] = true
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until n || c !in 0 until n) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setFunc(r, c, dark)
                }
            }
        }

        fun drawAlign(cr: Int, cc: Int) {
            for (dr in -2..2) {
                for (dc in -2..2) {
                    setFunc(cr + dr, cc + dc, maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        for (t in 8 until n - 8) {
            setFunc(6, t, t % 2 == 0)
            setFunc(t, 6, t % 2 == 0)
        }

        for (ar in spec.align) {
            for (ac in spec.align) {
                if (!isFunc[ar][ac]) drawAlign(ar, ac)
            }
        }

        for (f in 0..8) {
            if (f != 6) {
                if (!isFunc[8][f]) setFunc(8, f, false)
                if (!isFunc[f][8]) setFunc(f, 8, false)
            }
        }
        for (f2 in 0 until 8) {
            setFunc(8, n - 1 - f2, false)
            if (f2 < 7) setFunc(n - 1 - f2, 8, false)
        }
        setFunc(n - 8, 8, true)

        if (version >= 7) {
            val vBits = versionInfoBits(version)
            for (vi in 0 until 18) {
                val dark = ((vBits shr vi) and 1) != 0
                val vr = vi / 3
                val vc = vi % 3
                setFunc(n - 11 + vc, vr, dark)
                setFunc(vr, n - 11 + vc, dark)
            }
        }

        val codewords = buildCodewords(bytes, spec)
        val stream = IntArray(codewords.size * 8)
        for (i in codewords.indices) {
            for (bi in 7 downTo 0) stream[i * 8 + (7 - bi)] = (codewords[i] shr bi) and 1
        }
        var bitIdx = 0
        var up = true
        var col = n - 1
        while (col >= 1) {
            if (col == 6) col = 5
            for (step in 0 until n) {
                val row = if (up) n - 1 - step else step
                for (dx in 0..1) {
                    val cc = col - dx
                    if (!isFunc[row][cc]) {
                        var bit = if (bitIdx < stream.size) stream[bitIdx++] else 0
                        if ((row + cc) % 2 == 0) bit = bit xor 1
                        mat[row][cc] = bit
                    }
                }
            }
            up = !up
            col -= 2
        }

        val fmt = formatInfoBits(0b00, 0b000)
        val tlCoords = arrayOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8
        )
        for (fi in 0 until 15) {
            setFunc(tlCoords[fi].first, tlCoords[fi].second, ((fmt shr (14 - fi)) and 1) != 0)
        }
        for (fj in 0 until 7) {
            setFunc(n - 1 - fj, 8, ((fmt shr (14 - fj)) and 1) != 0)
        }
        for (fk in 0 until 8) {
            setFunc(8, n - 8 + fk, ((fmt shr (7 - fk)) and 1) != 0)
        }
        setFunc(n - 8, 8, true)

        return mat
    }

    fun generateBitmap(
        content: String,
        targetSizePx: Int = 512,
        darkColor: Int = Color.parseColor("#0A1F44"),
        lightColor: Int = Color.WHITE
    ): Bitmap {
        val mat = encodeMatrix(content)
        val n = mat.size
        val quiet = 4
        val total = n + quiet * 2
        val cell = maxOf(4, targetSizePx / total)
        val actual = cell * total
        val bmp = Bitmap.createBitmap(actual, actual, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(lightColor)
        for (r in 0 until n) {
            for (c in 0 until n) {
                if (mat[r][c] == 1) {
                    val left = (c + quiet) * cell
                    val top = (r + quiet) * cell
                    for (py in top until top + cell) {
                        for (px in left until left + cell) {
                            bmp.setPixel(px, py, darkColor)
                        }
                    }
                }
            }
        }
        return bmp
    }
}
