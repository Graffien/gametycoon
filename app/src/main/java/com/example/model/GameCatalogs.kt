package com.example.model

import com.example.data.JsonContentRepository

object GameCatalogs {

    private val coreTopics: List<String> = listOf(
        "Fantasy", "Space", "Cyberpunk", "Medieval", "Cozy Farm",
        "Zombies", "Racing", "Esports", "Pirates", "Mystery",
        "Mecha", "Music", "Dungeon", "Sci-Fi", "City Builder",
        "Martial Arts", "Sports", "Horror", "Detective", "Time Travel"
    )

    val allTopics: List<String>
        get() = (coreTopics + JsonContentRepository.getBundle().culturalTopics.map { it.key }).distinct()

    val starterTopics: List<String>
        get() = (listOf("Fantasy", "Space", "Racing", "Mystery") +
            JsonContentRepository.getBundle().culturalTopics
                .filter { it.starterUnlocked }
                .map { it.key }).distinct()

    val topicResearchCatalog: List<TopicResearchDef>
        get() {
            val base = coreTopicResearchCatalog
            val existingKeys = base.map { it.topicKey }.toSet()
            val cultural = JsonContentRepository.getBundle().culturalTopics
                .filter { it.key !in existingKeys }
                .map {
                    TopicResearchDef(
                        topicKey = it.key,
                        rpCost = it.rpCost,
                        cashCost = it.cashCost,
                        minYear = it.minYear,
                        starterUnlocked = it.starterUnlocked
                    )
                }
            return base + cultural
        }

    private val coreTopicResearchCatalog: List<TopicResearchDef> = listOf(
        TopicResearchDef("Fantasy", rpCost = 0, cashCost = 0L, minYear = 1984, starterUnlocked = true),
        TopicResearchDef("Space", rpCost = 0, cashCost = 0L, minYear = 1984, starterUnlocked = true),
        TopicResearchDef("Racing", rpCost = 0, cashCost = 0L, minYear = 1984, starterUnlocked = true),
        TopicResearchDef("Mystery", rpCost = 0, cashCost = 0L, minYear = 1984, starterUnlocked = true),
        TopicResearchDef("Medieval", rpCost = 8, cashCost = 2_000L, minYear = 1984),
        TopicResearchDef("Dungeon", rpCost = 10, cashCost = 2_500L, minYear = 1984),
        TopicResearchDef("Pirates", rpCost = 10, cashCost = 2_500L, minYear = 1984),
        TopicResearchDef("Sports", rpCost = 12, cashCost = 3_000L, minYear = 1984),
        TopicResearchDef("Martial Arts", rpCost = 12, cashCost = 3_200L, minYear = 1984),
        TopicResearchDef("Detective", rpCost = 14, cashCost = 3_500L, minYear = 1984),
        TopicResearchDef("Cozy Farm", rpCost = 14, cashCost = 3_800L, minYear = 1984),
        TopicResearchDef("Music", rpCost = 15, cashCost = 4_000L, minYear = 1984),
        TopicResearchDef("Sci-Fi", rpCost = 16, cashCost = 4_500L, minYear = 1984),
        TopicResearchDef("City Builder", rpCost = 18, cashCost = 5_000L, minYear = 1984),
        TopicResearchDef("Horror", rpCost = 18, cashCost = 5_200L, minYear = 1984),
        TopicResearchDef("Zombies", rpCost = 20, cashCost = 5_800L, minYear = 1984),
        TopicResearchDef("Mecha", rpCost = 22, cashCost = 6_500L, minYear = 1984),
        TopicResearchDef("Cyberpunk", rpCost = 24, cashCost = 7_500L, minYear = 1984),
        TopicResearchDef("Time Travel", rpCost = 26, cashCost = 8_500L, minYear = 1984),
        TopicResearchDef("Esports", rpCost = 28, cashCost = 9_500L, minYear = 1984)
    )

    fun evaluateSynergy(genre: GameGenre, topic: String): SynergyRating {
        // 1. Check data-driven JSON cultural topic synergies first
        val culturalTopic = JsonContentRepository.culturalTopicByKey(topic)
        if (culturalTopic != null) {
            val bps = culturalTopic.genreSynergyBps[genre.name] ?: 10_000
            return when {
                bps >= 12_000 -> SynergyRating.GREAT
                bps >= 10_800 -> SynergyRating.GOOD
                bps <= 8_800 -> SynergyRating.POOR
                else -> SynergyRating.NEUTRAL
            }
        }
        val greatPairs = setOf(
            GameGenre.RPG to "Fantasy", GameGenre.RPG to "Sci-Fi", GameGenre.RPG to "Dungeon",
            GameGenre.RPG to "Cyberpunk", GameGenre.RPG to "Time Travel",
            GameGenre.ACTION to "Zombies", GameGenre.ACTION to "Martial Arts", GameGenre.ACTION to "Space",
            GameGenre.ACTION to "Mecha", GameGenre.ACTION to "Horror",
            GameGenre.STRATEGY to "Medieval", GameGenre.STRATEGY to "Space", GameGenre.STRATEGY to "City Builder",
            GameGenre.STRATEGY to "Sci-Fi", GameGenre.STRATEGY to "Mecha",
            GameGenre.SIMULATION to "Cozy Farm", GameGenre.SIMULATION to "City Builder", GameGenre.SIMULATION to "Esports",
            GameGenre.SIMULATION to "Sports", GameGenre.SIMULATION to "Music",
            GameGenre.ADVENTURE to "Pirates", GameGenre.ADVENTURE to "Mystery", GameGenre.ADVENTURE to "Detective",
            GameGenre.ADVENTURE to "Time Travel", GameGenre.ADVENTURE to "Fantasy",
            GameGenre.PUZZLE to "Mystery", GameGenre.PUZZLE to "Music", GameGenre.PUZZLE to "Detective",
            GameGenre.PUZZLE to "Cozy Farm",
            GameGenre.RACING to "Racing", GameGenre.RACING to "Cyberpunk", GameGenre.RACING to "Sports",
            GameGenre.PLATFORMER to "Fantasy", GameGenre.PLATFORMER to "Pirates", GameGenre.PLATFORMER to "Music",
            GameGenre.TABLETOP to "Mystery", GameGenre.TABLETOP to "Sports",
            GameGenre.HYPER_CASUAL to "Racing", GameGenre.HYPER_CASUAL to "Music", GameGenre.HYPER_CASUAL to "Cozy Farm",
            GameGenre.ESPORTS to "Esports", GameGenre.ESPORTS to "Sports", GameGenre.ESPORTS to "Cyberpunk",
            GameGenre.HORROR to "Horror", GameGenre.HORROR to "Zombies", GameGenre.HORROR to "Mystery",
            GameGenre.OPEN_WORLD_RP to "City Builder", GameGenre.OPEN_WORLD_RP to "Cyberpunk", GameGenre.OPEN_WORLD_RP to "Detective"
        )
        val goodPairs = setOf(
            GameGenre.ACTION to "Cyberpunk", GameGenre.ACTION to "Pirates", GameGenre.ACTION to "Fantasy",
            GameGenre.RPG to "Medieval", GameGenre.RPG to "Pirates", GameGenre.RPG to "Horror",
            GameGenre.STRATEGY to "Fantasy", GameGenre.STRATEGY to "Esports",
            GameGenre.SIMULATION to "Racing", GameGenre.SIMULATION to "Space",
            GameGenre.ADVENTURE to "Horror", GameGenre.ADVENTURE to "Sci-Fi",
            GameGenre.PUZZLE to "Time Travel", GameGenre.PUZZLE to "Dungeon",
            GameGenre.RACING to "Sci-Fi", GameGenre.PLATFORMER to "Space", GameGenre.PLATFORMER to "Dungeon",
            GameGenre.TABLETOP to "Cozy Farm", GameGenre.TABLETOP to "Music",
            GameGenre.HYPER_CASUAL to "Sports", GameGenre.ESPORTS to "Martial Arts",
            GameGenre.HORROR to "Detective", GameGenre.OPEN_WORLD_RP to "Medieval"
        )
        val poorPairs = setOf(
            GameGenre.RACING to "Cozy Farm", GameGenre.RACING to "Detective", GameGenre.RACING to "Horror",
            GameGenre.PUZZLE to "Zombies", GameGenre.PUZZLE to "Martial Arts",
            GameGenre.SIMULATION to "Dungeon", GameGenre.STRATEGY to "Music",
            GameGenre.PLATFORMER to "City Builder",
            GameGenre.TABLETOP to "Zombies", GameGenre.HORROR to "Cozy Farm"
        )
        val pair = genre to topic
        return when {
            pair in greatPairs -> SynergyRating.GREAT
            pair in goodPairs -> SynergyRating.GOOD
            pair in poorPairs -> SynergyRating.POOR
            else -> SynergyRating.NEUTRAL
        }
    }

