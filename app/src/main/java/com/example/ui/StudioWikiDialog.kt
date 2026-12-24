package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.formatMoney
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.CatalogTranslations
import com.example.model.*
import com.example.ui.theme.*
import java.util.Locale

private enum class WikiCategory(val trLabel: String, val enLabel: String) {
    BASICS("Başlangıç & Ekonomi", "Basics & Economy"),
    TOPICS_SYNERGY("Konular & Sinerji", "Topics & Synergy"),
    REVIEWS_SLIDERS("İnceleme & Slider", "Reviews & Sliders"),
    TEAM_SKILLS("Ekip & Yetenek", "Team & Skills"),
    TECH_CONSOLES("Ar-Ge & Konsol", "R&D & Consoles"),
    MARKET_PRESTIGE("Pazar & Prestij", "Market & Prestige")
}

private data class GenreSliderGuide(
    val genre: GameGenre,
    val phase1TipTr: String,
    val phase2TipTr: String,
    val phase3TipTr: String,
    val phase1TipEn: String,
    val phase2TipEn: String,
    val phase3TipEn: String,
    val topTopics: List<String>
)

private val genreGuides = listOf(
    GenreSliderGuide(
        GameGenre.ACTION,
        "Oynanış yüksek (%45+), Motor dengeli, Hikaye düşük",
        "Bölüm Tasarımı ve Yapay Zeka yüksek, Diyalog düşük",
        "Grafikler çok yüksek (%45+), Ses güçlü",
        "High Gameplay (45%+), solid Engine, low Story",
        "High Level Design & AI, low Dialogues",
        "Very high Graphics (45%+), strong Sound",
        listOf("Zombies", "Cyberpunk", "Martial Arts", "Mecha", "Space")
    ),
    GenreSliderGuide(
        GameGenre.RPG,
        "Hikaye/Görev çok yüksek (%45+), Oynanış dengeli",
        "Diyaloglar yüksek (%45+), Bölüm Tasarımı dengeli",
        "Dünya Tasarımı yüksek (%45+), Ses & Müzik güçlü",
        "Very high Story/Quests (45%+), balanced Gameplay",
        "High Dialogues (45%+), balanced Level Design",
        "High World Design (45%+), strong Sound/OST",
        listOf("Fantasy", "Dungeon", "Medieval", "Sci-Fi", "Cyberpunk", "Time Travel")
    ),
    GenreSliderGuide(
        GameGenre.STRATEGY,
        "Oynanış ve Motor dengeli (%40+), Hikaye düşük",
        "Yapay Zeka çok yüksek (%48+), Bölüm dengeli",
        "Dünya Tasarımı yüksek (%42+), Grafik & Ses dengeli",
        "Balanced Engine & Gameplay (40%+), low Story",
        "Very high AI (48%+), solid Level Design",
        "High World Design (42%+), balanced Graphics/Sound",
        listOf("Medieval", "Space", "Sci-Fi", "City Builder", "Mecha", "Pirates")
    ),
    GenreSliderGuide(
        GameGenre.SIMULATION,
        "Oynanış ve Motor yüksek (%42+), Hikaye düşük",
        "Bölüm Tasarımı ve Yapay Zeka yüksek, Diyalog düşük",
        "Dünya Tasarımı ve Grafikler yüksek",
        "High Engine & Gameplay (42%+), low Story",
        "High Level Design & AI, low Dialogues",
        "High World Design & Graphics",
        listOf("Cozy Farm", "City Builder", "Sports", "Esports", "Racing", "Music")
    ),
    GenreSliderGuide(
        GameGenre.ADVENTURE,
        "Hikaye/Görev çok yüksek (%48+), Motor düşük",
        "Diyaloglar çok yüksek (%48+), Yapay Zeka düşük",
        "Dünya Tasarımı ve Ses/Müzik yüksek",
        "Very high Story/Quests (48%+), low Engine",
        "Very high Dialogues (48%+), low AI",
        "High World Design & Sound/OST",
        listOf("Mystery", "Detective", "Pirates", "Horror", "Time Travel", "Fantasy")
    ),
    GenreSliderGuide(
        GameGenre.PUZZLE,
        "Oynanış çok yüksek (%55+), Hikaye en düşük",
        "Bölüm Tasarımı çok yüksek (%55+), Diyalog en düşük",
        "Ses/Müzik ve Grafikler dengeli (%40+)",
        "Very high Gameplay (55%+), minimal Story",
        "Very high Level Design (55%+), minimal Dialogues",
        "Balanced Graphics & Sound/OST (40%+)",
        listOf("Mystery", "Music", "Detective", "Time Travel", "Cozy Farm")
    ),
    GenreSliderGuide(
        GameGenre.RACING,
        "Motor ve Oynanış çok yüksek (%45+), Hikaye yok",
        "Bölüm (Pist) Tasarımı ve Yapay Zeka yüksek",
        "Grafikler ve Ses (Motor sesi) çok yüksek",
        "Very high Engine & Gameplay (45%+), minimal Story",
        "High Level (Track) Design & AI",
        "Very high Graphics & Sound",
        listOf("Racing", "Sports", "Esports", "Sci-Fi", "Cyberpunk")
    ),
    GenreSliderGuide(
        GameGenre.PLATFORMER,
        "Oynanış çok yüksek (%50+), Motor dengeli",
        "Bölüm Tasarımı çok yüksek (%52+), Diyalog düşük",
        "Grafikler (%42+) ve Ses/Müzik (%35+) yüksek",
        "Very high Gameplay (50%+), solid Engine",
        "Very high Level Design (52%+), low Dialogues",
        "High Graphics (42%+) & Sound (35%+)",
        listOf("Fantasy", "Pirates", "Cozy Farm", "Music", "Dungeon")
    )
)

