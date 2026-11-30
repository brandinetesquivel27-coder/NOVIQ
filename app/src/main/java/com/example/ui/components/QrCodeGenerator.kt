package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-dependency pure Kotlin QR code encoder (ISO/IEC 18004, Byte mode, EC Level L, Versions 1-4).
 * Generates a real scannable QR code for external Noviq download/sources URLs up to 78 bytes.
 */
object PureQrEncoder {
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignPos: Int?
    )

    private val specs = listOf(
        VersionSpec(1, 21, 19, 7, null),
        VersionSpec(2, 25, 34, 10, 18),
        VersionSpec(3, 29, 55, 15, 22),
        VersionSpec(4, 33, 80, 20, 26)
    )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int =
        if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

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
        val buffer = IntArray(data.size + ecCount)
        data.copyInto(buffer)
        for (i in data.indices) {
            val coef = buffer[i]
            if (coef != 0) {
                for (j in gen.indices) {
                    buffer[i + j] = buffer[i + j] xor gfMul(gen[j], coef)
                }
            }
        }
        return buffer.copyOfRange(data.size, data.size + ecCount)
    }

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val trimmed = if (bytes.size > 78) bytes.copyOf(78) else bytes
        val spec = specs.firstOrNull { trimmed.size + 2 <= it.dataCodewords } ?: specs.last()

        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit char count
        pushBits(0b0100, 4)
        pushBits(trimmed.size, 8)
        for (b in trimmed) {
            pushBits(b.toInt() and 0xFF, 8)
        }
        val maxBits = spec.dataCodewords * 8
        val terminator = minOf(4, maxBits - bits.size)
        pushBits(0, terminator)
        while (bits.size % 8 != 0) bits.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < maxBits) {
            pushBits(padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCodewords = IntArray(spec.dataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            v
        }
        val ecCodewords = rsComputeEc(dataCodewords, spec.ecCodewords)
        val allCodewords = dataCodewords + ecCodewords

        val n = spec.size
        val modules = Array(n) { BooleanArray(n) }
        val isFunction = Array(n) { BooleanArray(n) }

        fun setFunction(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until n && c in 0 until n) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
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
                    setFunction(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, n - 7)
        drawFinder(n - 7, 0)

        spec.alignPos?.let { pos ->
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val dark = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                    setFunction(pos + dr, pos + dc, dark)
                }
            }
        }

        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            setFunction(6, i, dark)
            setFunction(i, 6, dark)
        }
        setFunction(n - 8, 8, true)

        // Reserve format info strips
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in n - 8 until n) {
            isFunction[8][i] = true
            isFunction[i][8] = true
        }

        // Place data bits in zig-zag order
        val bitStream = ArrayList<Int>(allCodewords.size * 8)
        for (cw in allCodewords) {
            for (b in 7 downTo 0) bitStream.add((cw ushr b) and 1)
        }

        var bitIndex = 0
        var col = n - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val r = if (upward) n - 1 - step else step
                for (cOffset in 0..1) {
                    val c = col - cOffset
                    if (!isFunction[r][c]) {
                        val bit = if (bitIndex < bitStream.size) bitStream[bitIndex++] else 0
                        // Apply mask 0: (r + c) % 2 == 0
                        val masked = if ((r + c) % 2 == 0) bit xor 1 else bit
                        modules[r][c] = masked == 1
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Format bits for EC Level L (01) + Mask 0 (000) -> BCH(15,5) + mask 0x5412 = 0x77C4 (111011111000100)
        val formatBits = 0b111011111000100
        for (i in 0 until 15) {
            val dark = ((formatBits ushr i) and 1) == 1
            // Vertical strip
            when {
                i < 6 -> modules[i][8] = dark
                i < 8 -> modules[i + 1][8] = dark
                else -> modules[n - 15 + i][8] = dark
            }
            // Horizontal strip
            when {
                i < 8 -> modules[8][n - 1 - i] = dark
                i < 9 -> modules[8][7] = dark
                else -> modules[8][14 - i] = dark
            }
        }

        return modules
    }
}

@Composable
fun QrCodeCard(
    url: String,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val matrix = remember(url) { PureQrEncoder.encode(url) }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.size(size - 28.dp)) {
            val count = matrix.size
            val cellSize = this.size.width / count
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF111827),
                            topLeft = Offset(c * cellSize, r * cellSize),
                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                        )
                    }
                }
            }
        }
    }
}