    val marketPlatforms: List<MarketPlatform> = listOf(
        MarketPlatform("plat_homepc_dos", "HomePC DOS", "OpenPC", 1980, 2002, 0L, 26, TargetAudience.TEENS),
        MarketPlatform("plat_pixelbox_84", "PixelBox 84", "BitCorp", 1984, 1991, 8_000L, 34, TargetAudience.EVERYONE),
        MarketPlatform("plat_nintenbit", "NintenBit 8", "KyoPlay", 1985, 1994, 18_000L, 48, TargetAudience.KIDS),
        MarketPlatform("plat_pocketbit", "PocketBit", "KyoPlay", 1989, 2001, 22_000L, 38, TargetAudience.EVERYONE),
        MarketPlatform("plat_megabit_16", "MegaBit 16", "VegaSys", 1989, 1997, 32_000L, 40, TargetAudience.TEENS),
        MarketPlatform("plat_superbit_16", "SuperBit 16", "KyoPlay", 1991, 2000, 40_000L, 54, TargetAudience.EVERYONE),
        MarketPlatform("plat_polystation", "PolyStation 32", "Soniq", 1995, 2006, 65_000L, 62, TargetAudience.TEENS),
        MarketPlatform("plat_homepc_3d", "HomePC 3D", "OpenPC", 1996, 2040, 15_000L, 45, TargetAudience.MATURE),
        MarketPlatform("plat_bitcube_64", "BitCube 64", "KyoPlay", 1997, 2006, 55_000L, 38, TargetAudience.EVERYONE),
        MarketPlatform("plat_hyperstation", "HyperStation HD", "Soniq", 2004, 2018, 95_000L, 58, TargetAudience.MATURE),
        MarketPlatform("plat_omnibox", "OmniBox Live", "MacroTech", 2005, 2022, 90_000L, 50, TargetAudience.TEENS),
        MarketPlatform("plat_clouddeck", "CloudDeck Pro", "OpenPC", 2016, 2050, 110_000L, 64, TargetAudience.EVERYONE)
    )

    val researchTree: List<ResearchNodeDef>
        get() {
            val baseIds = coreResearchTree.map { it.id }.toSet()
            val extra = JsonContentRepository.getBundle().researchNodes.filter { it.id !in baseIds }
            return coreResearchTree + extra
        }

    private val coreResearchTree: List<ResearchNodeDef> = listOf(
        // Graphics
        ResearchNodeDef("res_8bit_sprites", "Tile & Sprite Blitter", ResearchBranch.GRAPHICS, "Crisp 8-bit scrolling tiles and sprite palettes.", 0, 0L, 8, 1984, null),
        ResearchNodeDef("res_16bit_parallax", "16-Bit Parallax Layers", ResearchBranch.GRAPHICS, "Multi-layer scrolling backgrounds & rich color ramps.", 20, 8_000L, 16, 1984, "res_8bit_sprites"),
        ResearchNodeDef("res_mode7_scaling", "Pseudo-3D Mode Scaling", ResearchBranch.GRAPHICS, "Rotating and scaling playfields for racing & overworlds.", 35, 16_000L, 24, 1988, "res_16bit_parallax"),
        ResearchNodeDef("res_3d_polygons", "Hardware 3D Polygons", ResearchBranch.GRAPHICS, "Real-time textured 3D meshes and dynamic lighting.", 60, 35_000L, 36, 1994, "res_mode7_scaling"),
        ResearchNodeDef("res_hd_shaders", "Programmable Pixel Shaders", ResearchBranch.GRAPHICS, "Global illumination, bloom, and water reflections.", 95, 65_000L, 52, 2002, "res_3d_polygons"),

        // Audio
        ResearchNodeDef("res_chiptune_4ch", "4-Channel Chiptune", ResearchBranch.AUDIO, "Catchy pulse and triangle wave melodies.", 15, 5_000L, 10, 1984, null),
        ResearchNodeDef("res_fm_synth", "16-Bit FM Synthesizer", ResearchBranch.AUDIO, "Warm punchy FM percussion and layered instrument banks.", 30, 14_000L, 20, 1987, "res_chiptune_4ch"),
        ResearchNodeDef("res_cd_audio", "CD-Quality Orchestral OST", ResearchBranch.AUDIO, "Full dynamic soundtrack streaming and voice clips.", 55, 30_000L, 34, 1994, "res_fm_synth"),
        ResearchNodeDef("res_spatial_audio", "3D Spatial Surround", ResearchBranch.AUDIO, "Adaptive music stems reacting live to gameplay.", 85, 55_000L, 48, 2002, "res_cd_audio"),

        // Gameplay & AI
        ResearchNodeDef("res_battery_save", "Battery Save SRAM", ResearchBranch.GAMEPLAY, "Persistent save slots for epic adventures and RPGs.", 18, 6_000L, 12, 1984, null),
        ResearchNodeDef("res_multi_genre", "Multi-Genre Fusion", ResearchBranch.GAMEPLAY, "Combine 2 genres (e.g. Action + RPG) for deeper hits and broader appeal.", 28, 12_000L, 18, 1984, "res_battery_save"),
        ResearchNodeDef("res_branch_story", "Branching Dialogue Trees", ResearchBranch.GAMEPLAY, "Player choices and multiple endings boost critic scores.", 32, 15_000L, 22, 1986, "res_battery_save"),
        ResearchNodeDef("res_tactical_ai", "Adaptive Enemy AI", ResearchBranch.GAMEPLAY, "Smart flanking, squad tactics, and dynamic difficulty.", 50, 26_000L, 32, 1991, "res_branch_story"),
        ResearchNodeDef("res_mmo_servers", "MMO Server Clusters", ResearchBranch.GAMEPLAY, "Unlocks Online MMO Subscription Mode & Expansion Packs for AA/AAA games.", 65, 42_000L, 38, 1995, "res_tactical_ai"),
        ResearchNodeDef("res_online_coop", "Online Co-Op Netcode", ResearchBranch.GAMEPLAY, "Multiplayer matchmaking doubles long-tail unit sales.", 80, 48_000L, 46, 1998, "res_tactical_ai"),
        ResearchNodeDef("res_open_world", "Seamless Open World", ResearchBranch.GAMEPLAY, "Massive streaming worlds with dynamic weather & quests.", 110, 80_000L, 62, 2004, "res_online_coop"),

        // Hardware & Studio
        ResearchNodeDef("res_custom_engines", "Modular Engine Architecture", ResearchBranch.HARDWARE, "Allows building & licensing reusable Custom Game Engines.", 35, 16_000L, 15, 1984, "res_16bit_parallax"),
        ResearchNodeDef("res_dev_kits", "Automated QA Pipeline", ResearchBranch.HARDWARE, "Cuts bug creation by 25% across all game projects.", 42, 24_000L, 18, 1986, "res_custom_engines"),
        ResearchNodeDef("res_silicon_proto", "Custom Console Silicon", ResearchBranch.HARDWARE, "Unlocks manufacturing your own Home & Handheld Consoles.", 75, 50_000L, 35, 1990, "res_dev_kits"),
        ResearchNodeDef("res_nextgen_soc", "Next-Gen Custom APU", ResearchBranch.HARDWARE, "Boosts custom console hardware ratings and cuts unit cost.", 120, 95_000L, 55, 1999, "res_silicon_proto")
    )

    val roomPerks: List<RoomPerkDef> = listOf(
        RoomPerkDef("perk_espresso", RoomType.DEV_FLOOR, "Copper Espresso Bar", "+12 team stamina recovery & warm morale glow.", 9_500L, moraleBonus = 12),
        RoomPerkDef("perk_arcade", RoomType.DEV_FLOOR, "16-Bit Arcade Cabinet", "+6 Design polish & happy studio breaks.", 16_000L, moraleBonus = 8, qualityBonus = 6),
        RoomPerkDef("perk_ergo", RoomType.DEV_FLOOR, "Dual-CRT Workstations", "+10 Tech & Coding velocity on all projects.", 28_000L, qualityBonus = 10),

        RoomPerkDef("perk_bugboard", RoomType.QA_LAB, "Pixel Bug Tracker Wall", "-20% bugs spawned during development.", 12_000L, bugReductionPct = 20),
        RoomPerkDef("perk_autotest", RoomType.QA_LAB, "Automated Burn-In Rigs", "-30% bugs & faster QA polish sprints.", 26_000L, bugReductionPct = 30, qualityBonus = 5),

        RoomPerkDef("perk_acoustic", RoomType.AUDIO_BOOTH, "Walnut Acoustic Panels", "+10 Audio quality on every game release.", 15_000L, qualityBonus = 10),
        RoomPerkDef("perk_synthwall", RoomType.AUDIO_BOOTH, "Analog Synth Rack", "+16 Audio quality & +3 weekly RP.", 32_000L, qualityBonus = 16, rpWeeklyBonus = 3),

        RoomPerkDef("perk_whiteboard", RoomType.ENGINE_LAB, "Architecture Chalkboard", "+4 weekly Research Points (RP).", 18_000L, rpWeeklyBonus = 4),
        RoomPerkDef("perk_serverrack", RoomType.ENGINE_LAB, "Compile Server Rack", "+8 weekly RP & +8 Engine Tech quality.", 42_000L, qualityBonus = 8, rpWeeklyBonus = 8),

        RoomPerkDef("perk_photo", RoomType.MARKETING_WING, "Box-Art Lightbox Studio", "+8 launch hype & stronger trailer impact.", 20_000L, qualityBonus = 8),
        RoomPerkDef("perk_community", RoomType.MARKETING_WING, "Fan Club Mail Desk", "+10 Fan Loyalty & steady organic hype.", 36_000L, moraleBonus = 10),

        RoomPerkDef("perk_oscillo", RoomType.HARDWARE_FAB, "Precision Oscilloscope", "+8 weekly RP & stronger console durability.", 35_000L, rpWeeklyBonus = 8, qualityBonus = 8),
        RoomPerkDef("perk_cleanroom", RoomType.HARDWARE_FAB, "Microchip Cleanroom", "Cuts custom console manufacturing unit cost by 15%.", 75_000L, qualityBonus = 15)
    )

