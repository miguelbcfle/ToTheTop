package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.data.ITunesMediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AudioPlaybackState(
    val activeSongId: String? = null,
    val activeSlotKey: String? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val statusLabel: String? = null
)

/**
 * Single-channel audio coordinator guaranteeing zero overlapping audio across
 * song previews, the 10s title screen intro, all 5 Era Gate clips,
 * and all 19 Badge 6-second official Beatles samples.
 */
class AudioCoordinator(
    private val appContext: Context,
    private val mediaRepository: ITunesMediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var monitorJob: Job? = null
    private var loadJob: Job? = null
    private var playbackGeneration = 0L

    fun hasBundledRawAudio(slotKey: String): Boolean = resolveRawResId(slotKey) != 0

    private fun resolveRawResId(slotKey: String): Int {
        return appContext.resources.getIdentifier(slotKey, "raw", appContext.packageName)
    }

    /**
     * Plays a named audio slot (Title Intro, Era Gate, or any of the 22 Badges).
     * Automatically checks res/raw/<slotKey> first and seeks directly to [startMs] on full local clips;
     * falls back to a strictly verified official The Beatles 30-second preview for [officialSongTitle]
     * (starting at 0:00 if the preview clip is shorter than [startMs]).
     * Enforces [maxDurationMs] with a smooth [fadeOutMs] fade-out envelope, and invokes
     * [onFinished] when the clip completes naturally (or if playback cannot start).
     */
    fun playSlotClip(
        slotKey: String,
        officialSongTitle: String?,
        label: String,
        startMs: Long = 0L,
        maxDurationMs: Long = 10_000L,
        fadeOutMs: Long = 1_800L,
        allowQuarrymen: Boolean = false,
        preferredSearchQuery: String? = null,
        onFinished: (() -> Unit)? = null
    ) {
        val gen = ++playbackGeneration
        stopInternal(resetState = false)

        val rawId = resolveRawResId(slotKey)
        if (rawId != 0) {
            _state.value = AudioPlaybackState(
                activeSlotKey = slotKey,
                isLoading = true,
                statusLabel = label
            )
            startRawResource(
                gen = gen,
                rawId = rawId,
                slotKey = slotKey,
                label = label,
                startMs = startMs,
                maxDurationMs = maxDurationMs,
                fadeOutMs = fadeOutMs,
                onFinished = onFinished
            )
            return
        }

        if (officialSongTitle.isNullOrBlank()) {
            _state.value = AudioPlaybackState()
            onFinished?.invoke()
            return
        }

        _state.value = AudioPlaybackState(
            activeSlotKey = slotKey,
            isLoading = true,
            statusLabel = label
        )
        loadJob = scope.launch {
            val previewUrl = mediaRepository.fetchOfficialBeatlesPreview(
                songTitle = officialSongTitle,
                preferredSearchQuery = preferredSearchQuery,
                allowQuarrymen = allowQuarrymen
            )
            if (gen != playbackGeneration) return@launch
            if (previewUrl.isNullOrBlank()) {
                _state.value = AudioPlaybackState()
                onFinished?.invoke()
                return@launch
            }
            startStreamingUrl(
                gen = gen,
                url = previewUrl,
                songId = null,
                slotKey = slotKey,
                label = label,
                startMs = startMs,
                maxDurationMs = maxDurationMs,
                fadeOutMs = fadeOutMs,
                onFinished = onFinished
            )
        }
    }

    /**
     * Toggles a 30-second official Beatles song preview in the Duel Arena.
     */
    fun toggleSongPreview(songId: String, previewUrl: String?, songTitle: String) {
        val current = _state.value
        if (current.activeSongId == songId && (current.isPlaying || current.isLoading)) {
            stopAll()
            return
        }
        if (previewUrl.isNullOrBlank()) {
            stopAll()
            return
        }
        val gen = ++playbackGeneration
        stopInternal(resetState = false)
        _state.value = AudioPlaybackState(
            activeSongId = songId,
            isLoading = true,
            statusLabel = songTitle
        )
        startStreamingUrl(
            gen = gen,
            url = previewUrl,
            songId = songId,
            slotKey = null,
            label = songTitle,
            startMs = 0L,
            maxDurationMs = 30_000L,
            fadeOutMs = 1_500L,
            onFinished = null
        )
    }

    fun stopAll() {
        playbackGeneration++
        stopInternal(resetState = true)
    }

    fun release() {
        stopAll()
    }

    private fun stopInternal(resetState: Boolean) {
        loadJob?.cancel()
        loadJob = null
        monitorJob?.cancel()
        monitorJob = null
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.reset()
                mp.release()
            }
        } catch (e: Exception) {
            Log.w("AudioCoordinator", "Error releasing MediaPlayer: ${e.message}")
        } finally {
            mediaPlayer = null
        }
        if (resetState) {
            _state.value = AudioPlaybackState()
        }
    }

    private fun startRawResource(
        gen: Long,
        rawId: Int,
        slotKey: String,
        label: String,
        startMs: Long,
        maxDurationMs: Long,
        fadeOutMs: Long,
        onFinished: (() -> Unit)?
    ) {
        loadJob = scope.launch {
            try {
                val player = withContext(Dispatchers.IO) {
                    val afd = appContext.resources.openRawResourceFd(rawId)
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        prepare()
                    }
                }
                if (gen != playbackGeneration) {
                    player.release()
                    return@launch
                }
                attachAndPlay(player, gen, null, slotKey, label, startMs, maxDurationMs, fadeOutMs, onFinished)
            } catch (e: Exception) {
                Log.w("AudioCoordinator", "Failed to play raw slot $slotKey: ${e.message}")
                if (gen == playbackGeneration) {
                    _state.value = AudioPlaybackState()
                    onFinished?.invoke()
                }
            }
        }
    }

    private fun startStreamingUrl(
        gen: Long,
        url: String,
        songId: String?,
        slotKey: String?,
        label: String,
        startMs: Long,
        maxDurationMs: Long,
        fadeOutMs: Long,
        onFinished: (() -> Unit)?
    ) {
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { mp ->
                    if (gen != playbackGeneration) {
                        mp.release()
                        return@setOnPreparedListener
                    }
                    attachAndPlay(mp, gen, songId, slotKey, label, startMs, maxDurationMs, fadeOutMs, onFinished)
                }
                setOnCompletionListener {
                    if (gen == playbackGeneration) {
                        stopInternal(resetState = true)
                        onFinished?.invoke()
                    }
                }
                setOnErrorListener { mp, _, _ ->
                    try {
                        mp.release()
                    } catch (_: Exception) {
                    }
                    if (gen == playbackGeneration) {
                        mediaPlayer = null
                        _state.value = AudioPlaybackState()
                        onFinished?.invoke()
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w("AudioCoordinator", "Failed to stream preview: ${e.message}")
            if (gen == playbackGeneration) {
                _state.value = AudioPlaybackState()
                onFinished?.invoke()
            }
        }
    }

    private fun attachAndPlay(
        player: MediaPlayer,
        gen: Long,
        songId: String?,
        slotKey: String?,
        label: String,
        startMs: Long,
        maxDurationMs: Long,
        fadeOutMs: Long,
        onFinished: (() -> Unit)?
    ) {
        mediaPlayer = player
        player.setVolume(1.0f, 1.0f)

        val totalDurationMs = player.duration.takeIf { it > 500 }?.toLong()
        val appliedStartMs = if (startMs > 0L && totalDurationMs != null && totalDurationMs > startMs + 1_500L) {
            try {
                player.seekTo(startMs.toInt())
                startMs
            } catch (_: Exception) {
                0L
            }
        } else {
            0L
        }

        player.start()
        val remainingTrackMs = if (totalDurationMs != null) {
            (totalDurationMs - appliedStartMs).coerceAtLeast(1_000L)
        } else {
            maxDurationMs
        }
        val effectiveDuration = minOf(maxDurationMs, remainingTrackMs)
        val fadeStartMs = (effectiveDuration - fadeOutMs).coerceAtLeast(effectiveDuration / 2)

        _state.value = AudioPlaybackState(
            activeSongId = songId,
            activeSlotKey = slotKey,
            isLoading = false,
            isPlaying = true,
            progress = 0f,
            statusLabel = label
        )

        monitorJob?.cancel()
        monitorJob = scope.launch {
            val startTime = System.currentTimeMillis()
            while (isActive && gen == playbackGeneration) {
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= effectiveDuration) {
                    stopInternal(resetState = true)
                    onFinished?.invoke()
                    break
                }
                val progress = (elapsed.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
                if (elapsed >= fadeStartMs && fadeOutMs > 0L) {
                    val fadeElapsed = (elapsed - fadeStartMs).toFloat()
                    val vol = (1f - (fadeElapsed / fadeOutMs.toFloat())).coerceIn(0f, 1f)
                    try {
                        mediaPlayer?.setVolume(vol, vol)
                    } catch (_: Exception) {
                    }
                }
                _state.value = _state.value.copy(progress = progress)
                delay(100L)
            }
        }
    }
}
