package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MaudsleyRepository(private val context: Context) {

    @Volatile
    private var cachedDb: MaudsleyDatabase? = null

    private val moshi: Moshi = Moshi.Builder().build()

    // Clinical synonym expansion table for rapid bedside search
    private val clinicalSynonyms: Map<String, List<String>> = mapOf(
        "trd" to listOf("treatment-resistant depression", "refractory depression", "ketamine", "lithium augmentation"),
        "trs" to listOf("refractory schizophrenia", "clozapine", "treatment-resistant schizophrenia"),
        "eps" to listOf("extrapyramidal", "dystonia", "parkinsonism", "akathisia", "procyclidine"),
        "epse" to listOf("extrapyramidal", "dystonia", "parkinsonism", "akathisia"),
        "td" to listOf("tardive dyskinesia", "valbenazine", "deutetrabenazine", "tetrabenazine"),
        "nms" to listOf("neuroleptic malignant syndrome", "rigidity", "creatine kinase", "hyperthermia"),
        "qtc" to listOf("qt prolongation", "ecg", "arrhythmia", "torsades"),
        "qt" to listOf("qt prolongation", "ecg", "arrhythmia", "torsades"),
        "rt" to listOf("rapid tranquillisation", "acutely disturbed", "violent behaviour", "lorazepam", "haloperidol", "promethazine"),
        "lai" to listOf("long-acting injection", "depot", "paliperidone", "aripiprazole", "olanzapine", "risperidone"),
        "bpsd" to listOf("behavioural and psychological symptoms of dementia", "dementia", "agitation"),
        "bpd" to listOf("borderline personality disorder"),
        "ocd" to listOf("obsessive compulsive disorder", "anxiety spectrum", "clomipramine", "ssri"),
        "ptsd" to listOf("post-traumatic stress disorder", "anxiety spectrum"),
        "gad" to listOf("generalised anxiety", "anxiety spectrum", "pregabalin"),
        "adhd" to listOf("attention deficit hyperactivity", "methylphenidate", "lisdexamfetamine", "atomoxetine", "guanfacine"),
        "asd" to listOf("autism spectrum disorder"),
        "ect" to listOf("electroconvulsive therapy"),
        "tdm" to listOf("plasma level monitoring", "therapeutic drug monitoring", "clozapine plasma"),
        "cyp" to listOf("cytochrome", "drug interactions"),
        "maoi" to listOf("phenelzine", "tranylcypromine", "moclobemide", "switching antidepressants", "serotonin syndrome"),
        "ssri" to listOf("sertraline", "fluoxetine", "citalopram", "escitalopram", "paroxetine", "fluvoxamine"),
        "snri" to listOf("venlafaxine", "duloxetine", "desvenlafaxine"),
        "tca" to listOf("amitriptyline", "clomipramine", "lofepramine", "nortriptyline"),
        "pmdd" to listOf("premenstrual syndrome", "pms"),
        "pms" to listOf("premenstrual syndrome"),
        "siadh" to listOf("hyponatraemia", "antidepressant-induced hyponatraemia", "antipsychotic-associated hyponatraemia"),
        "vte" to listOf("venous thromboembolism"),
        "mha" to listOf("mental health act"),
        "prolactin" to listOf("hyperprolactinaemia", "galactorrhoea", "amisulpride", "risperidone", "aripiprazole"),
        "serotonin" to listOf("serotonin syndrome", "drug interactions with antidepressants", "switching antidepressants"),
        "pregnancy" to listOf("drug choice in pregnancy", "valproate", "teratogen", "substance misuse in pregnancy"),
        "breastfeeding" to listOf("drug choice in breastfeeding", "lactation", "sertraline"),
        "liver" to listOf("hepatic impairment", "cirrhosis"),
        "kidney" to listOf("renal impairment", "ckd", "egfr"),
        "elderly" to listOf("older adults", "older people", "dementia", "bpsd"),
        "child" to listOf("children and adolescents", "paediatric"),
        "depakote" to listOf("valproate"),
        "epilim" to listOf("valproate"),
        "priadel" to listOf("lithium"),
        "camcolit" to listOf("lithium"),
        "clozaril" to listOf("clozapine"),
        "zyprexa" to listOf("olanzapine"),
        "seroquel" to listOf("quetiapine"),
        "risperdal" to listOf("risperidone"),
        "abilify" to listOf("aripiprazole"),
        "haldol" to listOf("haloperidol"),
        "prozac" to listOf("fluoxetine"),
        "zoloft" to listOf("sertraline"),
        "lustral" to listOf("sertraline"),
        "lexapro" to listOf("escitalopram"),
        "effexor" to listOf("venlafaxine"),
        "cymbalta" to listOf("duloxetine"),
        "lamictal" to listOf("lamotrigine"),
        "tegretol" to listOf("carbamazepine"),
        "ativan" to listOf("lorazepam"),
        "valium" to listOf("diazepam"),
        "ritalin" to listOf("methylphenidate"),
        "concerta" to listOf("methylphenidate"),
        "vyvanse" to listOf("lisdexamfetamine"),
        "elvanse" to listOf("lisdexamfetamine"),
        "spravato" to listOf("ketamine", "esketamine"),
        "cobenfy" to listOf("xanomeline"),
        "auvelity" to listOf("dextromethorphan", "bupropion"),
        "latuda" to listOf("lurasidone"),
        "vraylar" to listOf("cariprazine"),
        "reagila" to listOf("cariprazine"),
    )

    suspend fun getDatabase(): MaudsleyDatabase = withContext(Dispatchers.IO) {
        cachedDb?.let { return@withContext it }
        val jsonStr = readRawAssetJson()
        val adapter = moshi.adapter(MaudsleyDatabase::class.java)
        val parsed = requireNotNull(adapter.fromJson(jsonStr)) {
            "Failed to parse maudsley_db.json"
        }
        cachedDb = parsed
        parsed
    }

    suspend fun readRawAssetJson(): String = withContext(Dispatchers.IO) {
        context.assets.open("maudsley_db.json").use { stream ->
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        }
    }

    fun search(db: MaudsleyDatabase, rawQuery: String): List<SearchResultItem> {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return emptyList()

        val tokens = query.split(Regex("\\s+")).filter { it.isNotBlank() }
        val expandedQueries = mutableListOf(query)
        clinicalSynonyms[query]?.let { expandedQueries.addAll(it) }
        for (tok in tokens) {
            clinicalSynonyms[tok]?.let { expandedQueries.addAll(it) }
            // Also check Maudsley's own abbreviations map
            db.abbreviations.entries.firstOrNull { it.key.equals(tok, ignoreCase = true) }?.let {
                expandedQueries.add(it.value.lowercase())
            }
        }
        val distinctExpanded = expandedQueries.distinct()

        val results = mutableListOf<SearchResultItem>()

        // 1. Score Medications
        for (med in db.medications) {
            val gLow = med.genericName.lowercase()
            val clsLow = med.drugClass.lowercase()
            val brandsLow = med.brandNames.map { it.lowercase() }
            val indLow = med.indications.lowercase()
            val intLow = med.interactions.lowercase()
            val monLow = med.monitoring.lowercase()
            val aeLow = med.adverseEffects.lowercase()
            val pregLow = med.pregnancyGuidance.lowercase()
            val swLow = med.switching.lowercase()

            var score = 0
            var reason = ""

            if (gLow == query || brandsLow.any { it == query }) {
                score += 240
                reason = if (gLow == query) "Exact medication match" else "Brand name match"
            } else if (gLow.startsWith(query) || brandsLow.any { it.startsWith(query) }) {
                score += 180
                reason = "Medication match"
            } else if (gLow.contains(query) || brandsLow.any { it.contains(query) }) {
                score += 140
                reason = "Medication / brand match"
            }

            // Expanded synonym match on generic/class
            for (exp in distinctExpanded) {
                if (exp == query) continue
                if (gLow.contains(exp) || brandsLow.any { it.contains(exp) }) {
                    score += 120
                    if (reason.isEmpty()) reason = "Synonym: $exp"
                } else if (clsLow.contains(exp)) {
                    score += 45
                    if (reason.isEmpty()) reason = "Drug class match"
                }
            }

            // Multi-token match across clinical fields (e.g. "lithium monitoring", "valproate pregnancy")
            if (tokens.size >= 2) {
                val combined = "$gLow $clsLow ${brandsLow.joinToString(" ")} $indLow $monLow $intLow $aeLow $pregLow $swLow"
                val matchedTokens = tokens.count { tok ->
                    combined.contains(tok) || (clinicalSynonyms[tok]?.any { combined.contains(it) } == true)
                }
                if (matchedTokens == tokens.size) {
                    score += if (tokens.any { gLow.contains(it) }) 150 else 70
                    if (reason.isEmpty()) reason = "Matches all query terms"
                } else if (matchedTokens > 0 && tokens.any { gLow.contains(it) }) {
                    score += 55
                    if (reason.isEmpty()) reason = "Medication + partial clinical match"
                }
            } else if (score == 0) {
                if (clsLow.contains(query)) {
                    score += 65; reason = "Drug class: ${med.drugClass}"
                } else if (indLow.contains(query)) {
                    score += 45; reason = "Indication match"
                } else if (intLow.contains(query) || aeLow.contains(query) || monLow.contains(query)) {
                    score += 30; reason = "Monitoring / safety match"
                }
            }

            if (score > 0) {
                results.add(SearchResultItem.MedicationMatch(med, reason.ifEmpty { med.drugClass }, score))
            }
        }

        // 2. Score Conditions / Protocols (all 170 Maudsley sections)
        for (cond in db.conditions) {
            val tLow = cond.title.lowercase()
            val catLow = cond.category.lowercase()
            val partLow = cond.partTitle.lowercase()
            val termsLow = cond.searchTerms.joinToString(" ").lowercase()
            val sumLow = cond.quickSummary.lowercase()
            val warnLow = cond.clinicalWarnings.joinToString(" ").lowercase()
            val protoHeadingsLow = cond.protocolSections.joinToString(" ") { it.heading }.lowercase()
            val protoBulletsLow = cond.protocolSections.joinToString(" ") { it.bullets.joinToString(" ") }.lowercase()
            val tablesLow = cond.tables.joinToString(" ") { "${it.tableId} ${it.title}" }.lowercase()

            var score = 0
            var reason = ""

            if (tLow == query) {
                score += 250; reason = "Exact protocol title"
            } else if (tLow.startsWith(query)) {
                score += 185; reason = "Protocol title match"
            } else if (tLow.contains(query)) {
                score += 145; reason = "Protocol title match"
            }

            if (termsLow.contains(query)) {
                score += 105
                if (reason.isEmpty()) reason = "Clinical keyword match"
            }

            // Expanded synonyms & abbreviations
            for (exp in distinctExpanded) {
                if (exp == query) continue
                if (tLow.contains(exp)) {
                    score += 135
                    if (reason.isEmpty()) reason = "Related to '$exp'"
                } else if (termsLow.contains(exp)) {
                    score += 85
                    if (reason.isEmpty()) reason = "Clinical topic: $exp"
                } else if (protoHeadingsLow.contains(exp) || warnLow.contains(exp)) {
                    score += 45
                    if (reason.isEmpty()) reason = "Protocol section match"
                }
            }

            // Multi-token clinical phrase matching (e.g. "switching from fluoxetine to maoi", "valproate in pregnancy")
            val significantTokens = tokens.filter { it.length >= 2 && it !in setOf("in", "of", "to", "from", "an", "the", "and", "for", "with", "on") }
            if (significantTokens.size >= 2) {
                val allText = "$tLow $catLow $partLow $termsLow $sumLow $warnLow $protoHeadingsLow $protoBulletsLow $tablesLow"
                val matched = significantTokens.count { tok ->
                    allText.contains(tok) || (clinicalSynonyms[tok]?.any { allText.contains(it) } == true)
                }
                if (matched == significantTokens.size) {
                    val titleHits = significantTokens.count { tLow.contains(it) || termsLow.contains(it) }
                    score += 95 + (titleHits * 40)
                    if (reason.isEmpty()) reason = "Matches clinical scenario"
                } else if (matched >= significantTokens.size - 1 && significantTokens.size >= 3) {
                    score += 40
                    if (reason.isEmpty()) reason = "Partial scenario match"
                }
            } else if (score == 0) {
                when {
                    tablesLow.contains(query) -> { score += 75; reason = "Prescribing table match" }
                    warnLow.contains(query) -> { score += 65; reason = "Clinical warning match" }
                    protoHeadingsLow.contains(query) -> { score += 60; reason = "Protocol subsection match" }
                    sumLow.contains(query) -> { score += 45; reason = "Summary match" }
                    protoBulletsLow.contains(query) -> { score += 32; reason = "Protocol detail match" }
                    cond.sourceExcerpts.any { it.text.lowercase().contains(query) } -> { score += 18; reason = "Maudsley text reference" }
                }
            }

            if (score > 0) {
                results.add(SearchResultItem.ConditionMatch(cond, reason.ifEmpty { cond.category }, score))
            }
        }

        // 3. Exact or prefix abbreviation matches (helpful quick-decode at bedside)
        if (tokens.size == 1 && query.length in 2..8) {
            db.abbreviations.entries
                .filter { it.key.equals(query, ignoreCase = true) }
                .take(2)
                .forEach { (abbr, exp) ->
                    results.add(SearchResultItem.AbbreviationMatch(abbr, exp, 115))
                }
        }

        return results.sortedByDescending { it.score }.take(45)
    }

    fun getSuggestions(db: MaudsleyDatabase, rawQuery: String): List<String> {
        val q = rawQuery.trim().lowercase()
        if (q.length < 2) return emptyList()
        val suggestions = LinkedHashSet<String>()
        db.medications.forEach { m ->
            if (m.genericName.lowercase().startsWith(q)) suggestions.add(m.genericName)
            m.brandNames.forEach { b -> if (b.lowercase().startsWith(q)) suggestions.add("$b (${m.genericName})") }
        }
        db.conditions.forEach { c ->
            if (c.title.lowercase().contains(q)) suggestions.add(c.title)
        }
        clinicalSynonyms.keys.forEach { k ->
            if (k.startsWith(q)) suggestions.add(k.uppercase())
        }
        return suggestions.take(6).toList()
    }
}
