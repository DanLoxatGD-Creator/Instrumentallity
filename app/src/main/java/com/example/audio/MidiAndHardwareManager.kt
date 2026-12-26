package com.example.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.model.HardwareDeviceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "MidiAndHardware"

class MidiAndHardwareManager(
    private val context: Context,
    private val onMidiNoteOn: (pitch: Int, velocity: Float) -> Unit,
    private val onMidiNoteOff: (pitch: Int) -> Unit,
    private val onMidiControlChange: (cc: Int, value: Float) -> Unit
) {
    private val audioManager: AudioManager? = runCatching {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()
    private val midiManager: MidiManager? = runCatching {
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
            context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
        } else null
    }.getOrNull()

    private val handler = Handler(Looper.getMainLooper())
    private val openMidiDevices = mutableListOf<MidiDevice>()
    private val openOutputPorts = mutableListOf<MidiOutputPort>()

    private val _connectedDevices = MutableStateFlow<List<HardwareDeviceInfo>>(emptyList())
    val connectedDevices: StateFlow<List<HardwareDeviceInfo>> = _connectedDevices.asStateFlow()

    private val _lastMidiEvent = MutableStateFlow("No MIDI input yet")
    val lastMidiEvent: StateFlow<String> = _lastMidiEvent.asStateFlow()

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
        }
    }

    private val midiDeviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo?) {
            device?.let { connectMidiDevice(it) }
            refreshDevices()
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo?) {
            refreshDevices()
        }
    }

    fun startMonitoring() {
        runCatching {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, handler)
        }.onFailure { Log.w(TAG, "AudioDeviceCallback unavailable: ${it.message}") }
        runCatching {
            midiManager?.let { mgr ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    mgr.registerDeviceCallback(
                        MidiManager.TRANSPORT_MIDI_BYTE_STREAM,
                        { runnable -> handler.post(runnable) },
                        midiDeviceCallback
                    )
                    mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).forEach {
                        connectMidiDevice(it)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    mgr.registerDeviceCallback(midiDeviceCallback, handler)
                    @Suppress("DEPRECATION")
                    mgr.devices.forEach { connectMidiDevice(it) }
                }
            }
        }.onFailure { Log.w(TAG, "MidiManager monitoring unavailable: ${it.message}") }
        refreshDevices()
    }

    fun refreshDevices() {
        val list = mutableListOf<HardwareDeviceInfo>()

        // Real Android Audio Devices (USB Interfaces, Headsets, Speakers, Mics)
        runCatching {
            val audioDevs = audioManager?.getDevices(AudioManager.GET_DEVICES_ALL).orEmpty()
            for (dev in audioDevs) {
                val isExternal = dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                val kind = when (dev.type) {
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio Interface"
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Audio"
                    else -> if (dev.isSink) "Internal Output" else "Internal Mic"
                }
                val rates = dev.sampleRates.takeIf { it.isNotEmpty() }?.joinToString("/") ?: "48kHz"
                val ch = dev.channelCounts.takeIf { it.isNotEmpty() }?.maxOrNull()?.let { "$it ch" } ?: "2 ch"
                list.add(
                    HardwareDeviceInfo(
                        id = "aud_${dev.id}",
                        name = dev.productName?.toString()?.ifBlank { kind } ?: kind,
                        kind = kind,
                        channelsOrPorts = "$ch • $rates",
                        isConnected = isExternal || dev.isSink || dev.isSource
                    )
                )
            }
        }.onFailure { Log.w(TAG, "Failed to enumerate audio devices: ${it.message}") }

        // Real Android MIDI Controllers
        runCatching {
            midiManager?.let { mgr ->
                val midiInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList()
                } else {
                    @Suppress("DEPRECATION")
                    mgr.devices.toList()
                }
                for (info in midiInfos) {
                    val props = info.properties
                    val name = props.getString(MidiDeviceInfo.PROPERTY_NAME)
                        ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                        ?: "MIDI Device #${info.id}"
                    list.add(
                        HardwareDeviceInfo(
                            id = "midi_${info.id}",
                            name = name,
                            kind = "MIDI Controller",
                            channelsOrPorts = "${info.inputPortCount} In / ${info.outputPortCount} Out",
                            isConnected = true
                        )
                    )
                }
            }
        }.onFailure { Log.w(TAG, "Failed to enumerate MIDI devices: ${it.message}") }

        _connectedDevices.value = list.distinctBy { it.id }
    }

    private fun connectMidiDevice(info: MidiDeviceInfo) {
        if (info.outputPortCount <= 0) return
        runCatching {
            midiManager?.openDevice(info, { device ->
                if (device != null) {
                    openMidiDevices.add(device)
                    for (portIdx in 0 until info.outputPortCount) {
                        val port = runCatching { device.openOutputPort(portIdx) }.getOrNull() ?: continue
                        openOutputPorts.add(port)
                        runCatching {
                            port.connect(object : MidiReceiver() {
                                override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                                    parseMidiPacket(msg, offset, count)
                                }
                            })
                        }
                    }
                }
            }, handler)
        }.onFailure { Log.w(TAG, "Failed to open MIDI device: ${it.message}") }
    }

    private fun parseMidiPacket(msg: ByteArray, offset: Int, count: Int) {
        if (count < 2) return
        val status = msg[offset].toInt() and 0xF0
        val data1 = msg[offset + 1].toInt() and 0x7F
        val data2 = if (count >= 3) msg[offset + 2].toInt() and 0x7F else 0

        when (status) {
            0x90 -> {
                if (data2 > 0) {
                    _lastMidiEvent.value = "Note On: MIDI $data1 (Vel $data2)"
                    onMidiNoteOn(data1, data2 / 127f)
                } else {
                    _lastMidiEvent.value = "Note Off: MIDI $data1"
                    onMidiNoteOff(data1)
                }
            }
            0x80 -> {
                _lastMidiEvent.value = "Note Off: MIDI $data1"
                onMidiNoteOff(data1)
            }
            0xB0 -> {
                _lastMidiEvent.value = "CC #$data1 -> ${(data2 / 127f * 100).toInt()}%"
                onMidiControlChange(data1, data2 / 127f)
            }
        }
    }

    fun release() {
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { midiManager?.unregisterDeviceCallback(midiDeviceCallback) }
        openOutputPorts.forEach { runCatching { it.close() } }
        openMidiDevices.forEach { runCatching { it.close() } }
        openOutputPorts.clear()
        openMidiDevices.clear()
    }
}
