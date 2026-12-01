package com.improvement.bodyapp.feature.workouts.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.improvement.bodyapp.core.designsystem.EmptyStatePanel
import com.improvement.bodyapp.data.guides.ExerciseGuide
import com.improvement.bodyapp.data.guides.ExerciseGuideCatalog
import com.improvement.bodyapp.data.guides.FormVideo
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.components.BodyHeaderIconButton
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.components.BodySegmentedControl
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens
import com.improvement.bodyapp.ui.theme.fitnessColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Stateless Material 3 bottom sheet displaying exercise form guidance, offline 2-frame
 * illustrations (with female-photo fallback to 2-frame assets), and an embedded YouTube player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseGuideSheet(
    exerciseName: String,
    muscleGroup: String? = null,
    targetReps: String? = null,
    restSeconds: Int? = null,
    guide: ExerciseGuide?,
    useFemaleMode: Boolean = false,
    onOpenExternalUrl: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier
    ) {
        ExerciseGuideSheetContent(
            exerciseName = exerciseName,
            muscleGroup = muscleGroup,
            targetReps = targetReps,
            restSeconds = restSeconds,
            guide = guide,
            useFemaleMode = useFemaleMode,
            onOpenExternalUrl = onOpenExternalUrl,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@VisibleForTesting
@Composable
fun ExerciseGuideSheetContent(
    exerciseName: String,
    muscleGroup: String? = null,
    targetReps: String? = null,
    restSeconds: Int? = null,
    guide: ExerciseGuide?,
    useFemaleMode: Boolean = false,
    onOpenExternalUrl: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fitness = MaterialTheme.fitnessColors
    val displayTitle = guide?.title?.takeIf { it.isNotBlank() }
        ?: exerciseName.ifBlank { "Exercise Guide" }

    // Fix female-mode fallback bug: prefer femaleAssetPath when available, otherwise fall back to assetFolder.
    val effectiveFemaleAsset = guide?.femaleAssetPath?.takeIf { useFemaleMode && it.isNotBlank() }
    val effectiveAssetFolder = guide?.assetFolder?.takeIf { it.isNotBlank() }
    val hasOfflinePhotos = effectiveFemaleAsset != null || effectiveAssetFolder != null

    val primaryMuscles = remember(guide, muscleGroup) {
        val fromGuide = guide?.primaryMuscles.orEmpty()
        if (fromGuide.isNotEmpty()) {
            fromGuide
        } else {
            listOfNotNull(muscleGroup?.trim()?.takeIf { it.isNotEmpty() })
        }
    }
    val secondaryMuscles = guide?.secondaryMuscles.orEmpty()
    val video = guide?.video
    val externalYoutubeUrl = remember(video, displayTitle) {
        if (video != null) {
            ExerciseGuideCatalog.youtubeWatchUrl(video.youtubeId)
        } else {
            ExerciseGuideCatalog.youtubeSearchUrl(displayTitle)
        }
    }

    var selectedMediaTab by remember(displayTitle, hasOfflinePhotos) {
        mutableIntStateOf(if (hasOfflinePhotos) 0 else 1)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Sticky header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                BodyHeaderIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close guide",
                    onClick = onDismiss
                )
            }

            if (
                !targetReps.isNullOrBlank() ||
                (restSeconds != null && restSeconds > 0) ||
                primaryMuscles.isNotEmpty() ||
                secondaryMuscles.isNotEmpty()
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!targetReps.isNullOrBlank()) {
                        GuideTagPill(
                            text = targetReps,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (restSeconds != null && restSeconds > 0) {
                        GuideTagPill(
                            text = "${restSeconds}s rest",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    primaryMuscles.forEach { muscle ->
                        GuideTagPill(
                            text = muscle,
                            containerColor = fitness.hitGreen.copy(alpha = 0.16f),
                            contentColor = fitness.hitGreen
                        )
                    }
                    secondaryMuscles.forEach { muscle ->
                        GuideTagPill(
                            text = muscle,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Scrollable content body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Unified media switcher
            BodySegmentedControl(
                options = listOf("2-Frame Photos", "Form Video"),
                selectedIndex = selectedMediaTab,
                onSelect = { selectedMediaTab = it }
            )

            if (selectedMediaTab == 0) {
                OfflineMediaStage(
                    femaleAssetPath = effectiveFemaleAsset,
                    assetFolder = effectiveAssetFolder,
                    exerciseTitle = displayTitle,
                    onSwitchToVideo = { selectedMediaTab = 1 }
                )
            } else {
                FormVideoStage(
                    video = video,
                    exerciseTitle = displayTitle,
                    onOpenExternalUrl = onOpenExternalUrl
                )
            }

            guide?.loadNote?.takeIf { it.isNotBlank() }?.let { note ->
                TonalCalloutBlock(
                    icon = Icons.Rounded.Info,
                    iconTint = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    title = "Load Note",
                    body = note
                )
            }

            val setupText = guide?.setup?.takeIf { it.isNotBlank() }
                ?: "Set a stable base, brace your core, and align your joints before beginning your first repetition."
            val cues = guide?.cues?.takeIf { it.isNotEmpty() } ?: DEFAULT_CUSTOM_CUES

            GuideSetupAndCuesSection(
                setup = setupText,
                cues = cues
            )

            val watchOutText = guide?.watchOut?.takeIf { it.isNotBlank() }
                ?: "Avoid rushing the eccentric phase or using torso momentum to lift heavier weight."
            TonalCalloutBlock(
                icon = Icons.Rounded.WarningAmber,
                iconTint = fitness.partialAmber,
                containerColor = fitness.partialAmber.copy(alpha = 0.14f),
                title = "Don't do this",
                body = watchOutText
            )

            val swapText = guide?.swap?.takeIf { it.isNotBlank() }
                ?: "Use a cable, machine, or bodyweight regression that trains the same movement pattern smoothly."
            TonalCalloutBlock(
                icon = Icons.Rounded.SwapHoriz,
                iconTint = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                title = "Alternative / Swap",
                body = swapText
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // Sticky footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BodySecondaryTonalButton(
                onClick = { onOpenExternalUrl(externalYoutubeUrl) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "YouTube",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BodyPrimaryButton(
                onClick = onDismiss,
                modifier = Modifier.weight(1.2f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(BodyTokens.ButtonIconSize)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Got It",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OfflineMediaStage(
    femaleAssetPath: String?,
    assetFolder: String?,
    exerciseTitle: String,
    onSwitchToVideo: () -> Unit
) {
    when {
        femaleAssetPath != null -> {
            FemalePhotoStage(
                assetPath = femaleAssetPath,
                fallbackAssetFolder = assetFolder,
                exerciseTitle = exerciseTitle,
                onSwitchToVideo = onSwitchToVideo
            )
        }
        assetFolder != null -> {
            TwoFramePhotoStage(
                assetFolder = assetFolder,
                exerciseTitle = exerciseTitle,
                onSwitchToVideo = onSwitchToVideo
            )
        }
        else -> {
            EmptyStatePanel(
                icon = Icons.Rounded.FitnessCenter,
                title = "No offline photos yet",
                subtitle = "Switch to Form Video to watch a proper-form tutorial for $exerciseTitle.",
                actionLabel = "Open Form Video",
                onAction = onSwitchToVideo
            )
        }
    }
}

@Composable
private fun FemalePhotoStage(
    assetPath: String,
    fallbackAssetFolder: String?,
    exerciseTitle: String,
    onSwitchToVideo: () -> Unit
) {
    val context = LocalContext.current
    val bitmapState by produceState<AssetLoadState<Bitmap>>(
        initialValue = AssetLoadState.Loading,
        key1 = assetPath
    ) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(assetPath).use { input ->
                    BitmapFactory.decodeStream(input)
                }
            }.getOrNull()
        }
        value = if (loaded != null) AssetLoadState.Loaded(loaded) else AssetLoadState.Missing
    }

    when (val state = bitmapState) {
        AssetLoadState.Loading -> {
            MediaLoadingPlaceholder()
        }
        is AssetLoadState.Loaded -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color.White)
                ) {
                    Image(
                        bitmap = state.value.asImageBitmap(),
                        contentDescription = "$exerciseTitle form demonstration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = "FORM GUIDE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        AssetLoadState.Missing -> {
            if (fallbackAssetFolder != null) {
                TwoFramePhotoStage(
                    assetFolder = fallbackAssetFolder,
                    exerciseTitle = exerciseTitle,
                    onSwitchToVideo = onSwitchToVideo
                )
            } else {
                EmptyStatePanel(
                    icon = Icons.Rounded.FitnessCenter,
                    title = "Preview unavailable",
                    subtitle = "Switch to Form Video to view tutorials for $exerciseTitle.",
                    actionLabel = "Open Form Video",
                    onAction = onSwitchToVideo
                )
            }
        }
    }
}

@Composable
private fun TwoFramePhotoStage(
    assetFolder: String,
    exerciseTitle: String,
    onSwitchToVideo: () -> Unit
) {
    val context = LocalContext.current
    val framesState by produceState<AssetLoadState<List<Bitmap>>>(
        initialValue = AssetLoadState.Loading,
        key1 = assetFolder
    ) {
        val loaded = withContext(Dispatchers.IO) {
            listOf("0.jpg", "1.jpg").mapNotNull { file ->
                runCatching {
                    context.assets.open("exercises/$assetFolder/$file").use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }.getOrNull()
            }
        }
        value = if (loaded.isNotEmpty()) AssetLoadState.Loaded(loaded) else AssetLoadState.Missing
    }

    var currentFrame by remember(assetFolder) { mutableIntStateOf(0) }
    var isPlaying by remember(assetFolder) { mutableStateOf(true) }

    val loadedFrames = (framesState as? AssetLoadState.Loaded)?.value.orEmpty()

    LaunchedEffect(assetFolder, isPlaying, loadedFrames.size) {
        if (!isPlaying || loadedFrames.size < 2) return@LaunchedEffect
        while (true) {
            delay(1100L)
            currentFrame = if (currentFrame == 0) 1 else 0
        }
    }

    when (framesState) {
        AssetLoadState.Loading -> MediaLoadingPlaceholder()
        AssetLoadState.Missing -> {
            EmptyStatePanel(
                icon = Icons.Rounded.FitnessCenter,
                title = "Offline photos unavailable",
                subtitle = "Switch to Form Video to watch demonstrations for $exerciseTitle.",
                actionLabel = "Open Form Video",
                onAction = onSwitchToVideo
            )
        }
        is AssetLoadState.Loaded -> {
            val activeBitmap = loadedFrames.getOrNull(currentFrame) ?: loadedFrames.first()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(Color.White)
                    ) {
                        Image(
                            bitmap = activeBitmap.asImageBitmap(),
                            contentDescription = "$exerciseTitle form position",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = if (currentFrame == 0) "START" else "FINISH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Offline 2-frame form loop",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (loadedFrames.size >= 2) {
                            BodySecondaryTonalButton(
                                onClick = { isPlaying = !isPlaying },
                                pillShape = true
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPlaying) "Pause" else "Play",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormVideoStage(
    video: FormVideo?,
    exerciseTitle: String,
    onOpenExternalUrl: (String) -> Unit
) {
    if (video == null) {
        EmptyStatePanel(
            icon = Icons.Rounded.OndemandVideo,
            title = "Search Form Tutorials",
            subtitle = "Watch curated proper-form tutorials for $exerciseTitle on YouTube.",
            actionLabel = "Search YouTube",
            onAction = { onOpenExternalUrl(ExerciseGuideCatalog.youtubeSearchUrl(exerciseTitle)) }
        )
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EmbeddedYouTubePlayer(
                videoId = video.youtubeId,
                exerciseName = exerciseTitle,
                onOpenExternal = {
                    onOpenExternalUrl(ExerciseGuideCatalog.youtubeWatchUrl(video.youtubeId))
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = video.channel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { onOpenExternalUrl(ExerciseGuideCatalog.youtubeSearchUrl(exerciseTitle)) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Find Another Tutorial")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubePlayer(
    videoId: String,
    exerciseName: String,
    onOpenExternal: () -> Unit
) {
    val context = LocalContext.current
    var isLoading by remember(videoId) { mutableStateOf(true) }
    var loadFailed by remember(videoId) { mutableStateOf(false) }

    val webView = remember(videoId) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        loadFailed = true
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    val host = uri.host.orEmpty()
                    val path = uri.path.orEmpty()
                    if (host.contains("youtube.com") && path.startsWith("/watch")) {
                        onOpenExternal()
                        return true
                    }
                    return false
                }
            }
            loadDataWithBaseURL(
                ExerciseGuideCatalog.YOUTUBE_EMBED_BASE_URL,
                ExerciseGuideCatalog.youtubeEmbedHtml(videoId, exerciseName),
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.onPause()
            webView.destroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )

        if (isLoading && !loadFailed) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(30.dp),
                strokeWidth = 2.5.dp
            )
        }

        if (loadFailed) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Video player couldn't load here",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                BodySecondaryTonalButton(onClick = onOpenExternal) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch in YouTube")
                }
            }
        }
    }
}

@Composable
private fun MediaLoadingPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(BodyTokens.TonalCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp),
            strokeWidth = 2.5.dp
        )
    }
}

@Composable
private fun TonalCalloutBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    containerColor: Color,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.TonalCornerRadius),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GuideSetupAndCuesSection(
    setup: String,
    cues: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Set-up",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = setup,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "How to perform it",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        cues.forEachIndexed { idx, cue ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = cue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GuideTagPill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private sealed interface AssetLoadState<out T> {
    data object Loading : AssetLoadState<Nothing>
    data class Loaded<T>(val value: T) : AssetLoadState<T>
    data object Missing : AssetLoadState<Nothing>
}

private val DEFAULT_CUSTOM_CUES = listOf(
    "Control the lowering phase for 2 seconds through a comfortable, full range of motion.",
    "Pause briefly in the stretched position without bouncing.",
    "Drive smoothly through the working muscle and exhale on exertion.",
    "Stop 1–2 reps before form breaks down."
)

private val PREVIEW_SAMPLE_GUIDE = ExerciseGuide(
    id = "Incline_Dumbbell_Press",
    title = "Incline Dumbbell Press",
    assetFolder = null,
    femaleAssetPath = null,
    video = FormVideo(
        youtubeId = "SN8iSy0mdFw",
        title = "Incline Dumbbell Press — Proper Form, Setup & Technique",
        channel = "Utsav Kotecha"
    ),
    primaryMuscles = listOf("Upper Chest"),
    secondaryMuscles = listOf("Shoulders", "Triceps"),
    loadNote = "One dumbbell in each hand. Enter the weight of a single dumbbell.",
    setup = "Set the bench to about 30 degrees. Sit back with the bells on your thighs, then kick them up one at a time.",
    cues = listOf(
        "Start with the dumbbells just outside the upper chest and elbows stacked under wrists.",
        "Press up and slightly back so the bells finish above your collarbone.",
        "Keep shoulder blades pinned down and back throughout the set."
    ),
    watchOut = "Setting the bench past 45 degrees shifts tension away from the upper chest onto the front delts.",
    swap = "Low-to-high dumbbell fly or flat dumbbell press."
)

@Preview(name = "ExerciseGuideSheet Light", showBackground = true)
@Composable
private fun ExerciseGuideSheetLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Surface {
            ExerciseGuideSheetContent(
                exerciseName = "Incline Dumbbell Press",
                muscleGroup = "Chest",
                targetReps = "3 × 8-12",
                restSeconds = 90,
                guide = PREVIEW_SAMPLE_GUIDE,
                useFemaleMode = true,
                onOpenExternalUrl = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "ExerciseGuideSheet Dark", showBackground = true)
@Composable
private fun ExerciseGuideSheetDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Surface {
            ExerciseGuideSheetContent(
                exerciseName = "Cable Cross-Over",
                muscleGroup = "Chest",
                targetReps = "3 × 12-15",
                restSeconds = 60,
                guide = null,
                useFemaleMode = false,
                onOpenExternalUrl = {},
                onDismiss = {}
            )
        }
    }
}
