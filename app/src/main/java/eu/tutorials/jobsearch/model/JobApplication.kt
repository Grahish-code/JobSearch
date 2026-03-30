package eu.tutorials.jobsearch.model

// Upgraded to match our new powerful backend!
data class JobApplication(
    val id: String = "",
    val companyName: String = "",
    val jobRole: String = "",
    val status: String = "",
    val dateApplied: String = "",
    val sourcePlatform: String = "",
    val domainCategory: String = "",
    val coreTech: List<String> = emptyList(), // The new skills array!
    val interpretation: String? = "" // <-- Make sure this is added
)