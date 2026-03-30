package eu.tutorials.jobsearch.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description // <-- Added Description icon for Resume
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.tutorials.jobsearch.model.JobApplication
import eu.tutorials.jobsearch.components.JobCard
import eu.tutorials.jobsearch.components.StatCard
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    jobs: List<JobApplication>,
    onProfileClick: () -> Unit,
    onResumeClick: () -> Unit // <-- NEW: Added navigation callback for Resume
) {
    var selectedCategory by remember { mutableStateOf("Applied") }
    var expandedCompanies by remember { mutableStateOf(setOf<String>()) }

    // Analytics Header Math
    val appliedCount = jobs.count { it.status.equals("Applied", ignoreCase = true) }
    val interviewCount = jobs.count { it.status.equals("Interview", ignoreCase = true) }
    val selectionCount = jobs.count { it.status.equals("Selection", ignoreCase = true) }
    val rejectionCount = jobs.count { it.status.equals("Rejection", ignoreCase = true) }
    val opportunityCount = jobs
        .filter { it.status.equals("Opportunity", ignoreCase = true) }
        .groupBy { "${it.companyName.lowercase().trim()}-${it.jobRole.lowercase().trim()}" }
        .size

    val filteredJobs = jobs.filter { it.status.equals(selectedCategory, ignoreCase = true) }

    Scaffold(
        topBar = {
            // The "Frosted Glass" Wrapper
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF3E8FF).copy(alpha = 0.85f),
                                Color(0xFFE0E7FF).copy(alpha = 0.85f)
                            )
                        )
                    )
            ) {
                TopAppBar(
                    title = {
                        Text(
                            "JobPulse Tracker",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF311B92)
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        actionIconContentColor = Color(0xFF311B92)
                    ),
                    actions = {
                        // --- NEW: Resume Button ---
                        IconButton(onClick = onResumeClick) {
                            Icon(Icons.Default.Description, contentDescription = "Resume")
                        }
                        // --- Existing Profile Button ---
                        IconButton(onClick = onProfileClick) {
                            Icon(Icons.Default.Person, contentDescription = "Profile")
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {

            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    StatCard(
                        title = "Applied", count = appliedCount, color = Color.Blue,
                        isSelected = selectedCategory == "Applied",
                        onClick = { selectedCategory = "Applied"; expandedCompanies = emptySet() }
                    )
                }
                item {
                    StatCard(
                        title = "Interviews", count = interviewCount, color = Color(0xFF9C27B0),
                        isSelected = selectedCategory == "Interview",
                        onClick = { selectedCategory = "Interview"; expandedCompanies = emptySet() }
                    )
                }
                item {
                    StatCard(
                        title = "Offers", count = selectionCount, color = Color(0xFF00C853),
                        isSelected = selectedCategory == "Selection",
                        onClick = { selectedCategory = "Selection"; expandedCompanies = emptySet() }
                    )
                }
                item {
                    StatCard(
                        title = "Rejections", count = rejectionCount, color = Color.Red,
                        isSelected = selectedCategory == "Rejection",
                        onClick = { selectedCategory = "Rejection"; expandedCompanies = emptySet() }
                    )
                }
                item {
                    StatCard(
                        title = "Opportunities", count = opportunityCount, color = Color.DarkGray,
                        isSelected = selectedCategory == "Opportunity",
                        onClick = {
                            selectedCategory = "Opportunity"; expandedCompanies = emptySet()
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredJobs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No $selectedCategory items yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    if (selectedCategory.equals("Opportunity", ignoreCase = true)) {
                        item {
                            Box(modifier = Modifier.fillParentMaxSize()) {
                                OpportunitySection(
                                    opportunities = filteredJobs,
                                    onDeleteJob = { job ->
                                        // THE FIX: Replaced TODO() with actual delete logic
                                        val userId = FirebaseAuth.getInstance().currentUser?.uid
                                        if (userId != null) {
                                            FirebaseFirestore.getInstance()
                                                .collection("users").document(userId)
                                                .collection("applications").document(job.id)
                                                .delete()
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        items(filteredJobs) { job ->
                            JobCard(
                                job = job,
                                onDeleteClick = {
                                    val userId = FirebaseAuth.getInstance().currentUser?.uid
                                    if (userId != null) {
                                        // Deletes the exact job document from Firebase
                                        FirebaseFirestore.getInstance()
                                            .collection("users").document(userId)
                                            .collection("applications").document(job.id)
                                            .delete()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}