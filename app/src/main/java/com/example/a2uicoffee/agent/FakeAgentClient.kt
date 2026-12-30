package com.example.a2uicoffee.agent

import androidx.a2ui.model.protocol.A2uiClientErrorMessage
import androidx.a2ui.model.protocol.A2uiClientEventMessage
import androidx.a2ui.model.protocol.A2uiClientToServerMessage
import com.example.a2uicoffee.a2ui.COFFEE_CATALOG_ID
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Offline scripted agent that speaks real A2UI v0.9 JSON protocol messages.
 *
 * Notice how small the protocol is—just 4 message types:
 * 1. `createSurface`    — allocates a named UI slot tied to a `catalogId`
 * 2. `updateComponents` — sends a flat list of components starting at `"id": "root"`
 * 3. `updateDataModel`  — updates reactive JSON Pointer paths (e.g. `"/order/priceLabel"`)
 * 4. `deleteSurface`    — removes a surface when no longer needed
 */
class FakeAgentClient(
    private val simulatedLatencyMs: Long = 250L,
) : AgentClient {

    private var currentDrink: DrinkSpec = DRINK_MENU.first()

    override suspend fun sendPrompt(prompt: String): List<String> {
        if (simulatedLatencyMs > 0) delay(simulatedLatencyMs)
        currentDrink = matchDrink(prompt)

        val initialPrice = formatPrice(
            calculatePrice(
                basePrice = currentDrink.basePrice,
                size = "medium",
                milk = "oat",
                extraShot = false,
            ),
        )

        return listOf(
            createSurfaceJson(SURFACE_ID, COFFEE_CATALOG_ID),
            orderBuilderComponentsJson(SURFACE_ID, currentDrink),
            orderInitialDataJson(SURFACE_ID, currentDrink.name, initialPrice),
        )
    }

    override suspend fun getPlainTextReply(prompt: String): String {
        if (simulatedLatencyMs > 0) delay(simulatedLatencyMs)
        val drink = matchDrink(prompt)
        return buildString {
            appendLine("Sure! I can prepare a ${drink.name} for you.")
            appendLine()
            appendLine("Please reply in chat with:")
            appendLine("• Size: Small (base), Medium (+\$0.50), or Large (+\$1.00)")
            appendLine("• Milk: Whole (free), Oat (+\$0.60), or Almond (+\$0.60)")
            appendLine("• Extra espresso shot? (+\$0.90)")
            appendLine("• Your name for the cup")
            appendLine()
            append("Once you type all of that out, I'll calculate your price and confirm!")
        }
    }

    override suspend fun handleClientMessage(message: A2uiClientToServerMessage): List<String> {
        if (simulatedLatencyMs > 0) delay(simulatedLatencyMs)
        return when (message) {
            is A2uiClientEventMessage -> handleEvent(message)
            is A2uiClientErrorMessage -> {
                // In a real agent loop, this error message goes back to the LLM so it can
                // self-correct on the next turn. Here we leave the fallback UI visible so
                // learners can inspect the error payload in the Protocol Log.
                emptyList()
            }
        }
    }

    override suspend fun simulateHallucination(): List<String> {
        if (simulatedLatencyMs > 0) delay(simulatedLatencyMs)
        // Intentionally sends an unregistered component ("Hologram3DMenu") to demonstrate
        // A2UI's schema guardrails and error boundary—no crash, no arbitrary code execution.
        return listOf(
            createSurfaceJson(SURFACE_ID, COFFEE_CATALOG_ID),
            """
            {
              "version": "v0.9",
              "updateComponents": {
                "surfaceId": "$SURFACE_ID",
                "components": [
                  {
                    "id": "root",
                    "component": "Hologram3DMenu",
                    "title": "Secret Menu"
                  }
                ]
              }
            }
            """.trimIndent(),
        )
    }

    private fun handleEvent(event: A2uiClientEventMessage): List<String> {
        val size = extractFirstSelection(event.context["size"], fallback = "medium")
        val milk = extractFirstSelection(event.context["milk"], fallback = "oat")
        val extraShot = event.context["extraShot"] as? Boolean ?: false
        val customerName = (event.context["customerName"] as? String)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "Guest"

        val total = calculatePrice(currentDrink.basePrice, size, milk, extraShot)
        val formattedTotal = formatPrice(total)

        return when (event.type) {
            "recalculate_price" -> {
                // Fine-grained patch: updates ONLY `/order/priceLabel` in place!
                // Only our custom PriceBadgeComponent recomposes.
                listOf(
                    """
                    {
                      "version": "v0.9",
                      "updateDataModel": {
                        "surfaceId": "$SURFACE_ID",
                        "path": "/order/priceLabel",
                        "value": "${escapeJson(formattedTotal)}"
                      }
                    }
                    """.trimIndent(),
                )
            }

            "place_order" -> {
                val pickupCode = "#A2-${100 + (abs((customerName + currentDrink.name).hashCode()) % 899)}"
                val shotLabel = if (extraShot) " • Extra shot" else ""
                val summary = "${size.replaceFirstChar { it.uppercase() }} • ${milk.replaceFirstChar { it.uppercase() }} milk$shotLabel"

                // Morphs the exact same surface in place—no Navigation route needed!
                listOf(
                    orderConfirmedComponentsJson(SURFACE_ID),
                    """
                    {
                      "version": "v0.9",
                      "updateDataModel": {
                        "surfaceId": "$SURFACE_ID",
                        "value": {
                          "confirmation": {
                            "badge": "CONFIRMED",
                            "title": "Order $pickupCode",
                            "drink": "${escapeJson(currentDrink.name)}",
                            "details": "${escapeJson(summary)}",
                            "customer": "For ${escapeJson(customerName)} • Ready in ~4 min",
                            "total": "Total paid: ${escapeJson(formattedTotal)}"
                          }
                        }
                      }
                    }
                    """.trimIndent(),
                )
            }

            "new_order" -> {
                val resetPrice = formatPrice(
                    calculatePrice(currentDrink.basePrice, "medium", "oat", false),
                )
                listOf(
                    orderBuilderComponentsJson(SURFACE_ID, currentDrink),
                    orderInitialDataJson(SURFACE_ID, currentDrink.name, resetPrice),
                )
            }

            else -> emptyList()
        }
    }

    private fun matchDrink(prompt: String): DrinkSpec {
        val lower = prompt.lowercase(Locale.US)
        return DRINK_MENU.firstOrNull { drink ->
            drink.keywords.any { keyword -> lower.contains(keyword) }
        } ?: DRINK_MENU.first()
    }

    companion object {
        const val SURFACE_ID = "coffee-order-surface"

        val QUICK_PROMPTS = listOf(
            "Iced Latte",
            "Matcha Oat",
            "Cappuccino",
        )

        fun calculatePrice(
            basePrice: Double,
            size: String,
            milk: String,
            extraShot: Boolean,
        ): Double {
            val sizeExtra = when (size.lowercase(Locale.US)) {
                "small" -> 0.0
                "large" -> 1.0
                else -> 0.5
            }
            val milkExtra = when (milk.lowercase(Locale.US)) {
                "whole" -> 0.0
                else -> 0.6
            }
            val shotExtra = if (extraShot) 0.9 else 0.0
            return basePrice + sizeExtra + milkExtra + shotExtra
        }

        fun formatPrice(amount: Double): String = String.format(Locale.US, "$%.2f", amount)

        fun createSurfaceJson(surfaceId: String, catalogId: String): String =
            """
            {
              "version": "v0.9",
              "createSurface": {
                "surfaceId": "${escapeJson(surfaceId)}",
                "catalogId": "${escapeJson(catalogId)}"
              }
            }
            """.trimIndent()

        fun orderBuilderComponentsJson(surfaceId: String, drink: DrinkSpec): String =
            """
            {
              "version": "v0.9",
              "updateComponents": {
                "surfaceId": "${escapeJson(surfaceId)}",
                "components": [
                  { "id": "root", "component": "Card", "child": "main_col" },
                  {
                    "id": "main_col",
                    "component": "Column",
                    "children": [
                      "header_row",
                      "subtitle",
                      "divider_1",
                      "size_picker",
                      "milk_picker",
                      "extra_shot",
                      "name_field",
                      "divider_2",
                      "actions_row"
                    ]
                  },
                  {
                    "id": "header_row",
                    "component": "Row",
                    "justify": "spaceBetween",
                    "align": "center",
                    "children": ["drink_title", "price_badge"]
                  },
                  {
                    "id": "drink_title",
                    "component": "Text",
                    "variant": "h3",
                    "text": { "path": "/order/drink" }
                  },
                  {
                    "id": "price_badge",
                    "component": "PriceBadge",
                    "tone": "highlight",
                    "label": { "path": "/order/priceLabel" }
                  },
                  {
                    "id": "subtitle",
                    "component": "Text",
                    "variant": "caption",
                    "text": "${escapeJson(drink.tagline)}"
                  },
                  { "id": "divider_1", "component": "Divider", "axis": "horizontal" },
                  {
                    "id": "size_picker",
                    "component": "ChoicePicker",
                    "label": "Size",
                    "variant": "mutuallyExclusive",
                    "displayStyle": "chips",
                    "value": { "path": "/order/size" },
                    "options": [
                      { "label": "Small", "value": "small" },
                      { "label": "Medium (+$0.50)", "value": "medium" },
                      { "label": "Large (+$1.00)", "value": "large" }
                    ]
                  },
                  {
                    "id": "milk_picker",
                    "component": "ChoicePicker",
                    "label": "Milk",
                    "variant": "mutuallyExclusive",
                    "displayStyle": "chips",
                    "value": { "path": "/order/milk" },
                    "options": [
                      { "label": "Whole", "value": "whole" },
                      { "label": "Oat (+$0.60)", "value": "oat" },
                      { "label": "Almond (+$0.60)", "value": "almond" }
                    ]
                  },
                  {
                    "id": "extra_shot",
                    "component": "CheckBox",
                    "label": "Add extra espresso shot (+$0.90)",
                    "value": { "path": "/order/extraShot" }
                  },
                  {
                    "id": "name_field",
                    "component": "TextField",
                    "label": "Name on cup",
                    "variant": "shortText",
                    "value": { "path": "/order/customerName" }
                  },
                  { "id": "divider_2", "component": "Divider", "axis": "horizontal" },
                  {
                    "id": "actions_row",
                    "component": "Row",
                    "justify": "spaceBetween",
                    "align": "center",
                    "children": ["update_price_btn", "place_order_btn"]
                  },
                  {
                    "id": "update_price_btn",
                    "component": "Button",
                    "variant": "default",
                    "child": "update_price_label",
                    "action": {
                      "event": {
                        "name": "recalculate_price",
                        "context": {
                          "size": { "path": "/order/size" },
                          "milk": { "path": "/order/milk" },
                          "extraShot": { "path": "/order/extraShot" }
                        }
                      }
                    }
                  },
                  { "id": "update_price_label", "component": "Text", "text": "Update Price" },
                  {
                    "id": "place_order_btn",
                    "component": "Button",
                    "variant": "primary",
                    "child": "place_order_label",
                    "action": {
                      "event": {
                        "name": "place_order",
                        "context": {
                          "size": { "path": "/order/size" },
                          "milk": { "path": "/order/milk" },
                          "extraShot": { "path": "/order/extraShot" },
                          "customerName": { "path": "/order/customerName" }
                        }
                      }
                    }
                  },
                  { "id": "place_order_label", "component": "Text", "text": "Place Order" }
                ]
              }
            }
            """.trimIndent()

        fun orderInitialDataJson(
            surfaceId: String,
            drinkName: String,
            initialPrice: String,
        ): String =
            """
            {
              "version": "v0.9",
              "updateDataModel": {
                "surfaceId": "${escapeJson(surfaceId)}",
                "value": {
                  "order": {
                    "drink": "${escapeJson(drinkName)}",
                    "priceLabel": "${escapeJson(initialPrice)}",
                    "size": ["medium"],
                    "milk": ["oat"],
                    "extraShot": false,
                    "customerName": ""
                  }
                }
              }
            }
            """.trimIndent()

        fun orderConfirmedComponentsJson(surfaceId: String): String =
            """
            {
              "version": "v0.9",
              "updateComponents": {
                "surfaceId": "${escapeJson(surfaceId)}",
                "components": [
                  { "id": "root", "component": "Card", "child": "confirm_col" },
                  {
                    "id": "confirm_col",
                    "component": "Column",
                    "children": [
                      "confirm_header",
                      "confirm_drink",
                      "confirm_details",
                      "confirm_customer",
                      "confirm_divider",
                      "confirm_footer"
                    ]
                  },
                  {
                    "id": "confirm_header",
                    "component": "Row",
                    "justify": "spaceBetween",
                    "align": "center",
                    "children": ["confirm_title", "confirm_badge"]
                  },
                  {
                    "id": "confirm_title",
                    "component": "Text",
                    "variant": "h3",
                    "text": { "path": "/confirmation/title" }
                  },
                  {
                    "id": "confirm_badge",
                    "component": "PriceBadge",
                    "tone": "confirmed",
                    "label": { "path": "/confirmation/badge" }
                  },
                  {
                    "id": "confirm_drink",
                    "component": "Text",
                    "variant": "h4",
                    "text": { "path": "/confirmation/drink" }
                  },
                  {
                    "id": "confirm_details",
                    "component": "Text",
                    "variant": "body",
                    "text": { "path": "/confirmation/details" }
                  },
                  {
                    "id": "confirm_customer",
                    "component": "Text",
                    "variant": "caption",
                    "text": { "path": "/confirmation/customer" }
                  },
                  { "id": "confirm_divider", "component": "Divider", "axis": "horizontal" },
                  {
                    "id": "confirm_footer",
                    "component": "Row",
                    "justify": "spaceBetween",
                    "align": "center",
                    "children": ["confirm_total", "new_order_btn"]
                  },
                  {
                    "id": "confirm_total",
                    "component": "Text",
                    "variant": "body",
                    "text": { "path": "/confirmation/total" }
                  },
                  {
                    "id": "new_order_btn",
                    "component": "Button",
                    "variant": "default",
                    "child": "new_order_label",
                    "action": {
                      "event": {
                        "name": "new_order"
                      }
                    }
                  },
                  { "id": "new_order_label", "component": "Text", "text": "New Order" }
                ]
              }
            }
            """.trimIndent()

        private fun extractFirstSelection(raw: Any?, fallback: String): String =
            when (raw) {
                is List<*> -> raw.firstOrNull()?.toString() ?: fallback
                is String -> raw
                else -> fallback
            }

        private fun escapeJson(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }

    data class DrinkSpec(
        val name: String,
        val tagline: String,
        val basePrice: Double,
        val keywords: List<String>,
    )
}

private val DRINK_MENU = listOf(
    FakeAgentClient.DrinkSpec(
        name = "Iced Latte",
        tagline = "Double espresso poured over chilled milk and ice.",
        basePrice = 4.25,
        keywords = listOf("latte", "iced", "coffee"),
    ),
    FakeAgentClient.DrinkSpec(
        name = "Matcha Oat Latte",
        tagline = "Ceremonial-grade matcha whisked smooth over ice.",
        basePrice = 4.75,
        keywords = listOf("matcha", "tea", "green"),
    ),
    FakeAgentClient.DrinkSpec(
        name = "Cappuccino",
        tagline = "Balanced espresso with velvety steamed micro-foam.",
        basePrice = 4.00,
        keywords = listOf("cappuccino", "cap", "espresso"),
    ),
)
