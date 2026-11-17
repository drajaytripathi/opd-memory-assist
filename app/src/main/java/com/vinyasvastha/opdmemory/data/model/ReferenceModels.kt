package com.vinyasvastha.opdmemory.data.model

/** One condition in the reference list, with how many drugs it has. */
data class ReferenceDiseaseCount(
    val name: String,
    val cnt: Int
)

/** What is open in the Reference DB tab: a disease, or a drug seen from the other side. */
data class ReferenceSelection(
    val name: String,
    val isDrug: Boolean
)

object ReferenceSamples {
    /**
     * Conditions added by hand to the bundled list by the app's earlier author.
     * They are not part of PharmacotherapyDB, so the screen labels them as samples.
     */
    val diseases = setOf(
        "Bronchial Asthma",
        "Essential Hypertension",
        "Gastritis",
        "Gastroesophageal Reflux Disease (GERD)",
        "Heart Burn"
    )

    /** The real PharmacotherapyDB condition to point to from a sample, where one exists. */
    val realCounterpart = mapOf(
        "Bronchial Asthma" to "asthma",
        "Essential Hypertension" to "hypertension"
    )

    fun isSample(disease: String) = disease in diseases
}
