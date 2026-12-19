package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiMotionRepository
import com.example.data.AiMotionSuggestion
import com.example.data.ExportLibraryRepository
import com.example.data.PlaceholderAiMotionRepository
import com.example.data.VideoTemplates
import com.example.engine.BitmapLoader
import com.example.engine.Mp4Exporter
import com.example.model.AspectRatioOption
import com.example.model.CaptionPosition
import com.example.model.ClipItem
import com.example.model.EasingStyle
import com.example.model.ExportUiState
import com.example.model.ExportedVideo
import com.example.model.FilterPreset
import com.example.model.ImageSource
import com.example.model.MotionPreset
import com.example.model.OverlayEffect
import com.example.model.TransitionType
import com.example.model.VideoProject
import com.example.model.VideoTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioNavTab {
    STUDIO, TEMPLATES, LIBRARY
}

enum class StudioToolTab {
    MOTION, STYLE, TRANSITION, TEXT, AI
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    val bitmapLoader = BitmapLoader(application)
    val libraryRepository = ExportLibraryRepository(application)
    private val exporter = Mp4Exporter(application, bitmapLoader)
    private val aiRepository: AiMotionRepository = PlaceholderAiMotionRepository()

    val aiRequiresFirebase: Boolean = aiRepository.requiresFirebaseSetup

    private val _project = MutableStateFlow(VideoTemplates.createStarterProject())
    val project: StateFlow<VideoProject> = _project.asStateFlow()

    private val _selectedClipIndex = MutableStateFlow(0)
    val selectedClipIndex: StateFlow<Int> = _selectedClipIndex.asStateFlow()

    private val _currentTab = MutableStateFlow(StudioNavTab.STUDIO)
    val currentTab: StateFlow<StudioNavTab> = _currentTab.asStateFlow()

    private val _activeToolTab = MutableStateFlow(StudioToolTab.MOTION)
    val activeToolTab: StateFlow<StudioToolTab> = _activeToolTab.asStateFlow()

    private val _isPlaying = MutableStateFlow(true)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _exportedVideos = MutableStateFlow<List<ExportedVideo>>(emptyList())
    val exportedVideos: StateFlow<List<ExportedVideo>> = _exportedVideos.asStateFlow()

    private val _aiSuggestions = MutableStateFlow<List<AiMotionSuggestion>>(emptyList())
    val aiSuggestions: StateFlow<List<AiMotionSuggestion>> = _aiSuggestions.asStateFlow()

    private val _playingVideo = MutableStateFlow<ExportedVideo?>(null)
    val playingVideo: StateFlow<ExportedVideo?> = _playingVideo.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var exportJob: Job? = null

    init {
        refreshLibrary()
        loadAiSuggestions()
    }

    fun selectNavTab(tab: StudioNavTab) {
        _currentTab.value = tab
        if (tab == StudioNavTab.LIBRARY) {
            refreshLibrary()
        }
        if (tab != StudioNavTab.STUDIO) {
            _isPlaying.value = false
        }
    }

    fun selectToolTab(tab: StudioToolTab) {
        _activeToolTab.value = tab
        if (tab == StudioToolTab.AI) {
            loadAiSuggestions()
        }
    }

    fun togglePlayback() {
        _isPlaying.update { !it }
    }

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun setPlayheadMs(ms: Long) {
        val total = _project.value.totalDurationMs.coerceAtLeast(1L)
        _playheadMs.value = ms.coerceIn(0L, total)
    }

    fun selectClip(index: Int) {
        val clips = _project.value.clips
        if (index in clips.indices) {
            _selectedClipIndex.value = index
            _playheadMs.value = _project.value.clipStartMs(index)
        }
    }

