package com.thayllon.jarvis

data class Specialist(val id: String, val purpose: String, val skills: List<String>)

object SpecialistRouter {
    private val agents = listOf(
        Specialist("research", "Pesquisa na web, compara fontes e prepara sínteses.", listOf("web_search", "open_result")),
        Specialist("files", "Localiza e lê arquivos que o usuário selecionou.", listOf("choose_file", "read_text")),
        Specialist("documents", "Resume e organiza documentos e anexos suportados.", listOf("choose_file", "extract_text")),
        Specialist("device", "Opera aplicativos e elementos acessíveis do Android.", listOf("open_app", "read_screen", "tap_visible")),
        Specialist("memory", "Recupera memórias explícitas e padrões locais de uso.", listOf("memory_search", "memory_save"))
    )

    fun route(request: String): Specialist {
        val q = request.lowercase()
        return when {
            listOf("arquivo", "documento", "pdf", "anexo").any { it in q } -> agents[2]
            listOf("pesquise", "pesquisar", "internet", "site", "notícia").any { it in q } -> agents[0]
            listOf("lembre", "memória", "memorize").any { it in q } -> agents[4]
            listOf("abrir aplicativo", "clique", "toque", "tela", "celular").any { it in q } -> agents[3]
            else -> agents[0]
        }
    }

    fun all(): List<Specialist> = agents
}
