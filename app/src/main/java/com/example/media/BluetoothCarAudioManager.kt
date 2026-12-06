package com.example.media

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioDeviceCategory {
    CAR_STEREO,
    BLUETOOTH_HEADSET,
    USB_C_DAC,
    WIRED_AUX,
    PHONE_SPEAKER
}

enum class CarAudioRoutingMode {
    A2DP_MEDIA,         // Standard high-fidelity stereo for modern car Bluetooth & head units
    BLUETOOTH_SCO,      // Hands-free call audio profile for older car radios without media streaming
    USB_C_PCM,          // High-resolution PCM audio routed to USB-C DAC -> Aux car stereo
    PHONE_INTERNAL      // Force phone speaker/mic
}

data class CarAudioStatus(
    val isConnected: Boolean = false,
    val deviceName: String = "Phone Speaker",
    val category: AudioDeviceCategory = AudioDeviceCategory.PHONE_SPEAKER,
    val routingMode: CarAudioRoutingMode = CarAudioRoutingMode.A2DP_MEDIA,
    val autoPauseOnDisconnect: Boolean = true,
    val isUsbDacConnected: Boolean = false,
    val usbDeviceName: String? = null,
    val usbPcmDetail: String? = null,
    val isBitPerfectCapable: Boolean = false
)

