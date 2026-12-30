package com.example.a2uicoffee.a2ui

import androidx.a2ui.compose.runtime.A2uiComponentProperties
import androidx.a2ui.compose.runtime.A2uiComponentScope
import androidx.a2ui.compose.runtime.A2uiProperty
import androidx.a2ui.compose.ui.A2uiComponent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Custom A2UI component that renders a styled price or status pill.
 *
 * This demonstrates the minimal contract required to plug your own Jetpack Compose
 * design-system widget into an [androidx.a2ui.compose.ui.A2uiCatalog]:
 * 1. Declare typed properties with [A2uiProperty].
 * 2. Check readiness in [isReady] so the component waits for dynamic data bindings.
 * 3. Read reactive snapshot-backed values via `properties.bind(...)` inside [Content].
 */
object PriceBadgeComponent : A2uiComponent {

    private val labelProp = A2uiProperty.dynamicString(
        key = "label",
        required = true,
        description = "Price or status text to display inside the badge (e.g. \"$5.50\" or \"PAID\").",
    )

    private val toneProp = A2uiProperty.stringEnum(
        key = "tone",
        enumValues = listOf("neutral", "highlight", "confirmed"),
        required = false,
        description = "Visual emphasis style for the badge.",
    )

    override val name: String = "PriceBadge"

    override val description: String =
        "Displays a compact pill badge for a coffee price or order status."

    override val properties: List<A2uiProperty<*>> = listOf(labelProp, toneProp)

    @Composable
    override fun A2uiComponentScope.isReady(properties: A2uiComponentProperties): Boolean {
        // Wait until the dynamic `label` binding resolves before rendering.
        return properties.bind(labelProp) != null
    }

    @Composable
    override fun A2uiComponentScope.Content(
        properties: A2uiComponentProperties,
        modifier: Modifier,
    ) {
        val label = properties.bind(labelProp) ?: return
        val tone = properties[toneProp] ?: "highlight"

        val (containerColor, contentColor) = when (tone) {
            "confirmed" -> {
                MaterialTheme.colorScheme.secondaryContainer to
                    MaterialTheme.colorScheme.onSecondaryContainer
            }
            "neutral" -> {
                MaterialTheme.colorScheme.surfaceVariant to
                    MaterialTheme.colorScheme.onSurfaceVariant
            }
            else -> {
                MaterialTheme.colorScheme.primaryContainer to
                    MaterialTheme.colorScheme.onPrimaryContainer
            }
        }

        Surface(
            color = containerColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(50),
            modifier = modifier,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}
