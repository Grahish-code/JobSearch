package eu.tutorials.jobsearch.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.tutorials.jobsearch.model.JobApplication
import eu.tutorials.jobsearch.components.JobCard
import eu.tutorials.jobsearch.components.CategoryChip
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// --- NEW: Added onDeleteJob parameter ---
fun OpportunitySection(opportunities: List<JobApplication>, onDeleteJob: (JobApplication) -> Unit) {

    // --- 1. DEDUPLICATION MAGIC ---
    val uniqueOps = remember(opportunities) {
        opportunities.groupBy { "${it.companyName.lowercase().trim()}-${it.jobRole.lowercase().trim()}" }
            .map { it.value.first() }
    }

    // --- STATES ---
    var searchQuery by remember { mutableStateOf("") }
    var selectedDomain by remember { mutableStateOf("All Domains") }
    var expandedStartupCompanies by remember { mutableStateOf(setOf<String>()) }

    val availableDomains = listOf("All Domains") + uniqueOps.map { it.domainCategory }.filter { it.isNotBlank() }.distinct()

    // --- 2. FILTERING LOGIC ---
    val filteredOps = uniqueOps.filter { job ->
        val matchesSearch = job.companyName.contains(searchQuery, ignoreCase = true) || job.jobRole.contains(searchQuery, ignoreCase = true)
        val matchesDomain = selectedDomain == "All Domains" || job.domainCategory.equals(selectedDomain, ignoreCase = true)
        matchesSearch && matchesDomain
    }

    // --- 3. THE "NEW ARRIVALS" (STRICT TIMESTAMP FILTERING) ---
    val newestDrops = remember(filteredOps) {
        val parser = SimpleDateFormat("HH-mm dd/MM/yyyy", Locale.US)

        filteredOps.mapNotNull { job ->
            try {
                // Try to parse the new strict timestamp from Python
                val parsedDate = parser.parse(job.dateApplied)
                if (parsedDate != null) {
                    // If successful, pair the job with its exact time in milliseconds
                    Pair(job, parsedDate.time)
                } else {
                    null // Ignore if null
                }
            } catch (e: Exception) {
                // COMPLETELY IGNORE "Today", "Recent", or old formats!
                null
            }
        }
            .sortedByDescending { it.second } // Sort newest first based on exact milliseconds
            .map { it.first } // Extract just the job object back out
            .take(10) // Keep only the absolute freshest 10
    }

    // --- 4. THE TIERED COMPANY LISTS ---
    val topTechNames = listOf("google", "amazon", "meta", "apple", "microsoft", "netflix", "adobe", "barclays")
    val enterpriseNames = listOf("tcs", "capgemini", "deloitte", "accenture", "cognizant", "infosys", "wipro", "ibm", "oracle")

    val topTechJobs = filteredOps.filter { topTechNames.any { name -> it.companyName.contains(name, ignoreCase = true) } }
    val enterpriseJobs = filteredOps.filter { enterpriseNames.any { name -> it.companyName.contains(name, ignoreCase = true) } }
    val startupJobs = filteredOps.filter { job ->
        !topTechNames.any { job.companyName.contains(it, ignoreCase = true) } &&
                !enterpriseNames.any { job.companyName.contains(it, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            placeholder = { Text("Search companies or roles...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            shape = MaterialTheme.shapes.medium,
            singleLine = true
        )

        // Domain Filter Row
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(availableDomains) { domain ->
                CategoryChip(
                    text = domain,
                    isSelected = selectedDomain == domain,
                    onClick = {
                        selectedDomain = domain
                        expandedStartupCompanies = emptySet()
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // --- SECTION: LATEST DROPS ---
            if (newestDrops.isNotEmpty() && searchQuery.isEmpty()) {
                item {
                    Text(
                        text = "🔥 Fresh Drops",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(newestDrops) { job ->
                            Box(modifier = Modifier.fillParentMaxWidth(if (newestDrops.size > 1) 0.85f else 1f)) {
                                // --- NEW: Added Delete Callback ---
                                JobCard(
                                    job = job,
                                    onDeleteClick = { onDeleteJob(job) }
                                )
                            }
                        }
                    }
                }
            }

            fun renderTier(title: String, jobs: List<JobApplication>, isCollapsible: Boolean = false) {
                if (jobs.isNotEmpty()) {
                    item {
                        Text(
                            text = title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val grouped = jobs.groupBy { it.companyName }
                    grouped.forEach { (company, companyJobs) ->

                        if (isCollapsible) {
                            // --- FOLDER VIEW (For Startups) ---
                            val isExpanded = expandedStartupCompanies.contains(company)
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            expandedStartupCompanies = if (isExpanded) expandedStartupCompanies - company else expandedStartupCompanies + company
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = company,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (isExpanded && companyJobs.size > 1) {
                                                    Text(
                                                        text = "Slide to see more →",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${companyJobs.size}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            if (isExpanded) {
                                item {
                                    LazyRow(
                                        contentPadding = PaddingValues(start = 12.dp, top = 4.dp, bottom = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(companyJobs) { job ->
                                            Box(modifier = Modifier.fillParentMaxWidth(if (companyJobs.size > 1) 0.85f else 1f)) {
                                                // --- NEW: Added Delete Callback ---
                                                JobCard(
                                                    job = job,
                                                    onDeleteClick = { onDeleteJob(job) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // --- FLAT VIEW (For VIP & Enterprise) ---
                            item {
                                Column(modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                                    Text(
                                        text = company,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (companyJobs.size > 1) {
                                        Text(
                                            text = "Slide to see more →",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(companyJobs) { job ->
                                        Box(modifier = Modifier.fillParentMaxWidth(if (companyJobs.size > 1) 0.85f else 1f)) {
                                            // --- NEW: Added Delete Callback ---
                                            JobCard(
                                                job = job,
                                                onDeleteClick = { onDeleteJob(job) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            renderTier("🏆 Top Tech (MAANG+)", topTechJobs, isCollapsible = false)
            renderTier("🏢 Major Enterprise", enterpriseJobs, isCollapsible = false)
            renderTier("🚀 Startups & Others", startupJobs, isCollapsible = true)
        }
    }
}