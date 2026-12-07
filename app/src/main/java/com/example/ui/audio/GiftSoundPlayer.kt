package com.example.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.model.GiftTier
import com.example.data.model.VirtualGift
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes expressive live sound effects (Lion roar, Dragon breath, Supercar rev,
 * Jet launch, Falcon screech, Yacht horn, Royal fanfare, Sparkle chime) directly into
 * Android AudioTrack with zero external audio files or permissions required.
 */
object GiftSoundPlayer {
  private const val TAG = "GiftSoundPlayer"
  private const val SAMPLE_RATE = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var playbackJob: Job? = null

  @Volatile
  private var activeTrack: AudioTrack? = null

  enum class SoundProfile {
    LION_ROAR,
    DRAGON_BREATH,
    JET_LAUNCH,
    SUPERCAR_REV,
    FALCON_SCREECH,
    YACHT_HORN,
    ROYAL_FANFARE,
    SPARKLE_CHIME,
  }

  fun profileFor(gift: VirtualGift): SoundProfile = when {
    gift.isLionGift || gift.name.contains("Lion", ignoreCase = true) -> SoundProfile.LION_ROAR
    gift.name.contains("Dragon", ignoreCase = true) -> SoundProfile.DRAGON_BREATH
    gift.name.contains("Jet", ignoreCase = true) || gift.name.contains("Rocket", ignoreCase = true) -> SoundProfile.JET_LAUNCH
    gift.name.contains("Car", ignoreCase = true) -> SoundProfile.SUPERCAR_REV
    gift.name.contains("Falcon", ignoreCase = true) -> SoundProfile.FALCON_SCREECH
    gift.name.contains("Yacht", ignoreCase = true) -> SoundProfile.YACHT_HORN
    gift.name.contains("Crown", ignoreCase = true) ||
      gift.name.contains("Palace", ignoreCase = true) ||
      gift.tier == GiftTier.MYTHIC -> SoundProfile.ROYAL_FANFARE
    else -> SoundProfile.SPARKLE_CHIME
  }

