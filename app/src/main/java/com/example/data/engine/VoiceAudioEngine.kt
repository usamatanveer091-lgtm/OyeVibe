package com.example.data.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Clean abstraction for real-time multi-user room voice transport.
 */
interface VoiceAudioEngine {
  val isConnected: Flow<Boolean>
  val isLocalMicMuted: Flow<Boolean>
  val localAudioLevel: Flow<Float>
  val connectedPeerCount: Flow<Int>
  val isSpeakerphoneOn: Flow<Boolean>
  val hasMicPermission: Flow<Boolean>
  val voiceStatusMessage: Flow<String>

  suspend fun joinChannel(roomId: String, seatIndex: Int?)
  suspend fun leaveChannel()
  suspend fun switchSeat(seatIndex: Int?)
  suspend fun setLocalMicMuted(muted: Boolean)
  fun onMicPermissionResult(granted: Boolean)
  fun toggleSpeakerphone()
  fun release()
}

class SimulatedVoiceAudioEngine : VoiceAudioEngine {
  private val scope = CoroutineScope(Dispatchers.Default)
  private val _isConnected = MutableStateFlow(false)
  private val _isLocalMicMuted = MutableStateFlow(true)
  private val _localAudioLevel = MutableStateFlow(0f)
  private val _connectedPeerCount = MutableStateFlow(0)
  private val _isSpeakerphoneOn = MutableStateFlow(true)
  private val _hasMicPermission = MutableStateFlow(true)
  private val _voiceStatusMessage = MutableStateFlow("Voice Ready")

  override val isConnected: Flow<Boolean> = _isConnected.asStateFlow()
  override val isLocalMicMuted: Flow<Boolean> = _isLocalMicMuted.asStateFlow()
  override val localAudioLevel: Flow<Float> = _localAudioLevel.asStateFlow()
  override val connectedPeerCount: Flow<Int> = _connectedPeerCount.asStateFlow()
  override val isSpeakerphoneOn: Flow<Boolean> = _isSpeakerphoneOn.asStateFlow()
  override val hasMicPermission: Flow<Boolean> = _hasMicPermission.asStateFlow()
  override val voiceStatusMessage: Flow<String> = _voiceStatusMessage.asStateFlow()

  private var meterJob: Job? = null

  override suspend fun joinChannel(roomId: String, seatIndex: Int?) {
    _isConnected.value = true
    _isLocalMicMuted.value = seatIndex == null
    _voiceStatusMessage.value = "Voice Live"
    startMetering()
  }

  override suspend fun leaveChannel() {
    _isConnected.value = false
    _isLocalMicMuted.value = true
    _localAudioLevel.value = 0f
    _connectedPeerCount.value = 0
    _voiceStatusMessage.value = "Voice Off"
    meterJob?.cancel()
  }

  override suspend fun switchSeat(seatIndex: Int?) {
    if (seatIndex == null) {
      _isLocalMicMuted.value = true
      _localAudioLevel.value = 0f
    } else {
      _isLocalMicMuted.value = false
    }
  }

  override suspend fun setLocalMicMuted(muted: Boolean) {
    _isLocalMicMuted.value = muted
    if (muted) {
      _localAudioLevel.value = 0f
    }
  }

  override fun onMicPermissionResult(granted: Boolean) {
    _hasMicPermission.value = granted
  }

  override fun toggleSpeakerphone() {
    _isSpeakerphoneOn.value = !_isSpeakerphoneOn.value
  }

  override fun release() {
    meterJob?.cancel()
  }

  private fun startMetering() {
    meterJob?.cancel()
    meterJob = scope.launch {
      while (_isConnected.value) {
        _localAudioLevel.value = if (_isLocalMicMuted.value) {
          0f
        } else {
          0.35f + Random.nextFloat() * 0.65f
        }
        delay(350L)
      }
    }
  }
}
