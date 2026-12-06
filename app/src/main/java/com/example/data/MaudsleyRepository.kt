package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MaudsleyRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val trackerAdapter = moshi.adapter(TrackerData::class.java)
    private val indexAdapter = moshi.adapter(DataIndex::class.java)
    private val topicAdapter = moshi.adapter(TopicRecord::class.java)
    private val drugAdapter = moshi.adapter(DrugRecord::class.java)

    suspend fun loadDataBundle(): MaudsleyDataBundle = withContext(Dispatchers.IO) {
        val trackerJson = readAssetOrNull("data/tracker.json")
        val tracker = trackerJson?.let { trackerAdapter.fromJson(it) } ?: TrackerData()

        val indexJson = readAssetOrNull("data/index.json")
        val index = indexJson?.let { indexAdapter.fromJson(it) } ?: DataIndex()

        val topicFiles = context.assets.list("data/topics")
            ?.filter { it.endsWith(".json") }
            ?.sorted()
            ?: emptyList()

        val topics = topicFiles.mapNotNull { filename ->
            val raw = readAssetOrNull("data/topics/$filename") ?: return@mapNotNull null
            runCatching { topicAdapter.fromJson(raw) }.getOrNull()
        }

        val drugFiles = context.assets.list("data/drugs")
            ?.filter { it.endsWith(".json") }
            ?.sorted()
            ?: emptyList()

        val drugsFromFiles = drugFiles.mapNotNull { filename ->
            val raw = readAssetOrNull("data/drugs/$filename") ?: return@mapNotNull null
            runCatching { drugAdapter.fromJson(raw) }.getOrNull()
        }.associateBy { it.id }

        // Merge index drugs with /data/drugs/<id>.json files without duplicating clinical text.
        val mergedDrugs = linkedMapOf<String, DrugRecord>()
        index.drugs.forEach { item ->
            val fileRecord = drugsFromFiles[item.id]
            mergedDrugs[item.id] = if (fileRecord != null) {
                fileRecord.copy(
                    genericName = fileRecord.genericName.ifBlank { item.genericName },
                    drugClass = fileRecord.drugClass.ifBlank { item.drugClass },
                    brands = fileRecord.brands.ifEmpty { item.brands },
                    synonyms = (fileRecord.synonyms + item.synonyms).distinct(),
                    isExample = fileRecord.isExample || item.isExample,
                )
            } else {
                DrugRecord(
                    id = item.id,
                    genericName = item.genericName,
                    drugClass = item.drugClass,
                    brands = item.brands,
                    synonyms = item.synonyms,
                    topicIds = emptyList(),
                    isExample = item.isExample,
                )
            }
        }
        drugsFromFiles.forEach { (id, record) ->
            if (id !in mergedDrugs) mergedDrugs[id] = record
        }

        val drugsList = mergedDrugs.values.sortedBy { it.genericName.lowercase() }
        val conditionsList = index.conditions
        val topicsById = topics.associateBy { it.id }
        val coverage = computeCoverage(tracker, topics, topicsById)

        MaudsleyDataBundle(
            tracker = tracker,
            index = index,
            topics = topics,
            drugs = drugsList,
            conditions = conditionsList,
            topicsById = topicsById,
            drugsById = drugsList.associateBy { it.id },
            conditionsById = conditionsList.associateBy { it.id },
            coverage = coverage,
        )
    }

    private fun computeCoverage(
        tracker: TrackerData,
        topics: List<TopicRecord>,
        topicsById: Map<String, TopicRecord>,
    ): CoverageSummary {
        var totalTodo = 0
        var totalExtracted = 0
        var totalApproved = 0
        var totalNeedsCheck = 0
        var totalSkipped = 0

        val chapterStats = tracker.chapters.map { chapter ->
            var todo = 0
            var extracted = 0
            var approved = 0
            var needsCheck = 0
            var skipped = 0

            chapter.items.forEach { item ->
                // Truth rule: a topic is only counted as extracted/approved/needs_check if its file exists
                // or tracker marks skipped/todo.
                val fileTopic = topicsById[item.id]
                val effectiveStatus = when {
                    item.status.equals("skipped", ignoreCase = true) -> "skipped"
                    fileTopic == null -> "todo"
                    fileTopic.status.equals("approved", ignoreCase = true) &&
                        item.status.equals("approved", ignoreCase = true) -> "approved"
                    fileTopic.status.equals("needs_check", ignoreCase = true) ||
                        item.status.equals("needs_check", ignoreCase = true) ||
                        fileTopic.verifyFlags.isNotEmpty() -> "needs_check"
                    else -> "extracted"
                }

                when (effectiveStatus) {
                    "todo" -> todo++
                    "extracted" -> extracted++
                    "approved" -> approved++
                    "needs_check" -> needsCheck++
                    "skipped" -> skipped++
                }
            }

            totalTodo += todo
            totalExtracted += extracted
            totalApproved += approved
            totalNeedsCheck += needsCheck
            totalSkipped += skipped

            ChapterCoverageStats(
                chapterNumber = chapter.chapterNumber,
                title = chapter.title,
                total = chapter.items.size,
                todo = todo,
                extracted = extracted,
                approved = approved,
                needsCheck = needsCheck,
                skipped = skipped,
            )
        }

        val todoChapters = chapterStats
            .filter { it.todo > 0 || it.extracted > 0 || it.needsCheck > 0 }
            .map { "Ch ${it.chapterNumber}: ${it.title} (${it.todo} todo)" }

        return CoverageSummary(
            phase = tracker.phase,
            edition = tracker.edition,
            totalItems = totalTodo + totalExtracted + totalApproved + totalNeedsCheck + totalSkipped,
            todoCount = totalTodo,
            extractedCount = totalExtracted,
            approvedCount = totalApproved,
            needsCheckCount = totalNeedsCheck,
            skippedCount = totalSkipped,
            exampleTopicCount = topics.count { it.isExample },
            chapters = chapterStats,
            todoChapterLabels = todoChapters,
        )
    }

    /**
     * Exports the entire /data folder (tracker.json, index.json, all topic JSONs, and all drug JSONs)
     * as one JSON backup file in cacheDir/exports/. Explicitly NEVER includes the user's linked PDF.
     */
    suspend fun exportDataBackupJson(): File = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("export_format", "maudsley_data_backup_v1")
        root.put("includes_user_pdf", false)

        readAssetOrNull("data/tracker.json")?.let {
            root.put("tracker", JSONObject(it))
        }
        readAssetOrNull("data/index.json")?.let {
            root.put("index", JSONObject(it))
        }

        val topicsObj = JSONObject()
        context.assets.list("data/topics")
            ?.filter { it.endsWith(".json") }
            ?.sorted()
            ?.forEach { file ->
                readAssetOrNull("data/topics/$file")?.let { raw ->
                    topicsObj.put(file.removeSuffix(".json"), JSONObject(raw))
                }
            }
        root.put("topics", topicsObj)

        val drugsObj = JSONObject()
        context.assets.list("data/drugs")
            ?.filter { it.endsWith(".json") }
            ?.sorted()
            ?.forEach { file ->
                readAssetOrNull("data/drugs/$file")?.let { raw ->
                    drugsObj.put(file.removeSuffix(".json"), JSONObject(raw))
                }
            }
        root.put("drugs", drugsObj)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportsDir, "maudsley_data_backup.json")
        outFile.writeText(root.toString(2))
        outFile
    }

    suspend fun exportDataBackupJsonString(): String = withContext(Dispatchers.IO) {
        exportDataBackupJson().readText()
    }

    private fun readAssetOrNull(path: String): String? = runCatching {
        context.assets.open(path).bufferedReader().use { it.readText() }
    }.getOrNull()
}