@Composable
fun StudioWikiDialog(
    career: StudioCareerState,
    lang: AppLanguage,
    s: AppStrings,
    onDismiss: () -> Unit,
    onRestartTutorial: () -> Unit,
    onOpenTopicResearch: () -> Unit
) {
    val isTr = lang == AppLanguage.TR
    var selectedCategory by remember { mutableStateOf(WikiCategory.BASICS) }
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase(Locale.getDefault())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PixelPanel(
            backgroundColor = EspressoDeep,
            borderColor = CrtTeal,
            innerPadding = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.90f)
                .testTag("studio_wiki_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = AmberCartridge,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = s.wikiTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTr) {
                                    "Canlı Stüdyo Ansiklopedisi • Formüller & Strateji Rehberi"
                                } else {
                                    "Live Studio Encyclopedia • Formulas & Strategy Guide"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("wiki_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = s.close,
                            tint = ParchmentText
                        )
                    }
                }

                // Live Search Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.wikiSearchHint, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = CrtTeal)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = s.close, tint = WarmSandMuted)
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wiki_search_input")
                )

                // Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WikiCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = if (isTr) cat.trLabel else cat.enLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wiki_cat_${cat.name}")
                        )
                    }
                }

                // Live Content Area
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    when (selectedCategory) {
                        WikiCategory.BASICS -> {
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "1. TEMEL OYUN DÖNGÜSÜ & STRATEJİK ZORLUK" else "1. CORE LOOP & STRATEGIC DIFFICULTY",
                                    accent = AmberCartridge,
                                    bullets = if (isTr) listOf(
                                        "1984'te $58.000 başlangıç sermayesi, 22 AP ve 4 açık başlangıç konusu ile başlarsın.",
                                        "Her ayın 4. haftası maaş ve oda kirası kesilir. Üst bardaki nakit ömrü (ay) uyarısını takip et!",
                                        "İflas riskini önlemek için ilk 2 oyununda Bağımsız (Indie) ölçek seçip sermayeni büyüt.",
                                        "Stüdyo Katında uçuşan TAS/KOD/SAN/AP ve HATA kürelerine dokunarak anında ücretsiz bonus kazan!",
                                        "Eğitim verilen (Kurucu hariç) çalışanların aylık maaşı +$150 artar — bütçeni dengeli planla."
                                    ) else listOf(
                                        "You start in 1984 with $58,000 cash, 22 RP, and 4 starter topics.",
                                        "Salaries and room rent are charged every Week 4. Watch the runway months indicator in the HUD!",
                                        "Launch Indie-scale projects first to build profit cushion before scaling up to AA/AAA.",
                                        "Tap glowing orbs on the Studio Floor for instant free Design, Tech, Art, RP & bug fixes!",
                                        "Training non-founder staff raises their monthly salary by +$150/mo—budget carefully."
                                    ),
                                    query = q
                                )
                            }
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "2. ENERJİ & TÜKENMİŞLİK (BURNOUT) CEZALARI" else "2. STAMINA & BURNOUT PENALTIES",
                                    accent = RetroCoral,
                                    bullets = if (isTr) listOf(
                                        "Mevcut Ortalama Ekip Enerjin: %${career.avgTeamStamina} • Nakit Ömrü: ~${career.estimatedRunwayMonths} ay.",
                                        "Enerji %55 altına inerse eleştirmen puanından -0.22★ düşülür.",
                                        "Enerji %35 altına inerse ciddi Tükenmişlik cezası (-0.55★) uygulanır ve hata oranı artar!",
                                        "Çözüm: Ekip sekmesinden Kahve Molası ($450), Motivasyon Primi ($1.8k) veya Orman Kulübesi Tatili kullan."
                                    ) else listOf(
                                        "Your Live Team Stamina: ${career.avgTeamStamina}% • Runway: ~${career.estimatedRunwayMonths} mo.",
                                        "Below 55% average stamina incurs a -0.22★ critic penalty.",
                                        "Below 35% stamina triggers severe Burnout (-0.55★) and extra bugs!",
                                        "Fix: Use Coffee Break ($450), Morale Bonus ($1.8k), or Cabin Retreat in Team tab."
                                    ),
                                    query = q
                                )
                            }
                            item {
                                PixelPanel(
                                    backgroundColor = WalnutPanel,
                                    borderColor = CrtTeal
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (isTr) "İNTERAKTİF ÖĞRETİCİ KONTROLÜ" else "INTERACTIVE TUTORIAL CONTROL",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrtTeal,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isTr) {
                                                "Adım adım stüdyo rehberini istediğin zaman baştan başlatabilirsin."
                                            } else {
                                                "You can replay the step-by-step interactive studio guide anytime."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onRestartTutorial()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrtTeal,
                                                contentColor = EspressoDeep
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("wiki_restart_tutorial_btn")
                                        ) {
                                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(s.tutorialRestartBtn, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        WikiCategory.TOPICS_SYNERGY -> {
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "SİNERJİ ÇARPANLARI & KONU ARAŞTIRMA" else "SYNERGY MULTIPLIERS & TOPIC RESEARCH",
                                    accent = PixelEmerald,
                                    bullets = if (isTr) listOf(
                                        "Açık Konular: ${career.unlockedTopics.size} / ${GameCatalogs.topicResearchCatalog.size} • Keşfedilen Sinerji: ${career.discoveredSynergies.size}.",
                                        "Harika Kombinasyon: +1.15★ puan & yüksek satış! • Güçlü Uyum: +0.55★ • Dengeli: 0 • Zayıf Uyum: -1.10★.",
                                        "Kilitli 16 yeni tema, Ar-Ge > KONULAR sekmesinden AP ve Nakit harcanarak kalıcı olarak açılır.",
                                        "Pazar trendiyle eşleşen konu/tür seçmek satışları +%30 ile +%35 arasında artırır!"
                                    ) else listOf(
                                        "Unlocked Topics: ${career.unlockedTopics.size} / ${GameCatalogs.topicResearchCatalog.size} • Discovered Synergies: ${career.discoveredSynergies.size}.",
                                        "Dream Combo: +1.15★ score! • Great Match: +0.55★ • Balanced: 0 • Poor Match: -1.10★.",
                                        "Unlock 16 additional themes permanently in R&D > TOPICS using RP & Cash.",
                                        "Matching the active Market Trend adds +30% to +35% sales!"
                                    ),
                                    query = q
                                )
                            }
                            item {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenTopicResearch()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberCartridge,
                                        contentColor = EspressoDeep
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("wiki_jump_topics_btn")
                                ) {
                                    Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.researchLockedTopicsBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (career.discoveredSynergies.isNotEmpty()) {
                                item {
                                    PixelPanel(backgroundColor = MahoganyCard, borderColor = AmberCartridge) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (isTr) "KEŞFETTİĞİN SİNERJİ DEFTERİ" else "YOUR DISCOVERED SYNERGY LOG",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AmberGlow,
                                                fontWeight = FontWeight.Bold
                                            )
                                            career.discoveredSynergies.entries.forEach { (key, rating) ->
                                                val parts = key.split("|")
                                                val gName = parts.getOrNull(0)?.let { n ->
                                                    enumValues<GameGenre>().firstOrNull { it.name == n }
                                                        ?.let { CatalogTranslations.genreLabel(it, lang) } ?: n
                                                }.orEmpty()
                                                val tName = parts.getOrNull(1)?.let { CatalogTranslations.topicLabel(it, lang) }.orEmpty()
                                                val line = "$gName + $tName"
                                                if (q.isEmpty() || line.lowercase().contains(q)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(line, style = MaterialTheme.typography.bodySmall, color = ParchmentText)
                                                        Text(
                                                            text = CatalogTranslations.synergyLabel(rating, lang),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = when (rating) {
                                                                SynergyRating.GREAT -> PixelEmerald
                                                                SynergyRating.GOOD -> CrtTeal
                                                                SynergyRating.NEUTRAL -> WarmSandMuted
                                                                SynergyRating.POOR -> RetroCoral
                                                            },
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            val filteredTopics = GameCatalogs.topicResearchCatalog.filter { def ->
                                val label = CatalogTranslations.topicLabel(def.topicKey, lang)
                                q.isEmpty() || label.lowercase().contains(q) || def.topicKey.lowercase().contains(q)
                            }
                            items(filteredTopics, key = { it.topicKey }) { def ->
                                val unlocked = def.topicKey in career.unlockedTopics
                                val label = CatalogTranslations.topicLabel(def.topicKey, lang)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MahoganyCard)
                                        .border(
                                            1.dp,
                                            if (unlocked) PixelEmerald.copy(alpha = 0.7f) else CedarBorder,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (unlocked) ParchmentText else WarmSandMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (def.starterUnlocked) {
                                                if (isTr) "Başlangıç Konusu" else "Starter Topic"
                                            } else {
                                                "${def.rpCost} ${s.rpShort} • $${formatMoney(def.cashCost)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarmSandMuted
                                        )
                                    }
                                    Text(
                                        text = if (unlocked) s.topicUnlockedBadge else s.topicLockedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (unlocked) EspressoDeep else RetroCoral,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (unlocked) PixelEmerald else RetroCoralContainer)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        WikiCategory.REVIEWS_SLIDERS -> {
                            item {
                                val certBonus = career.staff.sumOf { st ->
                                    st.certificates.sumOf { cid ->
                                        GameCatalogs.staffCertificates.firstOrNull { it.id == cid }?.qualityScoreBonus ?: 0.0
                                    }
                                }.coerceAtMost(0.95)
                                WikiSectionCard(
                                    title = if (isTr) "ELEŞTİRMEN PUAN FORMÜLÜ (CANLI DEĞERLERİN)" else "CRITIC SCORE FORMULA (YOUR LIVE STATS)",
                                    accent = AmberCartridge,
                                    bullets = if (isTr) listOf(
                                        "Üretim Puanı (TAS + KOD + SAN) zamanla yükselen yıl/ölçek beklentisine bölünür.",
                                        "Aktif Teknoloji Ağacı Bonusu: +${String.format(Locale.US, "%.2f", career.researchQualityBonus)}★ (maks +1.40★).",
                                        "Aktif Stüdyo Prestij Bonusu: +${String.format(Locale.US, "%.2f", career.prestigeQualityBonus)}★ (maks +0.65★).",
                                        "Aktif Sertifika Bonusu: +${String.format(Locale.US, "%.2f", certBonus)}★ (maks +0.95★).",
                                        "Hata Cezası: Yayın anındaki her 1 hata -0.28★ puan siler! QA aşamasında 0 hataya inmeden yayınlama!",
                                        "Aynı motorla ardışık devam oyunları ve yanlış slider dağılımı puanı düşürür."
                                    ) else listOf(
                                        "Total Production (DES + TECH + ART) is benchmarked against a rising year & scale target.",
                                        "Your Active Tech Tree Boost: +${String.format(Locale.US, "%.2f", career.researchQualityBonus)}★ (max +1.40★).",
                                        "Your Active Studio Prestige Boost: +${String.format(Locale.US, "%.2f", career.prestigeQualityBonus)}★ (max +0.65★).",
                                        "Your Active Certificate Boost: +${String.format(Locale.US, "%.2f", certBonus)}★ (max +0.95★).",
                                        "Bug Penalty: Every unfixed bug removes -0.28★! Always squash bugs in QA before shipping!",
                                        "Match Phase 1/2/3 focus sliders to your genre for +0.5★ to +1.0★ extra quality."
                                    ),
                                    query = q
                                )
                            }
                            val filteredGuides = genreGuides.filter { g ->
                                val gName = CatalogTranslations.genreLabel(g.genre, lang)
                                q.isEmpty() || gName.lowercase().contains(q) ||
                                    g.phase1TipTr.lowercase().contains(q) ||
                                    g.topTopics.any { it.lowercase().contains(q) || CatalogTranslations.topicLabel(it, lang).lowercase().contains(q) }
                            }
                            items(filteredGuides, key = { it.genre.name }) { guide ->
                                PixelPanel(backgroundColor = MahoganyCard, borderColor = CedarBorder) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = CatalogTranslations.genreLabel(guide.genre, lang).uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AmberGlow,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "A1: ${if (isTr) guide.phase1TipTr else guide.phase1TipEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                        Text(
                                            text = "A2: ${if (isTr) guide.phase2TipTr else guide.phase2TipEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                        Text(
                                            text = "A3: ${if (isTr) guide.phase3TipTr else guide.phase3TipEn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentText
                                        )
                                        val topStr = guide.topTopics.joinToString(", ") {
                                            CatalogTranslations.topicLabel(it, lang)
                                        }
                                        Text(
                                            text = if (isTr) "Önerilen Konular: $topStr" else "Top Topics: $topStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PixelEmerald,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        WikiCategory.TEAM_SKILLS -> {
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "PERSONEL ROLLERİ & STÜDYO ODALARI" else "STAFF ROLES & ROOM ASSIGNMENTS",
                                    accent = CrtTeal,
                                    bullets = StaffRole.entries.map { role ->
                                        val rName = CatalogTranslations.roleLabel(role, lang)
                                        val roomName = CatalogTranslations.roomName(role.assignedRoom, lang)
                                        if (isTr) "$rName → $roomName odasında çalışır." else "$rName → Assigned to $roomName."
                                    },
                                    query = q
                                )
                            }
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "YETENEK AĞACI & UZMANLIK SERTİFİKALARI" else "SKILL TREE & CERTIFICATES",
                                    accent = AmberCartridge,
                                    bullets = if (isTr) listOf(
                                        "Her geliştirici seviye atladıkça Yetenek Puanı (YP) kazanır.",
                                        "3 Uzmanlık Dalı: Mühendislik (hata azaltma + AP), Tasarım (oynanış & hikaye), Sanat/Liderlik (hız & AP).",
                                        "6 Uzmanlık Sertifikası: Seviye & yetenek şartını karşılayan personel kalıcı inceleme kalitesi (+0.10★ ile +0.18★) kazandırır!",
                                        "Mobilya & Dekor ekranından ekstra Geliştirici Masası, Espresso Köşesi ve Sunucu Kabini ekleyerek pasif bonus topla."
                                    ) else listOf(
                                        "Staff earn Skill Points (SP) whenever they level up through projects or training.",
                                        "3 Branches: Engineering (bug reduction + RP), Design Craft (gameplay), Art & Leadership (speed + RP).",
                                        "6 Specialization Certificates grant permanent critic score bonuses (+0.10★ to +0.18★)!",
                                        "Place Desks, Espresso Bars, and Server Racks in the Studio Grid Designer for passive boosts."
                                    ),
                                    query = q
                                )
                            }
                        }

                        WikiCategory.TECH_CONSOLES -> {
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "AR-GE AĞACI & ÖZEL OYUN MOTORLARI" else "R&D TREE & CUSTOM GAME ENGINES",
                                    accent = CrtTeal,
                                    bullets = if (isTr) listOf(
                                        "4 Ar-Ge Dalı: Grafik, Ses, Oynanış & Donanım. Her araştırma stüdyonun Toplam Teknoloji Gücünü artırır.",
                                        "'Modüler Motor Mimarisi' (25 AP) açıldığında kendi özel oyun motorlarını üretebilirsin.",
                                        "Özel motorlar oyun puanını belirgin biçimde yükseltir; rakiplere lisanslarsan haftalık pasif telif geliri kazanırsın!",
                                        "Ar-Ge & Motor Lab. odasını kurup Sunucu Kabini eklemek haftalık AP üretimini hızlandırır."
                                    ) else listOf(
                                        "4 Tech Branches: Graphics, Audio, Gameplay & Hardware. Unlocked tech directly boosts game quality.",
                                        "Unlock 'Modular Engine Architecture' (25 RP) to build custom game engines.",
                                        "License your custom engines to rival studios for steady passive weekly royalties!",
                                        "Build the R&D Engine Lab and install Server Racks to supercharge weekly RP generation."
                                    ),
                                    query = q
                                )
                            }
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "ÖZEL KONSOL DONANIM ÜRETİMİ" else "CUSTOM CONSOLE HARDWARE DIVISION",
                                    accent = PixelEmerald,
                                    bullets = if (isTr) listOf(
                                        "Gereksinim 1: Stüdyo Merkezini Sv.2'ye çıkar ve Donanım Üretim Lab. odasını inşa et.",
                                        "Gereksinim 2: Üst düzey 7-10 seviye çipler için 'Özel Konsol Silikonu' teknolojisini araştır.",
                                        "Ev Konsolu veya El Konsolu formu, Kartuş/CD/Flash medyası, kasa/tuş renkleri ve CPU/GPU/Depolama/Kontrolcü ayarla.",
                                        "Kendi konsoluna özel oyunlar çıkardıkça donanım satışları ve pazar payı katlanır! Fiyatı ve üretimi canlı yönetebilirsin."
                                    ) else listOf(
                                        "Requirement 1: Upgrade HQ to Tier 2 and build the Hardware Fab Lab room.",
                                        "Requirement 2: Research 'Custom Console Silicon' to unlock Tier 7–10 chips.",
                                        "Customize Home vs Handheld form factor, Cartridge/CD/Flash media, shell colors & CPU/GPU specs.",
                                        "Shipping exclusive games on your own console drives hardware adoption and market share!"
                                    ),
                                    query = q
                                )
                            }
                        }

                        WikiCategory.MARKET_PRESTIGE -> {
                            item {
                                val currentRank = CatalogTranslations.prestigeRankName(career.prestigeRankIndex, lang)
                                WikiSectionCard(
                                    title = if (isTr) "YILLIK ÖDÜLLER & STÜDYO PRESTİJ SİSTEMİ" else "ANNUAL AWARDS & STUDIO PRESTIGE",
                                    accent = AmberCartridge,
                                    bullets = if (isTr) listOf(
                                        "Mevcut Prestijin: ${career.studioPrestige} (${currentRank}) → Kalıcı Kalite Bonusu: +${String.format(Locale.US, "%.2f", career.prestigeQualityBonus)}★.",
                                        "Haziran: PixelCon Fuarı (Hype ve Hayran patlaması). Aralık: Altın Kartuş Ödül Töreni & Konvansiyon!",
                                        "Yıl içinde 7.6+ puan alan oyunlar ödüle aday olur; 8.6+ puanla Yılın Oyunu (GOTY) +32 Prestij kazandırır!",
                                        "Prestij Rütbeleri: 0 Garaj Çaylağı • 40 Bağımsız Yıldız • 110 Altın Stüdyo • 220 Endüstri Devi • 380 Efsanevi İmparatorluk."
                                    ) else listOf(
                                        "Current Prestige: ${career.studioPrestige} ($currentRank) → Permanent Quality Bonus: +${String.format(Locale.US, "%.2f", career.prestigeQualityBonus)}★.",
                                        "June: PixelCon Expo. December: Golden Cartridge Awards Ceremony & Convention!",
                                        "Games rated 7.6+ qualify for nominations; 8.6+ can win Game of the Year (+32 Prestige)!",
                                        "Prestige Ranks: 0 Garage Rookie • 40 Indie Rising Star • 110 Golden Studio • 220 Industry Titan • 380 Legendary Empire."
                                    ),
                                    query = q
                                )
                            }
                            item {
                                WikiSectionCard(
                                    title = if (isTr) "PAZARLAMA KANALLARI & AI RAKİP STÜDYOLAR" else "MARKETING CHANNELS & AI RIVAL STUDIOS",
                                    accent = CrtTeal,
                                    bullets = if (isTr) listOf(
                                        "Pazar sekmesinden Fuar Katılımı, TV Reklamı, İnternet Viral ve Basın kampanyaları düzenleyebilirsin.",
                                        "PR Kanadı odasını kurmak tüm kampanya etkilerini +%25 artırır ve premium TV/Fuar kanallarını açar.",
                                        "5 yapay zeka rakip stüdyo piyasada aktif olarak oyun üretir ve satış liderliği için seninle yarışır!",
                                        "Pazar > Rakip Stüdyolar sekmesinden rakiplerin geliştirdiği oyunları ve en çok satanlar listesini takip et."
                                    ) else listOf(
                                        "Run Expo Booths, TV Commercials, Internet Viral waves, and Press Demos from the Market tab.",
                                        "Building the Marketing & PR Wing boosts all campaign power by +25% and unlocks top channels.",
                                        "5 AI Rival Studios actively build and ship games competing for global market share!",
                                        "Track rival releases and the combined top-selling charts inside Market > Rival Studios."
                                    ),
                                    query = q
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WikiSectionCard(
    title: String,
    accent: Color,
    bullets: List<String>,
    query: String
) {
    val visibleBullets = if (query.isBlank() || title.lowercase().contains(query)) {
        bullets
    } else {
        bullets.filter { it.lowercase().contains(query) }
    }
    if (visibleBullets.isEmpty()) return

    PixelPanel(
        backgroundColor = MahoganyCard,
        borderColor = accent.copy(alpha = 0.8f),
        innerPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            visibleBullets.forEach { bullet ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("▸", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        text = bullet,
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentText,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
