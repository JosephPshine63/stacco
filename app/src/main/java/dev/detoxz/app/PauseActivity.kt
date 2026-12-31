package dev.detoxz.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/** Come si è conclusa la pausa. LEFT: l'utente è andato altrove senza rispondere. */
enum class PauseResult { CONTINUE, EXIT, LEFT }

/** Pagina che chiede perché si è aperto il video. Mentre è davanti, l'app sotto resta ferma. */
class PauseActivity : ComponentActivity() {

    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = AppChoice.entries.firstOrNull { it.target.packageName == intent.getStringExtra(PACKAGE) }
        // Ricreata dal sistema senza il servizio in attesa: non c'è nulla da mettere in pausa.
        if (app == null || listener == null) {
            finish()
            return
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = close(PauseResult.EXIT)
        })
        val seconds = BlockerSettings(this, app.target).pauseSeconds
        val leftMs = intent.getLongExtra(LEFT_MS, seconds * 1000L)
        setContent {
            DetoxzTheme {
                PauseScreen(
                    question = stringResource(app.question),
                    seconds = seconds,
                    startFrom = leftMs / 1000f,
                    onDone = { close(PauseResult.CONTINUE) },
                    onExit = { close(PauseResult.EXIT) },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        close(PauseResult.LEFT)
    }

    private fun close(result: PauseResult) {
        if (done) return
        done = true
        val notify = listener
        listener = null
        finish()
        notify?.invoke(result)
    }

    companion object {
        private const val PACKAGE = "package"
        private const val LEFT_MS = "left_ms"

        /** Servizio e pagina stanno nello stesso processo: basta un riferimento. */
        private var listener: ((PauseResult) -> Unit)? = null

        /** [leftMs]: tempo ancora da aspettare, meno della durata scelta se la pausa riprende. */
        fun show(context: Context, packageName: String, leftMs: Long, onResult: (PauseResult) -> Unit) {
            listener = onResult
            context.startActivity(
                Intent(context, PauseActivity::class.java)
                    .putExtra(PACKAGE, packageName)
                    .putExtra(LEFT_MS, leftMs)
                    // NO_USER_ACTION: l'app sotto non deve passare al riquadro mobile.
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            )
        }
    }
}

@Composable
private fun PauseScreen(
    question: String,
    seconds: Int,
    startFrom: Float,
    onDone: () -> Unit,
    onExit: () -> Unit,
) {
    var left by remember { mutableFloatStateOf(startFrom) }
    // Tempo reale, non un'animazione: deve durare uguale anche con le animazioni disattivate.
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (left > 0f) {
            left = (startFrom - (withFrameMillis { it } - start) / 1000f).coerceAtLeast(0f)
        }
        onDone()
    }
    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(
                    question,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.pause_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Countdown(left, seconds)
            }
            Button(onExit, Modifier.fillMaxWidth()) { Text(stringResource(R.string.pause_exit)) }
        }
    }
}

@Composable
private fun Countdown(left: Float, seconds: Int) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            arc(track, -90f, 360f)
            if (left > 0f) arc(accent, -90f, 360f * left / seconds)
        }
        Text(
            "${ceil(left).toInt()}",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