    fun addPhotosFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newClips = uris.mapIndexed { idx, uri ->
            val fallbackLabel = "Foto ${_project.value.clips.size + idx + 1}"
            val presetCycle = MotionPreset.entries
            val motion = presetCycle[(_project.value.clips.size + idx) % presetCycle.size]
            ClipItem(
                source = ImageSource.UriSource(uri.toString(), fallbackLabel),
                durationSec = 3.2f,
                motionPreset = motion,
                transitionOut = TransitionType.CROSSFADE
            )
        }
        _project.update { current ->
            current.copy(clips = current.clips + newClips)
        }
        val firstNewIdx = (_project.value.clips.size - newClips.size).coerceAtLeast(0)
        _selectedClipIndex.value = firstNewIdx
        _playheadMs.value = _project.value.clipStartMs(firstNewIdx)
        _isPlaying.value = true
        _snackbarMessage.value = "${newClips.size} foto ditambahkan ke Studio."
        loadAiSuggestions()
    }

    fun clearToOnlyPickedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val newClips = uris.mapIndexed { idx, uri ->
            val motion = MotionPreset.entries[idx % MotionPreset.entries.size]
            ClipItem(
                source = ImageSource.UriSource(uri.toString(), "Foto ${idx + 1}"),
                durationSec = 3.4f,
                motionPreset = motion,
                transitionOut = TransitionType.CROSSFADE
            )
        }
        _project.update { it.copy(clips = newClips) }
        _selectedClipIndex.value = 0
        _playheadMs.value = 0L
        _isPlaying.value = true
        loadAiSuggestions()
    }

    fun moveSelectedClip(delta: Int) {
        val currentIdx = _selectedClipIndex.value
        val clips = _project.value.clips.toMutableList()
        val targetIdx = currentIdx + delta
        if (currentIdx !in clips.indices || targetIdx !in clips.indices) return
        val item = clips.removeAt(currentIdx)
        clips.add(targetIdx, item)
        _project.update { it.copy(clips = clips) }
        _selectedClipIndex.value = targetIdx
        _playheadMs.value = _project.value.clipStartMs(targetIdx)
    }

    fun duplicateSelectedClip() {
        val currentIdx = _selectedClipIndex.value
        val clips = _project.value.clips.toMutableList()
        val source = clips.getOrNull(currentIdx) ?: return
        val copy = source.copy(id = java.util.UUID.randomUUID().toString())
        clips.add(currentIdx + 1, copy)
        _project.update { it.copy(clips = clips) }
        _selectedClipIndex.value = currentIdx + 1
    }

    fun removeClip(index: Int) {
        val clips = _project.value.clips.toMutableList()
        if (clips.size <= 1) {
            _snackbarMessage.value = "Minimal harus ada 1 foto di timeline."
            return
        }
        if (index !in clips.indices) return
        clips.removeAt(index)
        _project.update { it.copy(clips = clips) }
        _selectedClipIndex.value = index.coerceAtMost(clips.lastIndex)
        _playheadMs.value = _playheadMs.value.coerceAtMost(_project.value.totalDurationMs)
    }

    fun updateSelectedClip(transform: (ClipItem) -> ClipItem) {
        val idx = _selectedClipIndex.value
        _project.update { proj ->
            if (idx !in proj.clips.indices) proj
            else {
                val updated = proj.clips.toMutableList()
                updated[idx] = transform(updated[idx])
                proj.copy(clips = updated)
            }
        }
    }

    fun applyTransitionToAll(transition: TransitionType) {
        _project.update { proj ->
            proj.copy(clips = proj.clips.map { it.copy(transitionOut = transition) })
        }
        _snackbarMessage.value = "Transisi ${transition.label} diterapkan ke semua klip."
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        _project.update { it.copy(aspectRatio = ratio) }
    }

    fun cycleAspectRatio() {
        val options = AspectRatioOption.entries
        val next = options[(_project.value.aspectRatio.ordinal + 1) % options.size]
        setAspectRatio(next)
    }

    fun setFilter(filter: FilterPreset) {
        _project.update { it.copy(filter = filter) }
    }

    fun setOverlay(overlay: OverlayEffect) {
        _project.update { it.copy(overlay = overlay) }
    }

    fun setTransitionDuration(seconds: Float) {
        _project.update { it.copy(transitionDurationSec = seconds.coerceIn(0.25f, 1.3f)) }
    }

    fun setCaptionPosition(position: CaptionPosition) {
        _project.update { it.copy(captionPosition = position) }
    }

    fun applyTemplate(template: VideoTemplate) {
        _project.update { proj ->
            val updatedClips = proj.clips.mapIndexed { idx, clip ->
                val motion = template.motionSequence[idx % template.motionSequence.size]
                val caption = if (clip.captionText.isBlank()) {
                    template.sampleCaptions.getOrNull(idx).orEmpty()
                } else clip.captionText
                clip.copy(
                    motionPreset = motion,
                    easing = template.easing,
                    durationSec = template.defaultDurationSec,
                    transitionOut = template.transition,
                    captionText = caption
                )
            }
            proj.copy(
                title = template.title,
                aspectRatio = template.aspectRatio,
                filter = template.filter,
                overlay = template.overlay,
                transitionDurationSec = template.transitionDurationSec,
                clips = updatedClips
            )
        }
        _playheadMs.value = 0L
        _isPlaying.value = true
        _currentTab.value = StudioNavTab.STUDIO
        _snackbarMessage.value = "Templat \"${template.title}\" diterapkan."
    }

    fun applyAiSuggestion(suggestion: AiMotionSuggestion) {
        updateSelectedClip { clip ->
            clip.copy(
                motionPreset = suggestion.motionPreset,
                easing = suggestion.easing,
                transitionOut = suggestion.transition,
                durationSec = suggestion.recommendedDurationSec,
                captionText = suggestion.suggestedCaption
            )
        }
        _project.update { proj ->
            proj.copy(
                filter = suggestion.filter,
                overlay = suggestion.overlay
            )
        }
        _playheadMs.value = _project.value.clipStartMs(_selectedClipIndex.value)
        _isPlaying.value = true
        _snackbarMessage.value = "Saran contoh diterapkan ke klip aktif."
    }

    private fun loadAiSuggestions() {
        viewModelScope.launch {
            val clips = _project.value.clips
            val activeLabel = clips.getOrNull(_selectedClipIndex.value)?.source?.displayLabel.orEmpty()
            _aiSuggestions.value = aiRepository.suggestDirections(clips.size, activeLabel)
        }
    }

    fun startExport() {
        if (_exportState.value is ExportUiState.Rendering) return
        val projSnapshot = _project.value
        if (projSnapshot.clips.isEmpty()) {
            _snackbarMessage.value = "Tambahkan foto terlebih dahulu."
            return
        }
        _isPlaying.value = false
        exportJob = viewModelScope.launch {
            _exportState.value = ExportUiState.Rendering(0f, 0, 1)
            try {
                val result = exporter.export(projSnapshot) { progress, frame, total ->
                    _exportState.value = ExportUiState.Rendering(progress, frame, total)
                }
                _exportState.value = ExportUiState.Success(result)
                refreshLibrary()
            } catch (e: CancellationException) {
                _exportState.value = ExportUiState.Idle
                _snackbarMessage.value = "Ekspor dibatalkan."
                throw e
            } catch (e: Throwable) {
                _exportState.value = ExportUiState.Error(
                    e.localizedMessage ?: "Perangkat tidak dapat mengekspor video saat ini."
                )
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun dismissExportDialog() {
        if (_exportState.value !is ExportUiState.Rendering) {
            _exportState.value = ExportUiState.Idle
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _exportedVideos.value = libraryRepository.loadVideos()
        }
    }

    fun openVideoPlayer(video: ExportedVideo) {
        _isPlaying.value = false
        _playingVideo.value = video
    }

    fun closeVideoPlayer() {
        _playingVideo.value = null
    }

    fun deleteVideo(video: ExportedVideo) {
        if (libraryRepository.deleteVideo(video)) {
            _exportedVideos.update { list -> list.filterNot { it.id == video.id } }
            _snackbarMessage.value = "Video dihapus dari Koleksi."
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }
}
