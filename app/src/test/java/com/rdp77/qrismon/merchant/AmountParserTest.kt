package io.github.suriyadi15.qrishook.merchant

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountParserTest {
    @Test
    fun parsesRupiahFormats() {
        assertEquals(10_000L, AmountParser.parse("QRIS dibayar Rp10.000", AmountParser.DEFAULT_PATTERNS))
        assertEquals(10_000L, AmountParser.parse("Pembayaran Rp 10.000 berhasil", AmountParser.DEFAULT_PATTERNS))
        assertEquals(10_000L, AmountParser.parse("Payment received IDR 10,000", AmountParser.DEFAULT_PATTERNS))
    }

    @Test
    fun dropsDecimalPartInsteadOfMultiplying() {
        assertEquals(10_000L, AmountParser.normalize("10.000,00"))
        assertEquals(10_000L, AmountParser.normalize("10,000.00"))
        assertEquals(5_994L, AmountParser.normalize("5.994."))
        assertEquals(4L, AmountParser.normalize("4"))
        assertEquals(1_250_000L, AmountParser.normalize("1.250.000"))
        assertEquals(null, AmountParser.normalize("0"))
    }
}
