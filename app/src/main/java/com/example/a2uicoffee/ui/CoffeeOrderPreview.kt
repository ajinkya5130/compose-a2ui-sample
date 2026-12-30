package com.example.a2uicoffee.ui

import androidx.a2ui.compose.ui.tooling.preview.rememberA2uiPreviewSurface
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.a2ui.A2uiSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.a2uicoffee.a2ui.COFFEE_CATALOG_ID
import com.example.a2uicoffee.a2ui.createCoffeeCatalog
import com.example.a2uicoffee.agent.FakeAgentClient
import com.example.a2uicoffee.ui.theme.CoffeeA2uiTheme

/**
 * Demonstrates the new `androidx.a2ui.compose:compose-ui-tooling-preview` artifact
 * introduced in `1.0.0-alpha03`: render an A2UI surface directly inside `@Preview`
 * without running a ViewModel or connecting to an agent.
 */
@Preview(showBackground = true)
@Composable
private fun CoffeeOrderSurfacePreview() {
    val context = LocalContext.current
    val catalog = remember(context) { createCoffeeCatalog(context) }

    val previewMessages = remember {
        val sampleDrink = FakeAgentClient.DrinkSpec(
            name = "Iced Latte",
            tagline = "Double espresso poured over chilled milk and ice.",
            basePrice = 4.25,
            keywords = listOf("latte"),
        )
        listOf(
            FakeAgentClient.createSurfaceJson(FakeAgentClient.SURFACE_ID, COFFEE_CATALOG_ID),
            FakeAgentClient.orderBuilderComponentsJson(FakeAgentClient.SURFACE_ID, sampleDrink),
            FakeAgentClient.orderInitialDataJson(
                surfaceId = FakeAgentClient.SURFACE_ID,
                drinkName = sampleDrink.name,
                initialPrice = "$5.35",
            ),
        )
    }

    val surfaceModel = rememberA2uiPreviewSurface(
        catalog = catalog,
        jsonMessages = previewMessages,
    )

    CoffeeA2uiTheme {
        A2uiSurface(
            surfaceModel = surfaceModel,
            modifier = Modifier.padding(16.dp),
        )
    }
}
