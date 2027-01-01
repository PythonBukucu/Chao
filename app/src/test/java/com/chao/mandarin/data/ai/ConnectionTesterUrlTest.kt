package com.chao.mandarin.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConnectionTesterUrlTest {

    @Test
    fun `buildAzureSpeechTokenUrl formats valid regions and rejects invalid`() {
        assertEquals(
            "https://swedencentral.api.cognitive.microsoft.com/sts/v1.0/issueToken",
            ConnectionTester.buildAzureSpeechTokenUrl("  SwedenCentral ")
        )
        assertNull(ConnectionTester.buildAzureSpeechTokenUrl(""))
        assertNull(ConnectionTester.buildAzureSpeechTokenUrl("west europe!"))
    }

    @Test
    fun `normalizeFoundryChatUrl handles base v1 models and full paths`() {
        assertEquals(
            "https://my-hub.services.ai.azure.com/openai/v1/chat/completions",
            ConnectionTester.normalizeFoundryChatUrl("https://my-hub.services.ai.azure.com/")
        )
        assertEquals(
            "https://my-hub.services.ai.azure.com/openai/v1/chat/completions",
            ConnectionTester.normalizeFoundryChatUrl("https://my-hub.services.ai.azure.com/openai/v1")
        )
        assertEquals(
            "https://my-hub.services.ai.azure.com/models/chat/completions",
            ConnectionTester.normalizeFoundryChatUrl("https://my-hub.services.ai.azure.com/models")
        )
        assertEquals(
            "https://my-hub.services.ai.azure.com/models/chat/completions?api-version=2025-04-01",
            ConnectionTester.normalizeFoundryChatUrl(
                "https://my-hub.services.ai.azure.com/models/chat/completions?api-version=2025-04-01"
            )
        )
        assertNull(ConnectionTester.normalizeFoundryChatUrl("   "))
        assertNull(ConnectionTester.normalizeFoundryChatUrl("not-a-url"))
    }

    @Test
    fun `buildGeminiModelCheckUrl validates key and model`() {
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite?key=AIzaTest",
            ConnectionTester.buildGeminiModelCheckUrl("AIzaTest", "models/gemini-3.5-flash-lite")
        )
        assertNull(ConnectionTester.buildGeminiModelCheckUrl("", "gemini-3.5-flash-lite"))
        assertNull(ConnectionTester.buildGeminiModelCheckUrl("AIzaTest", "  "))
    }
}
