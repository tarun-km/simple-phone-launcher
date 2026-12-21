package org.arena.easyhome

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(onLaunch = { intent -> startActivity(intent) })
                }
            }
        }
    }
}

@Composable
fun HomeScreen(onLaunch: (Intent) -> Unit) {
    val context = LocalContext.current
    val labels = rememberTodayLabels()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Always-visible "today" header: weekday, date and time, no menus.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "${labels.weekday}, ${labels.date}, ${labels.time}" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = labels.weekday, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(text = labels.date, fontSize = 28.sp, textAlign = TextAlign.Center)
            Text(text = labels.time, fontSize = 56.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Large picture tiles. Labels are text for now; icons/photos come next.
        val tiles = buildList {
            add(TileSpec(R.string.tile_call) { Intent(Intent.ACTION_DIAL, if (Config.FAMILY_NUMBER.isBlank()) null else Uri.parse("tel:${Config.FAMILY_NUMBER}")) })
            add(TileSpec(R.string.tile_camera) { Intent(MediaStore.ACTION_IMAGE_CAPTURE) })
            add(TileSpec(R.string.tile_photos) { Intent(Intent.ACTION_VIEW).apply { type = "image/*" } })
            Config.CHOSEN_APP_PACKAGE?.let { pkg ->
                context.packageManager.getLaunchIntentForPackage(pkg)?.let { launch ->
                    add(TileSpec(R.string.tile_app) { launch })
                }
            }
        }

        // Two tiles per row keeps each target large (at least 48 dp, per CONTRIBUTING.md).
        tiles.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                row.forEach { tile ->
                    Button(
                        onClick = { onLaunch(tile.intent()) },
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Text(text = androidx.compose.ui.res.stringResource(tile.labelRes), fontSize = 26.sp, textAlign = TextAlign.Center)
                    }
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

private class TileSpec(val labelRes: Int, val intent: () -> Intent)

/** Ticks once a second so the time on screen is never stale. */
@Composable
private fun rememberTodayLabels(): TodayLabels {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000)
        }
    }
    return todayLabels(now)
}