class BluetoothCarAudioManager(
    private val context: Context,
    private val onBecomingNoisy: () -> Unit,
    private val onPreferredOutputChanged: ((AudioDeviceInfo?, CarAudioRoutingMode) -> Unit)? = null
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _status = MutableStateFlow(CarAudioStatus())
    val status: StateFlow<CarAudioStatus> = _status.asStateFlow()

    private var isNoisyReceiverRegistered = false
    private var isScoStarted = false

    @Volatile
    private var activeUsbDevice: AudioDeviceInfo? = null

    private val mediaUsageAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshAudioDeviceState()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            stopSco()
            audioManager.mode = AudioManager.MODE_NORMAL
            refreshAudioDeviceState()
        }
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                Log.i("BluetoothCarAudio", "Audio becoming noisy: Car / Bluetooth / USB disconnected while playing")
                stopSco()
                clearUsbMixerPreference(activeUsbDevice)
                audioManager.mode = AudioManager.MODE_NORMAL
                if (_status.value.autoPauseOnDisconnect) {
                    onBecomingNoisy()
                }
                refreshAudioDeviceState()
            }
        }
    }

    init {
        try {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
        } catch (e: Exception) {
            Log.w("BluetoothCarAudio", "Failed to register audio device callback", e)
        }

        registerNoisyReceiver()
        refreshAudioDeviceState()
    }

    private fun registerNoisyReceiver() {
        if (!isNoisyReceiverRegistered) {
            try {
                val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(noisyReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    context.registerReceiver(noisyReceiver, filter)
                }
                isNoisyReceiverRegistered = true
            } catch (e: Exception) {
                Log.w("BluetoothCarAudio", "Error registering noisy receiver", e)
            }
        }
    }

    fun refreshAudioDeviceState() {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        var btDeviceName: String? = null
        var btCategory: AudioDeviceCategory? = null
        var auxConnected = false
        var usbDevice: AudioDeviceInfo? = null
        var usbName: String? = null
        var usbDetail: String? = null
        var bitPerfectCapable = false

        for (device in devices) {
            val type = device.type
            val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                device.productName?.toString()?.trim() ?: ""
            } else ""

            when (type) {
                AudioDeviceInfo.TYPE_USB_DEVICE,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_ACCESSORY -> {
                    if (usbDevice == null) {
                        usbDevice = device
                        usbName = if (name.isNotBlank()) name else "USB-C DAC / Aux Adapter"
                        usbDetail = describeUsbPcmCapabilities(device)
                        bitPerfectCapable = hasBitPerfectSupport(device)
                    }
                }
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> {
                    if (btDeviceName == null) {
                        btCategory = AudioDeviceCategory.CAR_STEREO
                        btDeviceName = if (name.isNotBlank()) name else "Car Stereo (Bluetooth A2DP)"
                    }
                }
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                    if (btDeviceName == null) {
                        btCategory = AudioDeviceCategory.CAR_STEREO
                        btDeviceName = if (name.isNotBlank()) name else "Hands-Free Car Kit (Bluetooth SCO)"
                    }
                }
                AudioDeviceInfo.TYPE_AUX_LINE,
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> {
                    auxConnected = true
                }
            }
        }

        val previousUsb = activeUsbDevice
        activeUsbDevice = usbDevice
        if (previousUsb != null && usbDevice == null) {
            clearUsbMixerPreference(previousUsb)
        }

        val currentMode = _status.value.routingMode
        val preferUsbDisplay = usbDevice != null && (currentMode == CarAudioRoutingMode.USB_C_PCM || btDeviceName == null)

        val resolvedConnected: Boolean
        val resolvedName: String
        val resolvedCategory: AudioDeviceCategory

        when {
            preferUsbDisplay -> {
                resolvedConnected = true
                resolvedName = usbName ?: "USB-C DAC / Aux Adapter"
                resolvedCategory = AudioDeviceCategory.USB_C_DAC
            }
            btDeviceName != null -> {
                resolvedConnected = true
                resolvedName = btDeviceName
                resolvedCategory = btCategory ?: AudioDeviceCategory.CAR_STEREO
            }
            auxConnected -> {
                resolvedConnected = true
                resolvedName = "Car AUX / Wired Audio"
                resolvedCategory = AudioDeviceCategory.WIRED_AUX
            }
            else -> {
                resolvedConnected = false
                resolvedName = "Phone Speaker"
                resolvedCategory = AudioDeviceCategory.PHONE_SPEAKER
            }
        }

        _status.value = _status.value.copy(
            isConnected = resolvedConnected,
            deviceName = resolvedName,
            category = resolvedCategory,
            isUsbDacConnected = usbDevice != null,
            usbDeviceName = usbName,
            usbPcmDetail = usbDetail,
            isBitPerfectCapable = bitPerfectCapable
        )

        if (currentMode == CarAudioRoutingMode.USB_C_PCM && usbDevice != null) {
            applyPreferredUsbMixerAttributes(usbDevice)
        }
        onPreferredOutputChanged?.invoke(getPreferredUsbOutputDevice(), currentMode)
    }

    /**
     * Returns the connected USB-C DAC AudioDeviceInfo when USB-C PCM output is active
     * or when lossless audio should prefer direct USB-C PCM hardware routing.
     */
    fun getPreferredUsbOutputDevice(preferForLossless: Boolean = false): AudioDeviceInfo? {
        val usb = activeUsbDevice ?: return null
        val mode = _status.value.routingMode
        return if (mode == CarAudioRoutingMode.USB_C_PCM || (preferForLossless && mode != CarAudioRoutingMode.PHONE_INTERNAL && mode != CarAudioRoutingMode.BLUETOOTH_SCO)) {
            usb
        } else {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun setRoutingMode(mode: CarAudioRoutingMode) {
        _status.value = _status.value.copy(routingMode = mode)
        when (mode) {
            CarAudioRoutingMode.A2DP_MEDIA -> {
                stopSco()
                clearUsbMixerPreference(activeUsbDevice)
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = false
            }
            CarAudioRoutingMode.BLUETOOTH_SCO -> {
                clearUsbMixerPreference(activeUsbDevice)
                startSco()
            }
            CarAudioRoutingMode.USB_C_PCM -> {
                stopSco()
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = false
                activeUsbDevice?.let { usb ->
                    applyPreferredUsbMixerAttributes(usb)
                }
            }
            CarAudioRoutingMode.PHONE_INTERNAL -> {
                stopSco()
                clearUsbMixerPreference(activeUsbDevice)
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = true
            }
        }
        refreshAudioDeviceState()
    }

    private fun describeUsbPcmCapabilities(device: AudioDeviceInfo): String {
        val encodings = try {
            device.encodings
        } catch (_: Exception) {
            IntArray(0)
        }
        val sampleRates = try {
            device.sampleRates
        } catch (_: Exception) {
            IntArray(0)
        }

        val bitDepthLabel = when {
            encodings.contains(AudioFormat.ENCODING_PCM_FLOAT) -> "32-bit Float PCM"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                encodings.contains(AudioFormat.ENCODING_PCM_32BIT) -> "32-bit PCM"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                encodings.contains(AudioFormat.ENCODING_PCM_24BIT_PACKED) -> "24-bit PCM"
            else -> "16-bit PCM"
        }

        val maxRateHz = sampleRates.maxOrNull() ?: 48_000
        val khzLabel = if (maxRateHz % 1000 == 0) {
            "${maxRateHz / 1000} kHz"
        } else {
            String.format(java.util.Locale.US, "%.1f kHz", maxRateHz / 1000.0)
        }
        return "$bitDepthLabel • $khzLabel"
    }

    private fun hasBitPerfectSupport(device: AudioDeviceInfo): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        return try {
            audioManager.getSupportedMixerAttributes(device)
                .any { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
        } catch (_: Exception) {
            false
        }
    }

    private fun applyPreferredUsbMixerAttributes(usbDevice: AudioDeviceInfo) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        try {
            val supported = audioManager.getSupportedMixerAttributes(usbDevice)
            val bestBitPerfect = supported
                .filter { it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT }
                .maxByOrNull { it.format.sampleRate }

            if (bestBitPerfect != null) {
                audioManager.setPreferredMixerAttributes(mediaUsageAttributes, usbDevice, bestBitPerfect)
                Log.i(
                    "BluetoothCarAudio",
                    "USB-C PCM bit-perfect mixer enabled: ${bestBitPerfect.format.sampleRate} Hz"
                )
            }
        } catch (e: Exception) {
            // Safe graceful fallback to standard Android PCM mixer when DAC doesn't permit bit-perfect lock
            Log.w("BluetoothCarAudio", "Bit-perfect mixer fallback to standard USB PCM: ${e.message}")
        }
    }

    private fun clearUsbMixerPreference(usbDevice: AudioDeviceInfo?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || usbDevice == null) return
        try {
            audioManager.clearPreferredMixerAttributes(mediaUsageAttributes, usbDevice)
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun startSco() {
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.startBluetoothSco()
            audioManager.isBluetoothScoOn = true
            isScoStarted = true
            Log.i("BluetoothCarAudio", "Bluetooth SCO hands-free mode engaged")
        } catch (e: Exception) {
            Log.w("BluetoothCarAudio", "Failed to engage Bluetooth SCO", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun stopSco() {
        if (isScoStarted) {
            try {
                audioManager.isBluetoothScoOn = false
                audioManager.stopBluetoothSco()
                audioManager.mode = AudioManager.MODE_NORMAL
                isScoStarted = false
                Log.i("BluetoothCarAudio", "Bluetooth SCO disengaged")
            } catch (e: Exception) {
                Log.w("BluetoothCarAudio", "Failed to stop Bluetooth SCO", e)
            }
        }
    }

    fun setAutoPauseOnDisconnect(enabled: Boolean) {
        _status.value = _status.value.copy(autoPauseOnDisconnect = enabled)
    }

    fun release() {
        try {
            stopSco()
            clearUsbMixerPreference(activeUsbDevice)
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (e: Exception) {
            Log.w("BluetoothCarAudio", "Error unregistering audio device callback", e)
        }

        if (isNoisyReceiverRegistered) {
            try {
                context.unregisterReceiver(noisyReceiver)
                isNoisyReceiverRegistered = false
            } catch (e: Exception) {
                Log.w("BluetoothCarAudio", "Error unregistering noisy receiver", e)
            }
        }
    }

    companion object {
        internal fun buildPcmCapabilitiesLabel(encodings: IntArray, sampleRates: IntArray): String {
            val bitDepthLabel = when {
                encodings.contains(AudioFormat.ENCODING_PCM_FLOAT) -> "32-bit Float PCM"
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    encodings.contains(AudioFormat.ENCODING_PCM_32BIT) -> "32-bit PCM"
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    encodings.contains(AudioFormat.ENCODING_PCM_24BIT_PACKED) -> "24-bit PCM"
                else -> "16-bit PCM"
            }
            val maxRateHz = sampleRates.maxOrNull() ?: 48_000
            val khzLabel = if (maxRateHz % 1000 == 0) {
                "${maxRateHz / 1000} kHz"
            } else {
                String.format(java.util.Locale.US, "%.1f kHz", maxRateHz / 1000.0)
            }
            return "$bitDepthLabel • $khzLabel"
        }
    }
}
