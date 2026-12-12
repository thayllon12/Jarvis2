package com.thayllon.jarvis

import org.json.JSONArray
import org.json.JSONObject

data class JarvisStep(val id: Int, val title: String, val skill: String, val requiresConfirmation: Boolean)
data class JarvisPlan(val goal: String, val steps: List<JarvisStep>)

object TaskPlanner {
    private val allowedSkills = setOf("open_app", "read_screen", "web_search", "choose_file", "speak", "ask_user")

    fun parsePlan(raw: String): JarvisPlan? {
        return try {
            val json = JSONObject(raw)
            val goal = json.optString("goal").trim()
            val array = json.optJSONArray("steps") ?: JSONArray()
            if (goal.isBlank() || array.length() == 0 || array.length() > 12) return null
            val steps = ArrayList<JarvisStep>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: return null
                val skill = item.optString("skill")
                if (skill !in allowedSkills) return null
                val title = item.optString("title").trim()
                if (title.isBlank()) return null
                steps.add(JarvisStep(i + 1, title.take(180), skill, item.optBoolean("confirm", true)))
            }
            JarvisPlan(goal.take(500), steps)
        } catch (_: Exception) { null }
    }

    fun verificationPrompt(goal: String, completedSteps: List<String>): String =
        "Verifique o objetivo: $goal. Etapas com evidência de conclusão: ${completedSteps.joinToString("; ")}. " +
            "Separe ações realmente verificadas de ações apenas tentadas. Não declare sucesso sem evidência."
}
