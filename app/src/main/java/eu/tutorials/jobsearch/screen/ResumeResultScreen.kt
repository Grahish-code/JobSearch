package eu.tutorials.jobsearch.screen

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Warning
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
import eu.tutorials.jobsearch.model.ResumeViewModel
import eu.tutorials.jobsearch.services.GeminiService
import eu.tutorials.jobsearch.services.ResumeGenerationResult
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResumeResultScreen(
    viewModel: ResumeViewModel,
    onBackClicked: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // State for the PDF compilation button
    var isCompiling by remember { mutableStateOf(false) }

    // --- TRIGGER AI ON SCREEN LOAD ---
    LaunchedEffect(Unit) {
        // Only trigger if we haven't already generated the LaTeX
        if (viewModel.generatedLatex == null && !viewModel.isGenerating) {
            viewModel.isGenerating = true
            viewModel.errorMessage = null

            val result = GeminiService.generateTailoredResume(
                jdText = viewModel.jdText,
                baseResumeText = viewModel.baseResumeText,
                skillRatings = viewModel.skillRatings
            )

            when (result) {
                is ResumeGenerationResult.Success -> {
                    viewModel.generatedLatex = result.latexCode
                    viewModel.suggestedProjects = result.projectSuggestions
                    viewModel.skillsToFocus = result.skillsToFocus
                }
                is ResumeGenerationResult.Error -> {
                    viewModel.errorMessage = result.message
                }
            }
            viewModel.isGenerating = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your Tailored Profile", fontWeight = FontWeight.ExtraBold) },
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
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {

            // --- STATE 1: LOADING ---
            if (viewModel.isGenerating) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(64.dp), strokeWidth = 6.dp)
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("AI is rewriting your resume...", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Aligning your skills with the Job Description", color = Color.Gray)
                }
            }
            // --- STATE 2: ERROR ---
            else if (viewModel.errorMessage != null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Warning, contentDescription = "Error", tint = Color.Red, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Generation Failed", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(viewModel.errorMessage!!, color = Color.Gray, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = onBackClicked) { Text("Go Back & Try Again") }
                }
            }
            // --- STATE 3: SUCCESS ---
            else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    // Success Header
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Success", tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text("Resume Tailored Successfully!", fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                Text("Your LaTeX code is ready to compile.", fontSize = 12.sp, color = Color(0xFF388E3C))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Strategic Insights: Projects
                    Text("🚀 Recommended Projects", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Build these to perfectly match the JD gaps:", fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    viewModel.suggestedProjects.forEach { project ->
                        InsightCard(icon = Icons.Default.Build, text = project)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Strategic Insights: Skills
                    Text("🎯 Target Skills", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Focus your learning on these key areas:", fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    viewModel.skillsToFocus.forEach { skill ->
                        InsightCard(icon = Icons.Default.Lightbulb, text = skill)
                    }

                    Spacer(modifier = Modifier.height(40.dp))

                    // --- PDF COMPILATION BUTTON ---
                    Button(
                        onClick = {
                            isCompiling = true
                            coroutineScope.launch {
                                val uri = LatexService.compileAndDownloadPdf(
                                    context = context,
                                    latexCode = viewModel.generatedLatex!!
                                )
                                isCompiling = false

                                if (uri != null) {
                                    Toast.makeText(context, "Saved to Downloads!", Toast.LENGTH_SHORT).show()
                                    LatexService.openPdf(context, uri)
                                } else {
                                    Toast.makeText(context, "LaTeX Compilation Failed. Check syntax.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isCompiling
                    ) {
                        if (isCompiling) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Compiling PDF on Cloud...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Download & View PDF 📄", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun InsightCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 20.sp)
        }
    }
}