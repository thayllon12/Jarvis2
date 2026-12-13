package com.thayllon.jarvis

data class ProviderProfile(
    val id: String,
    val label: String,
    val endpoint: String,
    val defaultModel: String
)

object ProviderCatalog {
    val profiles = listOf(
        ProviderProfile("openai", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        ProviderProfile("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini"),
        ProviderProfile("groq", "Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
        ProviderProfile("gemini", "Google Gemini (compatível)", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.0-flash"),
        ProviderProfile("together", "Together AI", "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo"),
        ProviderProfile("cerebras", "Cerebras", "https://api.cerebras.ai/v1", "llama-3.3-70b"),
        ProviderProfile("custom", "Personalizado / servidor próprio", "", "")
    )

    fun matching(endpoint: String): Int =
        profiles.indexOfFirst { it.endpoint.isNotBlank() && it.endpoint.equals(endpoint.trim().trimEnd('/'), true) }
            .takeIf { it >= 0 } ?: profiles.lastIndex
}
