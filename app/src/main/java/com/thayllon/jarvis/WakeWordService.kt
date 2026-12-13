package com.thayllon.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.text.Normalizer
import java.util.Locale

class WakeWordService : Service() {
    companion object {
        const val ACTION_START = "com.thayllon.jarvis.WAKE_START"
        const val ACTION_STOP = "com.thayllon.jarvis.WAKE_STOP"
        const val CHANNEL = "jarvis_wake_word"
        const val NOTIFICATION_ID = 7301
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var active = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopListening()
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification())
        active = true
        listenAgain(250)
        return START_STICKY
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Ativação por voz do Jarvis", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun notification(): Notification {
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(this, 7301, open, if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT)
        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_jarvis)
                .setContentTitle("Jarvis está ouvindo")
                .setContentText("Detecção da palavra de ativação iniciada. O modo offline depende do pacote de voz instalado.")
                .setContentIntent(pending)
                .setOngoing(true)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setSmallIcon(R.drawable.ic_jarvis)
                .setContentTitle("Jarvis está ouvindo")
                .setContentText("Detecção de voz ativada")
                .setContentIntent(pending)
                .setOngoing(true)
                .build()
        }
    }

    private fun listenAgain(delay: Long) {
        if (!active) return
        handler.postDelayed({
            if (!active) return@postDelayed
            try {
                if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                    active = false
                    getSharedPreferences("jarvis", MODE_PRIVATE).edit().putBoolean("wake_word_enabled", false).apply()
                    stopForeground(true)
                    stopSelf()
                    return@postDelayed
                }
                recognizer?.destroy()
                recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {}
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {}
                        override fun onError(error: Int) { listenAgain(1800) }
                        override fun onResults(results: Bundle?) {
                            val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                            val normalized = Normalizer.normalize(phrase.lowercase(Locale.ROOT), Normalizer.Form.NFD)
                                .replace("\\p{Mn}+".toRegex(), "")
                            if (normalized.contains("ei jarvis") || normalized == "jarvis" || normalized.startsWith("jarvis ")) {
                                val launch = Intent(this@WakeWordService, MainActivity::class.java)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    .putExtra("wake_word_detected", true)
                                startActivity(launch)
                                stopListening()
                                active = false
                                getSharedPreferences("jarvis", MODE_PRIVATE).edit().putBoolean("wake_word_enabled", false).apply()
                                stopForeground(true)
                                stopSelf()
                            } else listenAgain(350)
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                    val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    }
                    startListening(request)
                }
            } catch (_: Exception) { listenAgain(2500) }
        }, delay)
    }

    private fun stopListening() {
        active = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel() } catch (_: Exception) {}
        recognizer?.destroy()
        recognizer = null
    }

    override fun onDestroy() {
        stopListening()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
