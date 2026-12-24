package com.nihongoforge.app
import org.junit.Assert.*
import org.junit.Test
class SpeechTest {
    @Test fun exactMatch() = assertEquals(100, evaluate("こんにちは", "こんにちは").score)
    @Test fun punctuationIgnored() = assertEquals(100, evaluate("いくらですか?", "いくらですか").score)
    @Test fun katakanaEqualsHiragana() = assertEquals(100, evaluate("カード", "かーど").score)
    @Test fun partialScoreAndMask() {
        val e = evaluate("おはようございます", "おはよう")
        assertEquals(44, e.score)
        assertTrue(e.ok.take(4).all { it }); assertTrue(e.ok.drop(4).none { it })
    }
    @Test fun emptySpeechIsZero() = assertEquals(0, evaluate("ありがとう", "").score)
}
