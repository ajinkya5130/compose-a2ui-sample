package com.example.a2uicoffee.agent

import androidx.a2ui.model.protocol.A2uiClientToServerMessage

/**
 * Transport boundary between the Android app and an AI agent.
 *
 * In this learning sample, [FakeAgentClient] runs 100% offline with scripted A2UI v0.9 JSON.
 * To connect a real LLM backend later (for example Gemini with structured outputs, ADK, or
 * AG-UI over SSE/WebSocket), implement this interface and swap it in your ViewModel.
 */
interface AgentClient {
    /**
     * Handles a user prompt (e.g. "Iced Latte") and returns the sequence of raw A2UI JSON
     * protocol messages to feed into `A2uiMessageProcessor`.
     */
    suspend fun sendPrompt(prompt: String): List<String>

    /**
     * Returns a plain-text LLM response for the same prompt so the app can demonstrate
     * "Before (plain text)" vs "After (A2UI native UI)".
     */
    suspend fun getPlainTextReply(prompt: String): String

    /**
     * Handles outbound A2UI events (button taps with bound context) or validation errors
     * sent back by the renderer for agent self-correction.
     */
    suspend fun handleClientMessage(message: A2uiClientToServerMessage): List<String>

    /**
     * Simulates an LLM hallucinating a component type that is not registered in our catalog.
     */
    suspend fun simulateHallucination(): List<String>
}
