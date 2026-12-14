package tf.monochrome.android.ui.eq

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import tf.monochrome.android.domain.model.EqBand
import tf.monochrome.android.domain.model.FilterType
import tf.monochrome.android.domain.model.ToneControls
import tf.monochrome.android.ui.player.PlayerViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val cards = listOf(
    Color(0xFF520000) to Color(0xFFFF4D4D),
    Color(0xFF4A2A00) to Color(0xFFFFB02E),
    Color(0xFF003305) to Color(0xFF5CF26A),
    Color(0xFF00303D) to Color(0xFF2EE6FF),
    Color(0xFF231252) to Color(0xFFA58BFF),
)
private const val MIN_Q = 0.1f
private const val MAX_Q = 10f
private const val MIN_F = 20f
private const val MAX_F = 20000f
private const val MAX_DB = 24f

/** Equalizador no estilo Digify. "Avançado" abre a tela original (predefinições, importação). */
@Composable
fun DigifyEqScreen(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    viewModel: ParametricEqViewModel = hiltViewModel(),
) {
    var advanced by rememberSaveable { mutableStateOf(false) }
    if (advanced) {
        BackHandler { advanced = false }
        ParametricEqScreen(navController = navController)
        return
    }
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    val bands by viewModel.currentBands.collectAsStateWithLifecycle()
    val preamp by viewModel.currentPreamp.collectAsStateWithLifecycle()
    val tone by playerViewModel.toneControls.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("‹", false) { navController.popBackStack() }
            Text("Equalizador", Modifier.weight(1f).padding(start = 12.dp), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Pill("Zerar", false) { viewModel.resetToFlat() }
        }

        Row(
            Modifier.weight(1f).fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                Modifier.width(76.dp).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(Color(0xFF101011)).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Fader(preamp, Color(0xFF12C8FF), Modifier.weight(1f)) { viewModel.setPreamp(it) }
                Spacer(Modifier.height(8.dp))
                Chip("Preamp", "%.1f".format(preamp))
            }
            bands.forEachIndexed { i, band ->
                BandCard(band, cards[i % cards.size].first) { viewModel.updateBand(it) }
            }
        }

        Spacer(Modifier.height(12.dp))
        Curve(bands, preamp, enabled)

        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Equ", enabled) { viewModel.toggle() }
            Spacer(Modifier.weight(1f))
            Pill("+ Banda", false) { viewModel.addBand() }
            Pill("Avançado", false) { advanced = true }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Tone("Grave", tone.bassGainDb) { playerViewModel.setToneControls(tone.copy(enabled = true, bassGainDb = it)) }
            Tone("Agudo", tone.trebleGainDb) { playerViewModel.setToneControls(tone.copy(enabled = true, trebleGainDb = it)) }
        }
    }
}

@Composable
private fun Pill(text: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(if (on) Color.White else Color(0xFF222226))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
    ) { Text(text, color = if (on) Color.Black else Color.White, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Chip(title: String, value: String) {
    Column(
        Modifier.width(68.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color(0xFF8E8B93), fontSize = 12.sp)
    }
}

@Composable
private fun BandCard(band: EqBand, color: Color, onChange: (EqBand) -> Unit) {
    Column(
        Modifier.width(212.dp).fillMaxHeight().clip(RoundedCornerShape(28.dp)).background(color).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Pill(
            when (band.type) {
                FilterType.PEAKING -> "Pico"
                FilterType.LOWSHELF -> "Grave"
                FilterType.HIGHSHELF -> "Agudo"
            },
            false,
        ) { onChange(band.copy(type = FilterType.entries[(band.type.ordinal + 1) % FilterType.entries.size])) }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Fader(band.gain, Color(0xFFF2FF2E), Modifier.weight(1f)) { onChange(band.copy(gain = it)) }
                Spacer(Modifier.height(8.dp))
                Chip("Gain", "%.1f".format(band.gain))
            }
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Knob(ln(band.q / MIN_Q) / ln(MAX_Q / MIN_Q), Color(0xFF1CFFA8), 92.dp) {
                    onChange(band.copy(q = MIN_Q * (MAX_Q / MIN_Q).pow(it)))
                }
                Chip("Q", "%.2f".format(band.q))
                Knob(ln(band.freq / MIN_F) / ln(MAX_F / MIN_F), Color(0xFF1479FF), 92.dp) {
                    onChange(band.copy(freq = MIN_F * (MAX_F / MIN_F).pow(it)))
                }
                Chip("Freq", if (band.freq >= 1000f) "%.1fk".format(band.freq / 1000f) else band.freq.roundToInt().toString())
            }
        }
    }
}

private fun DrawScope.glow(color: Color, from: Offset, to: Offset) {
    drawLine(color.copy(alpha = 0.12f), from, to, 13.dp.toPx(), StrokeCap.Round)
    drawLine(color.copy(alpha = 0.25f), from, to, 8.dp.toPx(), StrokeCap.Round)
    drawLine(color, from, to, 3.5.dp.toPx(), StrokeCap.Round)
}

