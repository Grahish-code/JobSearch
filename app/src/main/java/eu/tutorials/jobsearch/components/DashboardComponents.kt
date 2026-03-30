package eu.tutorials.jobsearch.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.tutorials.jobsearch.model.JobApplication
import androidx.compose.runtime.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Locale


@Composable
fun CategoryChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray)
    ) {
        Text(
            text = text,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp
        )
    }
}

fun formatDisplayDate(rawDate: String): String {
    return try {
        // Looks for the exact timestamp format we built in Python
        val parser = SimpleDateFormat("HH-mm dd/MM/yyyy", Locale.US)
        // Formats it cleanly for the human eye (e.g., "Mar 17, 2026")
        val formatter = SimpleDateFormat("MMM dd, yyyy", Locale.US)
        val parsedDate = parser.parse(rawDate)
        parsedDate?.let { formatter.format(it) } ?: rawDate
    } catch (e: Exception) {
        // If it's an old entry like "Today" or "Recent", just show it as is
        rawDate
    }
}

// --- UPDATED JOBCARD WITH LONG-PRESS DELETION ---
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JobCard(job: JobApplication, onDeleteClick: () -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val statusColor = when (job.status.lowercase()) {
        "applied" -> Color.Blue
        "opportunity" -> Color(0xFFFFA500)
        "interview" -> Color(0xFF9C27B0)
        "selection" -> Color(0xFF00C853)
        "rejection" -> Color.Red
        else -> Color.Gray
    }

    val shortDatePrefix = when (job.status.lowercase()) {
        "opportunity" -> "Spotted:"
        "applied" -> "Confirmed:"
        "interview" -> "Invite:"
        "selection" -> "Offer:"
        "rejection" -> "Update:"
        else -> "Logged:"
    }

    // Pass the raw backend string through our UI cleaner
    val cleanDisplayDate = formatDisplayDate(job.dateApplied)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { showDialog = true },
                onLongClick = { showDeleteDialog = true }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Text(
                text = job.companyName,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = job.jobRole,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = statusColor.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = job.status.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Via ${job.sourcePlatform}", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                // Use the clean date here!
                Text(text = "$shortDatePrefix $cleanDisplayDate", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
        }
    }

    // Standard Info Dialog
    if (showDialog) {
        JobDetailsDialog(job = job, statusColor = statusColor, onDismiss = { showDialog = false })
    }

    // NEW: Delete Confirmation Dialog
    if (showDeleteDialog) {
        val isOpportunity = job.status.lowercase() == "opportunity"
        val dialogText = if (isOpportunity) "Not interested in this" else "Remove"

        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Application", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to $dialogText?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteClick() // Triggers the deletion in your DashboardScreen
                }) {
                    Text(dialogText, color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

// --- THE POPUP DIALOG (Skills remain visible here) ---
@Composable
fun JobDetailsDialog(job: JobApplication, statusColor: Color, onDismiss: () -> Unit) {

    val dialogDatePrefix = when (job.status.lowercase()) {
        "opportunity" -> "Spotted On:"
        "applied" -> "Email Received:"
        "interview" -> "Invite Received:"
        "selection" -> "Offer Received:"
        "rejection" -> "Update Received:"
        else -> "Logged On:"
    }

    // Clean it for the dialog too
    val cleanDisplayDate = formatDisplayDate(job.dateApplied)

    Dialog(onDismissRequest = { onDismiss() }) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp)
            ) {
                // Header
                Text(
                    text = job.companyName,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))

                // Full Job Role
                Text(
                    text = job.jobRole,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 28.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Status Badge
                Surface(
                    color = statusColor.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = "Status: ${job.status.uppercase()}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = statusColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Details List using the clean date
                Text(text = "🕒 $dialogDatePrefix $cleanDisplayDate", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "🌐 Source: ${job.sourcePlatform}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "📂 Domain: ${job.domainCategory}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)

                // Skills (Kept here for deep-dive viewing)
                if (job.coreTech.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "🛠️ Required Skills:", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(job.coreTech) { tech ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = tech,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                // --- AI SUMMARY SECTION ---
                Text(
                    text = "✨ AI Summary",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val summaryText = if (job.interpretation.isNullOrBlank()) {
                    "For more detail kindly check your email."
                } else {
                    job.interpretation
                }

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = summaryText,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                        fontStyle = if (job.interpretation.isNullOrBlank()) FontStyle.Italic else FontStyle.Normal,
                        modifier = Modifier.padding(12.dp).fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Close Button
                Button(
                    onClick = { onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    count: Int,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(100.dp)
            .height(80.dp)
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 6.dp else 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) color else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 0.dp else 1.dp,
            color = if (isSelected) Color.Transparent else color.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = count.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isSelected) Color.White else color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}