package eu.tutorials.jobsearch.screen

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import eu.tutorials.jobsearch.model.ResumeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

// --- 1. STATE MACHINE ENUM ---
enum class BuilderStep {
    JD_INPUT,
    ANALYZING,
    RATE_SKILLS,
    UPLOAD_RESUME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumeScreen(
    viewModel: ResumeViewModel, // <-- Added ViewModel
    onBackClicked: () -> Unit,
    onNavigateToResults: () -> Unit // <-- Added Navigation Trigger
) {
    val context = LocalContext.current

    // Core Flow State
    var currentStep by remember { mutableStateOf(BuilderStep.JD_INPUT) }

    // Phase 1 States (Job Description)
    var jdUri by remember { mutableStateOf<Uri?>(null) }
    var jdFileName by remember { mutableStateOf<String?>(null) }
    var jdText by remember { mutableStateOf("") }

    // Phase 3 States (Skills Object)
    var extractedSkills by remember { mutableStateOf<List<String>>(emptyList()) }
    var skillRatings by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Phase 4 States (Base Resume)
    var resumeUri by remember { mutableStateOf<Uri?>(null) }
    var resumeFileName by remember { mutableStateOf<String?>(null) }

    // --- REAL API CALL (With Local PDF Parsing) ---
    LaunchedEffect(currentStep) {
        if (currentStep == BuilderStep.ANALYZING) {

            // Move the heavy lifting to a background thread so the UI spinner keeps spinning smoothly!
            withContext(Dispatchers.IO) {
                // 1. Determine what text to send (Extract from PDF if a file was uploaded)
                val finalJdText = if (jdUri != null) {
                    extractTextFromPdf(context, jdUri!!)
                } else {
                    jdText
                }

                if (finalJdText.isNotBlank()) {
                    // 2. Send the raw text string to your Python backend
                    val realSkills = fetchSkillsFromBackend(finalJdText)

                    // Switch back to the Main UI Thread to update the screen
                    withContext(Dispatchers.Main) {
                        if (realSkills.isNotEmpty()) {
                            extractedSkills = realSkills
                            skillRatings = extractedSkills.associateWith { 0 }
                            currentStep = BuilderStep.RATE_SKILLS
                        } else {
                            Log.e("ResumeScreen", "Server returned no skills.")
                            currentStep = BuilderStep.JD_INPUT
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Log.e("ResumeScreen", "Could not extract any text from the input.")
                        currentStep = BuilderStep.JD_INPUT
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI Resume Tailor", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HeaderSection()
            Spacer(modifier = Modifier.height(32.dp))

            AnimatedContent(targetState = currentStep, label = "Flow Animation") { step ->
                when (step) {
                    BuilderStep.JD_INPUT -> {
                        JdInputSection(
                            jdText = jdText,
                            onJdTextChanged = { jdText = it; jdUri = null; jdFileName = null },
                            jdFileName = jdFileName,
                            onFilePicked = { uri, name -> jdUri = uri; jdFileName = name; jdText = "" },
                            onAnalyzeClicked = { currentStep = BuilderStep.ANALYZING },
                            isReady = jdUri != null || jdText.isNotBlank() // ✅ FIX: Enabled if text OR file is provided
                        )
                    }
                    BuilderStep.ANALYZING -> {
                        AnalyzingSection()
                    }
                    BuilderStep.RATE_SKILLS -> {
                        SkillRatingSection(
                            skills = extractedSkills,
                            ratings = skillRatings,
                            onRatingChanged = { skill, rating ->
                                skillRatings = skillRatings.toMutableMap().apply { put(skill, rating) }
                            },
                            onContinueClicked = { currentStep = BuilderStep.UPLOAD_RESUME }
                        )
                    }
                    BuilderStep.UPLOAD_RESUME -> {
                        UploadResumeSection(
                            resumeFileName = resumeFileName,
                            onFilePicked = { uri, name -> resumeUri = uri; resumeFileName = name },
                            onGenerateClicked = {
                                // 1. Extract text from the candidate's Base Resume PDF
                                val baseResumeExtractedText = extractTextFromPdf(context, resumeUri!!)

                                // 2. Save everything into the shared ViewModel
                                viewModel.jdText = jdText
                                viewModel.skillRatings = skillRatings
                                viewModel.baseResumeText = baseResumeExtractedText

                                // 3. Jump to the ResumeResultScreen!
                                onNavigateToResults()
                            },
                            isReady = resumeUri != null
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────
// UI COMPONENTS
// ──────────────────────────────────────────────────────────────────────────

@Composable
fun HeaderSection() {
    Icon(
        imageVector = Icons.Default.Description,
        contentDescription = null,
        modifier = Modifier.size(64.dp),
        tint = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Stand Out From The Crowd",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "We generate a highly personalized version of your resume tailored to the job description, pushing your application ahead of 90% of candidates.",
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        lineHeight = 20.sp
    )
}

@Composable
fun JdInputSection(
    jdText: String,
    onJdTextChanged: (String) -> Unit,
    jdFileName: String?,
    onFilePicked: (Uri?, String?) -> Unit,
    onAnalyzeClicked: () -> Unit,
    isReady: Boolean
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onFilePicked(it, getFileName(context, it)) }
    }

    Column {
        Text("Step 1: Target Job Description", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = jdText,
            onValueChange = onJdTextChanged,
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            placeholder = { Text("Paste the job description here...") },
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(text = "OR", fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(8.dp))

        UploadBox(
            fileName = jdFileName,
            hintText = "Upload JD Document (PDF Only)",
            onClicked = { launcher.launch(arrayOf("application/pdf")) } // Restricted to PDF for safety
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onAnalyzeClicked,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            enabled = isReady
        ) {
            Text("Analyze Job Requirements 🔍", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AnalyzingSection() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text("AI is extracting core skills from the JD...", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SkillRatingSection(
    skills: List<String>,
    ratings: Map<String, Int>,
    onRatingChanged: (String, Int) -> Unit,
    onContinueClicked: () -> Unit
) {
    Column {
        Text("Step 2: Self-Assessment", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Rate your true proficiency so the AI can ground your resume in reality.", fontSize = 13.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(16.dp))

        skills.forEach { skill ->
            val currentRating = ratings[skill] ?: 0
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = skill, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))

                // --- NEW: MODERN SEGMENTED PILL UI ---
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..5) {
                        val isSelected = i <= currentRating

                        // Outer box expands the touch target so it's easy to click
                        Box(
                            modifier = Modifier
                                .clickable(
                                    // Removes the ripple effect for a cleaner, instant snap feel
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null
                                ) { onRatingChanged(skill, i) }
                                .padding(vertical = 12.dp)
                        ) {
                            // Inner box draws the actual sleek dash
                            Box(
                                modifier = Modifier
                                    .size(width = 28.dp, height = 8.dp)
                                    .background(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(50) // Makes it perfectly rounded
                                    )
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onContinueClicked,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("Continue ➡️", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun UploadResumeSection(
    resumeFileName: String?,
    onFilePicked: (Uri?, String?) -> Unit,
    onGenerateClicked: () -> Unit,
    isReady: Boolean
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onFilePicked(it, getFileName(context, it)) }
    }

    Column {
        Text("Step 3: Best Current Resume", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Upload your base resume. We will rewrite it to highlight your top skills for this specific role.", fontSize = 13.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(16.dp))

        UploadBox(
            fileName = resumeFileName,
            hintText = "Browse Drive, Gallery, or Device",
            onClicked = { launcher.launch(arrayOf("application/pdf")) }
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onGenerateClicked,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            enabled = isReady
        ) {
            Text("Generate Magic Resume ✨", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────
// UTILITIES & NETWORK
// ──────────────────────────────────────────────────────────────────────────

@Composable
fun UploadBox(fileName: String?, hintText: String, onClicked: () -> Unit) {
    val isUploaded = fileName != null
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClicked() },
        shape = RoundedCornerShape(12.dp),
        color = if (isUploaded) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isUploaded) MaterialTheme.colorScheme.primary else Color.LightGray)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isUploaded) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                contentDescription = null,
                tint = if (isUploaded) MaterialTheme.colorScheme.primary else Color.Gray,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = fileName ?: "Upload File", fontWeight = FontWeight.Bold, color = if (isUploaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                if (!isUploaded) Text(text = hintText, fontSize = 12.sp, color = Color.Gray)
            }
        }
    }
}

fun getFileName(context: Context, uri: Uri): String {
    var result: String? = null
    if (uri.scheme == "content") {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) result = it.getString(it.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if (cut != -1) result = result?.substring(cut + 1)
    }
    return result ?: "document.pdf"
}

// --- NEW: LOCAL PDF EXTRACTION HELPER ---
fun extractTextFromPdf(context: Context, uri: Uri): String {
    // PDFBox requires initialization before use
    PDFBoxResourceLoader.init(context)

    return try {
        context.contentResolver.openInputStream(uri)?.use { inputStream: InputStream ->
            val document = PDDocument.load(inputStream)
            val stripper = PDFTextStripper()
            val text = stripper.getText(document)
            document.close()
            text
        } ?: ""
    } catch (e: Exception) {
        Log.e("PDFExtraction", "Error extracting PDF: ${e.message}")
        e.printStackTrace()
        ""
    }
}

// --- THE SIMPLE JSON NETWORK CALL ---
suspend fun fetchSkillsFromBackend(jdText: String): List<String> {
    return withContext(Dispatchers.IO) {
        try {
            // ✅ USING YOUR DIRECT HUGGING FACE API URL
            val serverUrl = "https://learnopolis-jobpulse-bouncer.hf.space/api/extract-skills"
            val url = URL(serverUrl)

            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true

            // Package the text into JSON
            val jsonPayload = JSONObject().apply {
                put("jd_text", jdText)
            }

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(jsonPayload.toString())
                writer.flush()
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonResponse = JSONObject(response)
                val skillsArray = jsonResponse.getJSONArray("skills")

                val extracted = mutableListOf<String>()
                for (i in 0 until skillsArray.length()) {
                    extracted.add(skillsArray.getString(i))
                }
                extracted
            } else {
                Log.e("Network", "Server responded with code: ${connection.responseCode}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e("Network", "Exception during API call: ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }
}