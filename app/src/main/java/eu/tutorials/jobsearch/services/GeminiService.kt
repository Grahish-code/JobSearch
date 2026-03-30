package eu.tutorials.jobsearch.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiService {
    // Your provided API Key
    private const val API_KEY = "AIzaSyCJrudvpTaGdXBQ7QrV33q3-Ugvo7cUl0E"
    private const val MODEL = "gemini-2.5-flash"
    private const val URL_STRING = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$API_KEY"

    // --- THE DYNAMIC LATEX TEMPLATE ---
    // Personal info removed. Structural loops added via [AI INSTRUCTIONS] to prevent hallucinations.
    private const val LATEX_TEMPLATE = """
\documentclass[a4paper,10pt]{article}
\usepackage[utf8]{inputenc}
\usepackage[margin=0.5in]{geometry}
\usepackage{titlesec}
\usepackage{enumitem}
\usepackage{hyperref}
\usepackage{fancyhdr}
\usepackage{graphicx}
\usepackage[usenames,dvipsnames]{color}
\usepackage{array}
\newcommand{\faExternalLink}{\textsuperscript{\tiny[link]}}

\pagestyle{fancy}
\fancyhf{}
\renewcommand{\headrulewidth}{0pt}
\renewcommand{\footrulewidth}{0pt}

\urlstyle{same}
\raggedright

\titleformat{\section}[block]{\bfseries\scshape\large\raggedright}{}{0em}{}[\vspace{-3pt}\titlerule]
\titlespacing{\section}{0pt}{4pt}{2pt}

\newcommand{\resumeItem}[1]{\item \small{#1}}
\newcommand{\resumeSubheading}[4]{
  \vspace{2pt}
  \item
    \begin{tabular*}{\textwidth}{@{}l@{\extracolsep{\fill}}r@{}}
      \textbf{#1} & \textbf{#2} \\
      \textit{#3} & \textit{#4} \\
    \end{tabular*}
  \vspace{-5pt}
}
\newcommand{\resumeItemListStart}{\begin{itemize}[leftmargin=1.2em,labelsep=0.3em,itemsep=1pt,topsep=1pt]}
\newcommand{\resumeItemListEnd}{\end{itemize}\vspace{-4pt}}
\newcommand{\resumeSubHeadingListStart}{\begin{itemize}[leftmargin=0em,itemsep=3pt,topsep=3pt]}
\newcommand{\resumeSubHeadingListEnd}{\end{itemize}}

\begin{document}

\begin{center}
    {\LARGE \textbf{{USER_FULL_NAME}}} \\
    \href{mailto:{USER_EMAIL}}{{USER_EMAIL}} \,|\, 
    \href{{USER_LINKEDIN_URL}}{linkedin} \,|\, 
    \href{{USER_GITHUB_URL}}{github} \\[0.3em]
    {USER_PHONE} \,|\, {USER_LOCATION}
\end{center}

\section*{Summary}
{TAILORED_SUMMARY_BASED_ON_JD}

\section*{Technical Skills}
\resumeItemListStart
% [AI INSTRUCTION: Categorize the user's skills here based on their base resume and self-ratings]
\resumeItem{\textbf{Programming Languages}: {LANGUAGES}}
\resumeItem{\textbf{Frameworks \& Libraries}: {FRAMEWORKS}}
\resumeItem{\textbf{Tools \& Domains}: {TOOLS}}
\resumeItemListEnd

\section*{Professional Experience}
\resumeSubHeadingListStart
% [AI INSTRUCTION: Output exactly the number of jobs present in the Base Resume. DO NOT invent jobs.]
% [AI INSTRUCTION: Use this exact format for EACH job:]
% \resumeSubheading{Company Name}{Dates}{Role}{Location}
% \resumeItemListStart
%   \resumeItem{Tailored bullet point 1}
%   \resumeItem{Tailored bullet point 2}
% \resumeItemListEnd
\resumeSubHeadingListEnd

\section*{Technical Projects}
\resumeSubHeadingListStart
% [AI INSTRUCTION: Output exactly the number of projects present in the Base Resume. DO NOT INVENT PROJECTS.]
% [AI INSTRUCTION: Enhance the descriptions to match the Job Description, but keep the core project real.]
% [AI INSTRUCTION: Use this exact format for EACH project:]
% \resumeSubheading{Project Name \href{Project URL}{\faExternalLink}}{Dates}{Tech Stack}{}
% \resumeItemListStart
%   \resumeItem{Tailored bullet point 1}
%   \resumeItem{Tailored bullet point 2}
% \resumeItemListEnd
\resumeSubHeadingListEnd

\section*{Education}
\resumeSubHeadingListStart
% [AI INSTRUCTION: Insert user's actual education from Base Resume]
% \resumeSubheading{Institution}{Dates}{Degree}{Location}
\resumeSubHeadingListEnd

\section*{Certifications \& Recognition}
\resumeItemListStart
% [AI INSTRUCTION: Insert user's actual certifications from Base Resume]
% \resumeItem{Certification Name}
\resumeItemListEnd

\end{document}
    """

    suspend fun generateTailoredResume(
        jdText: String,
        baseResumeText: String,
        skillRatings: Map<String, Int>
    ): ResumeGenerationResult {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = """
                    You are an expert technical recruiter and ATS resume writer.
                    
                    TASK:
                    1. Read the provided Job Description, the candidate's Base Resume, and their Self-Rated Skills.
                    2. Rewrite the Base Resume to perfectly target the Job Description. Highlight the skills they rated highly (4 or 5).
                    3. Format the rewritten resume EXACTLY into the provided LaTeX template. 
                    
                    ANTI-HALLUCINATION RULES (CRITICAL):
                    - Do NOT invent, fabricate, or hallucinate experiences, jobs, or projects.
                    - If the Base Resume has 2 projects, output exactly 2 projects.
                    - If the Base Resume is missing contact info, use placeholder text like "N/A".
                    - You may rewrite and optimize the bullet points to sound more professional and match the JD, but the underlying truth of the project/job must remain the same.
                    
                    LATEX SAFETY RULES:
                    - Do NOT break the LaTeX syntax. 
                    - Escape special LaTeX characters like &, %, $, _ (e.g., write \&, \%, \$, \_).
                    - Ensure the LaTeX code compiles perfectly.
                    
                    EXTRACTION TASK:
                    - Suggest 1 or 2 specific new projects the candidate SHOULD build in the future to fill any gaps in their resume based on the JD requirements.
                    - Suggest the top skills from the JD they need to focus on learning/improving.
                    
                    OUTPUT FORMAT:
                    Return ONLY a raw JSON object (no markdown, no backticks) with EXACTLY these keys:
                    {
                        "latex_code": "The complete, compiling LaTeX string using the template.",
                        "project_suggestions": ["Build a microservice using Spring Boot", "Create a CI/CD pipeline"],
                        "skills_to_focus": ["Docker", "Kubernetes"]
                    }
                    
                    --- INPUTS ---
                    LATEX TEMPLATE:
                    $LATEX_TEMPLATE
                    
                    JOB DESCRIPTION:
                    $jdText
                    
                    BASE RESUME:
                    $baseResumeText
                    
                    USER SKILL RATINGS (1-5):
                    $skillRatings
                """.trimIndent()

                val url = URL(URL_STRING)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true

                val payload = JSONObject().apply {
                    put("contents", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("text", prompt)
                                })
                            })
                        })
                    })
                    put("generationConfig", JSONObject().apply {
                        put("responseMimeType", "application/json")
                        put("temperature", 0.2) // Low temperature for high factual accuracy
                    })
                }

                OutputStreamWriter(connection.outputStream).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val rootObj = JSONObject(response)

                    val candidates = rootObj.getJSONArray("candidates")
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.getJSONObject("content")
                    val parts = content.getJSONArray("parts")
                    val textReply = parts.getJSONObject(0).getString("text")

                    // Parse the JSON inside Gemini's response
                    val jsonResponse = JSONObject(textReply)

                    val projectsArray = jsonResponse.optJSONArray("project_suggestions")
                    val projectsList = mutableListOf<String>()
                    if (projectsArray != null) {
                        for (i in 0 until projectsArray.length()) projectsList.add(projectsArray.getString(i))
                    }

                    val skillsArray = jsonResponse.optJSONArray("skills_to_focus")
                    val skillsList = mutableListOf<String>()
                    if (skillsArray != null) {
                        for (i in 0 until skillsArray.length()) skillsList.add(skillsArray.getString(i))
                    }

                    ResumeGenerationResult.Success(
                        latexCode = jsonResponse.optString("latex_code", ""),
                        projectSuggestions = projectsList,
                        skillsToFocus = skillsList
                    )
                } else {
                    val errorResponse = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "Unknown HTTP Error"
                    ResumeGenerationResult.Error("HTTP ${connection.responseCode}: $errorResponse")
                }

            } catch (e: Exception) {
                e.printStackTrace()
                ResumeGenerationResult.Error(e.message ?: "Unknown error occurred during AI generation.")
            }
        }
    }
}

sealed class ResumeGenerationResult {
    data class Success(
        val latexCode: String,
        val projectSuggestions: List<String>,
        val skillsToFocus: List<String>
    ) : ResumeGenerationResult()
    data class Error(val message: String) : ResumeGenerationResult()
}