    val marketingCampaigns: List<MarketingCampaignDef> = listOf(
        // Expo & Convention
        MarketingCampaignDef("mkt_expo_local", "Regional Game Expo Booth", "Playable demo kiosks & developer Q&A on the expo floor.", 14_000L, hypeGain = 22, fanGain = 800, channel = MarketingChannel.EXPO),
        MarketingCampaignDef("mkt_expo_global", "International Expo Stage Show", "Live gameplay premiere on the main convention stage.", 68_000L, hypeGain = 52, fanGain = 3_200, channel = MarketingChannel.EXPO, requiresMarketingRoom = true),

        // TV Commercials
        MarketingCampaignDef("mkt_tv_regional", "Evening TV Commercial", "Catchy 20-second retro gaming spot on cable channels.", 32_000L, hypeGain = 32, fanGain = 1_300, channel = MarketingChannel.TV_AD),
        MarketingCampaignDef("mkt_tv", "Prime-Time National TV Spot", "High-energy 30-second commercial blitz during hit shows.", 62_000L, hypeGain = 48, fanGain = 2_400, channel = MarketingChannel.TV_AD, requiresMarketingRoom = true),

        // Internet Viral Campaigns
        MarketingCampaignDef("mkt_viral_meme", "Internet Viral Trend Push", "Shareable GIFs, devlogs & viral social media challenges.", 12_000L, hypeGain = 24, fanGain = 950, channel = MarketingChannel.VIRAL_WEB),
        MarketingCampaignDef("mkt_stream", "Creator & Streamer Viral Night", "Invite top influencers for live early-access playtests.", 36_000L, hypeGain = 38, fanGain = 1_800, channel = MarketingChannel.VIRAL_WEB, requiresMarketingRoom = true),
        MarketingCampaignDef("mkt_global", "Global Viral & Launch Tour", "Trending hashtags, billboards & midnight launch parties.", 105_000L, hypeGain = 68, fanGain = 4_800, channel = MarketingChannel.VIRAL_WEB, requiresMarketingRoom = true),

        // Press & Demo
        MarketingCampaignDef("mkt_zine", "Retro Magazine Cover Story", "Full-page pixel screenshots in GameByte Monthly.", 8_000L, hypeGain = 14, fanGain = 250, channel = MarketingChannel.PRESS_DEMO),
        MarketingCampaignDef("mkt_demo", "Playable Demo Cartridge", "Ship demo kiosks to local game shops.", 22_000L, hypeGain = 26, fanGain = 650, channel = MarketingChannel.PRESS_DEMO)
    )

    val consoleShellColors: List<Pair<String, Long>> = listOf(
        "Retro Bej" to 0xFFD6C7B2,
        "Gece Siyahı" to 0xFF282422,
        "16-Bit Mor" to 0xFF5D468A,
        "Turkuaz" to 0xFF267B73,
        "Yakut" to 0xFF9E3328,
        "Amber Altın" to 0xFFC78620
    )

    val consoleAccentColors: List<Pair<String, Long>> = listOf(
        "Amber" to 0xFFF4A932,
        "Teal" to 0xFF48C9B0,
        "Mercan" to 0xFFE25D48,
        "Zümrüt" to 0xFF6FD058,
        "Mor" to 0xFFB388FF,
        "Altın" to 0xFFFFD54F
    )

    val trainingCourses: List<TrainingCourseDef> = listOf(
        TrainingCourseDef("trn_code", "Clean Code Bootcamp", "Boosts Coding +8 & Speed +4.", 2_400L, codingDelta = 8, speedDelta = 4),
        TrainingCourseDef("trn_design", "Game Feel Masterclass", "Boosts Design +9 & Art/Sound +3.", 2_400L, designDelta = 9, artSoundDelta = 3),
        TrainingCourseDef("trn_pixel", "16-Bit Pixel & Synth Lab", "Boosts Art & Sound +10.", 2_800L, artSoundDelta = 10),
        TrainingCourseDef("trn_speed", "Agile Crunch-Free Flow", "Boosts Speed +8 & restores +25 Stamina.", 2_000L, speedDelta = 8, staminaDelta = 25),
        TrainingCourseDef("trn_retreat", "Cozy Cabin Retreat", "Restores full +100 Stamina & +3 all stats.", 4_200L, codingDelta = 3, designDelta = 3, artSoundDelta = 3, staminaDelta = 100)
    )

    val trendTemplates: List<MarketTrend> = listOf(
        MarketTrend("tr_rpg", "Golden Age of RPGs!", "Players crave sprawling Fantasy & RPG epics (+35% RPG sales).", GameGenre.RPG, "Fantasy", 1.35, 16),
        MarketTrend("tr_action", "Arcade Action Fever!", "High-octane Action titles are flying off shelves (+30% Action).", GameGenre.ACTION, "Zombies", 1.30, 14),
        MarketTrend("tr_cozy", "Cozy Sim Craze!", "Wholesome farming and city builders dominate charts (+35% Sim).", GameGenre.SIMULATION, "Cozy Farm", 1.35, 16),
        MarketTrend("tr_scifi", "Cyber & Space Boom!", "Futuristic Sci-Fi & Cyberpunk games surge in popularity (+30%).", GameGenre.STRATEGY, "Space", 1.30, 14),
        MarketTrend("tr_platform", "Mascot Platformer Wave!", "Colorful 16-bit Platformers are holiday must-haves (+32%).", GameGenre.PLATFORMER, "Pirates", 1.32, 14),
        MarketTrend("tr_racing", "Turbo Arcade Rush!", "High-speed Racing games break arcade records (+30%).", GameGenre.RACING, "Racing", 1.30, 12),
        MarketTrend("tr_mystery", "Whodunit Detective Buzz!", "Clever Adventure & Puzzle mysteries go viral (+28%).", GameGenre.ADVENTURE, "Mystery", 1.28, 14)
    )

    val studioTierUpgrades: List<Triple<Int, String, Long>> = listOf(
        Triple(2, "Indie Loft HQ", 95_000L),
        Triple(3, "Pixel Campus HQ", 280_000L),
        Triple(4, "Forge Tower HQ", 750_000L)
    )

    private val titlePrefixes = listOf(
        "Chrono", "Pixel", "Amber", "Star", "Hyper", "Neon", "Shadow",
        "Dragon", "Turbo", "Pocket", "Crystal", "Cyber", "Iron", "Harvest", "Mystic"
    )
    private val titleSuffixes = listOf(
        "Forge", "Quest", "Odyssey", "Raider", "Legends", "Drift", "Valley",
        "Chronicles", "Tactics", "Keep", "Pulse", "Frontier", "Knights", "Beats", "Saga"
    )

    fun generateRetroTitle(seed: Int): String {
        val p = titlePrefixes[Math.abs(seed * 7 + 3) % titlePrefixes.size]
        val s = titleSuffixes[Math.abs(seed * 13 + 5) % titleSuffixes.size]
        return "$p $s"
    }

    private val devFirstNames = listOf(
        "Maya", "Kenji", "Sora", "Devon", "Elena", "Mert", "Toby", "Hana",
        "Lucas", "Nadia", "Omar", "Chloe", "Riku", "Freya", "Sam", "Yuki"
    )
    private val devLastNames = listOf(
        "Vance", "Sato", "Kaya", "Brooks", "Chen", "Nova", "Reed", "Park",
        "Mori", "Solis", "Vega", "Kerr", "Tanaka", "Frost", "Diaz", "Quinn"
    )
    private val hairColors = listOf(0xFF3E2723, 0xFF1A1A1A, 0xFFB87333, 0xFFE6B450, 0xFF8D3B24, 0xFF5D4037)
    private val shirtColors = listOf(0xFFE25D48, 0xFF48C9B0, 0xFFF4A932, 0xFF6FD058, 0xFFB388FF, 0xFF56CCF2)

    fun generateCandidates(year: Int, seed: Int, preferredRole: StaffRole? = null): List<CandidateStaff> {
        val eraScale = ((year - 1984).coerceIn(0, 30) * 1.4).toInt()
        val roles = StaffRole.entries
        val targetRoles = if (preferredRole != null) {
            listOf(
                preferredRole,
                preferredRole,
                preferredRole,
                roles[(preferredRole.ordinal + 1) % roles.size],
                roles[(preferredRole.ordinal + 2) % roles.size],
                roles[(preferredRole.ordinal + 3) % roles.size]
            )
        } else {
            // Always guarantee core creative specialists (Coder, Artist, Composer, Designer) + rotating specialists
            val extraA = roles[Math.abs(seed + year) % roles.size]
            val extraB = roles[Math.abs(seed * 3 + year + 2) % roles.size]
            listOf(
                StaffRole.CODER,
                StaffRole.ARTIST,
                StaffRole.COMPOSER,
                StaffRole.DESIGNER,
                StaffRole.QA_TESTER,
                if (extraA == StaffRole.QA_TESTER) extraB else extraA
            )
        }
        return targetRoles.mapIndexed { idx, role ->
            val h = Math.abs(seed * 31 + idx * 17 + year * 7 + role.ordinal * 13)
            val name = "${devFirstNames[h % devFirstNames.size]} ${devLastNames[(h / 7 + idx) % devLastNames.size]}"
            val base = 24 + (h % 22) + eraScale
            val coding = (base + if (role == StaffRole.CODER || role == StaffRole.HARDWARE_ENG) 24 else 0).coerceAtMost(98)
            val design = (base + if (role == StaffRole.DESIGNER || role == StaffRole.PR_MANAGER) 24 else 0).coerceAtMost(98)
            val artSound = (base + if (role == StaffRole.ARTIST || role == StaffRole.COMPOSER) 24 else 0).coerceAtMost(98)
            val speed = (base + if (role == StaffRole.QA_TESTER) 22 else 6).coerceAtMost(98)
            val salary = (1_400L + (coding + design + artSound + speed) * 24L).coerceAtLeast(1_600L)
            val fee = salary * 2L
            CandidateStaff(
                staff = StaffMember(
                    id = "dev_${year}_${seed}_${role.name.lowercase()}_$idx",
                    name = name,
                    role = role,
                    coding = coding,
                    design = design,
                    artSound = artSound,
                    speed = speed,
                    stamina = 100,
                    salary = salary,
                    level = 1 + (eraScale / 12),
                    hairColorHex = hairColors[h % hairColors.size],
                    shirtColorHex = shirtColors[(h + idx) % shirtColors.size]
                ),
                hiringFee = fee
            )
        }
    }

