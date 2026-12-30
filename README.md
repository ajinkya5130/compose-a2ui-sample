# Jetpack Compose A2UI Renderer — Coffee Order Assistant

> **Stop Rendering LLM Responses as Plain Text — Build Dynamic Native UI with A2UI**

A simple, beginner-friendly Android sample app showing how the **Jetpack Compose Agent-to-UI (A2UI) renderer** turns structured JSON from an AI agent into **native Material 3 Jetpack Compose UI**—with **zero arbitrary code execution**, **no WebViews**, and **no API keys required**.

## When & Why to Use A2UI

Use **A2UI** when an AI agent needs to show interactive UI (cards, pickers, forms, buttons) that adapts dynamically to what the user just asked—without hardcoding every possible screen ahead of time.

### Real-World Use Cases (Where Plain Text Fails)

#### 1. Food & Shopping Assistants *(e.g. Swiggy, Zomato, or this Coffee sample)*
> **User:** *"Order a veg meal for 2 under ₹500."*

- **Plain text:** Returns a long list and asks you to type your choices back.
- **A2UI:** Renders tappable item cards, quantity/add-on pickers, live price updates, and a **Place Order** button right inside the chat.

#### 2. Travel & Booking Flows *(flights, hotels, trains, cabs)*
> **User:** *"Find me a morning flight from Pune to Delhi next Friday."*

- **A2UI:** Shows flight option cards → user taps one → the **same screen morphs** into a seat picker → then a boarding/confirmation summary.

#### 3. Smart Customer Support *(banking, payments, delivery)*
> **User:** *"My last UPI payment failed."*

- Instead of making the user dig through 5 menus, the AI dynamically renders the **exact form needed for that issue**: pick the transaction, choose refund vs. retry, and confirm.

#### 4. On-Demand Analytics & Tools
> **User:** *"Compare my food vs. travel spending this month."*

- **A2UI:** Combines your app's own metric badges, filter chips, and chart components to build a custom answer card on the fly.

#### 5. Faster Server-Driven Experiments *(no Play Store update)*
- Your backend team can rearrange existing catalog components or tweak prompts, copy, and flows instantly—while keeping **100% native Compose performance**, brand styling, and **zero arbitrary code risk**.

---

### Quick Rule: A2UI vs. Normal Compose

| Use **A2UI** when… | Use **normal Compose screens** when… |
|---|---|
| An AI agent decides *which* card or form to show next | The flow is fixed and identical for everyone (Login, Settings, Profile) |
| You want interactive chat replies instead of walls of text | No AI/agent is involved |
| You need strict safety (only whitelisted components render) | You need pixel-perfect, complex custom animations or games |

---

## What You'll Learn From This Sample

1. **Before vs. After (`Plain Text` vs. `A2UI`):** Toggle in the top bar to compare a traditional plain-text chatbot reply with a live native ordering card for the same prompt.
2. **The 4 Core A2UI Concepts:**
   - **Catalog:** The "menu" of allowed UI components your app owns (`CoffeeCatalog.kt`).
   - **Surface:** An agent-controlled UI slot rendered by `A2uiSurface` that updates in place without Navigation routes.
   - **Data Model:** Reactive JSON Pointer paths (e.g. `/order/priceLabel`) backed by Compose **Snapshot state**.
   - **Actions & Errors:** Button taps (`A2uiClientEventMessage`) and schema errors (`A2uiClientErrorMessage`) flow back to the agent.
3. **Custom Compose Component (`PriceBadgeComponent.kt`):** How to extend the Material 3 Basic Catalog with your own design-system composable using `A2uiComponent` and typed `A2uiProperty` declarations.
4. **Fine-Grained Updates:** Picking size, milk, or extra shot updates local two-way bindings immediately. Tapping **Update Price** sends a single `updateDataModel` patch targeting `/order/priceLabel`.
5. **In-Place Morphing:** Tapping **Place Order** transforms the *same* surface into an **Order Confirmed** card with a pickup code.
6. **Hallucination Safety:** Tap **Simulate Hallucination** to send an unregistered component (`Hologram3DMenu`). A2UI blocks it before it can crash the UI, displays a fallback card, and reports the error back to the agent.
7. **Protocol Inspector:** Open **Protocol Log** inside the app to inspect every incoming JSON message, outgoing event, and validation error in real time.
8. **Offline Previews & Tests:** Uses `rememberA2uiPreviewSurface` (`@Preview`) and `A2uiTestController` (`androidTest`) without needing an LLM.

---

## Important Version Note

| Item | Version in this repo | Notes |
|---|---|---|
| **Compose BOM** | `2026.11.01` | November '26 Jetpack Compose **1.13** stable release |
| **AndroidX A2UI libraries** | `1.0.0-alpha03` | Released Dec 2, 2026 (adds `compose-ui-tooling-preview`) |
| **A2UI Protocol spec** | **v0.9 / v0.9.1** | Library `1.0.0-alpha03` does **not** mean protocol `v1.0` |
| **Android SDK / Kotlin** | `compileSdk 37.1`, Kotlin `2.2+` | Required by Compose 1.13 / A2UI artifacts |
| **AGP / Gradle** | AGP `9.5.3`, Gradle `9.9.4` | AGP 9 built-in Kotlin support |

