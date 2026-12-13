package com.thayllon.jarvis

import org.json.JSONArray
import org.json.JSONObject

data class JarvisStep(
    val id: Int,
    val title: String,
    val skill: String,
    val input: String,
    val requiresConfirmation: Boolean
)

data class JarvisPlan(val goal: String, val steps: List<JarvisStep>)

object TaskPlanner {
    private val allowedSkills = setOf("open_app", "read_screen", "web_search", "speak", "device_settings")

    fun buildPrompt(userGoal: String): String = """
        Converta o objetivo abaixo em um plano executável para o Jarvis Android.
        Responda SOMENTE com JSON válido, sem markdown ou explicações.
        Formato: {"goal":"...","steps":[{"title":"...","skill":"open_app|read_screen|web_search|speak|device_settings","input":"...","confirm":true}]}
        Limites: 1 a 8 etapas, ordem lógica, títulos curtos.
        open_app: input deve ser o nome exato do aplicativo instalado.
        read_screen: input deve ser vazio.
        web_search: input deve ser a consulta de pesquisa.
        speak: input deve ser o texto a falar.
        device_settings: input deve ser uma destas categorias: wifi, bluetooth, som, tela, bateria, aplicativos, acessibilidade, armazenamento, segurança ou geral.
        Nunca crie etapas para enviar mensagens, comprar, pagar, apagar arquivos, alterar contas, digitar senhas, contornar segurança ou controlar jogos.
        Se o objetivo exigir uma capacidade que não esteja na lista, não invente uma skill; responda {"goal":"...","steps":[]} .
        Objetivo do usuário: ${JSONObject.quote(userGoal.take(1200))}
    """.trimIndent()

    fun parsePlan(raw: String): JarvisPlan? {
        return try {
            val cleaned = raw.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val first = cleaned.indexOf('{')
            val last = cleaned.lastIndexOf('}')
            if (first < 0 || last <= first) return null
            val json = JSONObject(cleaned.substring(first, last + 1))
            val goal = json.optString("goal").trim()
            val array = json.optJSONArray("steps") ?: JSONArray()
            if (goal.isBlank() || array.length() == 0 || array.length() > 8) return null
            val steps = ArrayList<JarvisStep>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: return null
                val skill = item.optString("skill").trim()
                if (skill !in allowedSkills) return null
                val title = item.optString("title").trim()
                val input = item.optString("input").trim()
                if (title.isBlank() || input.length > 500) return null
                if ((skill == "open_app" || skill == "web_search" || skill == "speak" || skill == "device_settings") && input.isBlank()) return null
                steps.add(
                    JarvisStep(
                        id = i + 1,
                        title = title.take(160),
                        skill = skill,
                        input = input,
                        requiresConfirmation = item.optBoolean("confirm", true) ||
                            skill in setOf("open_app", "web_search", "speak", "device_settings")
                    )
                )
            }
            JarvisPlan(goal.take(400), steps)
        } catch (_: Exception) {
            null
        }
    }

    fun verificationPrompt(goal: String, completedSteps: List<String>): String =
        "Verifique o objetivo: $goal. Evidências observadas: ${completedSteps.joinToString("; ")}. " +
            "Separe ações verificadas de ações apenas tentadas. Não declare sucesso sem evidência."
}
