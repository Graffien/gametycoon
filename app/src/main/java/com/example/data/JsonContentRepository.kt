package com.example.data

import android.content.Context
import com.example.model.*
import java.io.File

data class GenrePillarProfile(
    val genreId: String,
    val nameTr: String,
    val nameEn: String,
    val subgenresTr: List<String>,
    val techDesignRatioBps: Int,
    val onlineFocused: Boolean,
    val pillarWeightsBps: Map<String, Int>
)

data class CulturalTopicDef(
    val key: String,
    val nameTr: String,
    val nameEn: String,
    val rpCost: Int,
    val cashCost: Long,
    val minYear: Int,
    val starterUnlocked: Boolean,
    val preferredAudience: TargetAudience,
    val genreSynergyBps: Map<String, Int>
)

data class ReviewTemplateDef(
    val id: String,
    val sentiment: PlayerReviewSentiment,
    val tag: String,
    val stars: Int,
    val patchHintKey: String,
    val text: String
)

data class ProducerDecisionCardDef(
    val id: String,
    val titleTr: String,
    val bodyTr: String,
    val leftLabelTr: String,
    val leftImmediateTryKurus: Long,
    val leftImmediateHype: Int,
    val leftDelayedWeeks: Int,
    val leftDelayedLoyalty: Int,
    val rightLabelTr: String,
    val rightImmediateTryKurus: Long,
    val rightImmediateHype: Int,
    val rightDelayedWeeks: Int,
    val rightDelayedLoyalty: Int
)

data class AnnualTrendDef(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val boostedGenre: GameGenre?,
    val demandMultBps: Int,
    val fxShock: Boolean
)

data class CulturalAchievementDef(
    val id: String,
    val nameTr: String,
    val descTr: String
)

data class LoadedContentBundle(
    val genreProfiles: List<GenrePillarProfile> = emptyList(),
    val culturalTopics: List<CulturalTopicDef> = emptyList(),
    val eraPlatforms: List<MarketPlatform> = emptyList(),
    val researchNodes: List<ResearchNodeDef> = emptyList(),
    val rivalStudios: List<RivalStudio> = emptyList(),
    val authorHandles: List<String> = emptyList(),
    val reviewTemplates: List<ReviewTemplateDef> = emptyList(),
    val decisionCards: List<ProducerDecisionCardDef> = emptyList(),
    val annualTrends: List<AnnualTrendDef> = emptyList(),
    val achievements: List<CulturalAchievementDef> = emptyList()
)

/**
 * Loads and caches external data-driven JSON content assets (genres, cultural topics, era platforms,
 * R&D nodes, rival studios, 124 Turkish humorous review templates, 25 decision cards, 10 trends, 9 achievements).
 * Works seamlessly both on Android (via AssetManager) and in pure JVM unit tests (via local assets fallback).
 */
object JsonContentRepository {

    @Volatile
    private var cachedBundle: LoadedContentBundle? = null

    fun initialize(context: Context) {
        if (cachedBundle != null) return
        synchronized(this) {
            if (cachedBundle != null) return
            cachedBundle = loadBundle { fileName ->
                runCatching {
                    context.applicationContext.assets.open("data/$fileName")
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                }.getOrNull()
            }
        }
    }

    fun getBundle(): LoadedContentBundle {
        cachedBundle?.let { return it }
        synchronized(this) {
            cachedBundle?.let { return it }
            val loaded = loadBundle { fileName -> readFromJvmFallback(fileName) }
            cachedBundle = loaded
            return loaded
        }
    }

    fun culturalTopicByKey(key: String): CulturalTopicDef? =
        getBundle().culturalTopics.firstOrNull { it.key == key }

    fun genreProfile(genre: GameGenre): GenrePillarProfile? =
        getBundle().genreProfiles.firstOrNull { it.genreId == genre.name }

