package com.example.listadetarefas

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale
import android.media.ToneGenerator
import android.widget.Toast
class MainActivity : Activity() {

    private lateinit var audioManager: AudioManager
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech

    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            super.onAudioDevicesAdded(addedDevices)
            updateAudioStatus()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            super.onAudioDevicesRemoved(removedDevices)
            updateAudioStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale("pt", "BR")
            }
        }

        val scrollView = ScrollView(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
        }

        val title = TextView(this).apply {
            text = "Doma Assist"
            textSize = 20f
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "Verificando saídas de áudio..."
            textSize = 14f
            gravity = Gravity.CENTER
        }

        val checkButton = Button(this).apply {
            text = "Verificar áudio"
            setOnClickListener {
                updateAudioStatus()
            }
        }

        val speakButton = Button(this).apply {
            text = "Ouvir alerta"
            setOnClickListener {
                speakMessage()
            }
        }

        val bluetoothButton = Button(this).apply {
            text = "Conectar Bluetooth"
            setOnClickListener {
                openBluetoothSettings()
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(checkButton)
        layout.addView(speakButton)
        layout.addView(bluetoothButton)

        scrollView.addView(layout)
        setContentView(scrollView)

        audioManager.registerAudioDeviceCallback(
            audioCallback,
            Handler(Looper.getMainLooper())
        )

        updateAudioStatus()
    }

    private fun audioOutputAvailable(type: Int): Boolean {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT)) {
            return false
        }

        return audioManager
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .any { device -> device.type == type }
    }

    private fun updateAudioStatus() {
        val speakerAvailable =
            audioOutputAvailable(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)

        val bluetoothAvailable =
            audioOutputAvailable(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)

        statusText.text = """
            Alto-falante: ${if (speakerAvailable) "Disponível" else "Não disponível"}
            Bluetooth: ${if (bluetoothAvailable) "Conectado" else "Não conectado"}
        """.trimIndent()
    }

    private fun speakMessage() {
        val message = "Atenção. Esta é uma mensagem de assistência da empresa Doma."

        statusText.text = """
        Alerta acionado.
        Alto-falante: Disponível
        Bluetooth: Não conectado
    """.trimIndent()

        Toast.makeText(
            this,
            "Alerta de áudio acionado",
            Toast.LENGTH_SHORT
        ).show()

        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 500)

        tts.speak(
            message,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "alerta_doma"
        )
    }

    private fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra("EXTRA_CONNECTION_ONLY", true)
            putExtra("EXTRA_CLOSE_ON_CONNECT", true)
            putExtra("android.bluetooth.devicepicker.extra.FILTER_TYPE", 1)
        }

        startActivity(intent)
    }

    override fun onDestroy() {
        audioManager.unregisterAudioDeviceCallback(audioCallback)
        tts.stop()
        tts.shutdown()
        super.onDestroy()
    }
}