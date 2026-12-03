package com.lexora.app

import com.lexora.app.core.prefs.Preferences
import com.lexora.app.core.prefs.ThemeMode
import com.lexora.app.core.designsystem.resolveDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesTest {
    @Test
    fun `clamps editor font size`() {
        assertEquals(24, Preferences(editorFontSize = 99).normalized().editorFontSize)
        assertEquals(14, Preferences(editorFontSize = 1).normalized().editorFontSize)
    }

    @Test
    fun `repairs a blank writing language`() {
        assertEquals("en-US", Preferences(writingLanguage = "  ").normalized().writingLanguage)
    }

    @Test
    fun `resolves system theme without touching explicit choices`() {
        assertTrue(resolveDark(ThemeMode.SYSTEM, systemDark = true))
        assertFalse(resolveDark(ThemeMode.SYSTEM, systemDark = false))
        assertTrue(resolveDark(ThemeMode.DARK, systemDark = false))
        assertFalse(resolveDark(ThemeMode.LIGHT, systemDark = true))
    }
}
