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
 * Clean abstraction for real-time audio transport (WebRTC / Agora RTC / ZegoCloud Express).
 * Replace [SimulatedVoiceAudioEngine] with an SDK-backed implementation without touching UI code.
 */
interface VoiceAudioEngine {
  val isConnected: Flow<Boolean>
  val isLocalMicMuted: Flow<Boolean>
  val localAudioLevel: Flow<Float>

  suspend fun joinChannel(roomId: String, seatIndex: Int?)
  suspend fun leaveChannel()
  suspend fun switchSeat(seatIndex: Int?)
  suspend fun setLocalMicMuted(muted: Boolean)
}

class SimulatedVoiceAudioEngine : VoiceAudioEngine {
  private val scope = CoroutineScope(Dispatchers.Default)
  private val _isConnected = MutableStateFlow(false)
  private val _isLocalMicMuted = MutableStateFlow(true)
  private val _localAudioLevel = MutableStateFlow(0f)

  override val isConnected: Flow<Boolean> = _isConnected.asStateFlow()
  override val isLocalMicMuted: Flow<Boolean> = _isLocalMicMuted.asStateFlow()
  override val localAudioLevel: Flow<Float> = _localAudioLevel.asStateFlow()

  private var meterJob: Job? = null

  override suspend fun joinChannel(roomId: String, seatIndex: Int?) {
    _isConnected.value = true
    _isLocalMicMuted.value = seatIndex == null
    startMetering()
  }

  override suspend fun leaveChannel() {
    _isConnected.value = false
    _isLocalMicMuted.value = true
    _localAudioLevel.value = 0f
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
