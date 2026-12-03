package com.lexora.app

import com.lexora.app.core.util.TemplateParser
import org.junit.Assert.assertEquals
import org.junit.Test

class TemplateParserTest {
    @Test
    fun `detects unique variables and ignores block references`() {
        val text = "Hello {{ name }} and {{name}} and {{block:blk_01ABC}}."
        assertEquals(listOf("name"), TemplateParser.detectVariables(text))
        assertEquals(listOf("blk_01ABC"), TemplateParser.extractBlockIds(text))
    }

    @Test
    fun `reports offsets and raw text`() {
        val matches = TemplateParser.parseVariables("Hi {{topic}}!")
        assertEquals(1, matches.size)
        assertEquals("topic", matches.first().name)
        assertEquals(3, matches.first().offset)
        assertEquals("{{topic}}", matches.first().raw)
    }

    @Test
    fun `does not treat invalid names as variables`() {
        assertEquals(emptyList<String>(), TemplateParser.detectVariables("{{1bad}} {{}} {{ -bad }}"))
    }
}