    /**
     * Generates 4 distinct, non-repeating Turkish humorous player reviews from the 124-template JSON catalog,
     * weighted by score, bug count, P2W intensity, Turkish language support, Fake-Ad usage, and genre.
     */
    fun generateDynamicPlayerReviews(
        gameTitle: String,
        genre: GameGenre,
        topicLabel: String,
        reviewScore: Double,
        bugCount: Int,
        p2wIntensityBps: Int,
        turkishSupport: Boolean,
        usedFakeAd: Boolean,
        seed: Int
    ): List<PlayerReviewEntry> {
        val bundle = getBundle()
        val templates = bundle.reviewTemplates
        if (templates.isEmpty()) return emptyList()

        val handles = bundle.authorHandles.ifEmpty {
            listOf("CayciHuseyin", "OkeyKrali101", "PikselEfe", "KafeMudavimi")
        }
        val genreTr = when (genre) {
            GameGenre.TABLETOP -> "Masa / Okey 101"
            GameGenre.PUZZLE -> "Bulmaca"
            GameGenre.ESPORTS -> "E-Spor"
            GameGenre.OPEN_WORLD_RP -> "Açık Dünya RP"
            GameGenre.HYPER_CASUAL -> "Hiper-Gündelik"
            GameGenre.HORROR -> "Korku"
            GameGenre.RPG -> "RPG"
            GameGenre.ACTION -> "Aksiyon"
            GameGenre.STRATEGY -> "Strateji"
            GameGenre.SIMULATION -> "Simülasyon"
            GameGenre.ADVENTURE -> "Macera"
            GameGenre.RACING -> "Yarış"
            GameGenre.PLATFORMER -> "Platform"
        }

        val activeTags = buildSet {
            add("any")
            if (reviewScore >= 7.8) add("good_score")
            if (bugCount >= 4) add("high_bug")
            if (p2wIntensityBps >= 5_500) add("high_p2w")
            if (!turkishSupport) add("no_tr")
            if (usedFakeAd) add("fake_ad")
            if (genre == GameGenre.TABLETOP) add("tabletop")
            if (genre == GameGenre.HORROR) add("horror")
            if (genre == GameGenre.ESPORTS) add("esports")
        }

        // Determine the 4 sentiment slots based on actual game quality & conditions
        val targetSentiments = when {
            !turkishSupport || usedFakeAd || bugCount >= 8 || reviewScore < 5.5 -> listOf(
                PlayerReviewSentiment.IADE_OFKE,
                PlayerReviewSentiment.YAPICI_SIKAYET,
                PlayerReviewSentiment.TROLL_MIZAH,
                PlayerReviewSentiment.IADE_OFKE
            )
            reviewScore >= 8.2 && bugCount <= 2 && p2wIntensityBps < 5_000 -> listOf(
                PlayerReviewSentiment.OVGU,
                PlayerReviewSentiment.OVGU,
                PlayerReviewSentiment.TROLL_MIZAH,
                PlayerReviewSentiment.YAPICI_SIKAYET
            )
            else -> listOf(
                PlayerReviewSentiment.OVGU,
                PlayerReviewSentiment.YAPICI_SIKAYET,
                PlayerReviewSentiment.TROLL_MIZAH,
                PlayerReviewSentiment.IADE_OFKE
            )
        }

        val usedTemplateIds = mutableSetOf<String>()
        val usedHandles = mutableSetOf<String>()
        val results = mutableListOf<PlayerReviewEntry>()

        targetSentiments.forEachIndexed { idx, sentiment ->
            val pool = templates.filter { it.sentiment == sentiment && it.id !in usedTemplateIds }
            // Prefer templates matching specific active diagnostic tags (e.g., high_bug, high_p2w, no_tr, fake_ad)
            val specificPool = pool.filter { it.tag != "any" && it.tag in activeTags }
            val candidates = specificPool.ifEmpty { pool.filter { it.tag in activeTags } }.ifEmpty { pool }
            if (candidates.isNotEmpty()) {
                val pickIndex = ((seed * 31 + idx * 17) and 0x7FFFFFFF) % candidates.size
                val chosen = candidates[pickIndex]
                usedTemplateIds.add(chosen.id)

                val handlePool = handles.filter { it !in usedHandles }.ifEmpty { handles }
                val handle = handlePool[((seed * 13 + idx * 7) and 0x7FFFFFFF) % handlePool.size]
                usedHandles.add(handle)

                val body = chosen.text
                    .replace("{game}", gameTitle)
                    .replace("{topic}", topicLabel)
                    .replace("{genre}", genreTr)

                results.add(
                    PlayerReviewEntry(
                        authorHandle = "@$handle",
                        sentiment = chosen.sentiment,
                        stars = chosen.stars.coerceIn(1, 5),
                        body = body,
                        patchHintKey = chosen.patchHintKey
                    )
                )
            }
        }
        return results
    }