    fun availablePlatformsForYear(year: Int, customConsoles: List<CustomConsole>): List<MarketPlatform> {
        val baseIds = marketPlatforms.map { it.id }.toSet()
        val extraEra = JsonContentRepository.getBundle().eraPlatforms.filter { it.id !in baseIds }
        val standard = (marketPlatforms + extraEra).filter { year in it.launchYear..it.retireYear }
        val custom = customConsoles.filter { it.activeFlag }.map { c ->
            val share = (8 + (c.unitsSold / 25_000L).toInt()).coerceIn(8, 72)
            MarketPlatform(
                id = c.id,
                name = c.name,
                maker = "Your Hardware",
                launchYear = c.launchYear,
                retireYear = 2200,
                licenseCost = 0L,
                marketSharePct = share,
                preferredAudience = TargetAudience.EVERYONE,
                customConsoleFlag = true
            )
        }
        return custom + standard
    }

    val staffSkillTree: List<StaffSkillNodeDef> = listOf(
        // Engineering & Code Branch
        StaffSkillNodeDef("sk_eng_1", SkillBranch.ENGINEERING, 1, "Clean Assembly", "+6 Coding & -6% bug rate.", spCost = 1, codingBonus = 6, bugReductionPct = 6),
        StaffSkillNodeDef("sk_eng_2", SkillBranch.ENGINEERING, 2, "Memory Optimization", "+8 Coding, +4 Speed & +1 weekly RP.", spCost = 1, prereqId = "sk_eng_1", codingBonus = 8, speedBonus = 4, rpWeeklyBonus = 1),
        StaffSkillNodeDef("sk_eng_3", SkillBranch.ENGINEERING, 3, "Zero-Defect Engine Guru", "+10 Coding & -12% bug rate.", spCost = 2, prereqId = "sk_eng_2", codingBonus = 10, bugReductionPct = 12),

        // Design & Systems Branch
        StaffSkillNodeDef("sk_des_1", SkillBranch.DESIGN_CRAFT, 1, "Core Loop Craft", "+6 Design & +3 Speed.", spCost = 1, designBonus = 6, speedBonus = 3),
        StaffSkillNodeDef("sk_des_2", SkillBranch.DESIGN_CRAFT, 2, "Branching Narrative", "+9 Design & +4 Art/Sound.", spCost = 1, prereqId = "sk_des_1", designBonus = 9, artSoundBonus = 4),
        StaffSkillNodeDef("sk_des_3", SkillBranch.DESIGN_CRAFT, 3, "Visionary Director", "+10 Design, +5 Coding & +2 weekly RP.", spCost = 2, prereqId = "sk_des_2", designBonus = 10, codingBonus = 5, rpWeeklyBonus = 2),

        // Art, Audio & Leadership Branch
        StaffSkillNodeDef("sk_art_1", SkillBranch.ART_LEADERSHIP, 1, "16-Bit Palette Mastery", "+7 Art & Sound.", spCost = 1, artSoundBonus = 7),
        StaffSkillNodeDef("sk_art_2", SkillBranch.ART_LEADERSHIP, 2, "Chiptune Harmony", "+9 Art/Sound & +5 Speed.", spCost = 1, prereqId = "sk_art_1", artSoundBonus = 9, speedBonus = 5),
        StaffSkillNodeDef("sk_art_3", SkillBranch.ART_LEADERSHIP, 3, "Studio Mentor Aura", "+8 Art/Sound, +8 Speed & +1 weekly RP.", spCost = 2, prereqId = "sk_art_2", artSoundBonus = 8, speedBonus = 8, rpWeeklyBonus = 1)
    )

    val staffCertificates: List<StaffCertificateDef> = listOf(
        StaffCertificateDef(
            id = "cert_code_architect",
            name = "16-Bit Code Architect",
            description = "Mastery of low-level engines & clean builds (+6 COD, +0.12 quality).",
            cost = 9_500L,
            requiredLevel = 2,
            minCoding = 45,
            codingBoost = 6,
            speedBoost = 2,
            qualityScoreBonus = 0.12,
            badgeColorHex = 0xFF48C9B0
        ),
        StaffCertificateDef(
            id = "cert_lead_designer",
            name = "Master Game Designer",
            description = "Certified excellence in pacing & gameplay loops (+6 DES, +0.14 quality).",
            cost = 9_500L,
            requiredLevel = 2,
            minDesign = 45,
            designBoost = 6,
            artSoundBoost = 2,
            qualityScoreBonus = 0.14,
            badgeColorHex = 0xFFF4A932
        ),
        StaffCertificateDef(
            id = "cert_pixel_maestro",
            name = "Pixel Art Maestro",
            description = "Certified 16-bit sprite & world artistry (+7 ART, +0.12 quality).",
            cost = 8_500L,
            requiredLevel = 2,
            minArtSound = 42,
            artSoundBoost = 7,
            qualityScoreBonus = 0.12,
            badgeColorHex = 0xFFE25D48
        ),
        StaffCertificateDef(
            id = "cert_chiptune_virtuoso",
            name = "Chiptune Audio Virtuoso",
            description = "Certified FM-synth & soundtrack director (+6 ART, +3 SPD, +0.12 quality).",
            cost = 8_500L,
            requiredLevel = 2,
            minArtSound = 42,
            artSoundBoost = 6,
            speedBoost = 3,
            qualityScoreBonus = 0.12,
            badgeColorHex = 0xFFB388FF
        ),
        StaffCertificateDef(
            id = "cert_qa_zero_bug",
            name = "Zero-Defect QA Specialist",
            description = "Certified bug hunting & polish methodology (+6 SPD, +4 COD, +0.10 quality).",
            cost = 7_500L,
            requiredLevel = 1,
            minSpeed = 44,
            codingBoost = 4,
            speedBoost = 6,
            qualityScoreBonus = 0.10,
            badgeColorHex = 0xFF6FD058
        ),
        StaffCertificateDef(
            id = "cert_studio_fellow",
            name = "Distinguished Studio Fellow",
            description = "Elite all-discipline executive diploma (+4 all stats, +0.18 quality).",
            cost = 18_000L,
            requiredLevel = 3,
            minCoding = 40,
            minDesign = 40,
            minArtSound = 40,
            codingBoost = 4,
            designBoost = 4,
            artSoundBoost = 4,
            speedBoost = 4,
            qualityScoreBonus = 0.18,
            badgeColorHex = 0xFFFFD54F
        )
    )

    fun createInitialRivalStudios(): List<RivalStudio> = listOf(
        RivalStudio("rival_crimson", "Kızıl Ejder Soft", GameGenre.RPG, 0xFFE25D48, 1_850, 68, "Ejderha Mirası", GameGenre.RPG, 0.35f, 1),
        RivalStudio("rival_cyber", "Siber Dalga Labs", GameGenre.STRATEGY, 0xFF48C9B0, 1_520, 64, "Galaksi Komutanı", GameGenre.STRATEGY, 0.60f, 1),
        RivalStudio("rival_gold", "Altın Piksel Stüdyo", GameGenre.PLATFORMER, 0xFFF4A932, 2_100, 72, "Süper Zıplayan Tilki", GameGenre.PLATFORMER, 0.25f, 1),
        RivalStudio("rival_turbo", "Turbo Vites Oyun", GameGenre.RACING, 0xFF56CCF2, 1_280, 61, "Gece Yarışı 84", GameGenre.RACING, 0.72f, 1),
        RivalStudio("rival_violet", "Mor Melodi Sanat", GameGenre.SIMULATION, 0xFFB388FF, 1_140, 59, "Şehir Işıkları Sim", GameGenre.SIMULATION, 0.45f, 1)
    )

    fun createInitialRivalGames(startYear: Int = 1984): List<RivalGameRelease> = listOf(
        RivalGameRelease("rg_init_1", "rival_gold", "Altın Piksel Stüdyo", "Piksel Kalesi", GameGenre.PLATFORMER, "Fantasy", startYear, 1, 8.2, 18_400L, true),
        RivalGameRelease("rg_init_2", "rival_crimson", "Kızıl Ejder Soft", "Karanlık Zindan", GameGenre.RPG, "Dungeon", startYear, 1, 8.0, 15_200L, true),
        RivalGameRelease("rg_init_3", "rival_cyber", "Siber Dalga Labs", "Yıldız Filosu", GameGenre.STRATEGY, "Space", startYear, 1, 7.6, 11_900L, true),
        RivalGameRelease("rg_init_4", "rival_turbo", "Turbo Vites Oyun", "Neon Pistler", GameGenre.RACING, "Racing", startYear, 1, 7.4, 9_800L, true),
        RivalGameRelease("rg_init_5", "rival_violet", "Mor Melodi Sanat", "Rüya Kasabası", GameGenre.SIMULATION, "Cozy Farm", startYear, 1, 7.8, 12_600L, true)
    )

