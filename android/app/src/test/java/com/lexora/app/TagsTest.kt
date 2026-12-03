package com.lexora.app

import com.lexora.app.core.util.Tags
import org.junit.Assert.assertEquals
import org.junit.Test

class TagsTest {
    @Test
    fun `normalizes deduplicates and sorts`() {
        assertEquals(
            listOf("nextjs", "prompting"),
            Tags.normalizeTags(listOf(" #NextJS ", "nextjs", "Prompting", "", "#")),
        )
    }

    @Test
    fun `adds a normalized tag without duplicates`() {
        assertEquals(listOf("alpha", "beta"), Tags.addTag(listOf("alpha"), "#Beta"))
        assertEquals(listOf("alpha"), Tags.addTag(listOf("alpha"), "  ALPHA  "))
    }
}
