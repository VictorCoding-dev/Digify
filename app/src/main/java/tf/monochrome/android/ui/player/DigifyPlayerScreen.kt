package tf.monochrome.android.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import tf.monochrome.android.domain.model.NowPlayingViewMode
import tf.monochrome.android.domain.model.RepeatMode

/**
 * Player minimalista do Digify: capa de ponta a ponta que se dissolve na cor do
 * álbum, título centralizado, barra com marcador e três blocos de transporte.
 */
@Composable
fun DigifyPlayerScreen(
    state: MainPlayerUiState,
    positionState: State<Long>,
    durationState: State<Long>,
    isFullscreen: Boolean,
    lyricsMode: Boolean,
    formatTime: (Long) -> String,
    onToggleLike: () -> Unit,
    onSeekCommit: (Float) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLyrics: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onQueue: () -> Unit,
    onEq: () -> Unit,
    topBar: @Composable () -> Unit,
    hero: @Composable (Modifier) -> Unit,
) {
    val ground = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = state.albumColors.vibrant
    val tinted = lerp(ground, state.albumColors.dominant, 0.45f)

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(0f to tinted, 0.6f to tinted, 1f to ground)),
    ) {
        if (isFullscreen) {
            hero(Modifier.fillMaxSize())
            return@BoxWithConstraints
        }
        val landscape = maxWidth > maxHeight
        val artHeight = maxHeight * 0.57f
        val useHero = lyricsMode || state.visualizerActive || state.track?.coverUrl == null

        val controls: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallAction(
                        Icons.Rounded.Lyrics, "Letra",
                        if (state.viewMode == NowPlayingViewMode.LYRICS) accent else ink, onLyrics,
                    )
                    AnimatedContent(
                        targetState = state.track,
                        contentKey = { it?.id },
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(120)) },
                        modifier = Modifier.weight(1f),
                        label = "titulo",
                    ) { track ->
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                track?.title.orEmpty(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ink,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                track?.displayArtist.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ink.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    SmallAction(
                        if (state.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        "Favoritar",
                        if (state.isLiked) accent else ink,
                        onToggleLike,
                    )
                }

                DigifyProgress(
                    positionState, durationState, accent, ink,
                    info = state.audioQuality ?: state.qualityBadge.orEmpty(),
                    live = state.isLiveStream,
                    formatTime = formatTime,
                    onSeekCommit = onSeekCommit,
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SmallAction(Icons.Rounded.Shuffle, "Aleatório", if (state.shuffleEnabled) accent else ink.copy(alpha = 0.55f), onShuffle)
                    SmallAction(Icons.Rounded.Tune, "Equalizador", ink.copy(alpha = 0.55f), onEq)
                    SmallAction(
                        if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        "Repetir",
                        if (state.repeatMode == RepeatMode.OFF) ink.copy(alpha = 0.55f) else accent,
                        onRepeat,
                    )
                    SmallAction(Icons.Rounded.QueueMusic, "Fila", ink.copy(alpha = 0.55f), onQueue)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Block(Icons.Rounded.FastRewind, "Anterior", ink, Modifier.weight(1f), onPrevious)
                    Block(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (state.isPlaying) "Pausar" else "Tocar",
                        ink, Modifier.weight(1f), onPlayPause,
                    )
                    Block(Icons.Rounded.FastForward, "Próxima", ink, Modifier.weight(1f), onNext)
                }
            }
        }

        val art: @Composable (Modifier) -> Unit = { modifier ->
            if (useHero) {
                Box(modifier.statusBarsPadding().padding(top = 56.dp, bottom = 44.dp), Alignment.Center) {
                    hero(Modifier.fillMaxSize())
                }
            } else {
                SwipeCover(state.track?.id, state.track?.coverUrl, tinted, ground, modifier, onPrevious, onNext)
            }
        }

        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                art(Modifier.weight(1f).fillMaxHeight())
                controls(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().padding(top = 48.dp).navigationBarsPadding())
            }
        } else {
            art(Modifier.fillMaxWidth().height(artHeight))
            controls(Modifier.fillMaxSize().padding(top = artHeight - 36.dp).navigationBarsPadding())
        }

        Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp)) { topBar() }
    }
}

