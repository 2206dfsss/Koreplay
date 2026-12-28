package com.github.tvbox.osc.mobile.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleTextTest {
    @Test
    fun missingSubtitleBecomesEmptyText() {
        assertEquals("", plainSubtitleText(null))
        assertEquals("", plainSubtitleText("  \n  "))
    }

    @Test
    fun lineBreaksAndMarkupBecomePlainText() {
        assertEquals("第一行\n第二行", plainSubtitleText("第一行<br />第二行"))
        assertEquals("第一行\n第二行", plainSubtitleText("第一行\\N第二行"))
        assertEquals("愿你此刻可会知", plainSubtitleText("<i>愿你此刻可会知</i>"))
    }
}