    private val rivalTitleWordsA = listOf(
        "Efsane", "Siber", "Altın", "Turbo", "Gölge", "Yıldız", "Piksel", "Karanlık", "Kristal", "Büyülü", "Demir", "Rüya"
    )
    private val rivalTitleWordsB = listOf(
        "Macerası", "Efsanesi", "Savaşları", "Yarışı", "İmparatorluğu", "Zindanı", "Kaşifi", "Arenası", "Vadisi", "Kroniği", "Fırtınası", "Şövalyesi"
    )

    fun generateRivalGameTitle(studioId: String, seed: Int): String {
        val h = Math.abs(studioId.hashCode() + seed * 19)
        val a = rivalTitleWordsA[h % rivalTitleWordsA.size]
        val b = rivalTitleWordsB[(h / 5 + seed) % rivalTitleWordsB.size]
        val num = if (seed % 4 == 0) " II" else if (seed % 7 == 0) " DX" else ""
        return "$a $b$num"
    }

    val randomStudioEvents: List<RandomStudioEvent> = listOf(
        RandomStudioEvent(
            id = "evt_coffee_breakdown",
            category = RandomEventCategory.EQUIPMENT,
            titleTr = "Kahve Makinesi Arızalandı!",
            titleEn = "Espresso Machine Breakdown!",
            descriptionTr = "Stüdyonun emektar espresso makinesi duman çıkarıp durdu. Sabah mesaisinde herkes uykulu gözlerle monitörlere bakıyor!",
            descriptionEn = "The studio's trusty espresso machine just sputtered smoke and died. Developers are staring sleepily at their CRTs!",
            choices = listOf(
                RandomEventChoice(
                    id = "c_coffee_pro",
                    labelTr = "Profesyonel Makine Al",
                    labelEn = "Buy Pro Espresso Rig",
                    effectSummaryTr = "-$2.8k • +20 Enerji • +4 Sadakat",
                    effectSummaryEn = "-$2.8k • +20 Stamina • +4 Loyalty",
                    cashDelta = -2_800L,
                    staminaDelta = 20,
                    loyaltyDelta = 4
                ),
                RandomEventChoice(
                    id = "c_coffee_diy",
                    labelTr = "Kendin Tamir Et",
                    labelEn = "DIY Quick Repair",
                    effectSummaryTr = "-$600 • +6 Enerji • +1 Hata",
                    effectSummaryEn = "-$600 • +6 Stamina • +1 Bug",
                    cashDelta = -600L,
                    staminaDelta = 6,
                    bugDelta = 1
                ),
                RandomEventChoice(
                    id = "c_coffee_skip",
                    labelTr = "Çay ile İdare Et",
                    labelEn = "Skip Coffee For Now",
                    effectSummaryTr = "$0 • -14 Enerji",
                    effectSummaryEn = "$0 • -14 Stamina",
                    staminaDelta = -14
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_viral_bug",
            category = RandomEventCategory.VIRAL_BUG,
            titleTr = "Komik Hata Klibi Viral Oldu!",
            titleEn = "Viral Glitch Clip Trending!",
            descriptionTr = "Oyununuzdaki uçan karakter hatası yerel oyun dergileri ve BBS forumlarında viral oldu. Oyuncular gülüyor ama kalite sorgulanıyor!",
            descriptionEn = "A hilarious physics glitch from your build went viral on gaming forums! Players are laughing, though critics wonder about polish.",
            choices = listOf(
                RandomEventChoice(
                    id = "c_bug_hotfix",
                    labelTr = "Acil Hata Düzeltmesi Çıkar",
                    labelEn = "Ship Emergency Hotfix",
                    effectSummaryTr = "-$1.8k • -5 Hata • +8 Hype • +3 Prestij",
                    effectSummaryEn = "-$1.8k • -5 Bugs • +8 Hype • +3 Prestige",
                    cashDelta = -1_800L,
                    bugDelta = -5,
                    hypeDelta = 8,
                    prestigeDelta = 3
                ),
                RandomEventChoice(
                    id = "c_bug_meme",
                    labelTr = "Hata Değil Özellik De!",
                    labelEn = "Embrace the Meme!",
                    effectSummaryTr = "$0 • +20 Hype • +450 Hayran • +2 Hata",
                    effectSummaryEn = "$0 • +20 Hype • +450 Fans • +2 Bugs",
                    hypeDelta = 20,
                    fansDelta = 450,
                    bugDelta = 2
                ),
                RandomEventChoice(
                    id = "c_bug_ignore",
                    labelTr = "Sessiz Kal",
                    labelEn = "Ignore the Chatter",
                    effectSummaryTr = "$0 • -5 Sadakat",
                    effectSummaryEn = "$0 • -5 Loyalty",
                    loyaltyDelta = -5
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_staff_burnout",
            category = RandomEventCategory.MORALE,
            titleTr = "Ekip Tükenmişlik Sınırında!",
            titleEn = "Team Burnout Warning!",
            descriptionTr = "Yoğun mesailer yüzünden geliştiricilerin enerjisi düştü ve hata oranı artmaya başladı. Nasıl müdahale edeceksin?",
            descriptionEn = "Long sprints have worn the crew down and tiny mistakes are creeping into the code. How will you respond?",
            choices = listOf(
                RandomEventChoice(
                    id = "c_burn_retreat",
                    labelTr = "Ücretli Hafta Sonu Tatili",
                    labelEn = "Paid Team Day Off",
                    effectSummaryTr = "-$3.2k • +35 Enerji • +4 Prestij",
                    effectSummaryEn = "-$3.2k • +35 Stamina • +4 Prestige",
                    cashDelta = -3_200L,
                    staminaDelta = 35,
                    prestigeDelta = 4
                ),
                RandomEventChoice(
                    id = "c_burn_pizza",
                    labelTr = "Pizza & Retro Oyun Gecesi",
                    labelEn = "Pizza & Arcade Night",
                    effectSummaryTr = "-$1.1k • +18 Enerji • +2 Sadakat",
                    effectSummaryEn = "-$1.1k • +18 Stamina • +2 Loyalty",
                    cashDelta = -1_100L,
                    staminaDelta = 18,
                    loyaltyDelta = 2
                ),
                RandomEventChoice(
                    id = "c_burn_crunch",
                    labelTr = "Mesaiye Devam Et",
                    labelEn = "Push Through Crunch",
                    effectSummaryTr = "$0 • +20 Proje Puanı • -18 Enerji • +3 Hata",
                    effectSummaryEn = "$0 • +20 Dev Pts • -18 Stamina • +3 Bugs",
                    staminaDelta = -18,
                    devPointsDelta = 20,
                    bugDelta = 3
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_magazine_preview",
            category = RandomEventCategory.PRESS,
            titleTr = "Dergi Editörü Stüdyoda!",
            titleEn = "Magazine Editor Visits!",
            descriptionTr = "OyunByte Haftalık'ın baş editörü stüdyonuzdan özel bir röportaj ve erken oynanış görüntüleri istiyor.",
            descriptionEn = "The chief editor of PixelByte Weekly wants an exclusive behind-the-scenes interview and early preview screenshots.",
            choices = listOf(
                RandomEventChoice(
                    id = "c_press_demo",
                    labelTr = "Özel Demo Sunumu Yap",
                    labelEn = "Host Playable Preview",
                    effectSummaryTr = "-$900 • +16 Hype • +350 Hayran • +3 Prestij",
                    effectSummaryEn = "-$900 • +16 Hype • +350 Fans • +3 Prestige",
                    cashDelta = -900L,
                    hypeDelta = 16,
                    fansDelta = 350,
                    prestigeDelta = 3
                ),
                RandomEventChoice(
                    id = "c_press_tech",
                    labelTr = "Teknoloji Röportajı Ver",
                    labelEn = "Share Tech Deep-Dive",
                    effectSummaryTr = "$0 • +10 AP • +8 Hype",
                    effectSummaryEn = "$0 • +10 RP • +8 Hype",
                    rpDelta = 10,
                    hypeDelta = 8
                ),
                RandomEventChoice(
                    id = "c_press_decline",
                    labelTr = "Gizliliği Koru",
                    labelEn = "Stay Under Wraps",
                    effectSummaryTr = "$0 • +6 Enerji",
                    effectSummaryEn = "$0 • +6 Stamina",
                    staminaDelta = 6
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_power_surge",
            category = RandomEventCategory.EQUIPMENT,
            titleTr = "Elektrik Kesintisi & Sigorta!",
            titleEn = "Studio Power Surge!",
            descriptionTr = "Ani voltaj dalgalanması geliştirme bilgisayarlarını kapattı! Disket yedeklerini kurtarıp yeni koruma sistemi kurmalısın.",
            descriptionEn = "A sudden voltage spike tripped the studio breakers! You need to recover floppy backups and protect the workstations.",
            choices = listOf(
                RandomEventChoice(
                    id = "c_power_ups",
                    labelTr = "UPS Güç Kaynağı Kur",
                    labelEn = "Install UPS Backups",
                    effectSummaryTr = "-$2.6k • +8 AP • -3 Hata • +8 Enerji",
                    effectSummaryEn = "-$2.6k • +8 RP • -3 Bugs • +8 Stamina",
                    cashDelta = -2_600L,
                    rpDelta = 8,
                    bugDelta = -3,
                    staminaDelta = 8
                ),
                RandomEventChoice(
                    id = "c_power_floppy",
                    labelTr = "Disketlerden Manuel Kurtar",
                    labelEn = "Manual Floppy Recovery",
                    effectSummaryTr = "-$350 • -8 Enerji • +2 Hata",
                    effectSummaryEn = "-$350 • -8 Stamina • +2 Bugs",
                    cashDelta = -350L,
                    staminaDelta = -8,
                    bugDelta = 2
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_indie_grant",
            category = RandomEventCategory.FINANCE,
            titleTr = "Bağımsız Oyun İnovasyon Hibesi",
            titleEn = "Indie Innovation Grant!",
            descriptionTr = "Yerel teknoloji fonu stüdyonuzun özgün piksel çalışmalarını takdir ederek destek hibesi teklif etti!",
            descriptionEn = "A regional tech arts foundation praised your studio's craftsmanship and offered an innovation grant!",
            choices = listOf(
                RandomEventChoice(
                    id = "c_grant_rd",
                    labelTr = "Bütçe & Ar-Ge'ye Aktar",
                    labelEn = "Invest in Cash & R&D",
                    effectSummaryTr = "+$7.5k • +12 AP",
                    effectSummaryEn = "+$7.5k • +12 RP",
                    cashDelta = 7_500L,
                    rpDelta = 12
                ),
                RandomEventChoice(
                    id = "c_grant_team",
                    labelTr = "Ekiple Prim Paylaş",
                    labelEn = "Share Bonus with Crew",
                    effectSummaryTr = "+$4.0k • +24 Enerji • +4 Prestij",
                    effectSummaryEn = "+$4.0k • +24 Stamina • +4 Prestige",
                    cashDelta = 4_000L,
                    staminaDelta = 24,
                    prestigeDelta = 4
                )
            )
        ),
        RandomStudioEvent(
            id = "evt_sound_jam",
            category = RandomEventCategory.MORALE,
            titleTr = "Gece Yarısı Chiptune Doğaçlaması",
            titleEn = "Midnight Chiptune Jam!",
            descriptionTr = "Ekip stüdyoda harika bir 16-bit melodi besteledi! Bunu tanıtım kaseti olarak dağıtmak ister misin?",
            descriptionEn = "The team improvised a killer 16-bit synth track late at night! Want to press promo cassettes for fans?",
            choices = listOf(
                RandomEventChoice(
                    id = "c_jam_promo",
                    labelTr = "Tanıtım Kaseti Dağıt",
                    labelEn = "Press Promo Cassettes",
                    effectSummaryTr = "-$1.4k • +14 Hype • +500 Hayran • +15 Puan",
                    effectSummaryEn = "-$1.4k • +14 Hype • +500 Fans • +15 Pts",
                    cashDelta = -1_400L,
                    hypeDelta = 14,
                    fansDelta = 500,
                    devPointsDelta = 15
                ),
                RandomEventChoice(
                    id = "c_jam_chill",
                    labelTr = "Ekip İçi Moral Etkinliği",
                    labelEn = "Keep as Studio Jam",
                    effectSummaryTr = "$0 • +16 Enerji • +8 Proje Puanı",
                    effectSummaryEn = "$0 • +16 Stamina • +8 Dev Pts",
                    staminaDelta = 16,
                    devPointsDelta = 8
                )
            )
        )
    )

    private data class PublisherProfile(
        val name: String,
        val accentHex: Long,
        val favoriteGenres: List<GameGenre>,
        val royaltyCutPct: Int
    )

    private val majorPublishers = listOf(
        PublisherProfile("BitWave Publishing", 0xFF48C9B0, listOf(GameGenre.ACTION, GameGenre.RACING, GameGenre.PLATFORMER), 18),
        PublisherProfile("Altın Kartuş Dağıtım", 0xFFF4A932, listOf(GameGenre.RPG, GameGenre.ADVENTURE, GameGenre.STRATEGY), 20),
        PublisherProfile("NovaSoft Global", 0xFFB388FF, listOf(GameGenre.SIMULATION, GameGenre.STRATEGY, GameGenre.PUZZLE), 22),
        PublisherProfile("KyoPlay Partners", 0xFFE25D48, listOf(GameGenre.PLATFORMER, GameGenre.RPG, GameGenre.ACTION), 16),
        PublisherProfile("MegaByte Interactive", 0xFF56CCF2, listOf(GameGenre.RACING, GameGenre.SIMULATION, GameGenre.ACTION), 24)
    )

    fun generatePublishingContracts(year: Int, studioTier: Int, seed: Int): List<PublisherContract> {
        val eraScale = 1.0 + ((year - 1984).coerceIn(0, 25) * 0.06)
        return (0 until 4).map { idx ->
            val h = Math.abs(seed * 29 + idx * 17 + year * 11)
            val pub = majorPublishers[(h + idx) % majorPublishers.size]
            val genre = pub.favoriteGenres[h % pub.favoriteGenres.size]

            val minSize = when {
                idx == 0 -> GameSize.INDIE
                idx == 1 -> GameSize.STANDARD
                idx == 2 && studioTier >= 2 -> GameSize.DOUBLE_A
                idx == 3 && studioTier >= 3 -> GameSize.TRIPLE_A
                studioTier >= 2 -> GameSize.STANDARD
                else -> GameSize.INDIE
            }

            val baseAdvance = when (minSize) {
                GameSize.INDIE -> 16_000L
                GameSize.STANDARD -> 42_000L
                GameSize.DOUBLE_A -> 115_000L
                GameSize.TRIPLE_A -> 260_000L
            }
            val advance = ((baseAdvance * eraScale) / 1000.0).toLong() * 1000L
            val milestone = ((advance * 0.85) / 1000.0).toLong() * 1000L
            val penalty = ((advance * 0.45) / 1000.0).toLong() * 1000L
            val targetScore = when (minSize) {
                GameSize.INDIE -> 6.8 + (idx % 2) * 0.4
                GameSize.STANDARD -> 7.4 + (idx % 2) * 0.4
                GameSize.DOUBLE_A -> 7.8 + (idx % 2) * 0.4
                GameSize.TRIPLE_A -> 8.2
            }
            val deadline = when (minSize) {
                GameSize.INDIE -> 24
                GameSize.STANDARD -> 30
                GameSize.DOUBLE_A -> 36
                GameSize.TRIPLE_A -> 44
            }
            val prestige = when (minSize) {
                GameSize.INDIE -> 8
                GameSize.STANDARD -> 14
                GameSize.DOUBLE_A -> 22
                GameSize.TRIPLE_A -> 32
            }
            val titleTr = when (minSize) {
                GameSize.INDIE -> "Bağımsız Vitrin Anlaşması"
                GameSize.STANDARD -> "Bölgesel Kartuş Dağıtımı"
                GameSize.DOUBLE_A -> "Küresel Amiral Gemisi Sözleşmesi"
                GameSize.TRIPLE_A -> "AAA Efsane Yayın Ortaklığı"
            }
            val titleEn = when (minSize) {
                GameSize.INDIE -> "Indie Showcase Deal"
                GameSize.STANDARD -> "Regional Cartridge Distribution"
                GameSize.DOUBLE_A -> "Global Flagship Contract"
                GameSize.TRIPLE_A -> "AAA Blockbuster Publishing Deal"
            }

            PublisherContract(
                id = "ctr_${year}_${seed}_$idx",
                publisherName = pub.name,
                publisherAccentHex = pub.accentHex,
                titleTr = titleTr,
                titleEn = titleEn,
                requiredGenre = genre,
                minGameSize = minSize,
                advanceFunding = advance,
                milestoneBonus = milestone,
                minReviewScore = targetScore,
                royaltyCutPct = pub.royaltyCutPct,
                deadlineWeeks = deadline,
                weeksRemaining = deadline,
                penaltyAmount = penalty,
                prestigeReward = prestige,
                hypeBoostOnSign = 10 + (minSize.ordinal * 5)
            )
        }
    }

    val loanOffers: List<LoanOffer> = listOf(
        LoanOffer(
            id = "loan_micro",
            nameTr = "Garaj Başlangıç Kredisi",
            nameEn = "Micro Studio Credit",
            descTr = "Acil maaş, araştırma veya küçük oyun bütçesi için hızlı sermaye.",
            descEn = "Quick working capital for payroll, topic R&D, or indie production.",
            principal = 25_000L,
            baseMonthlyInterestPct = 3.5,
            termMonths = 12,
            requiredTier = 1
        ),
        LoanOffer(
            id = "loan_expansion",
            nameTr = "Stüdyo Genişleme Kredisi",
            nameEn = "Studio Expansion Loan",
            descTr = "Yeni odalar açmak, uzman ekip almak ve orta ölçekli projeler için.",
            descEn = "Designed to unlock new studio wings, hire specialists, and scale up.",
            principal = 75_000L,
            baseMonthlyInterestPct = 4.8,
            termMonths = 18,
            requiredTier = 1
        ),
        LoanOffer(
            id = "loan_flagship",
            nameTr = "Amiral Gemisi Üretim Kredisi",
            nameEn = "Flagship Production Credit",
            descTr = "AA/AAA oyun geliştirme ve geniş kapsamlı TV reklamları için yüksek limit.",
            descEn = "High-limit credit for AA/AAA titles and nationwide TV campaigns.",
            principal = 180_000L,
            baseMonthlyInterestPct = 5.6,
            termMonths = 24,
            requiredTier = 2
        ),
        LoanOffer(
            id = "loan_hardware",
            nameTr = "Konsol Ar-Ge Tahvili",
            nameEn = "Console Hardware R&D Bond",
            descTr = "Kendi ev veya el konsolunu tasarlayıp seri üretime geçirmek için dev fon.",
            descEn = "Major financing built for custom console R&D and mass manufacturing.",
            principal = 420_000L,
            baseMonthlyInterestPct = 6.4,
            termMonths = 30,
            requiredTier = 3
        )
    )

    val ventureFunds: List<VentureFundOption> = listOf(
        VentureFundOption(
            id = "vc_indie_collective",
            nameTr = "Bağımsız Piksel Fonu",
            nameEn = "Indie Pixel Collective VC",
            descTr = "Düşük riskli girişim fonu. Aylık nakit temettü ve +3 Ar-Ge puanı sağlar.",
            descEn = "Low-risk indie tech fund paying monthly cash dividends + 3 RP/month.",
            accentHex = 0xFF48C9B0,
            minInvestAmount = 20_000L,
            expectedMonthlyYieldPct = 5.5,
            monthlyRpBonus = 3,
            monthlyFanBonus = 35,
            riskLevel = 1
        ),
        VentureFundOption(
            id = "vc_chip_foundry",
            nameTr = "Silikon Çip Girişimi",
            nameEn = "Silicon Foundry Ventures",
            descTr = "16-bit grafik ve ses çipi üreticilerine ortak ol. Yüksek aylık getiri + 6 AP.",
            descEn = "Co-invest in 16-bit GPU & synth chipmakers for strong dividends + 6 RP.",
            accentHex = 0xFFF4A932,
            minInvestAmount = 55_000L,
            expectedMonthlyYieldPct = 8.2,
            monthlyRpBonus = 6,
            monthlyFanBonus = 80,
            riskLevel = 2
        ),
        VentureFundOption(
            id = "vc_arcade_chain",
            nameTr = "Küresel Arcade Zinciri",
            nameEn = "Global Arcade Network VC",
            descTr = "Yüksek büyüme potansiyelli oyun salonu yatırımı! Aylık temettü ve büyük hayran akışı.",
            descEn = "High-growth arcade & distribution syndicate yielding dividends and new fans.",
            accentHex = 0xFFB388FF,
            minInvestAmount = 120_000L,
            expectedMonthlyYieldPct = 11.0,
            monthlyRpBonus = 4,
            monthlyFanBonus = 260,
            riskLevel = 3
        )
    )

    private data class FeedbackTemplate(
        val handle: String,
        val category: FeedbackCategory,
        val msgTr: String,
        val msgEn: String,
        val hype: Int,
        val loyalty: Int,
        val fans: Int,
        val rp: Int
    )

    private val feedbackPool = listOf(
        FeedbackTemplate(
            "@PikselAvcisi84", FeedbackCategory.FEATURE,
            "Yeni oyununuzda gizli boss bölümü ve 2 kişilik ortak mod olacak mı? Forumda herkes bunu konuşuyor!",
            "Will your next release include a secret boss stage and 2-player co-op? The forums are buzzing!",
            10, 4, 240, 4
        ),
        FeedbackTemplate(
            "@KartusKrali", FeedbackCategory.PRAISE,
            "Chiptune müzikleriniz kasetçalarımdan hiç çıkmıyor! Yeni geliştirme günlüğü videosu paylaşır mısınız?",
            "Your chiptune soundtracks haven't left my cassette deck! Any chance of a new dev diary?",
            9, 5, 290, 3
        ),
        FeedbackTemplate(
            "@RetroSpeedrunTR", FeedbackCategory.BALANCE,
            "Zorluk seviyesi 3. bölümden sonra biraz sertleşiyor. Küçük bir denge yaması harika olur!",
            "Difficulty spikes pretty hard after Stage 3. A quick balance tweak would feel awesome!",
            7, 4, 190, 5
        ),
        FeedbackTemplate(
            "@8BitMimar", FeedbackCategory.BUGS,
            "Menü geçişinde nadir bir sprite titremesi yakaladım, ekran görüntüsünü BBS'e yükledim!",
            "Spotted a rare sprite flicker on the menu transition—uploaded details to the BBS!",
            6, 4, 160, 6
        ),
        FeedbackTemplate(
            "@ArcadeGezgini", FeedbackCategory.FEATURE,
            "Oyununuzun sınırlı üretim posterli kutu sürümünü çıkarırsanız ilk gün sıraya gireriz!",
            "If you ship a collector's boxed edition with a fold-out map, we'll queue up day one!",
            12, 4, 310, 3
        ),
        FeedbackTemplate(
            "@SiberOzan", FeedbackCategory.PRAISE,
            "Stüdyonuzun piksel sanat tarzı dergideki tüm rakiplerden çok daha sıcak ve özgün!",
            "Your studio's warm pixel art direction stands out from every rival in the magazines!",
            8, 5, 260, 4
        )
    )

    fun generateFanFeedback(year: Int, seed: Int): List<FanFeedbackItem> {
        return (0 until 3).map { idx ->
            val tpl = feedbackPool[Math.abs(seed * 7 + year * 3 + idx * 5) % feedbackPool.size]
            FanFeedbackItem(
                id = "fb_${year}_${seed}_$idx",
                authorHandle = tpl.handle,
                category = tpl.category,
                messageTr = tpl.msgTr,
                messageEn = tpl.msgEn,
                replied = false,
                rewardHype = tpl.hype,
                rewardLoyalty = tpl.loyalty,
                rewardFans = tpl.fans,
                rewardRp = tpl.rp
            )
        }
    }

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return fmt.format(java.util.Date(nowMs))
    }

    fun yesterdayDateKey(dateKey: String): String {
        return try {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val parsed = fmt.parse(dateKey) ?: return ""
            val cal = java.util.Calendar.getInstance()
            cal.time = parsed
            cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
            fmt.format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    private data class DailyMissionTemplate(
        val type: DailyMissionType,
        val minStage: Int,
        val titleTr: String,
        val titleEn: String,
        val descTr: String,
        val descEn: String,
        val targetCount: Int,
        val baseCash: Long,
        val baseFans: Int
    )

    private val dailyMissionPool = listOf(
        DailyMissionTemplate(
            type = DailyMissionType.COLLECT_ORBS,
            minStage = 0,
            titleTr = "Stüdyo Enerjisi Topla",
            titleEn = "Harvest Studio Orbs",
            descTr = "Stüdyo katında beliren 4 geliştirme küresine dokun.",
            descEn = "Tap 4 floating dev orbs on the studio floor.",
            targetCount = 4,
            baseCash = 4_500L,
            baseFans = 180
        ),
        DailyMissionTemplate(
            type = DailyMissionType.SHIP_GAME,
            minStage = 0,
            titleTr = "Yeni Oyun Yayınla",
            titleEn = "Ship a Fresh Release",
            descTr = "Bir oyun projesini tamamlayıp mağazalara gönder.",
            descEn = "Complete and ship 1 game project to stores.",
            targetCount = 1,
            baseCash = 11_000L,
            baseFans = 420
        ),
        DailyMissionTemplate(
            type = DailyMissionType.RESEARCH_TOPIC_OR_TECH,
            minStage = 0,
            titleTr = "Ar-Ge Atılımı Yap",
            titleEn = "Unlock New Research",
            descTr = "Yeni bir oyun konusu veya teknoloji düğümü araştır.",
            descEn = "Research 1 new game topic or tech tree node.",
            targetCount = 1,
            baseCash = 6_500L,
            baseFans = 240
        ),
        DailyMissionTemplate(
            type = DailyMissionType.TRAIN_OR_SKILL_STAFF,
            minStage = 1,
            titleTr = "Ekip Yeteneği Geliştir",
            titleEn = "Level Up Your Crew",
            descTr = "Bir çalışanı eğit veya yeni yetenek düğümü aç.",
            descEn = "Train a developer or unlock 1 staff skill node.",
            targetCount = 1,
            baseCash = 7_000L,
            baseFans = 260
        ),
        DailyMissionTemplate(
            type = DailyMissionType.DECORATE_STUDIO,
            minStage = 2,
            titleTr = "Stüdyo Havasını Yenile",
            titleEn = "Refresh Studio Style",
            descTr = "Yeni bir retro renk paleti seç veya mobilya yerleştir.",
            descEn = "Apply a retro floor palette or place studio furniture.",
            targetCount = 1,
            baseCash = 6_000L,
            baseFans = 280
        ),
        DailyMissionTemplate(
            type = DailyMissionType.BOOST_HYPE_OR_CAMPAIGN,
            minStage = 2,
            titleTr = "Hype Dalgası Başlat",
            titleEn = "Spark a Hype Wave",
            descTr = "Bir pazarlama kampanyası başlat veya topluluk etkileşimi yap.",
            descEn = "Launch 1 marketing campaign to boost studio buzz.",
            targetCount = 1,
            baseCash = 8_500L,
            baseFans = 380
        ),
        DailyMissionTemplate(
            type = DailyMissionType.HOST_STREAM_OR_FEEDBACK,
            minStage = 3,
            titleTr = "Toplulukla Buluş",
            titleEn = "Engage the Community",
            descTr = "Canlı yayın yap veya 2 hayran geri bildirimini yanıtla.",
            descEn = "Host a community stream or reply to 2 fan messages.",
            targetCount = 2,
            baseCash = 9_500L,
            baseFans = 480
        )
    )

    fun generateDailyMissions(dateKey: String, stage: Int): List<DailyMissionItem> {
        val eligible = dailyMissionPool.filter { it.minStage <= stage.coerceIn(0, 4) }
        val pool = if (eligible.size >= 3) eligible else dailyMissionPool.take(3)
        val seed = Math.abs(dateKey.hashCode())
        val stageMult = 1.0 + (stage.coerceIn(0, 4) * 0.35)
        val selected = mutableListOf<DailyMissionTemplate>()
        var cursor = seed % pool.size
        while (selected.size < 3 && selected.size < pool.size) {
            val candidate = pool[cursor % pool.size]
            if (selected.none { it.type == candidate.type }) {
                selected.add(candidate)
            }
            cursor += 2
            if (cursor > seed + pool.size * 3) {
                pool.firstOrNull { p -> selected.none { it.type == p.type } }?.let { selected.add(it) }
            }
        }
        return selected.mapIndexed { idx, tpl ->
            val scaledCash = (((tpl.baseCash * stageMult) / 500.0).toLong() * 500L).coerceAtLeast(tpl.baseCash)
            val scaledFans = (tpl.baseFans * stageMult).toInt().coerceAtLeast(tpl.baseFans)
            DailyMissionItem(
                id = "dm_${dateKey}_${idx}_${tpl.type.name.lowercase()}",
                type = tpl.type,
                titleTr = tpl.titleTr,
                titleEn = tpl.titleEn,
                descTr = tpl.descTr,
                descEn = tpl.descEn,
                targetCount = tpl.targetCount,
                progress = 0,
                rewardCash = scaledCash,
                rewardFans = scaledFans,
                claimed = false
            )
        }
    }

    private data class FreelanceTemplate(
        val category: FreelanceCategory,
        val titleTr: String,
        val titleEn: String,
        val client: String,
        val weeks: Int,
        val baseCash: Long,
        val baseRp: Int,
        val staminaCost: Int
    )

    private val freelancePool: List<FreelanceTemplate> = listOf(
        FreelanceTemplate(FreelanceCategory.CODING, "8-Bit Sürücü Optimizasyonu", "8-Bit Driver Optimization", "BitCorp Labs", 2, 7_500L, 8, 10),
        FreelanceTemplate(FreelanceCategory.CODING, "Kartuş Sıkıştırma Aracı", "Cartridge Compression Tool", "VegaSys Dev", 3, 12_000L, 12, 14),
        FreelanceTemplate(FreelanceCategory.CODING, "Fizik Çekirdeği Yaması", "Physics Kernel Patch", "OpenPC Guild", 4, 17_500L, 16, 18),
        FreelanceTemplate(FreelanceCategory.DESIGN, "Seviye Dengesi Danışmanlığı", "Level Balance Consulting", "KyoPlay Indie", 2, 6_800L, 9, 9),
        FreelanceTemplate(FreelanceCategory.DESIGN, "RPG Görev Senaryo Paketi", "RPG Quest Design Pack", "Soniq Works", 3, 11_500L, 13, 13),
        FreelanceTemplate(FreelanceCategory.DESIGN, "Arcade Zorluk Kalibrasyonu", "Arcade Difficulty Tuning", "PixelArcade Co.", 4, 16_000L, 17, 16),
        FreelanceTemplate(FreelanceCategory.ART_AUDIO, "16-Bit Piksel Sprite Seti", "16-Bit Pixel Sprite Pack", "RetroZine Studio", 2, 7_200L, 8, 9),
        FreelanceTemplate(FreelanceCategory.ART_AUDIO, "Chiptune Menü Müziği", "Chiptune Menu Soundtrack", "ChipWave Audio", 3, 11_800L, 12, 12),
        FreelanceTemplate(FreelanceCategory.ART_AUDIO, "Kutu Sanatı ve Logo Tasarımı", "Box Art & Logo Polish", "HyperMedia", 4, 16_800L, 15, 15)
    )

    fun generateFreelanceGigs(year: Int, tier: Int, seed: Int): List<FreelanceGig> {
        val eraScale = 1.0 + ((year - 1984).coerceIn(0, 30) * 0.04) + ((tier - 1).coerceIn(0, 3) * 0.35)
        val byCat = listOf(FreelanceCategory.CODING, FreelanceCategory.DESIGN, FreelanceCategory.ART_AUDIO)
        return byCat.mapIndexed { idx, cat ->
            val options = freelancePool.filter { it.category == cat }
            val tpl = options[Math.abs(seed + year * 3 + idx * 5) % options.size]
            val scaledCash = (((tpl.baseCash * eraScale) / 500.0).toLong() * 500L).coerceAtLeast(tpl.baseCash)
            val scaledRp = (tpl.baseRp + (tier - 1) * 3).coerceAtMost(35)
            FreelanceGig(
                id = "gig_${year}_${seed}_${cat.name.lowercase()}_$idx",
                category = cat,
                titleTr = tpl.titleTr,
                titleEn = tpl.titleEn,
                clientName = tpl.client,
                durationWeeks = tpl.weeks,
                rewardCash = scaledCash,
                rewardRp = scaledRp,
                staminaCost = tpl.staminaCost
            )
        }
    }

    val gameFeaturePacks: List<GameFeaturePack> = listOf(
        GameFeaturePack(
            id = "feat_achievements",
            nameTr = "Başarım & Skor Tablosu",
            nameEn = "Achievements & Leaderboards",
            descTr = "Oynanış tekrar değerini ve topluluk rekabetini artırır.",
            descEn = "Boosts replayability and player competition.",
            cost = 3_500L,
            extraWeeks = 0,
            gameplayBonus = 14,
            graphicsBonus = 0,
            soundBonus = 0,
            techBonus = 8,
            hypeBonus = 5,
            minYear = 1984,
            accentHex = 0xFFF4A932
        ),
        GameFeaturePack(
            id = "feat_localization",
            nameTr = "Çoklu Dil Yerelleştirme",
            nameEn = "Global Localization",
            descTr = "Uluslararası pazarlarda Hype ve satış potansiyelini yükseltir.",
            descEn = "Expands global market reach, Hype, and review appeal.",
            cost = 6_500L,
            extraWeeks = 0,
            gameplayBonus = 10,
            graphicsBonus = 0,
            soundBonus = 12,
            techBonus = 4,
            hypeBonus = 8,
            minYear = 1984,
            accentHex = 0xFF48C9B0
        ),
        GameFeaturePack(
            id = "feat_cinematics",
            nameTr = "Sinematik Ara Sahneler",
            nameEn = "Cinematic Cutscenes",
            descTr = "Hikâye sunumunu ve görsel kaliteyi ciddi ölçüde güçlendirir.",
            descEn = "Elevates storytelling presentation and visual polish.",
            cost = 8_000L,
            extraWeeks = 1,
            gameplayBonus = 6,
            graphicsBonus = 20,
            soundBonus = 12,
            techBonus = 0,
            hypeBonus = 8,
            minYear = 1984,
            accentHex = 0xFFB388FF
        ),
        GameFeaturePack(
            id = "feat_photo_mode",
            nameTr = "Fotoğraf & Tekrar Modu",
            nameEn = "Photo & Replay Mode",
            descTr = "Oyuncuların ekran görüntüsü paylaşmasıyla organik Hype üretir.",
            descEn = "Generates organic Hype through shareable moments.",
            cost = 6_000L,
            extraWeeks = 0,
            gameplayBonus = 6,
            graphicsBonus = 18,
            soundBonus = 0,
            techBonus = 8,
            hypeBonus = 7,
            minYear = 1985,
            accentHex = 0xFF4DD0E1
        ),
        GameFeaturePack(
            id = "feat_voice_acting",
            nameTr = "Tam Seslendirme",
            nameEn = "Full Voice Acting",
            descTr = "Profesyonel seslendirme kadrosuyla Ses puanını zirveye taşır.",
            descEn = "Studio voice cast dramatically raises Sound scores.",
            cost = 11_000L,
            extraWeeks = 1,
            gameplayBonus = 8,
            graphicsBonus = 0,
            soundBonus = 26,
            techBonus = 0,
            hypeBonus = 9,
            minYear = 1985,
            accentHex = 0xFF43D17A
        ),
        GameFeaturePack(
            id = "feat_multiplayer",
            nameTr = "Çok Oyunculu Mod",
            nameEn = "Multiplayer Mode",
            descTr = "Co-op ve rekabetçi ağ altyapısıyla yüksek Teknik ve Hype sağlar.",
            descEn = "Co-op & versus networking for huge Tech and Hype gains.",
            cost = 14_000L,
            extraWeeks = 1,
            gameplayBonus = 18,
            graphicsBonus = 0,
            soundBonus = 0,
            techBonus = 24,
            hypeBonus = 12,
            minYear = 1985,
            accentHex = 0xFF00E5FF
        ),
        GameFeaturePack(
            id = "feat_mod_support",
            nameTr = "Mod & Atölye Desteği",
            nameEn = "Mod & Workshop Support",
            descTr = "Topluluk modlarıyla uzun ömürlü satış ve yüksek Teknik puanı.",
            descEn = "Community modding tools boost longevity and Tech rating.",
            cost = 9_500L,
            extraWeeks = 1,
            gameplayBonus = 14,
            graphicsBonus = 4,
            soundBonus = 0,
            techBonus = 20,
            hypeBonus = 9,
            minYear = 1986,
            accentHex = 0xFFFFB74D
        ),
        GameFeaturePack(
            id = "feat_open_world",
            nameTr = "Açık Dünya Haritası",
            nameEn = "Open World Sandbox",
            descTr = "Devasa keşif alanı ile Oynanış, Grafik ve Teknik puanlarını katlar.",
            descEn = "Expansive seamless world boosting Gameplay, Graphics, and Tech.",
            cost = 18_500L,
            extraWeeks = 2,
            gameplayBonus = 26,
            graphicsBonus = 18,
            soundBonus = 6,
            techBonus = 14,
            hypeBonus = 14,
            minYear = 1986,
            accentHex = 0xFFE57373
        )
    )

    fun featurePackById(id: String): GameFeaturePack? = gameFeaturePacks.firstOrNull { it.id == id }
}