/** Arrastar a capa para os lados troca de faixa. */
@Composable
private fun SwipeCover(
    trackId: Long?,
    coverUrl: String?,
    fade: Color,
    ground: Color,
    modifier: Modifier,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    var drag by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val offset by animateFloatAsState(
        targetValue = if (dragging) drag else 0f,
        animationSpec = if (dragging) tween(0) else spring(dampingRatio = 0.75f),
        label = "arraste",
    )
    val previous by rememberUpdatedState(onPrevious)
    val next by rememberUpdatedState(onNext)
    Box(
        modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f; dragging = true },
                onDragEnd = {
                    if (drag < -size.width * 0.22f) next() else if (drag > size.width * 0.22f) previous()
                    dragging = false
                },
                onDragCancel = { dragging = false },
            ) { _, amount -> drag += amount }
        },
    ) {
        AnimatedContent(
            targetState = trackId to coverUrl,
            transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(280)) },
            modifier = Modifier.fillMaxSize().graphicsLayer { translationX = offset * 0.6f },
            label = "capa",
        ) { (_, url) ->
            AsyncImage(model = url, contentDescription = "Capa", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to ground.copy(alpha = 0.55f),
                    0.22f to Color.Transparent,
                    0.62f to Color.Transparent,
                    1f to fade,
                ),
            ),
        )
    }
}

@Composable
private fun DigifyProgress(
    positionState: State<Long>,
    durationState: State<Long>,
    accent: Color,
    ink: Color,
    info: String,
    live: Boolean,
    formatTime: (Long) -> String,
    onSeekCommit: (Float) -> Unit,
) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val commit by rememberUpdatedState(onSeekCommit)
    val isLive by rememberUpdatedState(live)
    val elapsed by remember { derivedStateOf { formatTime(positionState.value) } }
    val total by remember { derivedStateOf { formatTime(durationState.value) } }

    Column(Modifier.padding(horizontal = 4.dp)) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(Unit) {
                    detectTapGestures { if (!isLive) commit((it.x / size.width).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { if (!isLive) scrub = (it.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { scrub?.let { commit(it) }; scrub = null },
                        onDragCancel = { scrub = null },
                    ) { change, _ -> if (!isLive) scrub = (change.position.x / size.width).coerceIn(0f, 1f) }
                },
        ) {
            val duration = durationState.value
            val fraction = scrub ?: if (duration > 0) (positionState.value.toFloat() / duration).coerceIn(0f, 1f) else 0f
            val x = size.width * fraction
            val y = size.height / 2
            val thickness = (if (scrub != null) 5.dp else 2.5.dp).toPx()
            val tick = (if (scrub != null) 13.dp else 8.dp).toPx()
            drawLine(ink.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), thickness, StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.85f), Offset(0f, y), Offset(x, y), thickness, StrokeCap.Round)
            drawLine(accent, Offset(x, y - tick), Offset(x, y + tick), 3.dp.toPx(), StrokeCap.Round)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(elapsed, style = MaterialTheme.typography.labelMedium, color = ink)
            Text(
                info,
                style = MaterialTheme.typography.labelSmall,
                color = ink.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Text(if (live) "AO VIVO" else total, style = MaterialTheme.typography.labelMedium, color = ink)
        }
    }
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(icon, contentDescription = label, tint = tint) }
}

@Composable
private fun Block(icon: ImageVector, label: String, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "toque")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(84.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ink.copy(alpha = 0.10f))
            .clickable(source, indication = null, onClick = onClick),
        Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = ink, modifier = Modifier.width(32.dp).height(32.dp))
    }
}
