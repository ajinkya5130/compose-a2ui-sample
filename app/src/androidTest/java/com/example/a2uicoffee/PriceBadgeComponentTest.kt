package com.example.a2uicoffee

import androidx.a2ui.compose.ui.A2uiCatalog
import androidx.a2ui.compose.ui.testing.A2uiTestController
import androidx.a2ui.compose.ui.testing.A2uiTestSurface
import androidx.a2ui.model.protocol.A2uiComponentPayload
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.example.a2uicoffee.a2ui.COFFEE_CATALOG_ID
import com.example.a2uicoffee.a2ui.PriceBadgeComponent
import org.junit.Test

/**
 * Instrumentation test demonstrating `androidx.a2ui.compose:compose-ui-testing`.
 *
 * Tests [PriceBadgeComponent] in isolation without an LLM or ViewModel—verifying both
 * initial dynamic data binding and live reactive updates via [A2uiTestController.updateData].
 */
@OptIn(ExperimentalTestApi::class)
class PriceBadgeComponentTest {

    private val testCatalog = A2uiCatalog(
        catalogId = COFFEE_CATALOG_ID,
        components = listOf(PriceBadgeComponent),
    )

    @Test
    fun priceBadge_rendersDynamicLabel_andReactsToDataModelUpdate() = runComposeUiTest {
        val controller = A2uiTestController(
            catalog = testCatalog,
            initialComponents = listOf(
                A2uiComponentPayload(
                    id = "root",
                    type = "PriceBadge",
                    properties = mapOf(
                        "label" to mapOf("path" to "/order/priceLabel"),
                        "tone" to "highlight",
                    ),
                ),
            ),
            initialData = mapOf(
                "order" to mapOf("priceLabel" to "$5.35"),
            ),
        )

        val surface = controller.start()

        setContent {
            A2uiTestSurface(surface)
        }

        // Initial value rendered from the data model.
        onNodeWithText("$5.35").assertIsDisplayed()

        // Simulate an agent sending a targeted `updateDataModel` patch.
        controller.updateData("/order/priceLabel", "$6.75")
        controller.waitForIdle()
        waitForIdle()

        // Verify fine-grained reactive update.
        onNodeWithText("$6.75").assertIsDisplayed()
    }
}