    private fun readFromJvmFallback(fileName: String): String? {
        val candidates = listOf(
            File("app/src/main/assets/data/$fileName"),
            File("src/main/assets/data/$fileName")
        )
        return candidates.firstOrNull { it.exists() }?.readText(Charsets.UTF_8)
    }

    private fun loadBundle(reader: (String) -> String?): LoadedContentBundle {
        val genreProfiles = mutableListOf<GenrePillarProfile>()
        val culturalTopics = mutableListOf<CulturalTopicDef>()
        val eraPlatforms = mutableListOf<MarketPlatform>()
        val researchNodes = mutableListOf<ResearchNodeDef>()
        val rivalStudios = mutableListOf<RivalStudio>()
        val authorHandles = mutableListOf<String>()
        val reviewTemplates = mutableListOf<ReviewTemplateDef>()
        val decisionCards = mutableListOf<ProducerDecisionCardDef>()
        val annualTrends = mutableListOf<AnnualTrendDef>()
        val achievements = mutableListOf<CulturalAchievementDef>()

        // 1. genres_topics_matrix.json
        reader("genres_topics_matrix.json")?.let { raw ->
            val root = SimpleJsonParser.parseObject(raw)
            root.array("genres").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val weightsMap = (obj["pillarWeightsBps"] as? Map<*, *>)
                    ?.entries
                    ?.associate { (k, v) -> k.toString() to v.asInt(1000) }
                    ?: emptyMap()
                genreProfiles.add(
                    GenrePillarProfile(
                        genreId = obj.str("id"),
                        nameTr = obj.str("nameTr"),
                        nameEn = obj.str("nameEn"),
                        subgenresTr = obj.strList("subgenresTr"),
                        techDesignRatioBps = obj.int("techDesignRatioBps", 5000),
                        onlineFocused = obj.bool("onlineFocused"),
                        pillarWeightsBps = weightsMap
                    )
                )
            }
            root.array("culturalTopics").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val synMap = (obj["genreSynergyBps"] as? Map<*, *>)
                    ?.entries
                    ?.associate { (k, v) -> k.toString() to v.asInt(10000) }
                    ?: emptyMap()
                val aud = TargetAudience.entries.firstOrNull { it.name == obj.str("preferredAudience") }
                    ?: TargetAudience.EVERYONE
                culturalTopics.add(
                    CulturalTopicDef(
                        key = obj.str("key"),
                        nameTr = obj.str("nameTr"),
                        nameEn = obj.str("nameEn"),
                        rpCost = obj.int("rpCost", 10),
                        cashCost = obj.long("cashCost", 2500L),
                        minYear = obj.int("minYear", 1984),
                        starterUnlocked = obj.bool("starterUnlocked"),
                        preferredAudience = aud,
                        genreSynergyBps = synMap
                    )
                )
            }
        }

        // 2. platforms_offices_rd.json
        reader("platforms_offices_rd.json")?.let { raw ->
            val root = SimpleJsonParser.parseObject(raw)
            root.array("eraPlatforms").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val aud = TargetAudience.entries.firstOrNull { it.name == obj.str("preferredAudience") }
                    ?: TargetAudience.EVERYONE
                eraPlatforms.add(
                    MarketPlatform(
                        id = obj.str("id"),
                        name = obj.str("name"),
                        maker = obj.str("maker"),
                        launchYear = obj.int("launchYear", 1984),
                        retireYear = obj.int("retireYear", 2038),
                        licenseCost = obj.long("licenseCost", 0L),
                        marketSharePct = obj.int("marketSharePct", 20),
                        preferredAudience = aud,
                        customConsoleFlag = false
                    )
                )
            }
            root.array("researchNodes").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val branch = when (obj.str("category").uppercase()) {
                    "GRAPHICS" -> ResearchBranch.GRAPHICS
                    "AUDIO" -> ResearchBranch.AUDIO
                    "HARDWARE", "TECHNOLOGY" -> ResearchBranch.HARDWARE
                    else -> ResearchBranch.GAMEPLAY
                }
                researchNodes.add(
                    ResearchNodeDef(
                        id = obj.str("id"),
                        name = obj.str("nameTr"),
                        branch = branch,
                        description = obj.str("descTr"),
                        rpCost = obj.int("rpCost", 20),
                        cashCost = obj.long("cashCost", 8000L),
                        techPower = obj.int("techPower", 16),
                        minYear = obj.int("minYear", 1984),
                        prereqId = null
                    )
                )
            }
            root.array("rivalStudios").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val spec = GameGenre.entries.firstOrNull { it.name == obj.str("specialtyGenre") }
                    ?: GameGenre.ACTION
                val hexStr = obj.str("accentHex").removePrefix("0x").removePrefix("0X")
                val hex = hexStr.toLongOrNull(16) ?: 0xFFF4A932L
                rivalStudios.add(
                    RivalStudio(
                        id = obj.str("id"),
                        name = obj.str("name"),
                        specialtyGenre = spec,
                        accentHex = hex,
                        fans = 1_400 + obj.int("reputation", 70) * 18,
                        reputation = obj.int("reputation", 70),
                        currentProjectTitle = "${obj.str("name").substringBefore(" ")} Hit",
                        currentProjectGenre = spec,
                        projectProgress = 0.30f,
                        releasedGamesCount = 1
                    )
                )
            }
        }

        // 3. reviews_tr_120.json
        reader("reviews_tr_120.json")?.let { raw ->
            val root = SimpleJsonParser.parseObject(raw)
            authorHandles.addAll(root.strList("authorHandles"))
            root.array("templates").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val sentiment = PlayerReviewSentiment.entries.firstOrNull { it.name == obj.str("sentiment") }
                    ?: PlayerReviewSentiment.OVGU
                reviewTemplates.add(
                    ReviewTemplateDef(
                        id = obj.str("id"),
                        sentiment = sentiment,
                        tag = obj.str("tag", "any"),
                        stars = obj.int("stars", 4),
                        patchHintKey = obj.str("patchHintKey"),
                        text = obj.str("text")
                    )
                )
            }
        }

        // 4. decision_cards_trends.json
        reader("decision_cards_trends.json")?.let { raw ->
            val root = SimpleJsonParser.parseObject(raw)
            root.array("decisionCards").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                decisionCards.add(
                    ProducerDecisionCardDef(
                        id = obj.str("id"),
                        titleTr = obj.str("titleTr"),
                        bodyTr = obj.str("bodyTr"),
                        leftLabelTr = obj.str("leftLabelTr"),
                        leftImmediateTryKurus = obj.long("leftImmediateTryKurus", 0L),
                        leftImmediateHype = obj.int("leftImmediateHype", 0),
                        leftDelayedWeeks = obj.int("leftDelayedWeeks", 4),
                        leftDelayedLoyalty = obj.int("leftDelayedLoyalty", 0),
                        rightLabelTr = obj.str("rightLabelTr"),
                        rightImmediateTryKurus = obj.long("rightImmediateTryKurus", 0L),
                        rightImmediateHype = obj.int("rightImmediateHype", 0),
                        rightDelayedWeeks = obj.int("rightDelayedWeeks", 4),
                        rightDelayedLoyalty = obj.int("rightDelayedLoyalty", 0)
                    )
                )
            }
            root.array("annualTrends").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                val bg = GameGenre.entries.firstOrNull { it.name == obj.str("boostedGenre") }
                annualTrends.add(
                    AnnualTrendDef(
                        id = obj.str("id"),
                        titleTr = obj.str("titleTr"),
                        titleEn = obj.str("titleEn"),
                        boostedGenre = bg,
                        demandMultBps = obj.int("demandMultBps", 12000),
                        fxShock = obj.bool("fxShock")
                    )
                )
            }
            root.array("achievements").forEach { item ->
                val obj = item as? Map<*, *> ?: return@forEach
                achievements.add(
                    CulturalAchievementDef(
                        id = obj.str("id"),
                        nameTr = obj.str("nameTr"),
                        descTr = obj.str("descTr")
                    )
                )
            }
        }

        return LoadedContentBundle(
            genreProfiles = genreProfiles,
            culturalTopics = culturalTopics,
            eraPlatforms = eraPlatforms,
            researchNodes = researchNodes,
            rivalStudios = rivalStudios,
            authorHandles = authorHandles,
            reviewTemplates = reviewTemplates,
            decisionCards = decisionCards,
            annualTrends = annualTrends,
            achievements = achievements
        )
    }

    private fun Map<*, *>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<*, *>.int(key: String, default: Int = 0): Int =
        this[key].asInt(default)

    private fun Map<*, *>.long(key: String, default: Long = 0L): Long =
        when (val v = this[key]) {
            is Number -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }

    private fun Map<*, *>.bool(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<*, *>.array(key: String): List<Any?> =
        (this[key] as? List<*>) ?: emptyList()

    private fun Map<*, *>.strList(key: String): List<String> =
        array(key).mapNotNull { it as? String }

    private fun Any?.asInt(default: Int): Int = when (this) {
        is Number -> this.toInt()
        is String -> this.toIntOrNull() ?: default
        else -> default
    }
}