> **API heads-up if you read older tutorials (Sep–Nov 2026):**
> - In `1.0.0-alpha03`, `A2uiMessageProcessor` lives in `androidx.a2ui.compose.runtime` (renamed from `a2uiRuntimeMessageProcessor`).
> - In `1.0.0-alpha02+`, `materialA2uiBasicCatalogV1` takes `functions = A2uiBasicCatalogV1.Functions(context)` instead of separate `urlOpener`, `messageFormatter`, and `localeProvider` arguments.

---

## Project Structure

```text
app/src/main/java/com/example/a2uicoffee/
├── MainActivity.kt                  # App entry point
├── a2ui/
│   ├── PriceBadgeComponent.kt       # 1 custom A2uiComponent (price/status pill)
│   └── CoffeeCatalog.kt             # Hybrid catalog = Material 3 Basic Catalog + PriceBadge
├── agent/
│   ├── AgentClient.kt               # Clean interface — swap in Gemini / ADK / backend later
│   └── FakeAgentClient.kt           # Offline scripted agent emitting A2UI v0.9 JSON
└── ui/
    ├── CoffeeOrderViewModel.kt      # Wires A2uiMessageParser, A2uiMessageProcessor & logs
    ├── CoffeeOrderScreen.kt         # Single screen: toggle, prompt chips, A2uiSurface, log
    ├── CoffeeOrderPreview.kt        # @Preview using rememberA2uiPreviewSurface (alpha03)
    └── theme/Theme.kt               # Coffee-inspired Material 3 colors
```

Tests:
- `app/src/test/.../FakeAgentClientTest.kt` — JVM unit tests verifying v0.9 JSON messages parse cleanly.
- `app/src/androidTest/.../PriceBadgeComponentTest.kt` — Compose UI test using `A2uiTestController` & `A2uiTestSurface`.

---

## How the 4 A2UI v0.9 Messages Work

```json
// 1. Allocate a surface bound to your catalog
{
  "version": "v0.9",
  "createSurface": {
    "surfaceId": "coffee-order-surface",
    "catalogId": "https://example.com/catalogs/coffee-assistant/v1/catalog.json"
  }
}

// 2. Describe a flat list of components starting at id = "root"
{
  "version": "v0.9",
  "updateComponents": {
    "surfaceId": "coffee-order-surface",
    "components": [
      { "id": "root", "component": "Card", "child": "price_badge" },
      { "id": "price_badge", "component": "PriceBadge", "label": { "path": "/order/priceLabel" } }
    ]
  }
}

// 3. Patch only the data model path (fine-grained recomposition!)
{
  "version": "v0.9",
  "updateDataModel": {
    "surfaceId": "coffee-order-surface",
    "path": "/order/priceLabel",
    "value": "$6.75"
  }
}
```
*(And `deleteSurface` removes the surface when you're done.)*

---

## Plugging in a Real AI Agent Later

This sample uses `FakeAgentClient` so anyone can clone and run it offline immediately. To connect a real backend (for example Gemini with structured JSON output, Google ADK, or AG-UI over SSE/WebSocket):

1. Implement [`AgentClient`](app/src/main/java/com/example/a2uicoffee/agent/AgentClient.kt).
2. Advertise `COFFEE_CATALOG_ID` (and your component JSON schemas) in your agent's system prompt or tool config.
3. Forward `processor.outboundEvents` (`A2uiClientEventMessage` and `A2uiClientErrorMessage`) to your server and feed the returned JSON messages back into `processor.processInput(parser, json)`.

---

## Running & Building

1. Install **Android SDK Platform 37.1** and **Build-Tools 37.0.0** (Android Studio SDK Manager or `sdkmanager "platforms;android-37.1" "build-tools;37.0.0"`).
2. Run locally:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
3. To run the Compose UI test on an emulator/device:
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```

---

## Screenshots

| Before (Plain Text) | After (Native A2UI Card) |
| :---: | :---: |
| <img src="docs/screenshots/plain-text.png" width="260" alt="Plain Text Mode" /> | <img src="docs/screenshots/order-card.png" width="260" alt="A2UI Order Card" /> |

| Order Confirmed (In-Place) | Hallucination Safety Fallback |
| :---: | :---: |
| <img src="docs/screenshots/confirmed.png" width="260" alt="Order Confirmed" /> | <img src="docs/screenshots/hallucination.png" width="260" alt="Hallucination Fallback" /> |


## Official References

- [What's new in the Jetpack Compose November '26 release](https://developer.android.com/blog/posts/jetpack-compose-november-2026-release)
- [Agent-to-UI renderer for Jetpack Compose (Overview)](https://developer.android.com/develop/ui/compose/agentic)
- [Create and customize component catalogs](https://developer.android.com/develop/ui/compose/agentic/manage-catalogs)
- [Render A2UI surfaces in your app](https://developer.android.com/develop/ui/compose/agentic/render-surfaces)
- [Implement custom A2UI components](https://developer.android.com/develop/ui/compose/agentic/implement-components)
- [Test A2UI components and surfaces](https://developer.android.com/develop/ui/compose/agentic/testing)
- [AndroidX `a2ui` Release Notes](https://developer.android.com/jetpack/androidx/releases/a2ui)
- [AndroidX `a2ui-compose` Release Notes](https://developer.android.com/jetpack/androidx/releases/a2ui-compose)
- [A2UI Protocol Spec v0.9.1](https://a2ui.org/specification/v0.9.1-a2ui/)
