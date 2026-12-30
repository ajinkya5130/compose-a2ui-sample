package com.example.a2uicoffee.a2ui

import android.content.Context
import androidx.a2ui.compose.ui.A2uiCatalog
import androidx.a2ui.compose.ui.catalog.A2uiBasicCatalogV1
import androidx.compose.material3.a2ui.catalog.MaterialA2uiBasicCatalogV1Defaults
import androidx.compose.material3.a2ui.catalog.materialA2uiBasicCatalogV1

/**
 * Shared catalog ID contract between the client app and the agent.
 *
 * The agent must specify this ID when emitting `createSurface` messages so the
 * renderer resolves both standard Material 3 components and our custom [PriceBadgeComponent].
 */
const val COFFEE_CATALOG_ID = "https://example.com/catalogs/coffee-assistant/v1/catalog.json"

/**
 * Builds a hybrid [A2uiCatalog]:
 * - All ready-made Material 3 components from the A2UI Basic Catalog (`Text`, `Card`, `Button`,
 *   `ChoicePicker`, `CheckBox`, `TextField`, `Row`, `Column`, `Divider`, etc.)
 * - Plus our custom brand component: [PriceBadgeComponent]
 *
 * Note: In `1.0.0-alpha02+`, [materialA2uiBasicCatalogV1] accepts a single `functions` parameter
 * via [A2uiBasicCatalogV1.Functions] instead of separate URL/locale/formatter callbacks.
 */
fun createCoffeeCatalog(context: Context): A2uiCatalog {
    val basicCatalog = materialA2uiBasicCatalogV1(
        // Media libraries (Coil, Media3, etc.) are intentionally not bundled by A2UI.
        image = MaterialA2uiBasicCatalogV1Defaults.image { _, _, _, _, _ -> },
        video = MaterialA2uiBasicCatalogV1Defaults.video { _, _, _ -> },
        audioPlayer = MaterialA2uiBasicCatalogV1Defaults.audioPlayer { _, _, _, _ -> },
        functions = A2uiBasicCatalogV1.Functions(context),
    )

    return A2uiCatalog(
        catalogId = COFFEE_CATALOG_ID,
        title = "Coffee Order Assistant Catalog",
        description = "Material 3 Basic Catalog extended with the custom PriceBadge component.",
        components = basicCatalog.components + PriceBadgeComponent,
        functions = basicCatalog.functions,
        themeSchema = basicCatalog.themeSchema,
    )
}
