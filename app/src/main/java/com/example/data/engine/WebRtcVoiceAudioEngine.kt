package com.example.data.engine

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

/**
 * Real-time multi-user room voice engine powered by WebRTC (Opus + hardware AEC/NS/AGC)
 * with Firestore signaling under:
 * - /rooms/{roomId}/voice_peers/{uid}
 * - /rooms/{roomId}/voice_signals/{signalId}
 */
class WebRtcVoiceAudioEngine(
  context: Context,
  private val db: FirebaseFirestore,
  private val currentUserId: String,
) : VoiceAudioEngine {

  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _isConnected = MutableStateFlow(false)
  private val _isLocalMicMuted = MutableStateFlow(true)
  private val _localAudioLevel = MutableStateFlow(0f)
  private val _connectedPeerCount = MutableStateFlow(0)
  private val _isSpeakerphoneOn = MutableStateFlow(true)
  private val _hasMicPermission = MutableStateFlow(checkRecordAudioPermission())
  private val _voiceStatusMessage = MutableStateFlow("Voice Ready")

  override val isConnected: Flow<Boolean> = _isConnected.asStateFlow()
  override val isLocalMicMuted: Flow<Boolean> = _isLocalMicMuted.asStateFlow()
  override val localAudioLevel: Flow<Float> = _localAudioLevel.asStateFlow()
  override val connectedPeerCount: Flow<Int> = _connectedPeerCount.asStateFlow()
  override val isSpeakerphoneOn: Flow<Boolean> = _isSpeakerphoneOn.asStateFlow()
  override val hasMicPermission: Flow<Boolean> = _hasMicPermission.asStateFlow()
  override val voiceStatusMessage: Flow<String> = _voiceStatusMessage.asStateFlow()

  private var audioDeviceModule: JavaAudioDeviceModule? = null
  private var peerConnectionFactory: PeerConnectionFactory? = null
  private var audioSource: AudioSource? = null
  private var localAudioTrack: AudioTrack? = null

  private var activeRoomId: String? = null
  private var activeSessionTag: String = ""
  private var myJoinedAtMs: Long = 0L

  private var peersListener: ListenerRegistration? = null
  private var signalsListener: ListenerRegistration? = null
  private var statsAndHeartbeatJob: Job? = null

  private data class PeerSession(
    val remoteUid: String,
    var remoteJoinedAtMs: Long,
    val peerConnection: PeerConnection,
    var offerSent: Boolean = false,
  )

  private val peerSessions = ConcurrentHashMap<String, PeerSession>()
  private val pendingIceCandidates = ConcurrentHashMap<String, MutableList<IceCandidate>>()
  private val processedSignalIds = ConcurrentHashMap.newKeySet<String>()

  private var previousAudioMode: Int = AudioManager.MODE_NORMAL
  private var audioFocusRequest: AudioFocusRequest? = null

  private val iceServers = listOf(
    PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
    PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
    PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
    PeerConnection.IceServer.builder("stun:stun3.l.google.com:19302").createIceServer(),
    PeerConnection.IceServer.builder("stun:stun4.l.google.com:19302").createIceServer(),
    PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer(),
  )

  private fun checkRecordAudioPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
      appContext,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
  }

  private fun ensureFactoryReady() {
    if (peerConnectionFactory != null) return
    synchronized(initLock) {
      if (!isWebRtcInitialized) {
        val initOptions = PeerConnectionFactory.InitializationOptions.builder(appContext)
          .setEnableInternalTracer(false)
          .createInitializationOptions()
        PeerConnectionFactory.initialize(initOptions)
        isWebRtcInitialized = true
      }
    }

    val adm = JavaAudioDeviceModule.builder(appContext)
      .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
      .setUseHardwareAcousticEchoCanceler(true)
      .setUseHardwareNoiseSuppressor(true)
      .setUseStereoInput(false)
      .setUseStereoOutput(false)
      .createAudioDeviceModule()
    audioDeviceModule = adm

    peerConnectionFactory = PeerConnectionFactory.builder()
      .setAudioDeviceModule(adm)
      .createPeerConnectionFactory()

    ensureLocalAudioTrackIfPermitted()
  }

  private fun ensureLocalAudioTrackIfPermitted(): AudioTrack? {
    val permitted = checkRecordAudioPermission()
    _hasMicPermission.value = permitted
    if (!permitted) return null

    val factory = peerConnectionFactory ?: return null
    if (localAudioTrack == null) {
      val constraints = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
      }
      val source = factory.createAudioSource(constraints)
      val track = factory.createAudioTrack("oyevibe_mic_$currentUserId", source)
      track.setEnabled(!_isLocalMicMuted.value)
      audioSource = source
      localAudioTrack = track
    } else {
      localAudioTrack?.setEnabled(!_isLocalMicMuted.value)
    }
    return localAudioTrack
  }

  override suspend fun joinChannel(roomId: String, seatIndex: Int?) {
    if (currentUserId.isBlank()) return
    if (activeRoomId == roomId && _isConnected.value) {
      switchSeat(seatIndex)
      return
    }

    leaveChannel()

    val shouldMute = seatIndex == null || !checkRecordAudioPermission()
    _isLocalMicMuted.value = shouldMute
    _hasMicPermission.value = checkRecordAudioPermission()

    withContext(Dispatchers.Main) {
      runCatching {
        ensureFactoryReady()
        configureAudioRoutingForVoice(speakerOn = _isSpeakerphoneOn.value)
      }.onFailure { err ->
        Log.e(TAG, "Failed to initialize WebRTC audio", err)
        _voiceStatusMessage.value = "Audio init error"
      }
    }

    val sessionTag = UUID.randomUUID().toString().replace("-", "").take(16)
    val joinedAt = System.currentTimeMillis()
    activeRoomId = roomId
    activeSessionTag = sessionTag
    myJoinedAtMs = joinedAt
    _isConnected.value = true
    updateStatusSummary()

    // Register presence in Firestore voice_peers
    publishPeerPresence(roomId = roomId, muted = shouldMute, joinedAtMs = joinedAt)

    // Listen to remote peers & incoming WebRTC signals
    startSignalingListeners(roomId)
    startStatsAndHeartbeat(roomId)
  }

  override suspend fun leaveChannel() {
    val leavingRoomId = activeRoomId
    activeRoomId = null
    activeSessionTag = ""
    _isConnected.value = false
    _isLocalMicMuted.value = true
    _localAudioLevel.value = 0f
    _connectedPeerCount.value = 0
    _voiceStatusMessage.value = "Voice Off"

    statsAndHeartbeatJob?.cancel()
    statsAndHeartbeatJob = null
    peersListener?.remove()
    peersListener = null
    signalsListener?.remove()
    signalsListener = null
    processedSignalIds.clear()
    pendingIceCandidates.clear()

    val sessions = peerSessions.values.toList()
    peerSessions.clear()
    withContext(Dispatchers.Main) {
      sessions.forEach { session ->
        runCatching { session.peerConnection.close() }
        runCatching { session.peerConnection.dispose() }
      }
      restoreAudioRouting()
    }

    if (!leavingRoomId.isNullOrBlank() && currentUserId.isNotBlank()) {
      runCatching {
        db.collection("rooms")
          .document(leavingRoomId)
          .collection("voice_peers")
          .document(currentUserId)
          .delete()
          .await()
      }
    }
  }

  override suspend fun switchSeat(seatIndex: Int?) {
    val wantsMic = seatIndex != null
    val hasPerm = checkRecordAudioPermission()
    _hasMicPermission.value = hasPerm
    setLocalMicMuted(!wantsMic || !hasPerm)
  }

  override suspend fun setLocalMicMuted(muted: Boolean) {
    val hasPerm = checkRecordAudioPermission()
    _hasMicPermission.value = hasPerm
    val effectiveMuted = if (!hasPerm) true else muted
    _isLocalMicMuted.value = effectiveMuted
    if (effectiveMuted) {
      _localAudioLevel.value = 0f
    }

    withContext(Dispatchers.Main) {
      if (!effectiveMuted && peerConnectionFactory != null) {
        val track = ensureLocalAudioTrackIfPermitted()
        track?.setEnabled(true)
        if (track != null) {
          attachOrUpgradeLocalTrackOnActivePeers(track)
        }
      } else {
        localAudioTrack?.setEnabled(false)
      }
    }

    val roomId = activeRoomId
    if (!roomId.isNullOrBlank() && currentUserId.isNotBlank()) {
      runCatching {
        db.collection("rooms")
          .document(roomId)
          .collection("voice_peers")
          .document(currentUserId)
          .update(
            mapOf(
              "muted" to effectiveMuted,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
    }
    updateStatusSummary()
  }

  override fun onMicPermissionResult(granted: Boolean) {
    _hasMicPermission.value = granted
    if (!granted) {
      _voiceStatusMessage.value = "Mic permission needed to speak"
      return
    }
    scope.launch {
      withContext(Dispatchers.Main) {
        if (peerConnectionFactory != null) {
          val track = ensureLocalAudioTrackIfPermitted()
          if (track != null) {
            attachOrUpgradeLocalTrackOnActivePeers(track)
          }
        }
      }
      updateStatusSummary()
    }
  }

  override fun toggleSpeakerphone() {
    val next = !_isSpeakerphoneOn.value
    _isSpeakerphoneOn.value = next
    scope.launch(Dispatchers.Main) {
      applySpeakerphoneSetting(next)
    }
  }

  override fun release() {
    scope.launch {
      leaveChannel()
      withContext(Dispatchers.Main) {
        runCatching { localAudioTrack?.dispose() }
        runCatching { audioSource?.dispose() }
        runCatching { peerConnectionFactory?.dispose() }
        runCatching { audioDeviceModule?.release() }
        localAudioTrack = null
        audioSource = null
        peerConnectionFactory = null
        audioDeviceModule = null
      }
      scope.cancel()
    }
  }

  /**
   * Ensures every active PeerConnection has the local AudioTrack attached on its primary
   * AUDIO transceiver with direction SEND_RECV (never trapped in RECV_ONLY), and triggers
   * clean glare-free renegotiation if any transceiver changed.
   */
  private fun attachOrUpgradeLocalTrackOnActivePeers(track: AudioTrack) {
    val roomId = activeRoomId ?: return
    val streamIds = listOf("oyevibe_stream_$currentUserId")
    peerSessions.values.forEach { session ->
      val pc = session.peerConnection
      val audioTransceiver = pc.transceivers.firstOrNull {
        it.mediaType == org.webrtc.MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO
      }
      var needsRenegotiation = false
      if (audioTransceiver != null) {
        if (audioTransceiver.sender.track() == null) {
          runCatching { audioTransceiver.sender.setTrack(track, false) }
          needsRenegotiation = true
        }
        if (audioTransceiver.direction != RtpTransceiver.RtpTransceiverDirection.SEND_RECV) {
          runCatching { audioTransceiver.direction = RtpTransceiver.RtpTransceiverDirection.SEND_RECV }
          needsRenegotiation = true
        }
      } else {
        runCatching { pc.addTrack(track, streamIds) }
        needsRenegotiation = true
      }

      if (needsRenegotiation) {
        if (currentUserId < session.remoteUid) {
          scope.launch {
            sendOfferToPeer(roomId, session)
          }
        } else {
          scope.launch {
            sendSignal(
              roomId = roomId,
              toUid = session.remoteUid,
              type = "RENEGOTIATE",
              sessionTag = activeSessionTag,
            )
          }
        }
      }
    }
  }

  private suspend fun publishPeerPresence(roomId: String, muted: Boolean, joinedAtMs: Long) {
    val payload = mapOf(
      "roomId" to roomId,
      "userId" to currentUserId,
      "roomActive" to true,
      "muted" to muted,
      "joinedAtMs" to joinedAtMs,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    runCatching {
      db.collection("rooms")
        .document(roomId)
        .collection("voice_peers")
        .document(currentUserId)
        .set(payload)
        .await()
    }.onFailure { err ->
      Log.e(TAG, "Failed to register voice peer", err)
    }
  }

  private fun startSignalingListeners(roomId: String) {
    peersListener?.remove()
    signalsListener?.remove()

    peersListener = db.collection("rooms")
      .document(roomId)
      .collection("voice_peers")
      .whereEqualTo("roomActive", true)
      .limit(MAX_VOICE_PEERS_QUERY)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          Log.w(TAG, "voice_peers listen error: ${error.message}")
          return@addSnapshotListener
        }
        if (activeRoomId != roomId || snapshot == null) return@addSnapshotListener

        val remotePeers = snapshot.documents.mapNotNull { doc ->
          val uid = doc.getString("userId") ?: doc.id
          if (uid.isBlank() || uid == currentUserId) null
          else {
            val joined = (doc.get("joinedAtMs") as? Number)?.toLong() ?: 0L
            uid to joined
          }
        }.toMap()

        scope.launch {
          syncRemotePeers(roomId, remotePeers)
        }
      }

    signalsListener = db.collection("rooms")
      .document(roomId)
      .collection("voice_signals")
      .whereEqualTo("toUid", currentUserId)
      .limit(MAX_VOICE_SIGNALS_QUERY)
      .addSnapshotListener { snapshot, error ->
        if (error != null) {
          Log.w(TAG, "voice_signals listen error: ${error.message}")
          return@addSnapshotListener
        }
        if (activeRoomId != roomId || snapshot == null) return@addSnapshotListener

        if (processedSignalIds.size > 600) {
          processedSignalIds.clear()
        }
        for (doc in snapshot.documents) {
          if (!processedSignalIds.add(doc.id)) continue
          val fromUid = doc.getString("fromUid") ?: continue
          val type = doc.getString("type") ?: continue
          val sessionTag = doc.getString("sessionTag").orEmpty()
          val sdp = doc.getString("sdp")
          val candidate = doc.getString("candidate")
          val sdpMid = doc.getString("sdpMid")
          val sdpMLineIndex = (doc.get("sdpMLineIndex") as? Number)?.toInt()

          scope.launch {
            handleIncomingSignal(
              roomId = roomId,
              fromUid = fromUid,
              type = type,
              sessionTag = sessionTag,
              sdp = sdp,
              candidate = candidate,
              sdpMid = sdpMid,
              sdpMLineIndex = sdpMLineIndex,
            )
            runCatching { doc.reference.delete().await() }
          }
        }
      }
  }

  private suspend fun syncRemotePeers(roomId: String, remotePeers: Map<String, Long>) {
    // Close peers who left
    val removedIds = peerSessions.keys.filter { it !in remotePeers.keys }
    for (uid in removedIds) {
      val removed = peerSessions.remove(uid)
      pendingIceCandidates.remove(uid)
      if (removed != null) {
        withContext(Dispatchers.Main) {
          runCatching { removed.peerConnection.close() }
          runCatching { removed.peerConnection.dispose() }
        }
      }
    }

    // Ensure connections for active peers
    for ((remoteUid, remoteJoinedAt) in remotePeers) {
      val existing = peerSessions[remoteUid]
      if (existing != null) {
        if (existing.remoteJoinedAtMs == 0L && remoteJoinedAt != 0L) {
          existing.remoteJoinedAtMs = remoteJoinedAt
        } else if (existing.remoteJoinedAtMs != 0L && remoteJoinedAt != 0L && existing.remoteJoinedAtMs != remoteJoinedAt) {
          // Peer rejoined — tear down stale PC
          peerSessions.remove(remoteUid)
          pendingIceCandidates.remove(remoteUid)
          withContext(Dispatchers.Main) {
            runCatching { existing.peerConnection.close() }
            runCatching { existing.peerConnection.dispose() }
          }
        }
      }

      val session = ensurePeerSession(roomId, remoteUid, remoteJoinedAt) ?: continue
      if (currentUserId < remoteUid && !session.offerSent) {
        session.offerSent = true
        sendOfferToPeer(roomId, session)
      }
    }

    refreshConnectedCount()
  }

  private suspend fun ensurePeerSession(
    roomId: String,
    remoteUid: String,
    remoteJoinedAtMs: Long,
  ): PeerSession? {
    peerSessions[remoteUid]?.let { return it }
    if (peerSessions.size >= MAX_PEER_CONNECTIONS) return null

    return withContext(Dispatchers.Main) {
      peerSessions[remoteUid]?.let { return@withContext it }
      if (peerSessions.size >= MAX_PEER_CONNECTIONS) return@withContext null
      ensureFactoryReady()
      val factory = peerConnectionFactory ?: return@withContext null

      val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
        sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        iceTransportsType = PeerConnection.IceTransportsType.ALL
        continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
      }

      val observer = object : PeerConnection.Observer {
        override fun onSignalingChange(state: PeerConnection.SignalingState?) {}

        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
          scope.launch {
            refreshConnectedCount()
            if (state == PeerConnection.IceConnectionState.FAILED &&
              activeRoomId == roomId &&
              currentUserId < remoteUid
            ) {
              peerSessions[remoteUid]?.let { session ->
                sendOfferToPeer(roomId, session, iceRestart = true)
              }
            }
          }
        }

        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
          scope.launch { refreshConnectedCount() }
        }

        override fun onIceConnectionReceivingChange(receiving: Boolean) {}
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}

        override fun onIceCandidate(candidate: IceCandidate?) {
          if (candidate == null || activeRoomId != roomId) return
          scope.launch {
            sendSignal(
              roomId = roomId,
              toUid = remoteUid,
              type = "ICE",
              sessionTag = activeSessionTag,
              candidate = candidate.sdp,
              sdpMid = candidate.sdpMid,
              sdpMLineIndex = candidate.sdpMLineIndex,
            )
          }
        }

        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

        override fun onAddStream(stream: MediaStream?) {
          stream?.audioTracks?.forEach { track ->
            runCatching {
              track.setEnabled(true)
              track.setVolume(1.5)
            }
          }
        }

        override fun onRemoveStream(stream: MediaStream?) {}
        override fun onDataChannel(channel: DataChannel?) {}
        override fun onRenegotiationNeeded() {}

        override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
          val track = receiver?.track()
          if (track is AudioTrack) {
            runCatching {
              track.setEnabled(true)
              track.setVolume(1.5)
            }
          }
        }

        override fun onTrack(transceiver: RtpTransceiver?) {
          val track = transceiver?.receiver?.track()
          if (track is AudioTrack) {
            runCatching {
              track.setEnabled(true)
              track.setVolume(1.5)
            }
          }
        }
      }

      val pc = factory.createPeerConnection(rtcConfig, observer) ?: return@withContext null
      val localTrack = ensureLocalAudioTrackIfPermitted()
      if (localTrack != null) {
        pc.addTrack(localTrack, listOf("oyevibe_stream_$currentUserId"))
      } else {
        // Ensure we still negotiate receive-only audio so audience hears stage speakers
        pc.addTransceiver(
          org.webrtc.MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO,
          RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.RECV_ONLY),
        )
      }

      val created = PeerSession(
        remoteUid = remoteUid,
        remoteJoinedAtMs = remoteJoinedAtMs,
        peerConnection = pc,
      )
      peerSessions[remoteUid] = created
      created
    }
  }

  private suspend fun sendOfferToPeer(
    roomId: String,
    session: PeerSession,
    iceRestart: Boolean = false,
  ) {
    if (activeRoomId != roomId) return
    val constraints = MediaConstraints().apply {
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
      mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
      if (iceRestart) {
        mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
      }
    }

    val offer = createSdpOffer(session.peerConnection, constraints) ?: return
    val ok = setLocalSdp(session.peerConnection, offer)
    if (!ok) return

    sendSignal(
      roomId = roomId,
      toUid = session.remoteUid,
      type = "OFFER",
      sessionTag = activeSessionTag,
      sdp = offer.description,
    )
  }

  private suspend fun handleIncomingSignal(
    roomId: String,
    fromUid: String,
    type: String,
    sessionTag: String,
    sdp: String?,
    candidate: String?,
    sdpMid: String?,
    sdpMLineIndex: Int?,
  ) {
    if (activeRoomId != roomId) return
    val session = ensurePeerSession(roomId, fromUid, remoteJoinedAtMs = 0L) ?: return
    val pc = session.peerConnection

    when (type) {
      "OFFER" -> {
        if (sdp.isNullOrBlank()) return
        val remoteOffer = SessionDescription(SessionDescription.Type.OFFER, sdp)
        val remoteOk = setRemoteSdp(pc, remoteOffer)
        if (!remoteOk) return
        drainPendingIce(fromUid, pc)

        // Ensure local track & SEND_RECV are set before answering if mic permission is granted
        withContext(Dispatchers.Main) {
          val track = ensureLocalAudioTrackIfPermitted()
          if (track != null) {
            val audioTransceiver = pc.transceivers.firstOrNull {
              it.mediaType == org.webrtc.MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO
            }
            if (audioTransceiver != null) {
              if (audioTransceiver.sender.track() == null) {
                runCatching { audioTransceiver.sender.setTrack(track, false) }
              }
              runCatching { audioTransceiver.direction = RtpTransceiver.RtpTransceiverDirection.SEND_RECV }
            }
          }
        }

        val constraints = MediaConstraints().apply {
          mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
          mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        val answer = createSdpAnswer(pc, constraints) ?: return
        if (!setLocalSdp(pc, answer)) return

        sendSignal(
          roomId = roomId,
          toUid = fromUid,
          type = "ANSWER",
          sessionTag = sessionTag.ifBlank { activeSessionTag },
          sdp = answer.description,
        )
      }

      "ANSWER" -> {
        if (sdp.isNullOrBlank()) return
        val remoteAnswer = SessionDescription(SessionDescription.Type.ANSWER, sdp)
        val ok = setRemoteSdp(pc, remoteAnswer)
        if (ok) {
          drainPendingIce(fromUid, pc)
        }
      }

      "ICE" -> {
        if (candidate.isNullOrBlank()) return
        val ice = IceCandidate(sdpMid.orEmpty(), sdpMLineIndex ?: 0, candidate)
        withContext(Dispatchers.Main) {
          if (pc.remoteDescription != null) {
            runCatching { pc.addIceCandidate(ice) }
          } else {
            val list = pendingIceCandidates.getOrPut(fromUid) { mutableListOf() }
            synchronized(list) { list.add(ice) }
          }
        }
      }

      "RENEGOTIATE" -> {
        if (currentUserId < fromUid) {
          sendOfferToPeer(roomId, session)
        }
      }
    }
  }

  private suspend fun drainPendingIce(remoteUid: String, pc: PeerConnection) {
    val queued = pendingIceCandidates.remove(remoteUid) ?: return
    withContext(Dispatchers.Main) {
      synchronized(queued) {
        queued.forEach { ice ->
          runCatching { pc.addIceCandidate(ice) }
        }
        queued.clear()
      }
    }
  }

  private suspend fun sendSignal(
    roomId: String,
    toUid: String,
    type: String,
    sessionTag: String,
    sdp: String? = null,
    candidate: String? = null,
    sdpMid: String? = null,
    sdpMLineIndex: Int? = null,
  ) {
    val signalId = "sig_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val payload = mapOf<String, Any?>(
      "roomId" to roomId,
      "fromUid" to currentUserId,
      "toUid" to toUid,
      "type" to type,
      "sessionTag" to sessionTag.ifBlank { "sess" },
      "sdp" to sdp,
      "candidate" to candidate,
      "sdpMid" to sdpMid,
      "sdpMLineIndex" to sdpMLineIndex,
      "createdAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }

    runCatching {
      db.collection("rooms")
        .document(roomId)
        .collection("voice_signals")
        .document(signalId)
        .set(payload)
        .await()
    }.onFailure { err ->
      Log.w(TAG, "Failed to send WebRTC signal ($type): ${err.message}")
    }
  }

  private fun startStatsAndHeartbeat(roomId: String) {
    statsAndHeartbeatJob?.cancel()
    statsAndHeartbeatJob = scope.launch {
      var ticks = 0
      while (isActive && activeRoomId == roomId) {
        ticks++
        // Poll real microphone audio level from WebRTC stats when unmuted
        if (!_isLocalMicMuted.value && _hasMicPermission.value) {
          val firstPc = peerSessions.values.firstOrNull()?.peerConnection
          if (firstPc != null) {
            firstPc.getStats { report ->
              var maxLevel = 0f
              for (stat in report.statsMap.values) {
                if (stat.type == "media-source") {
                  val level = (stat.members["audioLevel"] as? Number)?.toFloat() ?: 0f
                  if (level > maxLevel) maxLevel = level
                }
              }
              _localAudioLevel.value = (maxLevel * 2.2f).coerceIn(0f, 1f)
            }
          }
        } else {
          _localAudioLevel.value = 0f
        }

        // Periodic presence heartbeat every ~25s
        if (ticks % 80 == 0) {
          runCatching {
            db.collection("rooms")
              .document(roomId)
              .collection("voice_peers")
              .document(currentUserId)
              .update(
                mapOf(
                  "muted" to _isLocalMicMuted.value,
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
              )
              .await()
          }
        }
        delay(300L)
      }
    }
  }

  private fun refreshConnectedCount() {
    val activeCount = peerSessions.values.count { session ->
      val iceState = session.peerConnection.iceConnectionState()
      iceState == PeerConnection.IceConnectionState.CONNECTED ||
        iceState == PeerConnection.IceConnectionState.COMPLETED
    }
    _connectedPeerCount.value = activeCount
    updateStatusSummary()
  }

  private fun updateStatusSummary() {
    val peersTotal = peerSessions.size
    val activeAudio = _connectedPeerCount.value
    _voiceStatusMessage.value = when {
      !_isConnected.value -> "Voice Off"
      !_hasMicPermission.value -> "Allow Mic to Speak"
      activeAudio > 0 -> "Voice Live • $activeAudio connected"
      peersTotal > 0 -> "Connecting voice ($peersTotal)..."
      _isLocalMicMuted.value -> "Listening • Join seat to speak"
      else -> "Mic Live • Waiting for peers"
    }
  }

  private fun configureAudioRoutingForVoice(speakerOn: Boolean) {
    previousAudioMode = audioManager.mode
    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
      val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attrs)
        .setAcceptsDelayedFocusGain(true)
        .setOnAudioFocusChangeListener { }
        .build()
      audioFocusRequest = req
      audioManager.requestAudioFocus(req)
    } else {
      @Suppress("DEPRECATION")
      audioManager.requestAudioFocus(
        null,
        AudioManager.STREAM_VOICE_CALL,
        AudioManager.AUDIOFOCUS_GAIN,
      )
    }
    applySpeakerphoneSetting(speakerOn)
  }

  private fun applySpeakerphoneSetting(speakerOn: Boolean) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val devices = audioManager.availableCommunicationDevices
        val externalDevice = devices.firstOrNull {
          it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        val targetDevice = when {
          externalDevice != null && !speakerOn -> externalDevice
          speakerOn -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
          else -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
        }
        if (targetDevice != null) {
          audioManager.setCommunicationDevice(targetDevice)
        } else {
          audioManager.clearCommunicationDevice()
        }
      } else {
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = speakerOn
      }
    }
  }

  private fun restoreAudioRouting() {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        audioManager.clearCommunicationDevice()
      } else {
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = false
      }
      audioManager.mode = previousAudioMode
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        audioFocusRequest = null
      } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
      }
    }
  }

  private suspend fun createSdpOffer(
    pc: PeerConnection,
    constraints: MediaConstraints,
  ): SessionDescription? = suspendCancellableCoroutine { cont ->
    pc.createOffer(
      object : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {
          if (cont.isActive) cont.resume(desc)
        }
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {
          Log.w(TAG, "createOffer error: $error")
          if (cont.isActive) cont.resume(null)
        }
        override fun onSetFailure(error: String?) {}
      },
      constraints,
    )
  }

  private suspend fun createSdpAnswer(
    pc: PeerConnection,
    constraints: MediaConstraints,
  ): SessionDescription? = suspendCancellableCoroutine { cont ->
    pc.createAnswer(
      object : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {
          if (cont.isActive) cont.resume(desc)
        }
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {
          Log.w(TAG, "createAnswer error: $error")
          if (cont.isActive) cont.resume(null)
        }
        override fun onSetFailure(error: String?) {}
      },
      constraints,
    )
  }

  private suspend fun setLocalSdp(
    pc: PeerConnection,
    desc: SessionDescription,
  ): Boolean = suspendCancellableCoroutine { cont ->
    pc.setLocalDescription(
      object : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {
          if (cont.isActive) cont.resume(true)
        }
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(error: String?) {
          Log.w(TAG, "setLocalDescription error: $error")
          if (cont.isActive) cont.resume(false)
        }
      },
      desc,
    )
  }

  private suspend fun setRemoteSdp(
    pc: PeerConnection,
    desc: SessionDescription,
  ): Boolean = suspendCancellableCoroutine { cont ->
    pc.setRemoteDescription(
      object : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {
          if (cont.isActive) cont.resume(true)
        }
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(error: String?) {
          Log.w(TAG, "setRemoteDescription error: $error")
          if (cont.isActive) cont.resume(false)
        }
      },
      desc,
    )
  }

  companion object {
    private const val TAG = "WebRtcVoiceAudioEngine"
    private const val MAX_PEER_CONNECTIONS = 16
    private const val MAX_VOICE_PEERS_QUERY = 25L
    private const val MAX_VOICE_SIGNALS_QUERY = 60L
    private val initLock = Any()

    @Volatile
    private var isWebRtcInitialized = false
  }
}
