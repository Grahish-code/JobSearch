package eu.tutorials.jobsearch.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SetupWizardScreen(
    userDomain: String,
    interceptedUrl: String?, // CHANGED: Now expects the URL string from Firebase
    onSetupCompleted: () -> Unit,
    onSkipClicked: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 5 })
    val coroutineScope = rememberCoroutineScope()

    // Prevent swiping past step 2 if the URL hasn't arrived
    val canScrollForward = if (pagerState.currentPage == 2) interceptedUrl != null else true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar: Skip Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onSkipClicked) {
                Text("Skip for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Main Content: Swipeable Cards
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = canScrollForward,
            modifier = Modifier.weight(1f)
        ) { page ->
            when (page) {
                0 -> InfoCard(
                    icon = Icons.Default.AutoAwesome,
                    title = "Automate Job Tracking",
                    description = "JobPulse securely reads your application receipts and interview invites.\n\n🔒 Privacy First: We set up a strict filter so your personal emails remain 100% hidden."
                )
                1 -> InfoCard(
                    icon = Icons.Default.Settings,
                    title = "Step 1: Open Settings",
                    description = "Open Gmail on a computer.\n\n1. Click the Gear icon ⚙️ (top right)\n2. Click 'See all settings'\n3. Go to the 'Forwarding and POP/IMAP' tab."
                )
                2 -> VerificationCard(
                    icon = Icons.Default.MarkEmailRead,
                    title = "Step 2: Link Inbox",
                    description = "Click 'Add a forwarding address' and paste our engine address below. \n\nWe will intercept the verification link for you!",
                    textToCopy = "jobpluse.inbox@gmail.com",
                    label = "Engine Address",
                    isReady = interceptedUrl != null // Update UI when URL arrives
                )
                3 -> CopyCard(
                    icon = Icons.Default.FilterAlt,
                    title = "Step 3: The Filter",
                    description = "Let's ensure we ONLY get job emails.\n\nGo to the 'Filters' tab and click 'Create a new filter'.\n\nPaste this exact code into the 'Has the words' box (leave 'From' empty):",
                    textToCopy = generateSmartFilter(userDomain),
                    label = "Smart Filter"
                )
                4 -> InfoCard(
                    icon = Icons.Default.CheckCircle,
                    title = "Step 4: Activate",
                    description = "1. ⚠️ REFRESH your Gmail webpage first!\n2. Click 'Create filter'.\n3. Check 'Forward it to:' and select the jobpluse address.\n4. Click 'Create filter' again.\n\nYou're all set!"
                )
            }
        }

        // Bottom Bar: Dots and Next Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pager Dots
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                repeat(5) { iteration ->
                    val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else Color.LightGray
                    Box(
                        modifier = Modifier
                            .padding(4.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            // Next / Finish / Browser Button Logic
            val context = LocalContext.current
            val isWaitingStep = pagerState.currentPage == 2 && interceptedUrl == null
            val urlHasArrived = pagerState.currentPage == 2 && interceptedUrl != null

            Button(
                onClick = {
                    if (urlHasArrived && interceptedUrl != null) {
                        // LAUNCH THE BROWSER!
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(interceptedUrl))
                        context.startActivity(intent)

                        // Move them to Step 3 while they are in the browser
                        coroutineScope.launch { pagerState.animateScrollToPage(3) }
                    } else if (pagerState.currentPage < 4) {
                        coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onSetupCompleted()
                    }
                },
                enabled = !isWaitingStep, // Disable button if waiting for Firebase
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (urlHasArrived) Color(0xFFE91E63) else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = when {
                        isWaitingStep -> "Waiting for Google's Link..."
                        urlHasArrived -> "Tap to Confirm in Browser"
                        pagerState.currentPage == 4 -> "Start Tracking"
                        else -> "Next"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// --- HELPER FUNCTION: Super-Intense Smart Filters ---
fun generateSmartFilter(domain: String): String {
    val techPlatforms = "linkedin.com OR glassdoor.com OR indeed.com OR naukri.com OR workday.com OR myworkdayjobs.com OR greenhouse.io OR lever.co OR instahyre.com OR unstop.news OR hirist.com OR wellfound.com OR smartrecruiters.com OR ashbyhq.com OR breezy.hr OR workable.com OR icims.com"
    val jobKeywords = "\"application received\" OR \"application submitted\" OR \"interview\" OR \"offer letter\" OR \"shortlisted\" OR \"assessment\" OR \"assignment\" OR \"next steps\" OR \"coding test\""

    return when (domain) {
        "Software & Tech" -> "{from:($techPlatforms) OR subject:($jobKeywords)}"
        "Finance & Banking" -> "{from:(linkedin.com OR efinancialcareers.com OR workday.com OR taleo.net) OR subject:($jobKeywords)}"
        "Healthcare" -> "{from:(healthjobs.com OR linkedin.com OR indeed.com OR workday.com) OR subject:($jobKeywords)}"
        else -> "{from:(linkedin.com OR indeed.com OR naukri.com OR workday.com OR greenhouse.io) OR subject:($jobKeywords)}"
    }
}

// --- UI COMPONENTS ---

@Composable
fun InfoCard(icon: ImageVector, title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(24.dp))
        Text(text = title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = description, fontSize = 16.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp)
    }
}

@Composable
fun CopyCard(icon: ImageVector, title: String, description: String, textToCopy: String, label: String) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(60.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = description, fontSize = 16.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(24.dp))

        CopyBox(label = label, textToCopy = textToCopy, context = context)
    }
}

@Composable
fun VerificationCard(icon: ImageVector, title: String, description: String, textToCopy: String, label: String, isReady: Boolean) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(60.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = description, fontSize = 16.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(24.dp))

        CopyBox(label = label, textToCopy = textToCopy, context = context)

        Spacer(modifier = Modifier.height(32.dp))

        // Dynamic Status Indicator
        AnimatedContent(
            targetState = isReady,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
            label = "VerificationStatus"
        ) { ready ->
            if (ready) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Ready", tint = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Link Intercepted! Tap button below.", color = Color(0xFFE91E63), fontWeight = FontWeight.Bold)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Listening for Google's link...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun CopyBox(label: String, textToCopy: String, context: Context) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText(label, textToCopy)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, "$label Copied!", Toast.LENGTH_SHORT).show()
        }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = textToCopy, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}