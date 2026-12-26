package live.mehiz.mpvkt.ui.player.controls

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import live.mehiz.mpvkt.ui.player.PlayerActivity

private val equalizers = listOf(
  "Off" to null,
  "Bass boost" to "bass=g=8",
  "Treble boost" to "treble=g=6",
  "Voice" to "equalizer=f=2000:t=o:w=2:g=6",
)

@Composable
fun PlayerToolsMenu(
  expanded: Boolean,
  activity: PlayerActivity,
  hasChapters: Boolean,
  onChapters: () -> Unit,
  onSeek: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var jump by remember { mutableStateOf(false) }
  var time by remember { mutableStateOf("") }

  DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
    // read on each open so the labels match mpv's real state
    val a = activity.mpvValue("ab-loop-a")
    val b = activity.mpvValue("ab-loop-b")
    val repeat = activity.mpvValue("loop-file").let { it != null && it != "no" }
    val abLabel = when {
      a == null || a == "no" -> "A-B repeat: set A"
      b == null || b == "no" -> "A-B repeat: set B"
      else -> "A-B repeat: clear"
    }

    @Composable
    fun item(label: String, action: () -> Unit) = DropdownMenuItem(
      text = { Text(label) },
      onClick = {
        onDismiss()
        action()
      },
    )

    item(abLabel) { activity.mpvCommand("ab-loop") }
    item(if (repeat) "Repeat video: on" else "Repeat video: off") {
      activity.mpvCommand("set", "loop-file", if (repeat) "no" else "inf")
    }
    item("Jump to time") { jump = true }
    if (hasChapters) item("Chapters", onChapters)
    equalizers.forEach { (name, filter) ->
      item("Equalizer: $name") {
        activity.mpvCommand("af", "remove", "@eq")
        if (filter != null) activity.mpvCommand("af", "add", "@eq:lavfi=[$filter]")
      }
    }
    if (activity.isPipSupported) item("Picture in picture") { activity.enterPipNow() }
  }

  if (jump) {
    AlertDialog(
      onDismissRequest = { jump = false },
      title = { Text("Jump to time") },
      text = {
        OutlinedTextField(
          value = time,
          onValueChange = { time = it },
          singleLine = true,
          placeholder = { Text("1:23:45") },
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val parts = time.trim().split(":").map { it.toIntOrNull() }
            if (parts.size <= 3 && parts.all { it != null }) {
              onSeek(parts.fold(0) { total, part -> total * 60 + part!! })
              jump = false
            }
          },
        ) { Text("Go") }
      },
      dismissButton = { TextButton(onClick = { jump = false }) { Text("Cancel") } },
    )
  }
}
