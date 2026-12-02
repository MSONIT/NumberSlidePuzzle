package com.example.huarongdao

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    // 原生音频引擎：完全不依赖 WebView 的 Web Audio，
    // 即使 WebView 音频通道被系统挂起/屏蔽，音效也照常出声
    private var soundPool: SoundPool? = null
    private var moveSoundId = 0
    private var winSoundId = 0
    private var moveLoaded = false
    private var winLoaded = false
    private var praiseVoiceId = 0
    private var winVoiceId = 0
    private var praiseVoiceLoaded = false
    private var winVoiceLoaded = false

    // 暴露给网页 JS 的语音桥：WebView 不支持浏览器的 speechSynthesis，
    // 改用系统自带 TTS 引擎；若系统没有可用的 TTS 引擎/中文语音，
    // 自动回退为播放打包在 APK 里的真人语音（内置兜底，保证一定有人声）
    private inner class TtsBridge {
        @JavascriptInterface
        fun speak(text: String) {
            try {
                val engine = tts
                if (engine != null && ttsReady) {
                    // 语言回退链：简体中文 → 中国 → 系统默认
                    var res = engine.setLanguage(Locale.SIMPLIFIED_CHINESE)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        res = engine.setLanguage(Locale.CHINA)
                    }
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine.setSpeechRate(1.15f)
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "game")
                } else {
                    playBundledVoice(text)
                }
            } catch (e: Exception) {
                // 语音失败不影响游戏
            }
        }

        @JavascriptInterface
        fun stop() {
            try {
                tts?.stop()
            } catch (e: Exception) {
            }
        }
    }

    // 内置真人语音兜底：匹配不到的句子直接跳过
    private fun playBundledVoice(text: String) {
        try {
            if (text.contains("完成") && winVoiceLoaded) {
                soundPool?.play(winVoiceId, 1f, 1f, 2, 0, 1f)
            } else if (text.contains("牛逼") && praiseVoiceLoaded) {
                soundPool?.play(praiseVoiceId, 1f, 1f, 2, 0, 1f)
            }
        } catch (e: Exception) {
        }
    }

    // 暴露给网页 JS 的音效桥：原生 SoundPool 播放打包在 assets 里的 wav
    private inner class SoundBridge {
        @JavascriptInterface
        fun beep() {
            try {
                if (moveLoaded) soundPool?.play(moveSoundId, 1f, 1f, 1, 0, 1f)
            } catch (e: Exception) {
            }
        }

        @JavascriptInterface
        fun win() {
            try {
                if (winLoaded) soundPool?.play(winSoundId, 1f, 1f, 1, 0, 1f)
            } catch (e: Exception) {
            }
        }
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
            soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    if (sampleId == moveSoundId) moveLoaded = true
                    if (sampleId == winSoundId) winLoaded = true
                    if (sampleId == praiseVoiceId) praiseVoiceLoaded = true
                    if (sampleId == winVoiceId) winVoiceLoaded = true
                }
            }
            moveSoundId = soundPool?.load(assets.openFd("sounds/move.wav"), 1) ?: 0
            winSoundId = soundPool?.load(assets.openFd("sounds/win.wav"), 1) ?: 0
            praiseVoiceId = soundPool?.load(assets.openFd("sounds/voice/praise.mp3"), 1) ?: 0
            winVoiceId = soundPool?.load(assets.openFd("sounds/voice/win.mp3"), 1) ?: 0
        } catch (e: Exception) {
            // 音频初始化失败时静默，游戏仍可正常玩
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 初始化系统 TTS 引擎（异步，就绪后 js 桥才真正出声）
        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) {
                runOnUiThread {
                    try {
                        Toast.makeText(this, "未检测到系统语音引擎，已改用内置真人语音", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                    }
                }
            }
        }
        initSoundPool()

        webView = WebView(this)
        webView.setBackgroundColor(Color.parseColor("#E2E8EC"))
        webView.webViewClient = WebViewClient()
        // WebChromeClient：部分机型上媒体播放（含 Web Audio）需要它才正常出声
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(TtsBridge(), "AndroidTTS")
        webView.addJavascriptInterface(SoundBridge(), "AndroidSound")

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            // 允许从 assets 加载本地资源（HTML/JS 都在包内，不联网）
            allowFileAccess = true
            allowContentAccess = true
            cacheMode = WebSettings.LOAD_NO_CACHE
            mediaPlaybackRequiresUserGesture = false
            // 适配手机屏幕
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100
        }

        // 状态栏：与游戏木色配色一致，不用黑色、不隐藏（避免顶部黑条）
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.statusBarColor = Color.parseColor("#E5B88E")
            window.navigationBarColor = Color.parseColor("#E5B88E")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // 木色是浅色，状态栏图标用深色保证可读
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }

        webView.loadUrl("file:///android_asset/index.html")
        setContentView(webView)
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
            soundPool?.release()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // 游戏界面：按返回键退出应用
        super.onBackPressed()
    }
}
