package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.entertainment.EntertainmentEngine
import com.example.data.local.GameStatEntity
import com.example.data.tools.VoiceRecorderHelper
import com.example.ui.components.HoloCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudioHeader
import com.example.ui.theme.GoluDesign
import com.example.ui.viewmodel.GoluUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EntertainmentStudioScreen(
    state: GoluUiState,
    engine: EntertainmentEngine,
    voiceRecorder: VoiceRecorderHelper,
    onBack: () -> Unit,
    onAddTrack: (playlist: String, title: String, uriString: String) -> Unit,
    onDeleteTrack: (Long) -> Unit,
    onSaveGameStat: (GameStatEntity) -> Unit,
    onDeleteGameStat: (Long) -> Unit,
    onSpeak: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val colors = GoluDesign.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Playlist audio player
    var localPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingTrackId by remember { mutableStateOf<Long?>(null) }
    var newPlaylistName by remember { mutableStateOf("Favorites") }

    // Equalizer state
    var eqReady by remember { mutableStateOf(false) }
    var eqBands by remember { mutableIntStateOf(0) }
    var eqMinMb by remember { mutableStateOf((-1500).toShort()) }
    var eqMaxMb by remember { mutableStateOf(1500.toShort()) }
    var eqPresets by remember { mutableStateOf<List<String>>(emptyList()) }
    val eqValues = remember { mutableStateListOf<Float>() }

    // Audio trimmer state
    var trimUri by remember { mutableStateOf<Uri?>(null) }
    var trimStartSec by remember { mutableStateOf("0") }
    var trimEndSec by remember { mutableStateOf("15") }
    var trimStatus by remember { mutableStateOf("") }

    // Podcast / voice studio
    var isRecording by remember { mutableStateOf(false) }
    var recordings by remember { mutableStateOf(voiceRecorder.listRecordings()) }
    var playingRecPath by remember { mutableStateOf<String?>(null) }

    // Gaming timer
    var gamingMinutes by remember { mutableIntStateOf(30) }
    var remainingSec by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    // Game stats input
    var gameName by remember { mutableStateOf("") }
    var gameMins by remember { mutableStateOf("30") }
    var gameBestScore by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { localPlayer?.stop(); localPlayer?.release() }
            localPlayer = null
            voiceRecorder.stopPlaying()
            engine.releaseEqualizer()
        }
    }

    LaunchedEffect(timerRunning, remainingSec) {
        if (timerRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
            if (remainingSec == 0) {
                timerRunning = false
                onSpeak("Gaming break reminder. Your session timer is finished.")
                onNotify("Gaming timer finished — take a short break!")
            }
        }
    }

    val pickTrackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val title = uri.lastPathSegment?.substringAfterLast('/')?.take(42) ?: "Audio Track"
            onAddTrack(newPlaylistName.ifBlank { "Favorites" }, title, uri.toString())
            onNotify("Added track to playlist")
        }
    }

    val pickTrimLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        trimUri = uri
        if (uri != null) trimStatus = "Selected: ${uri.lastPathSegment?.substringAfterLast('/') ?: "audio"}"
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording()
                .onSuccess {
                    isRecording = true
                    onNotify("Recording started...")
                }
                .onFailure { onNotify(it.message ?: "Could not start recording") }
        } else {
            onNotify("Microphone permission is needed for Voice & Podcast Studio.")
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StudioHeader(
                title = "Entertainment Studio",
                subtitle = "Music, playlists, EQ, audio trim, podcast, gaming & coach",
                badgeLabel = "OFFLINE",
                onBack = onBack
            )
        }

        // #31 Music Assistant (System transport controls)
        item {
            HoloCard(highlighted = true, modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.glowPrimary)
                        Text("Music Assistant", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Text("Controls active media apps (Spotify, YouTube Music, local players) via Android media keys.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { engine.prevTrack().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track") }
                        Button(
                            onClick = { engine.playPause().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.weight(1.4f).height(48.dp).testTag("music_play_pause_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play or pause")
                            Text(" Play/Pause")
                        }
                        OutlinedButton(
                            onClick = { engine.nextTrack().onSuccess(onNotify).onFailure { onNotify(it.message ?: "Failed") } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next track") }
                    }
                }
            }
        }

        // #35 Playlist Organizer (Room + SAF)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Music Playlist Organizer (${state.playlistTracks.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            label = { Text("Playlist name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { pickTrackLauncher.launch(arrayOf("audio/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                            modifier = Modifier.height(48.dp).testTag("playlist_add_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Text(" Add")
                        }
                    }
                    state.playlistTracks.forEach { track ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text(track.playlistName, style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = {
                                if (playingTrackId == track.id) {
                                    runCatching { localPlayer?.stop(); localPlayer?.release() }
                                    localPlayer = null
                                    playingTrackId = null
                                } else {
                                    runCatching {
                                        localPlayer?.release()
                                        localPlayer = MediaPlayer().apply {
                                            setDataSource(context, Uri.parse(track.uriString))
                                            setOnCompletionListener { playingTrackId = null }
                                            prepare()
                                            start()
                                        }
                                        playingTrackId = track.id
                                    }.onFailure { onNotify("Could not play track: permission may have expired") }
                                }
                            }) {
                                Icon(
                                    if (playingTrackId == track.id) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play track",
                                    tint = colors.glowPrimary
                                )
                            }
                            IconButton(onClick = { onDeleteTrack(track.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove track", tint = colors.accentDanger)
                            }
                        }
                    }
                }
            }
        }

        // #36 Hardware Audio Equalizer
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = colors.glowPrimary)
                            Text("Audio Equalizer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusBadge(if (eqReady) "ACTIVE" else "DEVICE HW", if (eqReady) colors.accentSuccess else colors.accentWarn, pulsing = false)
                    }
                    if (!eqReady) {
                        OutlinedButton(
                            onClick = {
                                engine.initEqualizer().onSuccess { (bands, minMb, maxMb) ->
                                    eqBands = bands.toInt()
                                    eqMinMb = minMb
                                    eqMaxMb = maxMb
                                    eqPresets = engine.getPresetNames()
                                    eqValues.clear()
                                    repeat(bands.toInt()) { eqValues.add(0f) }
                                    eqReady = true
                                    onNotify("Equalizer ready ($bands bands)")
                                }.onFailure {
                                    onNotify("Global Equalizer not supported by this device firmware.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eq_enable_btn")
                        ) { Text("Enable Hardware Equalizer") }
                    } else {
                        if (eqPresets.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                eqPresets.take(4).forEachIndexed { idx, name ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { engine.usePreset(idx.toShort()); onNotify("Preset: $name") },
                                        label = { Text(name) },
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                        eqValues.forEachIndexed { band, value ->
                            Text("Band ${band + 1}: ${value.toInt()} mB", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            Slider(
                                value = value,
                                onValueChange = { nv ->
                                    eqValues[band] = nv
                                    engine.setBandLevel(band.toShort(), nv.toInt().toShort())
                                },
                                valueRange = eqMinMb.toFloat()..eqMaxMb.toFloat()
                            )
                        }
                    }
                }
            }
        }

        // #40 Lossless Audio Trimmer
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = colors.glowPrimary)
                        Text("Audio Trimmer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedButton(
                        onClick = { pickTrimLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(if (trimUri == null) "Select Audio File (SAF)" else "Change Selected File") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = trimStartSec, onValueChange = { trimStartSec = it }, label = { Text("Start (sec)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = trimEndSec, onValueChange = { trimEndSec = it }, label = { Text("End (sec)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val uri = trimUri ?: run { onNotify("Pick an audio file first"); return@Button }
                            val startMs = ((trimStartSec.toDoubleOrNull() ?: 0.0) * 1000).toLong()
                            val endMs = ((trimEndSec.toDoubleOrNull() ?: 15.0) * 1000).toLong()
                            scope.launch {
                                trimStatus = "Trimming..."
                                engine.trimAudio(uri, startMs, endMs)
                                    .onSuccess { out ->
                                        trimStatus = "Saved: ${out.name} (${out.length() / 1024} KB)"
                                        onNotify("Trimmed audio saved locally")
                                    }
                                    .onFailure { err ->
                                        trimStatus = "Failed: ${err.message}"
                                    }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Trim & Save M4A") }
                    if (trimStatus.isNotBlank()) Text(trimStatus, style = MaterialTheme.typography.labelSmall, color = colors.glowCore)
                }
            }
        }

        // #33 Podcast Studio & #39 Voice Recording Studio
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = colors.glowPrimary)
                        Text("Podcast & Voice Recording Studio", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Button(
                        onClick = {
                            if (isRecording) {
                                voiceRecorder.stopRecording()
                                isRecording = false
                                recordings = voiceRecorder.listRecordings()
                                onNotify("Recording saved locally")
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    voiceRecorder.startRecording().onSuccess {
                                        isRecording = true
                                        onNotify("Recording started...")
                                    }.onFailure { onNotify(it.message ?: "Error starting recorder") }
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) colors.accentDanger else colors.glowPrimary,
                            contentColor = colors.voidBg
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("podcast_record_btn")
                    ) {
                        Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                        Text(if (isRecording) "  Stop & Save Take" else "  Record Podcast / Voice Note")
                    }
                    recordings.take(5).forEach { file ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                                Text("${file.length() / 1024} KB", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = {
                                if (playingRecPath == file.absolutePath) {
                                    voiceRecorder.stopPlaying()
                                    playingRecPath = null
                                } else {
                                    voiceRecorder.play(file) { playingRecPath = null }
                                    playingRecPath = file.absolutePath
                                }
                            }) {
                                Icon(
                                    if (playingRecPath == file.absolutePath) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play recording",
                                    tint = colors.glowPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // #32 Gaming Assistant + #37 Gaming Timer
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.glowPrimary)
                        Text("Gaming Assistant & Session Timer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    val minsLeft = remainingSec / 60
                    val secsLeft = remainingSec % 60
                    Text(
                        if (remainingSec > 0) "Time left: %02d:%02d".format(minsLeft, secsLeft)
                        else "Set break reminder ($gamingMinutes min)",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.glowCore
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { m ->
                            FilterChip(
                                selected = gamingMinutes == m,
                                onClick = { gamingMinutes = m },
                                label = { Text("${m}m") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (timerRunning) {
                                timerRunning = false
                                remainingSec = 0
                            } else {
                                remainingSec = gamingMinutes * 60
                                timerRunning = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(if (timerRunning) "Stop Gaming Timer" else "Start Gaming Timer") }
                }
            }
        }

        // #38 Game Statistics Tracker (Room)
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = colors.glowPrimary)
                        Text("Game Statistics Tracker", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    OutlinedTextField(value = gameName, onValueChange = { gameName = it }, label = { Text("Game name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = gameMins, onValueChange = { gameMins = it }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gameBestScore, onValueChange = { gameBestScore = it }, label = { Text("Best Score") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            if (gameName.isNotBlank()) {
                                onSaveGameStat(
                                    GameStatEntity(
                                        gameName = gameName.trim(),
                                        minutesPlayed = gameMins.toIntOrNull() ?: 0,
                                        bestScore = gameBestScore.trim()
                                    )
                                )
                                gameName = ""
                                gameBestScore = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.glowPrimary, contentColor = colors.voidBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Log Game Session") }
                    state.gameStats.forEach { stat ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stat.gameName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("${stat.minutesPlayed} min • W:${stat.wins} L:${stat.losses}" + if (stat.bestScore.isNotBlank()) " • Best: ${stat.bestScore}" else "", style = MaterialTheme.typography.labelSmall, color = colors.textTertiary)
                            }
                            OutlinedButton(
                                onClick = { onSaveGameStat(stat.copy(wins = stat.wins + 1)) },
                                modifier = Modifier.height(48.dp)
                            ) { Text("+W") }
                            IconButton(onClick = { onDeleteGameStat(stat.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete game stat", tint = colors.accentDanger)
                            }
                        }
                    }
                }
            }
        }

        // #34 Language Coach
        item {
            HoloCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = colors.glowPrimary)
                        Text("Language Coach (EN / HI / MR)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    engine.languageExercises.forEach { ex ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${ex.language}: ${ex.prompt}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onSpeak(ex.sample) }) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Hear sample", tint = colors.glowPrimary)
                                }
                            }
                            Text("Sample: ${ex.sample}", style = MaterialTheme.typography.bodySmall, color = colors.glowCore)
                        }
                    }
                }
            }
        }
    }
}