/**
 * Lightweight, zero-dependency recursive-descent JSON parser so asset catalogs parse identically
 * in Android runtime and plain JVM unit tests (no org.json Android stubs needed).
 */
private object SimpleJsonParser {

    fun parseObject(input: String): Map<String, Any?> {
        val state = ParserState(input)
        state.skipWs()
        return state.readObject()
    }

    private class ParserState(private val src: String) {
        var pos: Int = 0

        fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> readNumber()
            }
        }

        fun readObject(): Map<String, Any?> {
            val map = LinkedHashMap<String, Any?>()
            if (pos >= src.length || src[pos] != '{') return map
            pos++ // skip '{'
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = readString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        fun readArray(): List<Any?> {
            val list = ArrayList<Any?>()
            if (pos >= src.length || src[pos] != '[') return list
            pos++ // skip '['
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(readValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        fun readString(): String {
            if (pos >= src.length || src[pos] != '"') return ""
            pos++ // skip opening '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') break
                if (c == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        fun readNumber(): Number {
            val start = pos
            if (pos < src.length && src[pos] == '-') pos++
            var isDecimal = false
            while (pos < src.length) {
                val c = src[pos]
                if (c in '0'..'9') {
                    pos++
                } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
                    if (pos > start) {
                        isDecimal = true
                        pos++
                    } else break
                } else break
            }
            val token = src.substring(start, pos)
            return if (isDecimal) token.toDoubleOrNull() ?: 0.0 else token.toLongOrNull() ?: 0L
        }
    }
}