  fun playForGift(gift: VirtualGift) {
    val profile = profileFor(gift)
    stop()
    playbackJob = scope.launch {
      runCatching {
        val pcm = synthesizePcm(profile)
        if (!isActive || pcm.isEmpty()) return@runCatching

        val byteCount = pcm.size * 2
        val attrs = AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_MEDIA)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
        val format = AudioFormat.Builder()
          .setSampleRate(SAMPLE_RATE)
          .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
          .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
          .build()

        val track = AudioTrack.Builder()
          .setAudioAttributes(attrs)
          .setAudioFormat(format)
          .setBufferSizeInBytes(byteCount)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        activeTrack = track
        track.write(pcm, 0, pcm.size)
        track.play()

        val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 150L
        kotlinx.coroutines.delay(durationMs)
        if (activeTrack === track) {
          runCatching { track.stop() }
          runCatching { track.release() }
          activeTrack = null
        }
      }.onFailure { err ->
        Log.w(TAG, "Gift sound playback skipped: ${err.message}")
      }
    }
  }

  fun stop() {
    playbackJob?.cancel()
    playbackJob = null
    activeTrack?.let { track ->
      runCatching { track.stop() }
      runCatching { track.release() }
      activeTrack = null
    }
  }

  private fun synthesizePcm(profile: SoundProfile): ShortArray {
    return when (profile) {
      SoundProfile.LION_ROAR -> synthesizeLionRoar()
      SoundProfile.DRAGON_BREATH -> synthesizeDragonBreath()
      SoundProfile.JET_LAUNCH -> synthesizeJetLaunch()
      SoundProfile.SUPERCAR_REV -> synthesizeSupercarRev()
      SoundProfile.FALCON_SCREECH -> synthesizeFalconScreech()
      SoundProfile.YACHT_HORN -> synthesizeYachtHorn()
      SoundProfile.ROYAL_FANFARE -> synthesizeRoyalFanfare()
      SoundProfile.SPARKLE_CHIME -> synthesizeSparkleChime()
    }
  }

  private fun synthesizeLionRoar(): ShortArray {
    val durationSec = 1.9
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    val rng = Random(42)
    var phase = 0.0
    var subPhase = 0.0
    var lpNoise = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val norm = t / durationSec

      // Envelope: explosive roar swell followed by resonant growl tail
      val env = when {
        norm < 0.08 -> norm / 0.08
        norm < 0.52 -> 1.0 - (norm - 0.08) * 0.15
        else -> (1.0 - (norm - 0.52) / 0.48).coerceIn(0.0, 1.0)
      }

      // Fundamental sweeps from fierce 142Hz chest burst down to deep 58Hz roar
      val f0 = 58.0 + 84.0 * exp(-t * 2.1) + 12.0 * sin(2.0 * PI * 4.5 * t)
      phase += 2.0 * PI * f0 / SAMPLE_RATE
      subPhase += 2.0 * PI * (f0 * 0.5) / SAMPLE_RATE

      // Guttural vocal-cord AM growl at ~28Hz
      val growlMod = 0.62 + 0.38 * sin(2.0 * PI * 27.0 * t)
      // Multi-harmonic brassy voice waveform
      val vocal = (
        0.55 * sin(phase) +
          0.32 * sin(2.0 * phase + 0.4) +
          0.20 * sin(3.0 * phase) +
          0.14 * sin(4.0 * phase) +
          0.30 * sin(subPhase)
        ) * growlMod

      // Low-passed turbulent roar breath noise
      val white = rng.nextDouble(-1.0, 1.0)
      lpNoise = lpNoise * 0.82 + white * 0.18
      val roar = (vocal * 0.72 + lpNoise * 0.55) * env

      val sample = (roar * 24000.0).coerceIn(-32767.0, 32767.0)
      out[i] = sample.toInt().toShort()
    }
    return out
  }

  private fun synthesizeDragonBreath(): ShortArray {
    val durationSec = 1.75
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    val rng = Random(77)
    var phase = 0.0
    var lp = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val norm = t / durationSec
      val env = (if (norm < 0.1) norm / 0.1 else (1.0 - norm) / 0.9).coerceIn(0.0, 1.0)
      val freq = 75.0 + 55.0 * exp(-t * 2.5)
      phase += 2.0 * PI * freq / SAMPLE_RATE

      val rumble = (sin(phase) + 0.45 * sin(phase * 2.0) + 0.25 * sin(phase * 3.0)) *
        (0.65 + 0.35 * sin(2.0 * PI * 21.0 * t))
      val fireRaw = rng.nextDouble(-1.0, 1.0)
      lp = lp * 0.65 + fireRaw * 0.35
      val crackle = if (rng.nextFloat() > 0.985f) rng.nextDouble(-0.9, 0.9) else 0.0

      val mixed = (rumble * 0.55 + lp * 0.65 + crackle * 0.35) * env
      out[i] = (mixed * 22000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeJetLaunch(): ShortArray {
    val durationSec = 1.6
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    val rng = Random(99)
    var phase = 0.0
    var lp = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val norm = t / durationSec
      val env = sin(PI * norm).coerceIn(0.0, 1.0)
      val turbineFreq = 180.0 + 680.0 * norm * norm
      phase += 2.0 * PI * turbineFreq / SAMPLE_RATE
      lp = lp * 0.78 + rng.nextDouble(-1.0, 1.0) * 0.22

      val sample = (0.45 * sin(phase) + 0.65 * lp) * env
      out[i] = (sample * 21000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeSupercarRev(): ShortArray {
    val durationSec = 1.65
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    var phase = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val revFreq = when {
        t < 0.45 -> 95.0 + 185.0 * (t / 0.45)
        t < 0.62 -> 280.0 - 150.0 * ((t - 0.45) / 0.17)
        t < 1.25 -> 130.0 + 290.0 * ((t - 0.62) / 0.63)
        else -> 420.0 - 240.0 * ((t - 1.25) / 0.40)
      }
      val env = when {
        t < 0.06 -> t / 0.06
        t > durationSec - 0.25 -> ((durationSec - t) / 0.25).coerceIn(0.0, 1.0)
        else -> 1.0
      }
      phase += 2.0 * PI * revFreq / SAMPLE_RATE
      val engine = 0.5 * sin(phase) + 0.35 * sin(2.0 * phase) + 0.25 * sin(3.0 * phase) + 0.15 * sin(4.0 * phase)
      out[i] = (engine * env * 19000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeFalconScreech(): ShortArray {
    val durationSec = 1.35
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    val rng = Random(12)
    var phase = 0.0
    var lp = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val norm = t / durationSec
      val cryEnv = if (t in 0.15..0.95) {
        sin(PI * ((t - 0.15) / 0.80)).coerceIn(0.0, 1.0)
      } else 0.0
      val freq = 1850.0 - 520.0 * ((t - 0.15).coerceAtLeast(0.0)) + 45.0 * sin(2.0 * PI * 14.0 * t)
      phase += 2.0 * PI * freq / SAMPLE_RATE
      lp = lp * 0.8 + rng.nextDouble(-1.0, 1.0) * 0.2
      val windEnv = sin(PI * norm) * 0.35

      val sample = (sin(phase) * 0.65 + sin(phase * 2.0) * 0.2) * cryEnv + lp * windEnv
      out[i] = (sample * 18000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeYachtHorn(): ShortArray {
    val durationSec = 1.5
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)
    var p1 = 0.0
    var p2 = 0.0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val blast1 = if (t in 0.08..0.52) sin(PI * ((t - 0.08) / 0.44)) else 0.0
      val blast2 = if (t in 0.65..1.40) sin(PI * ((t - 0.65) / 0.75)) else 0.0
      val env = maxOf(blast1, blast2)
      p1 += 2.0 * PI * 116.5 / SAMPLE_RATE
      p2 += 2.0 * PI * 146.8 / SAMPLE_RATE
      val horn = 0.55 * sin(p1) + 0.45 * sin(p2) + 0.22 * sin(p1 * 2.0) + 0.18 * sin(p2 * 2.0)
      out[i] = (horn * env * 18500.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeRoyalFanfare(): ShortArray {
    val notes = listOf(523.25 to 0.0, 659.25 to 0.16, 783.99 to 0.32, 1046.50 to 0.48)
    val durationSec = 1.5
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      var sum = 0.0
      for ((freq, start) in notes) {
        if (t >= start) {
          val dt = t - start
          val env = (1.0 - exp(-dt * 35.0)) * exp(-dt * 2.6)
          val tone = 0.65 * sin(2.0 * PI * freq * dt) + 0.25 * sin(2.0 * PI * freq * 2.0 * dt)
          sum += tone * env * 0.32
        }
      }
      out[i] = (sum * 22000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }

  private fun synthesizeSparkleChime(): ShortArray {
    val notes = listOf(783.99 to 0.0, 987.77 to 0.11, 1174.66 to 0.22, 1567.98 to 0.34, 1975.53 to 0.46)
    val durationSec = 1.35
    val totalSamples = (SAMPLE_RATE * durationSec).toInt()
    val out = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      var sum = 0.0
      for ((freq, start) in notes) {
        if (t >= start) {
          val dt = t - start
          val env = exp(-dt * 4.8)
          val bell = sin(2.0 * PI * freq * dt) + 0.3 * sin(2.0 * PI * freq * 2.0 * dt)
          sum += bell * env * 0.26
        }
      }
      out[i] = (sum * 21000.0).coerceIn(-32767.0, 32767.0).toInt().toShort()
    }
    return out
  }
}
