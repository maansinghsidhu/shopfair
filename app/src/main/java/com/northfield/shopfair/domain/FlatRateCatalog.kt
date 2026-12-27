package com.northfield.shopfair.domain

object FlatRateCatalog {
    val jobs: List<FlatRateJob> = FLAT_RATE_JOBS_PART_1 + FLAT_RATE_JOBS_PART_2 + FLAT_RATE_JOBS_PART_3

    private val jobsById: Map<String, FlatRateJob> = jobs.associateBy { it.id }

    fun findById(id: String?): FlatRateJob? = id?.let { jobsById[it] }

    fun matchLineDescription(description: String, categoryHint: JobCategory? = null): FlatRateJob? {
        val normalized = description.trim().lowercase()
        if (normalized.isEmpty()) return null

        val exactKeywordMatch = jobs.firstOrNull { job ->
            job.keywords.any { kw -> normalized.contains(kw) }
        }
        if (exactKeywordMatch != null) return exactKeywordMatch

        val tokens = normalized.split(Regex("\\s+")).filter { it.length >= 3 }.toSet()
        if (tokens.isEmpty()) return null

        return jobs
            .asSequence()
            .filter { categoryHint == null || it.category == categoryHint }
            .map { job ->
                val nameTokens = job.name.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
                job to tokens.intersect(nameTokens).size
            }
            .filter { it.second >= 2 }
            .maxByOrNull { it.second }
            ?.first
    }
}
