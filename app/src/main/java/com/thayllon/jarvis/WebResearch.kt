package com.thayllon.jarvis

import org.jsoup.Jsoup
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

object WebResearch {
    fun search(query: String): String {
        return try {
            val searchUrl = "https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query, "UTF-8")
            val document = Jsoup.connect(searchUrl)
                .userAgent("Mozilla/5.0 (Linux; Android 8.1) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
                .timeout(12000)
                .maxBodySize(1000000)
                .get()
            val results = document.select(".result").take(5)
            if (results.isEmpty()) return "A pesquisa não retornou resultados legíveis. Tente reformular a consulta."
            val output = StringBuilder("RESULTADOS DA PESQUISA: " + query + "\n\n")
            results.forEachIndexed { index, item ->
                val anchor = item.selectFirst(".result__a") ?: return@forEachIndexed
                val title = anchor.text().take(180)
                val rawHref = anchor.attr("href")
                val resolved = try {
                    val parsed = URL(URL("https://duckduckgo.com"), rawHref)
                    if (parsed.host.contains("duckduckgo.com")) {
                        val target = parsed.toURI().rawQuery.orEmpty().split("&")
                            .firstOrNull { it.startsWith("uddg=") }?.substringAfter("uddg=")
                        if (target != null) URLDecoder.decode(target, "UTF-8") else rawHref
                    } else rawHref
                } catch (_: Exception) { rawHref }
                if (!resolved.startsWith("https://")) return@forEachIndexed
                val snippet = item.selectFirst(".result__snippet")?.text().orEmpty().take(420)
                output.append(index + 1).append(". ").append(title).append("\n")
                    .append(snippet).append("\nFonte: ").append(resolved).append("\n\n")
                try {
                    val page = Jsoup.connect(resolved).userAgent("Mozilla/5.0")
                        .timeout(7000).maxBodySize(500000).get()
                    page.select("script,style,nav,footer,header,aside,noscript").remove()
                    val text = page.text().replace(Regex("\\s+"), " ").take(900)
                    if (text.isNotBlank()) output.append("Trecho da página: ").append(text).append("\n\n")
                } catch (_: Exception) {
                    output.append("A página não permitiu leitura automática.\n\n")
                }
            }
            output.toString().take(9000)
        } catch (e: Exception) {
            "Não consegui concluir a pesquisa web: " + (e.localizedMessage ?: "erro de conexão")
        }
    }
}
