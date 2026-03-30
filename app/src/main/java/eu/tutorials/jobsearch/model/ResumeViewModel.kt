package eu.tutorials.jobsearch.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class ResumeViewModel : ViewModel() {
    // Inputs from ResumeScreen
    var jdText by mutableStateOf("")
    var baseResumeText by mutableStateOf("")
    var skillRatings by mutableStateOf<Map<String, Int>>(emptyMap())

    // Outputs from Gemini
    var generatedLatex by mutableStateOf<String?>(null)
    var suggestedProjects by mutableStateOf<List<String>>(emptyList())
    var skillsToFocus by mutableStateOf<List<String>>(emptyList())

    // UI State
    var isGenerating by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)
}