package com.lexora.app

import com.lexora.app.core.model.Block
import com.lexora.app.core.model.Project
import com.lexora.app.core.model.Prompt
import com.lexora.app.core.model.ResolvedPrompt
import com.lexora.app.core.model.SessionResponse
import com.lexora.app.core.model.WritingCheckResult
import com.lexora.app.core.network.NetworkJson
import com.lexora.app.core.prefs.Preferences
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractTest {
    private val contract = NetworkJson.parseToJsonElement(
        javaClass.getResource("/android-api.json")!!.readText(),
    ).jsonObject

    @Test
    fun `shared contract covers the download route anonymously`() {
        val endpoints = contract["endpoints"]!!.jsonArray
        val download = endpoints.map { it.jsonObject }.filter {
            it["path"]!!.jsonPrimitive.content == "/api/android/latest.apk"
        }
        assertEquals(2, download.size)
        assertEquals(setOf("GET", "HEAD"), download.map { it["method"]!!.jsonPrimitive.content }.toSet())
        assertTrue(download.all { !it["auth"]!!.jsonPrimitive.boolean })
    }

    @Test
    fun `shared fixtures decode into native models`() {
        val fixtures = contract["fixtures"]!!.jsonObject
        val project = NetworkJson.decodeFromString<Project>(fixtures["project"].toString())
        val prompt = NetworkJson.decodeFromString<Prompt>(fixtures["prompt"].toString())
        val block = NetworkJson.decodeFromString<Block>(fixtures["block"].toString())
        val preferences = NetworkJson.decodeFromString<Preferences>(fixtures["preferences"].toString())
        val session = NetworkJson.decodeFromString<SessionResponse>(fixtures["session"].toString())
        val resolved = NetworkJson.decodeFromString<ResolvedPrompt>(fixtures["resolvedPrompt"].toString())
        val writing = NetworkJson.decodeFromString<WritingCheckResult>(fixtures["writingCheck"].toString())

        assertTrue(project.id.startsWith("prj_"))
        assertTrue(prompt.id.startsWith("prm_"))
        assertEquals(project.id, prompt.projectId)
        assertTrue(block.id.startsWith("blk_"))
        assertEquals(16, preferences.editorFontSize)
        assertTrue(session.authenticated)
        assertNotNull(session.user)
        assertEquals("Write about embeddings.", resolved.content)
        assertEquals(1, writing.issues.size)
        assertFalse(writing.issues.first().replacements.isEmpty())
    }
}
