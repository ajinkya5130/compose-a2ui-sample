package com.example.a2uicoffee

import androidx.a2ui.model.processor.A2uiJsonMessageParser
import androidx.a2ui.model.processor.A2uiJsonReader
import androidx.a2ui.model.processor.A2uiJsonToken
import androidx.a2ui.model.protocol.A2uiClientEventMessage
import androidx.a2ui.model.protocol.A2uiCreateSurfaceMessage
import androidx.a2ui.model.protocol.A2uiUpdateComponentsMessage
import androidx.a2ui.model.protocol.A2uiUpdateDataModelMessage
import com.example.a2uicoffee.agent.FakeAgentClient
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying that [FakeAgentClient] emits valid A2UI v0.9 protocol messages
 * that parse cleanly with [A2uiJsonMessageParser].
 *
 * Uses Gson's [JsonReader] because `androidx.a2ui.compose.runtime.A2uiMessageParser()` wraps
 * `android.util.JsonReader`, which is stubbed out in local JVM unit tests.
 */
class FakeAgentClientTest {

    private val parser = A2uiJsonMessageParser(jsonReaderProvider = ::GsonA2uiJsonReader)
    private val agent = FakeAgentClient(simulatedLatencyMs = 0L)

    @Test
    fun sendPrompt_emitsCreateSurface_updateComponents_and_updateDataModel() = runTest {
        val rawMessages = agent.sendPrompt("Iced Latte")
        val parsed = rawMessages.map { parser.parse(it) }

        assertEquals(3, parsed.size)
        assertTrue(parsed[0] is A2uiCreateSurfaceMessage)
        assertTrue(parsed[1] is A2uiUpdateComponentsMessage)
        assertTrue(parsed[2] is A2uiUpdateDataModelMessage)

        val components = (parsed[1] as A2uiUpdateComponentsMessage).components
        assertTrue(components.any { it.id == "root" && it.type == "Card" })
        assertTrue(components.any { it.type == "PriceBadge" })
    }

    @Test
    fun recalculatePrice_updatesOnlyPriceLabelPath() = runTest {
        agent.sendPrompt("Iced Latte") // base $4.25

        val event = A2uiClientEventMessage(
            type = "recalculate_price",
            surfaceId = FakeAgentClient.SURFACE_ID,
            componentId = "update_price_btn",
            timestamp = 0L,
            context = mapOf(
                "size" to listOf("large"),   // +$1.00
                "milk" to listOf("oat"),     // +$0.60
                "extraShot" to true,         // +$0.90
            ),
        )

        val replies = agent.handleClientMessage(event).map { parser.parse(it) }
        assertEquals(1, replies.size)

        val update = replies.single() as A2uiUpdateDataModelMessage
        assertEquals("/order/priceLabel", update.path)
        assertEquals("$6.75", update.value)
    }

    @Test
    fun placeOrder_morphsSurfaceToConfirmation() = runTest {
        agent.sendPrompt("Cappuccino") // base $4.00

        val event = A2uiClientEventMessage(
            type = "place_order",
            surfaceId = FakeAgentClient.SURFACE_ID,
            componentId = "place_order_btn",
            timestamp = 0L,
            context = mapOf(
                "size" to listOf("small"),
                "milk" to listOf("whole"),
                "extraShot" to false,
                "customerName" to "Alex \"A2UI\"",
            ),
        )

        val replies = agent.handleClientMessage(event).map { parser.parse(it) }
        assertEquals(2, replies.size)

        val components = (replies[0] as A2uiUpdateComponentsMessage).components
        assertTrue(components.any { it.id == "confirm_badge" && it.type == "PriceBadge" })
        assertTrue(components.any { it.id == "new_order_btn" && it.type == "Button" })
    }

    @Test
    fun simulateHallucination_emitsUnregisteredComponent() = runTest {
        val replies = agent.simulateHallucination().map { parser.parse(it) }
        val components = (replies[1] as A2uiUpdateComponentsMessage).components
        assertEquals("Hologram3DMenu", components.single().type)
    }

    private class GsonA2uiJsonReader(rawJson: String) : A2uiJsonReader {
        private val delegate = JsonReader(StringReader(rawJson))

        override fun peek(): A2uiJsonToken = when (delegate.peek()) {
            JsonToken.BEGIN_OBJECT -> A2uiJsonToken.BEGIN_OBJECT
            JsonToken.BEGIN_ARRAY -> A2uiJsonToken.BEGIN_ARRAY
            JsonToken.END_OBJECT -> A2uiJsonToken.END_OBJECT
            JsonToken.END_ARRAY -> A2uiJsonToken.END_ARRAY
            JsonToken.NAME -> A2uiJsonToken.NAME
            JsonToken.STRING -> A2uiJsonToken.STRING
            JsonToken.NUMBER -> A2uiJsonToken.NUMBER
            JsonToken.BOOLEAN -> A2uiJsonToken.BOOLEAN
            JsonToken.NULL -> A2uiJsonToken.NULL
            JsonToken.END_DOCUMENT -> A2uiJsonToken.END_DOCUMENT
        }

        override fun beginObject() = delegate.beginObject()
        override fun endObject() = delegate.endObject()
        override fun beginArray() = delegate.beginArray()
        override fun endArray() = delegate.endArray()
        override fun hasNext(): Boolean = delegate.hasNext()
        override fun nextName(): String = delegate.nextName()
        override fun nextString(): String = delegate.nextString()
        override fun nextDouble(): Double = delegate.nextDouble()
        override fun nextInt(): Int = delegate.nextInt()
        override fun nextLong(): Long = delegate.nextLong()
        override fun nextBoolean(): Boolean = delegate.nextBoolean()
        override fun nextNull() = delegate.nextNull()
        override fun skipValue() = delegate.skipValue()
        override fun close() = delegate.close()
    }
}
