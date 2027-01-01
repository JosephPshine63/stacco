package dev.detoxz.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Date
import kotlinx.coroutines.delay

/** Pagina che copre un'app scelta per il Focus. Si chiude andando alla Home o a Focus finito. */
class FocusActivity : ComponentActivity() {

    private var blocked by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        blocked = intent.getStringExtra(PACKAGE)
        val focus = FocusSettings(this)
        setContent {
            DetoxzTheme {
                BackHandler(onBack = ::goHome)
                LaunchedEffect(Unit) {
                    while (focus.session.isActive(System.currentTimeMillis())) delay(CHECK_MS)
                    finish()
                }
                BlockedScreen(
                    app = blocked?.let { appName(this, it) }.orEmpty(),
                    until = clockTime(this, focus.session.endsAt),
                    onExit = ::goHome,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        blocked = intent.getStringExtra(PACKAGE)
    }

    /** Se l'app coperta torna davanti, il servizio riapre la pagina. */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    companion object {
        private const val PACKAGE = "package"
        private const val CHECK_MS = 1000L

        fun show(context: Context, packageName: String) = context.startActivity(
            Intent(context, FocusActivity::class.java)
                .putExtra(PACKAGE, packageName)
                // NO_USER_ACTION: l'app sotto non deve passare al riquadro mobile.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
        )
    }
}

/** Ora nel formato scelto sul telefono, 12 o 24 ore. */
fun clockTime(context: Context, time: Long): String = DateFormat.getTimeFormat(context).format(Date(time))

@Composable
private fun BlockedScreen(app: String, until: String, onExit: () -> Unit) {
    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(24.dp)) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(
                    stringResource(R.string.focus_blocked_title, app),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.focus_until, until),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Button(onExit, Modifier.fillMaxWidth()) { Text(stringResource(R.string.focus_home)) }
        }
    }
}
