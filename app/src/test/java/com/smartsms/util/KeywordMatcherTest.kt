package com.smartsms.util

import org.junit.Assert.*
import org.junit.Test

class KeywordMatcherTest {

    @Test
    fun `matchKeywords finds single keyword in text`() {
        val result = KeywordMatcher.matchKeywords("您的车辆有违章记录", "违章")
        assertEquals(listOf("违章"), result)
    }

    @Test
    fun `matchKeywords finds multiple keywords in text`() {
        val result = KeywordMatcher.matchKeywords("您的ETC账单已出，请及时处理", "ETC,账单,处理")
        assertEquals(listOf("ETC", "账单", "处理"), result)
    }

    @Test
    fun `matchKeywords is case insensitive`() {
        val result = KeywordMatcher.matchKeywords("Your code is 123456", "code,123456")
        assertEquals(listOf("code", "123456"), result)
    }

    @Test
    fun `matchKeywords handles whitespace around commas`() {
        val result = KeywordMatcher.matchKeywords("hello world", "hello , world")
        assertEquals(listOf("hello", "world"), result)
    }

    @Test
    fun `matchKeywords returns empty list when no match`() {
        val result = KeywordMatcher.matchKeywords("这是一条普通短信", "违章,ETC,验证码")
        assertTrue(result.isEmpty())
    }

    @Test
    fun `matchKeywords handles empty input`() {
        val result = KeywordMatcher.matchKeywords("some text", "")
        assertTrue(result.isEmpty())
    }

    @Test
    fun `matchKeywords handles only commas`() {
        val result = KeywordMatcher.matchKeywords("some text", ",,,")
        assertTrue(result.isEmpty())
    }
}
