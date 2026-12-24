package com.nihongoforge.app
import org.junit.Assert.assertEquals
import org.junit.Test
class KanaTest { @Test fun hiraganaHas46() = assertEquals(46, hiragana.size)
    @Test fun katakanaHas46() = assertEquals(46, katakana.size) }
