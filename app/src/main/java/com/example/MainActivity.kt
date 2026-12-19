package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.StudioNavTab
import com.example.ui.StudioViewModel
import com.example.ui.components.ExportStatusDialog
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.KineFrameTheme

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KineFrameTheme {
                KineFrameApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun KineFrameApp(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val project by viewModel.project.collectAsStateWithLifecycle()
    val selectedClipIndex by viewModel.selectedClipIndex.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val activeToolTab by viewModel.activeToolTab.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val exportedVideos by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val aiSuggestions by viewModel.aiSuggestions.collectAsStateWithLifecycle()
    val playingVideo by viewModel.playingVideo.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            // Try persisting read permissions gracefully when available
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {
                }
            }
            viewModel.addPhotosFromUris(uris)
        }
    }

    val openPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val shareVideo: (com.example.model.ExportedVideo) -> Unit = { video ->
        val intent = viewModel.libraryRepository.buildShareIntent(video)
        if (intent != null) {
            context.startActivity(Intent.createChooser(intent, "Bagikan Video MP4"))
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Back button returns from Templates / Library back to Studio
    BackHandler(enabled = currentTab != StudioNavTab.STUDIO) {
        viewModel.selectNavTab(StudioNavTab.STUDIO)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentTab == StudioNavTab.STUDIO,
                            onClick = { viewModel.selectNavTab(StudioNavTab.STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.STUDIO) {
                                        Icons.Rounded.MovieCreation
                                    } else Icons.Outlined.MovieCreation,
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_studio")
                        )
                        NavigationBarItem(
                            selected = currentTab == StudioNavTab.TEMPLATES,
                            onClick = { viewModel.selectNavTab(StudioNavTab.TEMPLATES) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.TEMPLATES) {
                                        Icons.Rounded.AutoAwesomeMosaic
                                    } else Icons.Outlined.AutoAwesomeMosaic,
                                    contentDescription = stringResource(R.string.nav_templates)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_templates)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_templates")
                        )
                        NavigationBarItem(
                            selected = currentTab == StudioNavTab.LIBRARY,
                            onClick = { viewModel.selectNavTab(StudioNavTab.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.LIBRARY) {
                                        Icons.Rounded.VideoLibrary
                                    } else Icons.Outlined.VideoLibrary,
                                    contentDescription = stringResource(R.string.nav_library)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_library)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_library")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NavigationRailItem(
                            selected = currentTab == StudioNavTab.STUDIO,
                            onClick = { viewModel.selectNavTab(StudioNavTab.STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.STUDIO) {
                                        Icons.Rounded.MovieCreation
                                    } else Icons.Outlined.MovieCreation,
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                        NavigationRailItem(
                            selected = currentTab == StudioNavTab.TEMPLATES,
                            onClick = { viewModel.selectNavTab(StudioNavTab.TEMPLATES) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.TEMPLATES) {
                                        Icons.Rounded.AutoAwesomeMosaic
                                    } else Icons.Outlined.AutoAwesomeMosaic,
                                    contentDescription = stringResource(R.string.nav_templates)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_templates)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                        NavigationRailItem(
                            selected = currentTab == StudioNavTab.LIBRARY,
                            onClick = { viewModel.selectNavTab(StudioNavTab.LIBRARY) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == StudioNavTab.LIBRARY) {
                                        Icons.Rounded.VideoLibrary
                                    } else Icons.Outlined.VideoLibrary,
                                    contentDescription = stringResource(R.string.nav_library)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_library)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }

                when (currentTab) {
                    StudioNavTab.STUDIO -> StudioScreen(
                        project = project,
                        selectedClipIndex = selectedClipIndex,
                        activeToolTab = activeToolTab,
                        isPlaying = isPlaying,
                        playheadMs = playheadMs,
                        bitmapLoader = viewModel.bitmapLoader,
                        aiSuggestions = aiSuggestions,
                        aiRequiresFirebase = viewModel.aiRequiresFirebase,
                        onCycleAspectRatio = viewModel::cycleAspectRatio,
                        onExportClick = viewModel::startExport,
                        onPlayheadChange = viewModel::setPlayheadMs,
                        onTogglePlay = viewModel::togglePlayback,
                        onRestart = {
                            viewModel.setPlayheadMs(0L)
                            viewModel.setPlaying(true)
                        },
                        onSelectClip = viewModel::selectClip,
                        onAddPhotos = openPhotoPicker,
                        onMoveClipLeft = { viewModel.moveSelectedClip(-1) },
                        onMoveClipRight = { viewModel.moveSelectedClip(1) },
                        onDuplicateClip = viewModel::duplicateSelectedClip,
                        onRemoveClip = { viewModel.removeClip(selectedClipIndex) },
                        onSelectToolTab = viewModel::selectToolTab,
                        onMotionPresetSelected = { preset ->
                            viewModel.updateSelectedClip { it.copy(motionPreset = preset) }
                            viewModel.setPlaying(true)
                        },
                        onDurationChange = { sec ->
                            viewModel.updateSelectedClip { it.copy(durationSec = sec) }
                        },
                        onMotionStrengthChange = { str ->
                            viewModel.updateSelectedClip { it.copy(motionStrength = str) }
                        },
                        onEasingChange = { style ->
                            viewModel.updateSelectedClip { it.copy(easing = style) }
                        },
                        onFilterChange = viewModel::setFilter,
                        onOverlayChange = viewModel::setOverlay,
                        onTransitionChange = { trans ->
                            viewModel.updateSelectedClip { it.copy(transitionOut = trans) }
                        },
                        onTransitionDurationChange = viewModel::setTransitionDuration,
                        onApplyTransitionToAll = viewModel::applyTransitionToAll,
                        onCaptionChange = { text ->
                            viewModel.updateSelectedClip { it.copy(captionText = text) }
                        },
                        onCaptionPositionChange = viewModel::setCaptionPosition,
                        onApplyAiSuggestion = viewModel::applyAiSuggestion,
                        modifier = Modifier.weight(1f)
                    )

                    StudioNavTab.TEMPLATES -> TemplatesScreen(
                        onUseTemplate = viewModel::applyTemplate,
                        modifier = Modifier.weight(1f)
                    )

                    StudioNavTab.LIBRARY -> LibraryScreen(
                        videos = exportedVideos,
                        libraryRepository = viewModel.libraryRepository,
                        onPlay = viewModel::openVideoPlayer,
                        onShare = shareVideo,
                        onDelete = viewModel::deleteVideo,
                        onGoToStudio = { viewModel.selectNavTab(StudioNavTab.STUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    ExportStatusDialog(
        state = exportState,
        onCancel = viewModel::cancelExport,
        onDismiss = viewModel::dismissExportDialog,
        onPlay = viewModel::openVideoPlayer,
        onShare = shareVideo
    )

    val activePlayerVideo = playingVideo
    if (activePlayerVideo != null) {
        VideoPlayerDialog(
            video = activePlayerVideo,
            onDismiss = viewModel::closeVideoPlayer,
            onShare = shareVideo
        )
    }
}