/** Toque duplo volta a zero. */
@Composable
private fun Fader(value: Float, color: Color, modifier: Modifier, onChange: (Float) -> Unit) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    var drag by remember { mutableFloatStateOf(0f) }
    Canvas(
        modifier.width(60.dp)
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { change(0f) }) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(onDragStart = { drag = current }) { pointer, dy ->
                    pointer.consume()
                    drag = (drag - dy / (size.height - 66.dp.toPx()) * 2 * MAX_DB).coerceIn(-MAX_DB, MAX_DB)
                    change(drag)
                }
            },
    ) {
        val w = 34.dp.toPx()
        val h = 62.dp.toPx()
        val x = size.width / 2
        val bottom = size.height - h / 2
        val y = bottom - (value.coerceIn(-MAX_DB, MAX_DB) + MAX_DB) / (2 * MAX_DB) * (bottom - h / 2)
        drawLine(Color(0xFF3A3A40), Offset(x, 0f), Offset(x, size.height), 2.5.dp.toPx(), StrokeCap.Round)
        glow(color, Offset(x, size.height - 4.dp.toPx()), Offset(x, y))
        val corner = Offset(x - w / 2, y - h / 2)
        drawRoundRect(Color(0xFF1F1F22), corner, Size(w, h), CornerRadius(w / 2))
        drawRoundRect(Color(0xFF4A4A50), corner, Size(w, h), CornerRadius(w / 2), style = Stroke(2.dp.toPx()))
        drawLine(Color(0xFFCFCDD2), Offset(x - 7.dp.toPx(), y), Offset(x + 7.dp.toPx(), y), 4.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun Knob(fraction: Float, color: Color, diameter: Dp, onChange: (Float) -> Unit) {
    val current by rememberUpdatedState(fraction)
    val change by rememberUpdatedState(onChange)
    var drag by remember { mutableFloatStateOf(0f) }
    Canvas(
        Modifier.size(diameter).pointerInput(Unit) {
            detectDragGestures(onDragStart = { drag = current.coerceIn(0f, 1f) }) { pointer, amount ->
                pointer.consume()
                drag = (drag + (amount.x - amount.y) / 220.dp.toPx()).coerceIn(0f, 1f)
                change(drag)
            }
        },
    ) {
        val inset = 8.dp.toPx()
        val radius = size.minDimension / 2 - inset
        val sweep = 270f * fraction.coerceIn(0f, 1f)
        drawCircle(Color(0xFF202023), radius)
        drawCircle(Color(0xFF4A4A50), radius, style = Stroke(2.dp.toPx()))
        val arc = Size(size.width - inset, size.height - inset)
        val origin = Offset(inset / 2, inset / 2)
        drawArc(color.copy(alpha = 0.2f), 135f, sweep, false, origin, arc, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
        drawArc(color, 135f, sweep, false, origin, arc, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
        val angle = (135f + sweep) * PI.toFloat() / 180f
        val dir = Offset(cos(angle), sin(angle))
        drawLine(Color(0xFFCFCDD2), center + dir * (radius * 0.55f), center + dir * (radius * 0.72f), 4.5.dp.toPx(), StrokeCap.Round)
    }
}

/** Magnitude (dB) de um filtro RBJ a 96 kHz, só para o desenho da curva. */
private fun responseDb(band: EqBand, freq: Double): Double {
    if (!band.enabled || band.gain == 0f) return 0.0
    val rate = 96000.0
    val w0 = 2 * PI * band.freq / rate
    val cw = cos(w0)
    val alpha = sin(w0) / (2 * band.q.coerceAtLeast(MIN_Q))
    val a = 10.0.pow(band.gain / 40.0)
    val k = 2 * sqrt(a) * alpha
    val c = when (band.type) {
        FilterType.PEAKING -> doubleArrayOf(1 + alpha * a, -2 * cw, 1 - alpha * a, 1 + alpha / a, -2 * cw, 1 - alpha / a)
        FilterType.LOWSHELF -> doubleArrayOf(
            a * ((a + 1) - (a - 1) * cw + k), 2 * a * ((a - 1) - (a + 1) * cw), a * ((a + 1) - (a - 1) * cw - k),
            (a + 1) + (a - 1) * cw + k, -2 * ((a - 1) + (a + 1) * cw), (a + 1) + (a - 1) * cw - k,
        )
        FilterType.HIGHSHELF -> doubleArrayOf(
            a * ((a + 1) + (a - 1) * cw + k), -2 * a * ((a - 1) + (a + 1) * cw), a * ((a + 1) + (a - 1) * cw - k),
            (a + 1) - (a - 1) * cw + k, 2 * ((a - 1) - (a + 1) * cw), (a + 1) - (a - 1) * cw - k,
        )
    }
    val w = 2 * PI * freq / rate
    fun power(x0: Double, x1: Double, x2: Double): Double {
        val re = x0 + x1 * cos(w) + x2 * cos(2 * w)
        val im = x1 * sin(w) + x2 * sin(2 * w)
        return re * re + im * im
    }
    return 10 * log10(max(power(c[0], c[1], c[2]) / power(c[3], c[4], c[5]), 1e-20))
}

@Composable
private fun Curve(bands: List<EqBand>, preamp: Float, enabled: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(84.dp)
            .clip(RoundedCornerShape(22.dp)).background(Color(0xFF202021)),
    ) {
        val middle = size.height / 2
        drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, middle), Offset(size.width, middle), 1.dp.toPx())
        val path = Path()
        for (i in 0..120) {
            val f = MIN_F * (MAX_F / MIN_F).pow(i / 120f)
            val db = if (enabled) preamp + bands.sumOf { responseDb(it, f.toDouble()) } else 0.0
            val x = size.width * i / 120f
            val y = (middle - db.toFloat() * middle / MAX_DB).coerceIn(2f, size.height - 2f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, accent, style = Stroke(2.dp.toPx()))
    }
}

@Composable
private fun Tone(title: String, value: Float, onChange: (Float) -> Unit) {
    val range = ToneControls.GAIN_MAX - ToneControls.GAIN_MIN
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(60.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text("%.1f dB".format(value), color = Color(0xFF8E8B93), fontSize = 12.sp)
        }
        Knob((value - ToneControls.GAIN_MIN) / range, Color(0xFF12C8FF), 80.dp) { onChange(ToneControls.GAIN_MIN + it * range) }
    }
}
