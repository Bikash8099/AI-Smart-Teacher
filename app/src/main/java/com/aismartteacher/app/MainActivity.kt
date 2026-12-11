package com.aismartteacher.app

import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { StudyApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("study_prefs", 0) }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var model by remember { mutableStateOf(prefs.getString("model", "gemini-2.0-flash") ?: "gemini-2.0-flash") }
    var level by remember { mutableStateOf("HS 1st Year") }
    var subject by remember { mutableStateOf("English") }
    var chapter by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var result by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Chapter की फोटो चुनें और Generate दबाएँ।") }
    var history by remember { mutableStateOf(prefs.getString("history", "") ?: "") }
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        photo = uri
        if (uri != null) status = "फोटो चुनी गई है। अब Generate दबाएँ।"
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("AI Smart Teacher", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("आपका AI Personal Teacher", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        var tab by remember { mutableStateOf(0) }
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Study") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("API Settings") })
        }
        Spacer(Modifier.height(12.dp))

        when (tab) {
            0 -> {
                Text("Education Level", fontWeight = FontWeight.SemiBold)
                var levelExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = levelExpanded, onExpandedChange = { levelExpanded = it }) {
                    OutlinedTextField(level, { level = it }, readOnly = true, label = { Text("Class / Year") },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = levelExpanded, onDismissRequest = { levelExpanded = false }) {
                        listOf("HS 1st Year", "HS 2nd Year", "Degree 1st Year", "Degree 2nd Year",
                            "Degree 3rd Year", "Diploma 1st Year", "Diploma 2nd Year", "Diploma 3rd Year",
                            "Other / Advanced").forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { level = item; levelExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                var subjectExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = subjectExpanded, onExpandedChange = { subjectExpanded = it }) {
                    OutlinedTextField(subject, { subject = it }, readOnly = true, label = { Text("Subject") },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = subjectExpanded, onDismissRequest = { subjectExpanded = false }) {
                        listOf("English", "Assamese", "Advanced Assamese", "Political Science",
                            "Geography", "Education", "History", "Economics", "Mathematics",
                            "Physics", "Chemistry", "Biology", "Computer Science", "Other").forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { subject = item; subjectExpanded = false })
                        }
                    }
                }
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter name (optional)") },
                    modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (photo == null) "📷 Chapter Photo चुनें" else "✓ Photo selected — बदलने के लिए दबाएँ")
                }
                Button(
                    onClick = {
                        if (apiKey.isBlank()) { status = "पहले API Settings में Gemini API Key डालें।"; return@Button }
                        if (photo == null) { status = "पहले Chapter की फोटो चुनें।"; return@Button }
                        busy = true
                        status = "AI Chapter पढ़ रहा है…"
                        scope.launch {
                            try {
                                val bytes = withContext(Dispatchers.IO) {
                                    context.contentResolver.openInputStream(photo!!)?.use { input ->
                                        val out = ByteArrayOutputStream()
                                        input.copyTo(out)
                                        out.toByteArray()
                                    } ?: error("फोटो नहीं पढ़ी जा सकी")
                                }
                                val answer = withContext(Dispatchers.IO) {
                                    GeminiClient.generate(apiKey, model, bytes, level, subject, chapter)
                                }
                                result = answer
                                val entry = "LEVEL: $level | SUBJECT: $subject | CHAPTER: $chapter\n\n$answer"
                                history = (entry + "\n\n━━━━━━━━━━━━━━━━━━━━\n\n" + history).take(120000)
                                prefs.edit().putString("history", history).apply()
                                status = "तैयार! आपका Chapter समझा दिया गया है।"
                            } catch (e: Exception) {
                                status = "Error: ${e.message ?: "कुछ गलत हुआ"}"
                            } finally { busy = false }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (busy) "Please wait…" else "✨ Explain Chapter & Create Q/A") }
                Spacer(Modifier.height(8.dp))
                Text(status, style = MaterialTheme.typography.bodySmall)
                if (result.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("AI Teacher का Explanation", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    SelectionContainerCompat(result)
                }
            }
            1 -> {
                Text("Saved Study History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (history.isBlank()) Text("अभी कोई Chapter सेव नहीं है।")
                else {
                    Text(history)
                    OutlinedButton(onClick = {
                        history = ""
                        prefs.edit().remove("history").apply()
                    }) { Text("Clear History") }
                }
            }
            2 -> {
                Text("Gemini API Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("अपनी Gemini API Key यहाँ डालें। इसे किसी के साथ साझा न करें।")
                OutlinedTextField(apiKey, { apiKey = it }, label = { Text("Gemini API Key") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(model, { model = it }, label = { Text("Gemini Model ID") },
                    modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    prefs.edit().putString("api_key", apiKey.trim()).putString("model", model.trim()).apply()
                    status = "API Settings सेव हो गईं।"
                }, modifier = Modifier.fillMaxWidth()) { Text("Save API Settings") }
                Text("नोट: यह शुरुआती प्रोजेक्ट API Key को फोन के ऐप डेटा में रखता है। सार्वजनिक रूप से ऐप जारी करने से पहले सुरक्षित backend/proxy लगाना बेहतर होगा।")
            }
        }
    }
}

@Composable
private fun SelectionContainerCompat(value: String) {
    // Selectable text keeps long answers easier to copy.
    androidx.compose.foundation.text.selection.SelectionContainer {
        Text(value, modifier = Modifier.fillMaxWidth())
    }
}

object GeminiClient {
    private val client = OkHttpClient()
    fun generate(apiKey: String, model: String, imageBytes: ByteArray,
                 level: String, subject: String, chapter: String): String {
        val isEnglish = subject.equals("English", true)
        val answerLanguage = if (isEnglish) "English" else "Assamese"
        val prompt = """
You are a patient, excellent school/college teacher for students in Assam.
Education level: $level
Subject: $subject
Chapter title: $chapter
IMPORTANT LANGUAGE RULES:
1. Explain the chapter in clear, natural Assamese, regardless of subject.
2. Questions and answers must be in the subject's language. For English subject, write all Q&A in English. For Assamese-language subjects, write Q&A in Assamese. For other subjects, use the language used by the uploaded chapter; if unclear, use Assamese.
3. Do not invent facts not supported by the chapter. If the photo is unclear, say what is unreadable.
Create a complete, student-friendly lesson with these separate headings:
A. Chapter explanation in Assamese (teach step by step, define difficult words, examples)
B. All possible chapter questions and answers (cover every important point; do not claim literally exhaustive)
C. Exam-important questions (high-priority questions based on chapter content; do not guarantee 99% exam appearance)
D. Very short answers
E. Short answers
F. Long answers
G. MCQs with four options and correct answer
H. Important definitions / key terms
I. Quick revision notes
J. 5 self-test questions.
Keep answers appropriate for the selected education level. Preserve technical terms and names accurately.
        """.trimIndent()
        val imagePart = JSONObject()
            .put("inline_data", JSONObject()
                .put("mime_type", "image/jpeg")
                .put("data", Base64.encodeToString(imageBytes, Base64.NO_WRAP)))
        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(imagePart)
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            .put("generationConfig", JSONObject().put("temperature", 0.35).put("maxOutputTokens", 8192))
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("Gemini API ${response.code}: $raw")
            val json = JSONObject(raw)
            val candidates = json.optJSONArray("candidates") ?: error("AI ने उत्तर नहीं दिया: $raw")
            val content = candidates.optJSONObject(0)?.optJSONObject("content")
                ?: error("AI response खाली है")
            val partsOut = content.optJSONArray("parts") ?: error("AI response में text नहीं है")
            return buildString {
                for (i in 0 until partsOut.length()) append(partsOut.optJSONObject(i)?.optString("text").orEmpty())
            }.ifBlank { "AI से उत्तर नहीं मिला।" }
        }
    }
}
