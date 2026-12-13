package com.thayllon.jarvis

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.os.BatteryManager
import android.content.IntentFilter
import android.os.Build
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    companion object {
        init {
            try { System.loadLibrary("jarvis_core") } catch (_: Throwable) { }
        }
    }

    private external fun nativeCoreStatus(): String
    private external fun nativePrepareTask(task: String): String

    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var messages: LinearLayout
    private lateinit var input: EditText
    private lateinit var scroll: ScrollView
    private lateinit var status: TextView
    private lateinit var tts: TextToSpeech
    private var speech: SpeechRecognizer? = null
    private var ttsReady = false
    private val prefs by lazy { getSharedPreferences("jarvis", Context.MODE_PRIVATE) }
    private val memory by lazy { AgentMemory(this) }
    private val skills by lazy { SkillRegistry() }
    private var selectedAttachmentContext = ""
    private val bg = 0xFF050A12.toInt()
    private val panel = 0xFF0D1725.toInt()
    private val cyan = 0xFF52DFFF.toInt()
    private val white = 0xFFEAF6FF.toInt()
    private val muted = 0xFF8BA4B8.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        tts = TextToSpeech(this, this)
        buildInterface()
        addMessage("Jarvis", "Sistemas iniciados. Estou pronto para receber objetivos, planejar tarefas e ajudar você a executá-las.")
        if (intent?.getBooleanExtra("wake_word_detected", false) == true) window.decorView.post { startVoiceInput() }
        val core = try { nativeCoreStatus() } catch (_: Throwable) { "Rust core indisponível nesta compilação" }
        status.text = "ONLINE  •  $core"
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "JARVIS"; textSize = 23f; typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(white); letterSpacing = 0.18f
        }
        val version = TextView(this).apply {
            text = "  V2"; textSize = 11f; setTextColor(cyan)
        }
        header.addView(brand)
        header.addView(version)
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        val settings = Button(this).apply {
            text = "AJUSTES"; textSize = 10f; setTextColor(cyan)
            background = rounded(0xFF10263A.toInt(), 18)
            setOnClickListener { showSettings() }
        }
        header.addView(settings, LinearLayout.LayoutParams(dp(88), dp(38)))
        root.addView(header)

        val orb = OrbView(this)
        root.addView(orb, LinearLayout.LayoutParams(-1, dp(142)))
        status = TextView(this).apply {
            text = "INICIALIZANDO"; textSize = 10f; gravity = Gravity.CENTER
            setTextColor(cyan); letterSpacing = 0.12f
        }
        root.addView(status, LinearLayout.LayoutParams(-1, dp(24)))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(actionButton("VOZ") { startVoiceInput() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(6) })
        actions.addView(actionButton("LER TELA") { readScreen() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(3); marginEnd = dp(3) })
        actions.addView(actionButton("AUTOMAÇÃO") { openAccessibilitySettings() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(4); marginEnd = dp(4) })
        actions.addView(actionButton("WAKE WORD") { toggleWakeWord() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(4) })
        root.addView(actions)

        scroll = ScrollView(this).apply { isFillViewport = false; clipToPadding = false }
        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }
        scroll.addView(messages)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(panel, 22)
            setPadding(dp(10), dp(5), dp(6), dp(5))
        }
        input = EditText(this).apply {
            hint = "Diga o que você quer realizar..."
            setHintTextColor(muted); setTextColor(white); textSize = 14f
            maxLines = 3; setPadding(dp(8), dp(8), dp(8), dp(8))
            background = null
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        val attach = Button(this).apply {
            text = "+"; textSize = 22f; setTextColor(cyan)
            background = rounded(0xFF10263A.toInt(), 16)
            setOnClickListener { openAttachmentPicker() }
        }
        composer.addView(attach, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(5) })
        val send = Button(this).apply {
            text = "ENVIAR"; textSize = 10f; setTextColor(bg)
            background = rounded(cyan, 18)
            setOnClickListener { submitInput() }
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(78), dp(42)))
        root.addView(composer, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 9f; setTextColor(cyan); background = rounded(0xFF0C1B2B.toInt(), 14)
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0xFF1B3C55.toInt())
    }

    private fun addMessage(author: String, body: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(if (author == "Você") 0xFF10283A.toInt() else panel, 16)
            setPadding(dp(13), dp(10), dp(13), dp(10))
        }
        val label = TextView(this).apply {
            text = author.uppercase(Locale.ROOT); textSize = 9f; letterSpacing = 0.12f
            setTextColor(if (author == "Você") cyan else 0xFF70DFFF.toInt())
        }
        val text = TextView(this).apply {
            this.text = body; textSize = 14f; setTextColor(white); setLineSpacing(dp(3).toFloat(), 1f)
        }
        card.addView(label)
        card.addView(text, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        messages.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun submitInput() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        input.setText("")
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0)
        addMessage("Você", text)
        memory.addMessage("user", text)
        memory.recordPattern(text)
        if (memory.rememberExplicitly(text)) {
            val saved = "Memória salva localmente. Você pode solicitar que eu a utilize em conversas futuras."
            memory.addMessage("assistant", saved)
            addMessage("Jarvis", saved)
            speak(saved)
            return
        }
        val prepared = try { nativePrepareTask(text) } catch (_: Throwable) { text }
        val local = handleLocalCommand(text)
        if (local != null) {
            addMessage("Jarvis", local)
            memory.addMessage("assistant", local)
            speak(local)
            return
        }
        val endpoint = prefs.getString("endpoint", "https://api.openai.com/v1") ?: ""
        val key = Vault.read(this)
        if (isWebResearchRequest(text)) {
            val query = webResearchQuery(text)
            if (query.isBlank()) {
                addMessage("Jarvis", "Diga o tema que deseja pesquisar.")
                return
            }
            status.text = "PESQUISANDO NA WEB..."
            worker.execute {
                val results = WebResearch.search(query)
                val summary = if (key.isNotBlank() && results.startsWith("RESULTADOS DA PESQUISA:")) {
                    requestAi(endpoint, key, "Resuma os resultados desta pesquisa, separando fatos confirmados de pontos incertos:\n\n" + results)
                } else ""
                runOnUiThread {
                    status.text = "ONLINE  •  PRONTO"
                    addMessage("Jarvis", results)
                    memory.addMessage("assistant", results)
                    if (summary.isNotBlank()) {
                        addMessage("Jarvis", summary)
                        memory.addMessage("assistant", summary)
                    }
                }
            }
            return
        }
        if (isPlanRequest(text)) {
            if (key.isBlank()) {
                addMessage("Jarvis", "Configure um provedor em AJUSTES para planejar e executar tarefas.")
                return
            }
            status.text = "PLANEJANDO ETAPAS..."
            worker.execute {
                val plan = TaskPlanner.parsePlan(requestAi(endpoint, key, TaskPlanner.buildPrompt(text)))
                runOnUiThread {
                    status.text = "ONLINE  •  PRONTO"
                    if (plan == null) {
                        addMessage("Jarvis", "Não consegui criar um plano válido com as skills disponíveis.")
                    } else showPlanConfirmation(plan)
                }
            }
            return
        }
        if (key.isBlank()) {
            val reply = "$prepared\n\nConfigure um provedor de IA e sua chave em AJUSTES para ativar o raciocínio multimodal online."
            addMessage("Jarvis", reply)
            return
        }
        status.text = "PROCESSANDO SOLICITAÇÃO..."
        val attachmentContext = selectedAttachmentContext
        selectedAttachmentContext = ""
        worker.execute {
            val prompt = if (attachmentContext.isBlank()) text else "$text\n\nConteúdo do anexo selecionado pelo usuário:\n$attachmentContext"
            val answer = requestAi(endpoint, key, prompt)
            runOnUiThread {
                status.text = "ONLINE  •  PRONTO PARA NOVA TAREFA"
                addMessage("Jarvis", answer)
                memory.addMessage("assistant", answer)
                speak(answer)
            }
        }
    }

    private fun isWebResearchRequest(text: String): Boolean {
        val q = text.trim().lowercase(Locale.ROOT).replace(Regex("^jarvis[, ]+"), "")
        return listOf("pesquise ", "pesquisar ", "pesquise na web ", "pesquise na internet ",
            "busque na web ", "busque na internet ", "procure na internet ").any { q.startsWith(it) }
    }

    private fun webResearchQuery(text: String): String {
        return text.trim().replace(Regex("(?i)^jarvis[, ]+"), "")
            .replace(Regex("(?i)^(pesquise na web|pesquise na internet|pesquise|pesquisar|busque na web|busque na internet|procure na internet)\\s*"), "")
            .trim().take(240)
    }

    private fun isPlanRequest(text: String): Boolean {
        val q = text.trim().lowercase(Locale.ROOT).replace(Regex("^jarvis[, ]+"), "")
        return listOf("execute para mim", "faça por mim", "faca por mim",
            "planeje e execute", "organize e execute", "execute este plano",
            "realize estas tarefas").any { q.startsWith(it) }
    }

    private fun showPlanConfirmation(plan: JarvisPlan) {
        val details = buildString {
            append(plan.goal).append("\n\n")
            plan.steps.forEach {
                append(it.id).append(". ").append(it.title).append("\n")
                append("   ").append(it.skill)
                if (it.input.isNotBlank()) append(" — ").append(it.input)
                append("\n")
            }
            append("\nAs ações serão executadas somente após sua autorização. O Jarvis distinguirá tentativas de resultados verificados.")
        }
        AlertDialog.Builder(this).setTitle("Plano de execução").setMessage(details)
            .setNegativeButton("CANCELAR", null)
            .setPositiveButton("AUTORIZAR") { _, _ -> executePlan(plan) }.show()
    }

    private fun executePlan(plan: JarvisPlan) {
        val runtime = AgentRuntime(plan)
        addMessage("Jarvis", "Plano autorizado: ${plan.goal}")
        memory.addMessage("assistant", "Plano autorizado: ${plan.goal}")
        runPlanStep(runtime, 0)
    }

    private fun runPlanStep(runtime: AgentRuntime, index: Int) {
        val steps = runtime.snapshot()
        if (index >= steps.size) {
            val report = runtime.report()
            val summary = if (runtime.isComplete()) "Plano concluído e verificado.\n$report"
                else "Plano encerrado; confira as etapas tentadas ou não verificadas.\n$report"
            addMessage("Jarvis", summary)
            memory.addMessage("assistant", summary)
            status.text = "ONLINE  •  PRONTO"
            return
        }
        val step = steps[index].step
        if (!runtime.begin(step.id, true)) {
            runtime.verify(step.id, false, "Etapa bloqueada.")
            runPlanStep(runtime, index + 1)
            return
        }
        status.text = "EXECUTANDO ${step.id}/${steps.size}"
        var success = false
        var verified = false
        var evidence = "Skill não executada."
        try {
            when (step.skill) {
                "open_app" -> {
                    success = skills.openKnownApp(this, step.input) || skills.openInstalledAppByLabel(this, step.input)
                    evidence = if (success) "Android aceitou o Intent; a tela do aplicativo não foi confirmada."
                        else "Aplicativo com nome exato não localizado."
                }
                "web_search" -> {
                    skills.searchWeb(this, step.input)
                    success = true
                    evidence = "Pesquisa enviada ao navegador; resultados não foram lidos."
                }
                "device_settings" -> {
                    success = skills.openDeviceSettings(this, step.input)
                    evidence = if (success) "Tela de configurações solicitada ao Android." else "Categoria de configurações não reconhecida."
                }
                "read_screen" -> {
                    val visible = JarvisAccessibilityService.instance?.readVisibleText().orEmpty()
                    success = visible.isNotBlank()
                    verified = success
                    evidence = if (success) "Texto acessível lido: ${visible.take(240)}" else "Nenhum texto acessível na tela."
                }
                "speak" -> {
                    speak(step.input)
                    success = ttsReady
                    evidence = if (success) "Texto enviado ao mecanismo TTS; reprodução não confirmada." else "Mecanismo TTS indisponível."
                }
            }
        } catch (e: Exception) {
            evidence = e.localizedMessage ?: "Falha na execução."
        }
        runtime.verify(step.id, success, evidence, verified)
        val state = if (verified) "VERIFICADO" else if (success) "TENTADO" else "FALHOU"
        addMessage("Jarvis", "${step.id}. ${step.title}: $state")
        Handler(Looper.getMainLooper()).postDelayed({ runPlanStep(runtime, index + 1) }, 900)
    }

    private fun deviceStatusReport(): String {
        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val totalRamMb = memoryInfo.totalMem / (1024L * 1024L)
        val availableRamMb = memoryInfo.availMem / (1024L * 1024L)
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPercent = if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "indisponível"
        val now = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(java.util.Date())
        return buildString {
            append("DIAGNÓSTICO DO APARELHO\n")
            append("Fabricante: ${Build.MANUFACTURER}\n")
            append("Modelo: ${Build.MODEL}\n")
            append("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
            append("Memória RAM: ${totalRamMb} MB total, ${availableRamMb} MB disponíveis\n")
            append("Bateria: $batteryPercent\n")
            append("Data/hora: $now\n")
            append("Serviço de acessibilidade: ${if (JarvisAccessibilityService.instance != null) "ativo" else "inativo"}\n")
            append("Reconhecimento de voz: ${if (SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) "disponível" else "indisponível"}")
        }
    }

    private fun handleLocalCommand(raw: String): String? {
        val q = raw.trim().lowercase(Locale.ROOT)
        return try {
            if (q == "apagar memória" || q == "apagar memoria" || q == "limpar memória" ||
                q == "limpar memoria" || q == "apague minha memória local" || q == "apague minha memoria local") {
                memory.clearAll()
                return "Memória local, histórico recente e padrões de uso foram apagados deste aparelho."
            }

            if (q in setOf("minha memória", "minha memoria", "o que você lembra", "o que voce lembra",
                    "padrões aprendidos", "padroes aprendidos", "meus padrões", "meus padroes")) {
                val context = memory.contextForAi()
                return if (context.isBlank()) "Ainda não há memórias ou padrões registrados."
                    else "MEMÓRIA LOCAL DO JARVIS\n\n$context"
            }

            if (q in setOf("status do aparelho", "informações do aparelho", "informacoes do aparelho",
                    "diagnóstico do aparelho", "diagnostico do aparelho", "status do sistema")) {
                return deviceStatusReport()
            }

            if (q in setOf("bateria", "nível da bateria", "nivel da bateria", "quanto de bateria tenho")) {
                val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
                val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
                return if (percent >= 0) "Bateria: $percent%. ${if (plugged != 0) "O aparelho está conectado à energia." else "O aparelho não está conectado à energia."}"
                    else "Não consegui consultar o nível da bateria."
            }

            if (q in setOf("que horas são", "que horas sao", "horário", "horario", "data de hoje", "qual a data", "que dia é hoje", "que dia e hoje")) {
                val now = java.text.SimpleDateFormat("EEEE, dd 'de' MMMM 'de' yyyy 'às' HH:mm", Locale("pt", "BR")).format(java.util.Date())
                return "Agora são $now."
            }

            if (q == "leia a tela" || q == "ler tela" || q == "o que aparece na tela") {
                val visible = JarvisAccessibilityService.instance?.readVisibleText().orEmpty()
                return if (visible.isBlank()) {
                    "Não consegui ler a tela. Ative o serviço Jarvis em Configurações > Acessibilidade."
                } else "Texto acessível na tela atual:\n$visible"
            }

            if (q.startsWith("clique em ") || q.startsWith("toque em ")) {
                val target = raw.trim().replaceFirst(Regex("(?i)^(clique em|toque em)\\s+"), "").trim().take(100)
                if (target.isBlank()) return "Informe o texto exato do botão ou item."
                val service = JarvisAccessibilityService.instance
                    ?: return "Ative o serviço Jarvis em Acessibilidade antes de controlar a tela."
                AlertDialog.Builder(this)
                    .setTitle("Confirmar ação")
                    .setMessage("Jarvis vai tentar tocar no elemento acessível:\n\n$target\n\nDeseja continuar?")
                    .setNegativeButton("CANCELAR", null)
                    .setPositiveButton("CONFIRMAR") { _, _ ->
                        val done = service.clickVisibleText(target)
                        val result = if (done) "Toque enviado para: $target" else "Não encontrei um elemento clicável com esse texto."
                        addMessage("Jarvis", result)
                        memory.addMessage("assistant", result)
                    }.show()
                return "Aguardando sua confirmação para tocar em: $target"
            }

            if (q == "voltar" || q == "pressione voltar") {
                val service = JarvisAccessibilityService.instance
                    ?: return "Ative o serviço Jarvis em Acessibilidade primeiro."
                AlertDialog.Builder(this)
                    .setTitle("Confirmar navegação")
                    .setMessage("Deseja voltar para a tela anterior?")
                    .setNegativeButton("CANCELAR", null)
                    .setPositiveButton("VOLTAR") { _, _ ->
                        val done = service.goBack()
                        addMessage("Jarvis", if (done) "Voltei para a tela anterior." else "O Android não aceitou a ação de voltar.")
                    }.show()
                return "Aguardando confirmação para voltar."
            }

            if (q == "role para baixo" || q == "desça a tela" || q == "desca a tela" ||
                q == "role para cima" || q == "suba a tela") {
                val forward = q == "role para baixo" || q == "desça a tela" || q == "desca a tela"
                val service = JarvisAccessibilityService.instance
                    ?: return "Ative o serviço Jarvis em Acessibilidade primeiro."
                AlertDialog.Builder(this)
                    .setTitle("Confirmar rolagem")
                    .setMessage(if (forward) "Deseja rolar a tela para baixo?" else "Deseja rolar a tela para cima?")
                    .setNegativeButton("CANCELAR", null)
                    .setPositiveButton("CONFIRMAR") { _, _ ->
                        val done = service.scrollActiveWindow(forward)
                        addMessage("Jarvis", if (done) "Rolagem executada." else "Não encontrei uma área rolável na tela.")
                    }.show()
                return "Aguardando confirmação para rolar a tela."
            }

            val searchPrefix = listOf("pesquise ", "pesquisar ", "procure na internet ")
                .firstOrNull { q.startsWith(it) }
            if (searchPrefix != null) {
                val query = raw.trim().substring(searchPrefix.length).trim()
                if (query.isBlank()) return "Diga o que você quer pesquisar."
                skills.searchWeb(this, query)
                return "Abri a pesquisa no navegador. A leitura e comparação automática dos resultados ainda não está conectada."
            }

            if (q == "escolher arquivo" || q == "selecionar arquivo" || q == "abrir documento" ||
                q == "anexar arquivo" || q == "anexar documento") {
                val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                startActivityForResult(picker, 73)
                return "Selecione o arquivo que deseja anexar."
            }

            val appPrefix = listOf("abrir ", "abra ", "abre ", "inicie ", "iniciar ")
                .firstOrNull { q.startsWith(it) }
            if (appPrefix != null) {
                var appName = raw.trim().substring(appPrefix.length).trim().trimEnd('.', '!')
                if (appName.startsWith("o ", true) || appName.startsWith("a ", true)) appName = appName.substring(2).trim()
                if (appName.isBlank()) return "Diga o nome do aplicativo que deseja abrir."
                val opened = skills.openKnownApp(this, appName) || skills.openInstalledAppByLabel(this, appName)
                return if (opened) "O Android confirmou a abertura de $appName." else "Não encontrei um aplicativo instalado com o nome exato: $appName."
            }
            null
        } catch (e: Exception) {
            "Não consegui executar a ação: ${e.localizedMessage ?: "erro desconhecido"}"
        }
    }

        private fun decodeImageForOcr(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.RGB_565 }
        return contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun openAttachmentPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/json", "application/xml", "application/pdf", "image/jpeg", "image/png", "image/webp"))
        }
        startActivityForResult(intent, 73)
    }

    @Deprecated("Deprecated in Android API, retained for Android 8 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 73 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val mime = contentResolver.getType(uri).orEmpty()
        status.text = "LENDO ANEXO..."
        if (mime == "application/pdf" || uri.toString().lowercase().endsWith(".pdf")) {
            worker.execute {
                val extracted = try {
                    PDFBoxResourceLoader.init(applicationContext)
                    contentResolver.openInputStream(uri)?.use { stream ->
                        PDDocument.load(stream).use { document ->
                            val stripper = PDFTextStripper().apply {
                                startPage = 1
                                endPage = minOf(document.numberOfPages, 20)
                            }
                            stripper.getText(document).take(30000)
                        }
                    }.orEmpty()
                } catch (e: Exception) {
                    "Falha ao extrair PDF: " + (e.localizedMessage ?: "arquivo inválido")
                }
                runOnUiThread {
                    status.text = "ONLINE  •  PRONTO"
                    if (extracted.isBlank()) {
                        addMessage("Jarvis", "Não encontrei texto extraível nesse PDF. Se for digitalizado, envie as páginas como imagens para OCR.")
                    } else {
                        selectedAttachmentContext = "Texto extraído do PDF (até 20 páginas):\n" + extracted
                        addMessage("Jarvis", "PDF lido. Extraí " + extracted.length + " caracteres. Agora pergunte sobre o documento.")
                    }
                }
            }
            return
        }
        if (mime.startsWith("image/")) {
            try {
                val bitmap = decodeImageForOcr(uri) ?: throw IllegalArgumentException("Imagem inválida")
                val image = InputImage.fromBitmap(bitmap, 0)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                recognizer.process(image).addOnSuccessListener { result ->
                    val extracted = result.text.take(20000)
                    selectedAttachmentContext = "Texto reconhecido por OCR na imagem:\n" + extracted
                    addMessage("Jarvis", if (extracted.isBlank()) "Não encontrei texto legível nessa imagem." else "Imagem analisada por OCR. Extraí " + extracted.length + " caracteres. Agora pergunte sobre ela.")
                    status.text = "ONLINE  •  PRONTO"
                    recognizer.close()
                    bitmap.recycle()
                }.addOnFailureListener { error ->
                    status.text = "ONLINE  •  PRONTO"
                    addMessage("Jarvis", "Falha no OCR: " + (error.localizedMessage ?: "não foi possível reconhecer o texto") + ".")
                    recognizer.close()
                    bitmap.recycle()
                }
            } catch (e: Exception) {
                status.text = "ONLINE  •  PRONTO"
                addMessage("Jarvis", "Não consegui abrir essa imagem: " + (e.localizedMessage ?: "formato não suportado"))
            }
            return
        }
        if (mime.startsWith("text/") || mime.contains("json") || mime.contains("xml")) {
            worker.execute {
                val extracted = try {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(4096)
                        var total = 0
                        while (total < 64 * 1024) {
                            val count = stream.read(buffer, 0, minOf(buffer.size, 64 * 1024 - total))
                            if (count <= 0) break
                            output.write(buffer, 0, count)
                            total += count
                        }
                        String(output.toByteArray(), Charsets.UTF_8).take(12000)
                    }.orEmpty()
                } catch (e: Exception) {
                    "Falha ao ler arquivo: " + (e.localizedMessage ?: "erro")
                }
                runOnUiThread {
                    status.text = "ONLINE  •  PRONTO"
                    selectedAttachmentContext = extracted
                    addMessage("Jarvis", "Arquivo textual carregado. Agora diga o que deseja analisar.")
                }
            }
            return
        }
        status.text = "ONLINE  •  PRONTO"
        addMessage("Jarvis", "Formato não suportado. Envie PDF, imagem ou arquivo de texto.")
    }

    private fun requestAi(base: String, key: String, prompt: String): String {
        var connection: HttpURLConnection? = null
        return try {
            val normalized = base.trim().trimEnd('/')
            val providerUri = Uri.parse(normalized)
            require(providerUri.scheme == "https" && !providerUri.host.isNullOrBlank()) {
                "O endpoint precisa usar HTTPS e possuir um host válido."
            }
            connection = (URL("$normalized/chat/completions").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 18000
                readTimeout = 45000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json")
            }
            val system = """Você é Jarvis, um agente pessoal para Android. Responda em português brasileiro. Planeje objetivos complexos em etapas curtas, identifique a skill necessária, diferencie ações tentadas de resultados verificados e nunca afirme que executou algo sem evidência. Use as memórias e padrões como contexto auxiliar, sem presumir que padrões sejam ordens. Peça confirmação antes de ações importantes.

${memory.contextForAi()}"""
            val body = JSONObject()
                .put("model", prefs.getString("model", "gpt-4o-mini"))
                .put("messages", JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", prompt)))
                .put("temperature", 0.4)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                val message = try { JSONObject(response).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                "O provedor retornou HTTP $code. ${message ?: response.take(300)}"
            } else {
                JSONObject(response).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content")?.takeIf { it.isNotBlank() }
                    ?: "Recebi uma resposta vazia do provedor."
            }
        } catch (e: Exception) {
            "Não consegui conectar à IA. Verifique sua internet, o endereço do provedor e a chave. Detalhe: ${e.localizedMessage ?: "falha de rede"}"
        } finally { connection?.disconnect() }
    }

    private fun showSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val provider = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                ProviderCatalog.profiles.map { it.label }
            )
        }
        val endpoint = EditText(this).apply {
            hint = "https://api.openai.com/v1"
            setSingleLine(true)
            setText(prefs.getString("endpoint", "https://api.openai.com/v1"))
        }
        val model = EditText(this).apply {
            hint = "Nome exato do modelo"
            setSingleLine(true)
            setText(prefs.getString("model", "gpt-4o-mini"))
        }
        val key = EditText(this).apply {
            hint = "Chave da API"
            setSingleLine(true)
            inputType = 129
        }
        provider.setSelection(ProviderCatalog.matching(endpoint.text.toString()))
        provider.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = ProviderCatalog.profiles[position]
                if (selected.endpoint.isNotBlank() &&
                    !selected.endpoint.equals(endpoint.text.toString().trimEnd('/'), ignoreCase = true)) {
                    endpoint.setText(selected.endpoint)
                    model.setText(selected.defaultModel)
                }
            }
        }
        box.addView(provider, LinearLayout.LayoutParams(-1, dp(48)))
        box.addView(endpoint)
        box.addView(model)
        box.addView(key)
        AlertDialog.Builder(this)
            .setTitle("Provedor de inteligência")
            .setMessage("Escolha um provedor compatível com a API OpenAI Chat Completions ou informe seu próprio endpoint HTTPS. A chave fica protegida pelo Android Keystore.")
            .setView(box)
            .setNegativeButton("CANCELAR", null)
            .setPositiveButton("SALVAR") { _, _ ->
                val base = endpoint.text.toString().trim().trimEnd('/')
                val parsed = try { Uri.parse(base) } catch (_: Exception) { null }
                if (parsed?.scheme != "https" || parsed.host.isNullOrBlank()) {
                    addMessage("Jarvis", "Endpoint inválido. Use um endereço HTTPS válido para proteger sua chave.")
                    return@setPositiveButton
                }
                prefs.edit()
                    .putString("endpoint", base)
                    .putString("model", model.text.toString().trim().ifBlank { "gpt-4o-mini" })
                    .apply()
                if (key.text.isNotBlank()) Vault.write(this, key.text.toString().trim())
                addMessage("Jarvis", "Provedor salvo: ${ProviderCatalog.profiles[provider.selectedItemPosition].label}.")
            }
            .show()
    }

    private fun startVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            addMessage("Jarvis", "O reconhecimento de voz não está disponível neste aparelho.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        try {
            speech?.destroy()
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "OUVINDO..." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "PROCESSANDO VOZ..." }
                override fun onError(error: Int) { status.text = "ONLINE  •  PRONTO" }
                override fun onResults(results: Bundle?) {
                    status.text = "ONLINE  •  PRONTO"
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) { input.setText(spoken); submitInput() }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale com o Jarvis")
            }
            speech?.startListening(intent)
        } catch (_: Exception) { status.text = "FALHA NO MICROFONE" }
    }

    private fun readScreen() {
        val screenText = JarvisAccessibilityService.instance?.readVisibleText()
        if (screenText.isNullOrBlank()) {
            addMessage("Jarvis", "A leitura da tela ainda não está ativa. Ative Jarvis em Acessibilidade nas configurações do Android e tente novamente.")
        } else {
            addMessage("Jarvis", "Conteúdo acessível na tela:\n$screenText")
        }
    }

    private fun toggleWakeWord() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 42)
            return
        }
        val running = prefs.getBoolean("wake_word_enabled", false)
        val action = if (running) WakeWordService.ACTION_STOP else WakeWordService.ACTION_START
        val serviceIntent = Intent(this, WakeWordService::class.java).setAction(action)
        try {
            if (running) startService(serviceIntent) else if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent) else startService(serviceIntent)
            prefs.edit().putBoolean("wake_word_enabled", !running).apply()
            val message = if (running) "Ativação por voz desativada." else "Ativação por voz solicitada. Diga Ei Jarvis quando o serviço estiver ouvindo."
            addMessage("Jarvis", message)
        } catch (e: Exception) { addMessage("Jarvis", "Não consegui iniciar o serviço de voz: ${e.localizedMessage ?: "erro"}") }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent?.getBooleanExtra("wake_word_detected", false) == true) startVoiceInput()
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun speak(text: String) {
        if (ttsReady) tts.speak(text.take(1200), TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onInit(statusCode: Int) {
        ttsReady = statusCode == TextToSpeech.SUCCESS
        if (ttsReady) tts.language = Locale("pt", "BR")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == 41) startVoiceInput()
            if (requestCode == 42) toggleWakeWord()
        }
    }

    override fun onDestroy() {
        speech?.destroy()
        tts.stop()
        tts.shutdown()
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private inner class OrbView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = dp(47).toFloat()
            paint.shader = RadialGradient(cx, cy, radius * 1.8f,
                intArrayOf(0x5533D9FF, 0x2233AFFF, 0x0033AFFF), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius * 1.8f, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(2).toFloat()
            paint.color = 0xFF236D91.toInt()
            canvas.drawCircle(cx, cy, radius + dp(8), paint)
            paint.color = cyan
            paint.strokeWidth = dp(2).toFloat()
            canvas.drawCircle(cx, cy, radius, paint)
            paint.style = Paint.Style.FILL
            paint.color = 0xFF123D59.toInt()
            canvas.drawCircle(cx, cy, radius - dp(4), paint)
            paint.color = 0xFF9BEFFF.toInt()
            canvas.drawCircle(cx, cy, dp(9).toFloat(), paint)
            paint.color = white
            canvas.drawCircle(cx - dp(4), cy - dp(2), dp(2).toFloat(), paint)
            canvas.drawCircle(cx + dp(4), cy - dp(2), dp(2).toFloat(), paint)
            paint.color = cyan
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = dp(9).toFloat()
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            canvas.drawText("PERSONAL AI CORE", cx, height - dp(8).toFloat(), paint)
        }
    }
}

private object Vault {
    private const val ALIAS = "jarvis_v2_api_key"
    private const val PREF = "encrypted_api_key"

    private fun key(context: Context): SecretKey {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    fun write(context: Context, value: String) {
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key(context))
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val packed = cipher.iv + encrypted
            context.getSharedPreferences("jarvis_secrets", Context.MODE_PRIVATE).edit()
                .putString(PREF, Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
        } catch (_: Exception) { }
    }

    fun read(context: Context): String {
        return try {
            val packed = Base64.decode(context.getSharedPreferences("jarvis_secrets", Context.MODE_PRIVATE)
                .getString(PREF, null) ?: return "", Base64.NO_WRAP)
            val iv = packed.copyOfRange(0, 12)
            val data = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(context), javax.crypto.spec.GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) { "" }
    }
}
