package com.veehicee.ai

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.OffsetDateTime

private val Navy = Color(0xFF101B2D)
private val SurfaceDark = Color(0xFF19263A)

class MainActivity : ComponentActivity() {
    private var speechRecognizer: SpeechRecognizer? = null
    private var onSpeechResult: ((String) -> Unit)? = null
    private val audioPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceCapture()
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val galleryPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
            galleryPermission.launch(Manifest.permission.READ_MEDIA_IMAGES)
        } else if (Build.VERSION.SDK_INT < 33 && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            galleryPermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
        Python.getInstance().getModule("engine").callAttr("set_data_dir", filesDir.absolutePath)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF60A5FA), background = Navy, surface = SurfaceDark)) {
                AssistantScreen(onListen = { callback ->
                    onSpeechResult = callback
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startVoiceCapture()
                    else audioPermission.launch(Manifest.permission.RECORD_AUDIO)
                })
            }
        }
    }
    private fun startVoiceCapture() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onSpeechResult?.invoke("Speech recognition is unavailable on this device."); return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { onSpeechResult?.invoke("Voice recognition failed. Please try again.") }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (spoken != null) onSpeechResult?.invoke(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-NG")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell VEEHICEE AI what to do")
            }
            recognizer.startListening(intent)
        }
    }
    override fun onDestroy() {
        speechRecognizer?.destroy()
        super.onDestroy()
    }
}

@Composable
private fun AssistantScreen(onListen: (((String) -> Unit) -> Unit)) {
    val context = LocalContext.current
    var command by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("Your personal phone assistant is ready.") }
    var tasks by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var galleryQuery by remember { mutableStateOf("") }
    var galleryResults by remember { mutableStateOf<List<GalleryImage>>(emptyList()) }
    var autoSendWhatsApp by remember { mutableStateOf(context.getSharedPreferences("settings", 0).getBoolean("auto_send_whatsapp", false)) }
    val scope = rememberCoroutineScope()
    suspend fun refreshTasks() {
        tasks = withContext(Dispatchers.IO) {
            val raw = Python.getInstance().getModule("engine").callAttr("list_tasks").toString()
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getJSONObject(it) }
        }
    }
    suspend fun submitCommand(text: String) {
        if (text.isBlank() || busy) return
        busy = true
        try {
            val raw = withContext(Dispatchers.IO) {
                Python.getInstance().getModule("engine").callAttr("interpret_command", text).toString()
            }
            val parsed = JSONObject(raw)
            feedback = parsed.optString("message", "Command processed.")
            val task = parsed.optJSONObject("task")
            val scheduledAt = task?.optString("scheduled_at").orEmpty()
            if (task != null && scheduledAt.isNotBlank() && scheduledAt != "null") {
                val trigger = OffsetDateTime.parse(scheduledAt).toInstant().toEpochMilli()
                val exact = TaskScheduler.schedule(context, task.optString("id"), trigger)
                feedback = if (exact) "Scheduled. Android alarm registered; tap its notification when it becomes due."
                    else "Scheduled with an inexact alarm. Enable Alarms & reminders for better timing."
            } else if (task != null) {
                feedback = withContext(Dispatchers.Main) { AndroidJobRunner.execute(context, task) }
            }
            command = ""
            refreshTasks()
        } catch (error: Exception) {
            feedback = "Could not process command: " + (error.localizedMessage ?: "unknown error")
        } finally { busy = false }
    }
    Column(Modifier.fillMaxSize().background(Navy).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("VEEHICEE AI", color = Color.White, fontSize = 25.sp)
                Text("YOUR PERSONAL PHONE ASSISTANT", color = Color(0xFF9FB2CC), fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            Surface(color = Color(0xFF123D34), shape = RoundedCornerShape(50)) {
                Text("● READY", color = Color(0xFF6EE7B7), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), fontSize = 11.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("What would you like me to do?", color = Color.White, fontSize = 18.sp)
                OutlinedTextField(value = command, onValueChange = { command = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. Remind me at 2 AM to message my treasurer") }, minLines = 2, maxLines = 4)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { onListen { spoken -> command = spoken } }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF33445D))) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak")
                        Spacer(Modifier.width(7.dp)); Text("Speak")
                    }
                    Button(onClick = { scope.launch { submitCommand(command) } }, enabled = command.isNotBlank() && !busy,
                        modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Send, contentDescription = "Submit")
                        Spacer(Modifier.width(7.dp)); Text(if (busy) "Saving..." else "Save task")
                    }
                }
                Text(feedback, color = Color(0xFF9FB2CC), fontSize = 12.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("WHATSAPP AUTOMATION", color = Color.White, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Allow scheduled messages to send automatically", color = Color.White, fontSize = 12.sp)
                        Text("When enabled, VEEHICEE AI will attempt to tap Send for a scheduled message it opened. Keep this off if you want to review each message.", color = Color(0xFF9FB2CC), fontSize = 10.sp)
                    }
                    Switch(checked = autoSendWhatsApp, onCheckedChange = {
                        autoSendWhatsApp = it
                        context.getSharedPreferences("settings", 0).edit().putBoolean("auto_send_whatsapp", it).apply()
                        if (!it) context.getSharedPreferences("settings", 0).edit().remove("pending_whatsapp_task").remove("pending_whatsapp_message").remove("pending_whatsapp_at").apply()
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }, modifier = Modifier.weight(1f)) { Text("Enable app control") }
                    OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val settingsIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                android.net.Uri.parse("package:${context.packageName}"))
                            context.startActivity(settingsIntent)
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Precise alarms") }
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GALLERY SEARCH", color = Color.White, fontSize = 13.sp)
                OutlinedTextField(value = galleryQuery, onValueChange = { galleryQuery = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search filename, e.g. gdudj.jpeg") }, singleLine = true)
                Button(onClick = {
                    scope.launch {
                        galleryResults = withContext(Dispatchers.IO) { GallerySearch.find(context, galleryQuery) }
                    }
                }, enabled = galleryQuery.isNotBlank()) { Text("Search Gallery") }
                galleryResults.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                        TextButton(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(item.uri))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                setPackage("com.instagram.android")
                            }
                            runCatching { context.startActivity(share) }
                                .onFailure { feedback = "Instagram is not installed or could not accept this image." }
                        }) { Text("Share to Instagram") }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("YOUR TASKS", color = Color.White, fontSize = 14.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text(tasks.size.toString() + " saved", color = Color(0xFF9FB2CC), fontSize = 12.sp)
        }
        if (tasks.isEmpty()) {
            Text("No tasks yet. Try typing or speaking a command above.", color = Color(0xFF9FB2CC), fontSize = 13.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(tasks, key = { it.optString("id") }) { task ->
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                        Column(Modifier.fillMaxWidth().padding(13.dp)) {
                            Text(task.optString("instruction"), color = Color.White)
                            Spacer(Modifier.height(5.dp))
                            Text(task.optString("action") + " • " + task.optString("status") + " • " +
                                task.optString("scheduled_at", "No time detected"), color = Color(0xFF9FB2CC), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("STAGE 2 • TASK SCHEDULING & APP HANDOFF • v0.2.0", color = Color(0xFF71839B), fontSize = 9.sp)
    }
}
