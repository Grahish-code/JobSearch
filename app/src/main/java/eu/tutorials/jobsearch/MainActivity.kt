package eu.tutorials.jobsearch

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel // <-- NEW IMPORT
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import eu.tutorials.jobsearch.model.JobApplication
import eu.tutorials.jobsearch.model.ResumeViewModel
import eu.tutorials.jobsearch.screen.AuthScreen
import eu.tutorials.jobsearch.screen.DashboardScreen
import eu.tutorials.jobsearch.screen.ProfileScreen
import eu.tutorials.jobsearch.screen.ResumeScreen
import eu.tutorials.jobsearch.screen.ResumeResultScreen // <-- NEW IMPORT
import eu.tutorials.jobsearch.screen.SetupWizardScreen

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // 1. Create the Navigation Controller
                    val navController = rememberNavController()

                    // --- NEW: Initialize the shared Resume ViewModel ---
                    val resumeViewModel: ResumeViewModel = viewModel()

                    // 2. Define the Navigation Graph
                    val startDestination = if (auth.currentUser != null) "dashboard" else "auth"

                    NavHost(navController = navController, startDestination = startDestination) {

                        // --- AUTH SCREEN ---
                        composable("auth") {
                            AuthScreen(
                                onAuthAction = { email, password, userName, domain, isLogin ->

                                    if (email.isBlank() || password.isBlank()) {
                                        Toast.makeText(this@MainActivity, "Email and password cannot be empty", Toast.LENGTH_SHORT).show()
                                        return@AuthScreen
                                    }

                                    if (isLogin) {
                                        auth.signInWithEmailAndPassword(email, password)
                                            .addOnCompleteListener(this@MainActivity) { task ->
                                                if (task.isSuccessful) {
                                                    val userId = auth.currentUser?.uid ?: return@addOnCompleteListener

                                                    db.collection("users").document(userId).get()
                                                        .addOnSuccessListener { document ->
                                                            val isSetupComplete = document.getBoolean("isSetupComplete") ?: false

                                                            if (isSetupComplete) {
                                                                navController.navigate("dashboard") { popUpTo("auth") { inclusive = true } }
                                                            } else {
                                                                navController.navigate("setup") { popUpTo("auth") { inclusive = true } }
                                                            }
                                                        }
                                                        .addOnFailureListener {
                                                            Toast.makeText(this@MainActivity, "Failed to fetch profile", Toast.LENGTH_SHORT).show()
                                                        }
                                                } else {
                                                    Toast.makeText(this@MainActivity, "Login Failed: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                    } else {
                                        auth.createUserWithEmailAndPassword(email, password)
                                            .addOnCompleteListener(this@MainActivity) { task ->
                                                if (task.isSuccessful) {
                                                    val user = auth.currentUser

                                                    if (user != null) {
                                                        val userProfile = hashMapOf(
                                                            "email" to email,
                                                            "userName" to userName,
                                                            "industry" to domain,
                                                            "isSetupComplete" to false
                                                        )

                                                        db.collection("users").document(user.uid)
                                                            .set(userProfile)
                                                            .addOnSuccessListener {
                                                                navController.navigate("setup") {
                                                                    popUpTo("auth") { inclusive = true }
                                                                }
                                                            }
                                                            .addOnFailureListener { e ->
                                                                Toast.makeText(this@MainActivity, "Database Error: ${e.message}", Toast.LENGTH_LONG).show()
                                                            }
                                                    }
                                                } else {
                                                    Toast.makeText(this@MainActivity, "Sign Up Failed: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                    }
                                }
                            )
                        }

                        // --- SETUP WIZARD SCREEN ---
                        composable("setup") {
                            var userDomain by remember { mutableStateOf("Others") }
                            var forwardingUrl by remember { mutableStateOf<String?>(null) }

                            DisposableEffect(Unit) {
                                val userId = auth.currentUser?.uid
                                var listenerRegistration: ListenerRegistration? = null

                                if (userId != null) {
                                    db.collection("users").document(userId).get()
                                        .addOnSuccessListener { document ->
                                            userDomain = document.getString("industry") ?: "Others"
                                        }

                                    listenerRegistration = db.collection("users").document(userId)
                                        .addSnapshotListener { snapshot, error ->
                                            if (error == null && snapshot != null && snapshot.exists()) {
                                                forwardingUrl = snapshot.getString("forwardingUrl")
                                            }
                                        }
                                }
                                onDispose {
                                    listenerRegistration?.remove()
                                }
                            }

                            SetupWizardScreen(
                                userDomain = userDomain,
                                interceptedUrl = forwardingUrl,
                                onSetupCompleted = {
                                    val user = auth.currentUser
                                    if (user != null) {
                                        db.collection("users").document(user.uid)
                                            .update("isSetupComplete", true)
                                            .addOnSuccessListener {
                                                navController.navigate("dashboard") {
                                                    popUpTo("setup") { inclusive = true }
                                                }
                                            }
                                    }
                                },
                                onSkipClicked = {
                                    navController.navigate("dashboard") {
                                        popUpTo("setup") { inclusive = true }
                                    }
                                }
                            )
                        }

                        // --- DASHBOARD SCREEN ---
                        composable("dashboard") {
                            var jobsList by remember { mutableStateOf<List<JobApplication>>(emptyList()) }

                            DisposableEffect(Unit) {
                                val userId = auth.currentUser?.uid
                                var listenerRegistration: ListenerRegistration? = null

                                if (userId != null) {
                                    listenerRegistration = db.collection("users").document(userId).collection("applications")
                                        .addSnapshotListener { snapshot, error ->
                                            if (error == null && snapshot != null) {
                                                val fetchedJobs = snapshot.documents.mapNotNull { doc ->
                                                    try {
                                                        JobApplication(
                                                            id = doc.id,
                                                            companyName = doc.getString("companyName") ?: "Unknown Company",
                                                            jobRole = doc.getString("jobRole") ?: "Unknown Role",
                                                            status = doc.getString("status") ?: "Unknown",
                                                            dateApplied = doc.getString("dateApplied") ?: "Recent",
                                                            sourcePlatform = doc.getString("sourcePlatform") ?: "Direct Email",
                                                            domainCategory = doc.getString("domainCategory") ?: "Other",
                                                            coreTech = (doc.get("coreTech") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                                                            interpretation = doc.getString("interpretation") ?: ""
                                                        )
                                                    } catch (e: Exception) {
                                                        null
                                                    }
                                                }
                                                jobsList = fetchedJobs.reversed()
                                            }
                                        }
                                }
                                onDispose {
                                    listenerRegistration?.remove()
                                }
                            }

                            DashboardScreen(
                                jobs = jobsList,
                                onProfileClick = {
                                    navController.navigate("profile")
                                },
                                onResumeClick = {
                                    navController.navigate("resume")
                                }
                            )
                        }

                        // --- PROFILE SCREEN ---
                        composable("profile") {
                            ProfileScreen(
                                onBackClicked = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        // --- RESUME SCREEN ---
                        composable("resume") {
                            ResumeScreen(
                                viewModel = resumeViewModel, // <-- PASSED VIEWMODEL
                                onBackClicked = {
                                    navController.popBackStack()
                                },
                                onNavigateToResults = { // <-- ADDED NAVIGATION CALLBACK
                                    navController.navigate("resume_results")
                                }
                            )
                        }

                        // --- NEW: RESUME RESULT SCREEN ---
                        composable("resume_results") {
                            ResumeResultScreen(
                                viewModel = resumeViewModel, // <-- SHARED VIEWMODEL
                                onBackClicked = {
                                    // Pops back to the Resume Builder Input
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}