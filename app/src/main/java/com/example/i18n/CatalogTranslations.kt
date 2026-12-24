package com.example.i18n

import com.example.data.JsonContentRepository
import com.example.model.*

/**
 * Translates all Game Dev Tycoon-style domain items (genres, topics, rooms, roles,
 * research tree, perks, campaigns, training, trends, and review quotes) cleanly
 * with full Turkish primary support and multi-language fallbacks.
 */
object CatalogTranslations {

    fun tabLabel(tab: MainTab, s: AppStrings): String = when (tab) {
        MainTab.STUDIO -> s.navStudio
        MainTab.PROJECTS -> s.navGames
        MainTab.TEAM -> s.navTeam
        MainTab.TECH -> s.navTech
        MainTab.MARKET -> s.navMarket
    }

    fun tierName(tier: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (tier) {
            1 -> "Sıcak Garaj"
            2 -> "Bağımsız Stüdyo"
            3 -> "Piksel Kampüsü"
            else -> "Forge Kulesi"
        }
        AppLanguage.DE -> when (tier) {
            1 -> "Gemütliche Garage"
            2 -> "Indie-Loft"
            3 -> "Pixel-Campus"
            else -> "Forge-Turm"
        }
        AppLanguage.ES -> when (tier) {
            1 -> "Garaje Acogedor"
            2 -> "Estudio Indie"
            3 -> "Campus Pixel"
            else -> "Torre Forge"
        }
        AppLanguage.FR -> when (tier) {
            1 -> "Garage Cosy"
            2 -> "Loft Indé"
            3 -> "Campus Pixel"
            else -> "Tour Forge"
        }
        AppLanguage.EN -> when (tier) {
            1 -> "Cozy Garage"
            2 -> "Indie Loft"
            3 -> "Pixel Campus"
            else -> "Forge Tower"
        }
    }

    fun specialtyTitle(spec: FounderSpecialty, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (spec) {
            FounderSpecialty.CODE_WIZARD -> "Kod Büyücüsü"
            FounderSpecialty.MASTER_DESIGNER -> "Oyun Mimarı"
            FounderSpecialty.PIXEL_ARTISAN -> "Piksel Sanatçısı"
            FounderSpecialty.BUSINESS_MOGUL -> "Stüdyo Patronu"
        }
        else -> spec.title
    }

    fun specialtyDesc(spec: FounderSpecialty, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (spec) {
            FounderSpecialty.CODE_WIZARD -> "+18 Kodlama, daha hızlı motorlar ve daha az hata"
            FounderSpecialty.MASTER_DESIGNER -> "+18 Tasarım, daha yüksek eleştirmen sinerjisi"
            FounderSpecialty.PIXEL_ARTISAN -> "+18 Sanat ve Ses, güçlü görsel kalite ve hype"
            FounderSpecialty.BUSINESS_MOGUL -> "+$35k ek başlangıç sermayesi ve +150 hayran"
        }
        else -> spec.description
    }

    fun genreLabel(genre: GameGenre, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (genre) {
            GameGenre.ACTION -> "Aksiyon"
            GameGenre.RPG -> "RYO (RPG)"
            GameGenre.STRATEGY -> "Strateji"
            GameGenre.SIMULATION -> "Simülasyon"
            GameGenre.ADVENTURE -> "Macera"
            GameGenre.PUZZLE -> "Bulmaca"
            GameGenre.RACING -> "Yarış"
            GameGenre.PLATFORMER -> "Platform"
            GameGenre.TABLETOP -> "Masa / Okey 101"
            GameGenre.HYPER_CASUAL -> "Hiper-Gündelik"
            GameGenre.ESPORTS -> "E-Spor / Rekabetçi"
            GameGenre.HORROR -> "Korku / Gerilim"
            GameGenre.OPEN_WORLD_RP -> "Açık Dünya RP"
        }
        AppLanguage.DE -> when (genre) {
            GameGenre.ACTION -> "Action"
            GameGenre.RPG -> "Rollenspiel"
            GameGenre.STRATEGY -> "Strategie"
            GameGenre.SIMULATION -> "Simulation"
            GameGenre.ADVENTURE -> "Abenteuer"
            GameGenre.PUZZLE -> "Puzzle"
            GameGenre.RACING -> "Rennspiel"
            GameGenre.PLATFORMER -> "Jump'n'Run"
            GameGenre.TABLETOP -> "Brett & Karten"
            GameGenre.HYPER_CASUAL -> "Hyper-Casual"
            GameGenre.ESPORTS -> "E-Sport"
            GameGenre.HORROR -> "Horror"
            GameGenre.OPEN_WORLD_RP -> "Open-World-RP"
        }
        AppLanguage.ES -> when (genre) {
            GameGenre.ACTION -> "Acción"
            GameGenre.RPG -> "RPG"
            GameGenre.STRATEGY -> "Estrategia"
            GameGenre.SIMULATION -> "Simulación"
            GameGenre.ADVENTURE -> "Aventura"
            GameGenre.PUZZLE -> "Puzle"
            GameGenre.RACING -> "Carreras"
            GameGenre.PLATFORMER -> "Plataformas"
            GameGenre.TABLETOP -> "Mesa / Cartas"
            GameGenre.HYPER_CASUAL -> "Hiper-Casual"
            GameGenre.ESPORTS -> "E-Sports"
            GameGenre.HORROR -> "Terror"
            GameGenre.OPEN_WORLD_RP -> "Mundo Abierto RP"
        }
        AppLanguage.FR -> when (genre) {
            GameGenre.ACTION -> "Action"
            GameGenre.RPG -> "RPG"
            GameGenre.STRATEGY -> "Stratégie"
            GameGenre.SIMULATION -> "Simulation"
            GameGenre.ADVENTURE -> "Aventure"
            GameGenre.PUZZLE -> "Réflexion"
            GameGenre.RACING -> "Course"
            GameGenre.PLATFORMER -> "Plateforme"
            GameGenre.TABLETOP -> "Jeux de Table"
            GameGenre.HYPER_CASUAL -> "Hyper-Casual"
            GameGenre.ESPORTS -> "E-Sport"
            GameGenre.HORROR -> "Horreur"
            GameGenre.OPEN_WORLD_RP -> "Monde Ouvert RP"
        }
        AppLanguage.EN -> genre.label
    }

    fun topicLabel(topic: String, lang: AppLanguage): String {
        val cultural = JsonContentRepository.culturalTopicByKey(topic)
        if (cultural != null) {
            return if (lang == AppLanguage.TR) cultural.nameTr else cultural.nameEn
        }
        return when (lang) {
            AppLanguage.TR -> when (topic) {
                "Fantasy" -> "Fantastik"
                "Space" -> "Uzay"
                "Cyberpunk" -> "Siberpunk"
                "Medieval" -> "Orta Çağ"
                "Cozy Farm" -> "Çiftlik"
                "Zombies" -> "Zombiler"
                "Racing" -> "Motor Sporları"
                "Esports" -> "E-Spor"
                "Pirates" -> "Korsanlar"
                "Mystery" -> "Gizem"
                "Mecha" -> "Meka Robot"
                "Music" -> "Müzik"
                "Dungeon" -> "Zindan"
                "Sci-Fi" -> "Bilim Kurgu"
                "City Builder" -> "Şehir Kurma"
                "Martial Arts" -> "Dövüş Sanatları"
                "Sports" -> "Spor"
                "Horror" -> "Korku"
                "Detective" -> "Dedektif"
                "Time Travel" -> "Zaman Yolculuğu"
                else -> topic
            }
            else -> topic
        }
    }

    fun audienceLabel(audience: TargetAudience, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (audience) {
            TargetAudience.KIDS -> "Çocuklar"
            TargetAudience.EVERYONE -> "Herkes"
            TargetAudience.TEENS -> "Gençler"
            TargetAudience.MATURE -> "Yetişkin"
        }
        AppLanguage.DE -> when (audience) {
            TargetAudience.KIDS -> "Kinder"
            TargetAudience.EVERYONE -> "Alle"
            TargetAudience.TEENS -> "Jugend"
            TargetAudience.MATURE -> "Erwachsene"
        }
        AppLanguage.ES -> when (audience) {
            TargetAudience.KIDS -> "Niños"
            TargetAudience.EVERYONE -> "Todos"
            TargetAudience.TEENS -> "Jóvenes"
            TargetAudience.MATURE -> "Adultos"
        }
        AppLanguage.FR -> when (audience) {
            TargetAudience.KIDS -> "Enfants"
            TargetAudience.EVERYONE -> "Tous"
            TargetAudience.TEENS -> "Ados"
            TargetAudience.MATURE -> "Adultes"
        }
        AppLanguage.EN -> audience.label
    }

    fun sizeLabel(size: GameSize, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (size) {
            GameSize.INDIE -> "Bağımsız"
            GameSize.STANDARD -> "Orta Ölçek"
            GameSize.DOUBLE_A -> "Büyük (AA)"
            GameSize.TRIPLE_A -> "Dev (AAA)"
        }
        else -> size.label
    }

    fun synergyLabel(rating: SynergyRating, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (rating) {
            SynergyRating.GREAT -> "Harika Kombinasyon!"
            SynergyRating.GOOD -> "Güçlü Uyum"
            SynergyRating.NEUTRAL -> "Dengeli"
            SynergyRating.POOR -> "Zayıf Uyum"
        }
        AppLanguage.DE -> when (rating) {
            SynergyRating.GREAT -> "Traum-Kombo!"
            SynergyRating.GOOD -> "Starkes Duo"
            SynergyRating.NEUTRAL -> "Ausgewogen"
            SynergyRating.POOR -> "Unpassend"
        }
        AppLanguage.ES -> when (rating) {
            SynergyRating.GREAT -> "¡Combo Soñado!"
            SynergyRating.GOOD -> "Buena Combinación"
            SynergyRating.NEUTRAL -> "Equilibrado"
            SynergyRating.POOR -> "Mala Mezcla"
        }
        AppLanguage.FR -> when (rating) {
            SynergyRating.GREAT -> "Combo de Rêve !"
            SynergyRating.GOOD -> "Bon Duo"
            SynergyRating.NEUTRAL -> "Équilibré"
            SynergyRating.POOR -> "Peu Adapté"
        }
        AppLanguage.EN -> rating.label
    }

    fun phaseLabel(phase: GamePhase, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (phase) {
            GamePhase.PHASE_1 -> "Aşama 1: Motor & Temel"
            GamePhase.PHASE_2 -> "Aşama 2: Bölüm & Yapay Zeka"
            GamePhase.PHASE_3 -> "Aşama 3: Grafik & Ses"
            GamePhase.POLISH -> "Test & Hata Ayıklama"
        }
        else -> phase.label
    }

    fun roomName(type: RoomType, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (type) {
            RoomType.DEV_FLOOR -> "Ana Geliştirme Salonu"
            RoomType.QA_LAB -> "QA & Hata Test Lab."
            RoomType.AUDIO_BOOTH -> "Ses & Müzik Stüdyosu"
            RoomType.ENGINE_LAB -> "Ar-Ge & Motor Lab."
            RoomType.MARKETING_WING -> "Pazarlama & PR Kanadı"
            RoomType.HARDWARE_FAB -> "Donanım Üretim Lab."
        }
        else -> type.displayName
    }

    fun roomShortName(type: RoomType, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (type) {
            RoomType.DEV_FLOOR -> "Geliştirme"
            RoomType.QA_LAB -> "QA Test"
            RoomType.AUDIO_BOOTH -> "Ses Lab"
            RoomType.ENGINE_LAB -> "Ar-Ge Lab"
            RoomType.MARKETING_WING -> "PR Kanadı"
            RoomType.HARDWARE_FAB -> "Konsol Lab"
        }
        else -> type.shortName
    }

    fun roomDesc(type: RoomType, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (type) {
            RoomType.DEV_FLOOR -> "Programcılar, tasarımcılar ve piksel sanatçıları için ana çalışma masaları."
            RoomType.QA_LAB -> "Geliştirme sırasında hataları otomatik yakalar ve cilalama aşamasını hızlandırır."
            RoomType.AUDIO_BOOTH -> "Oyun müziklerini güçlendirir ve ses ödüllerinde ekstra bonus sağlar."
            RoomType.ENGINE_LAB -> "Haftalık Araştırma Puanı (AP) üretir ve özel oyun motoru üretimini açar."
            RoomType.MARKETING_WING -> "Hype kampanyalarını, fuar stantlarını ve hayran sadakatini güçlendirir."
            RoomType.HARDWARE_FAB -> "Kendi ev ve el oyun konsollarınızı tasarlayıp üretmenizi sağlar."
        }
        else -> type.description
    }

    fun roleLabel(role: StaffRole, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (role) {
            StaffRole.CODER -> "Baş Programcı"
            StaffRole.DESIGNER -> "Oyun Tasarımcısı"
            StaffRole.ARTIST -> "Piksel Sanatçısı"
            StaffRole.COMPOSER -> "Ses Bestecisi"
            StaffRole.QA_TESTER -> "QA Test Uzmanı"
            StaffRole.PR_MANAGER -> "PR Stratejisti"
            StaffRole.HARDWARE_ENG -> "Donanım Mimarı"
        }
        else -> role.label
    }

    fun branchLabel(branch: ResearchBranch, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (branch) {
            ResearchBranch.GRAPHICS -> "Grafik Teknolojileri"
            ResearchBranch.AUDIO -> "Ses ve Müzik"
            ResearchBranch.GAMEPLAY -> "Oynanış & Yapay Zeka"
            ResearchBranch.HARDWARE -> "Donanım & Stüdyo"
        }
        else -> branch.label
    }

    fun formFactorLabel(ff: ConsoleFormFactor, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (ff) {
            ConsoleFormFactor.HOME_CONSOLE -> "Ev Konsolu"
            ConsoleFormFactor.HANDHELD -> "El Konsolu"
        }
        else -> ff.label
    }

    fun mediaFormatLabel(format: ConsoleMediaFormat, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (format) {
            ConsoleMediaFormat.CARTRIDGE -> "Retro Kartuş"
            ConsoleMediaFormat.OPTICAL_CD -> "Optik Disk (CD)"
            ConsoleMediaFormat.FLASH_CARD -> "Flash Oyun Kartı"
        }
        else -> format.label
    }

    fun decorThemeLabel(theme: StudioDecorTheme, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (theme) {
            StudioDecorTheme.WARM_WOOD -> "Sıcak Ceviz Ahşap"
            StudioDecorTheme.RETRO_ARCADE -> "Neon Atari Salonu"
            StudioDecorTheme.COZY_LOFT -> "Tuğla & Keten Loft"
            StudioDecorTheme.CYBER_LAB -> "Fütüristik Tekno Lab"
        }
        else -> theme.label
    }

    fun furnitureLabel(type: FurnitureType, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (type) {
            FurnitureType.DEV_DESK -> "Geliştirici Masası"
            FurnitureType.PLANT -> "Saksı Palmiye"
            FurnitureType.COFFEE_BAR -> "Espresso Köşesi"
            FurnitureType.ARCADE_CAB -> "Atari Kabini"
            FurnitureType.TROPHY_SHELF -> "Ödül Vitrin Rafı"
            FurnitureType.SERVER_RACK -> "Ar-Ge Sunucu Kabini"
            FurnitureType.BOOKSHELF -> "Tasarım Kitaplığı"
            FurnitureType.LAMP_COZY -> "Sıcak Yer Lambası"
        }
        else -> type.label
    }

    fun furnitureBonusSummary(type: FurnitureType, lang: AppLanguage): String {
        val parts = mutableListOf<String>()
        if (type.deskBonus > 0) parts += if (lang == AppLanguage.TR) "+${type.deskBonus} Masa" else "+${type.deskBonus} Desk"
        if (type.moraleBonus > 0) parts += if (lang == AppLanguage.TR) "+${type.moraleBonus} Moral" else "+${type.moraleBonus} Morale"
        if (type.qualityBonus > 0) parts += if (lang == AppLanguage.TR) "+${type.qualityBonus} Kalite" else "+${type.qualityBonus} Quality"
        if (type.rpWeeklyBonus > 0) parts += if (lang == AppLanguage.TR) "+${type.rpWeeklyBonus} AP/hf" else "+${type.rpWeeklyBonus} RP/wk"
        return parts.joinToString(" • ")
    }

    fun marketingChannelLabel(channel: MarketingChannel, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (channel) {
            MarketingChannel.EXPO -> "Fuar Katılımı"
            MarketingChannel.TV_AD -> "TV Reklamı"
            MarketingChannel.VIRAL_WEB -> "İnternet Viral"
            MarketingChannel.PRESS_DEMO -> "Basın & Demo"
        }
        else -> channel.label
    }

    fun orbLabel(kind: OrbKind, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (kind) {
            OrbKind.DESIGN -> "+TAS"
            OrbKind.TECH -> "+KOD"
            OrbKind.ART -> "+SAN"
            OrbKind.SOUND -> "+SES"
            OrbKind.RESEARCH -> "+AP"
            OrbKind.BUG -> "HATA!"
            OrbKind.QA_FIX -> "DÜZELT"
        }
        else -> kind.label
    }

    fun researchName(node: ResearchNodeDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (node.id) {
            "res_8bit_sprites" -> "8-Bit Sprite & Karo Motoru"
            "res_16bit_parallax" -> "16-Bit Paralaks Katmanları"
            "res_mode7_scaling" -> "Yarı-3B Mode-7 Ölçekleme"
            "res_3d_polygons" -> "Donanımsal 3B Poligonlar"
            "res_hd_shaders" -> "Programlanabilir Piksel Shader"
            "res_chiptune_4ch" -> "4 Kanallı Chiptune Ses"
            "res_fm_synth" -> "16-Bit FM Sentezleyici"
            "res_cd_audio" -> "CD Kalitesi Orkestral Müzik"
            "res_spatial_audio" -> "3B Uzamsal Çevresel Ses"
            "res_battery_save" -> "Pilli Kayıt Hafızası (SRAM)"
            "res_branch_story" -> "Dallanan Diyalog Ağaçları"
            "res_tactical_ai" -> "Uyarlanabilir Düşman YZ"
            "res_online_coop" -> "Çevrimiçi Co-Op Ağ Kodu"
            "res_open_world" -> "Kesintisiz Açık Dünya"
            "res_custom_engines" -> "Modüler Motor Mimarisi"
            "res_dev_kits" -> "Otomatik QA Test Hattı"
            "res_silicon_proto" -> "Özel Konsol Silikonu"
            "res_nextgen_soc" -> "Yeni Nesil Özel APU Çip"
            else -> node.name
        }
        else -> node.name
    }

    fun researchDesc(node: ResearchNodeDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (node.id) {
            "res_8bit_sprites" -> "Keskin 8-bit kayan zeminler ve renk paletleri."
            "res_16bit_parallax" -> "Çok katmanlı derinlik hissi ve zengin 16-bit renkler."
            "res_mode7_scaling" -> "Yarış ve dünya haritaları için dönen/büyüyen zeminler."
            "res_3d_polygons" -> "Gerçek zamanlı kaplamalı 3B modeller ve ışıklandırma."
            "res_hd_shaders" -> "Gelişmiş ışık yansımaları, parıltı ve su efektleri."
            "res_chiptune_4ch" -> "Akılda kalıcı retro melodi ve efekt kanalları."
            "res_fm_synth" -> "Güçlü 16-bit perküsyon ve katmanlı enstrüman sesleri."
            "res_cd_audio" -> "Dinamik orkestral oyun müzikleri ve seslendirmeler."
            "res_spatial_audio" -> "Oynanışa canlı tepki veren uyarlanabilir müzik."
            "res_battery_save" -> "Uzun RPG ve macera oyunları için kalıcı kayıt slotları."
            "res_branch_story" -> "Oyuncu seçimleri ve çoklu sonlarla yüksek puanlar."
            "res_tactical_ai" -> "Akıllı kuşatma taktikleri ve dinamik zorluk."
            "res_online_coop" -> "Çok oyunculu eşleştirme uzun dönem satışları ikiye katlar."
            "res_open_world" -> "Dinamik hava durumu ve keşif dolu devasa açık dünyalar."
            "res_custom_engines" -> "Kendi özel oyun motorlarını geliştirip lisanslamanı sağlar."
            "res_dev_kits" -> "Tüm oyun projelerinde hata oluşumunu %25 azaltır."
            "res_silicon_proto" -> "Kendi Ev ve El Konsollarını üretme yeteneğini açar."
            "res_nextgen_soc" -> "Özel konsol donanım puanını artırır ve birim maliyeti düşürür."
            else -> node.description
        }
        else -> node.description
    }

    fun perkName(perk: RoomPerkDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (perk.id) {
            "perk_espresso" -> "Bakır Espresso Barı"
            "perk_arcade" -> "16-Bit Atari Kabini"
            "perk_ergo" -> "Çift CRT İş İstasyonları"
            "perk_bugboard" -> "Piksel Hata Takip Panosu"
            "perk_autotest" -> "Otomatik Test İstasyonları"
            "perk_acoustic" -> "Ceviz Akustik Paneller"
            "perk_synthwall" -> "Analog Sentezleyici Rafı"
            "perk_whiteboard" -> "Mimari Kara Tahta"
            "perk_serverrack" -> "Derleme Sunucu Kabini"
            "perk_photo" -> "Kutu Sanatı Işık Stüdyosu"
            "perk_community" -> "Hayran Kulübü Masası"
            "perk_oscillo" -> "Hassas Osiloskop"
            "perk_cleanroom" -> "Mikroçip Temiz Odası"
            else -> perk.name
        }
        else -> perk.name
    }

    fun perkDesc(perk: RoomPerkDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (perk.id) {
            "perk_espresso" -> "+12 ekip enerji yenilenmesi ve sıcak moral ortamı."
            "perk_arcade" -> "+6 Tasarım kalitesi ve keyifli mola anları."
            "perk_ergo" -> "Tüm projelerde +10 Kodlama ve teknik hız."
            "perk_bugboard" -> "Geliştirme sırasında oluşan hataları %20 azaltır."
            "perk_autotest" -> "-%30 hata oranı ve daha hızlı QA cilalaması."
            "perk_acoustic" -> "Her oyun çıkışında +10 Ses kalitesi."
            "perk_synthwall" -> "+16 Ses kalitesi ve haftalık +3 AP."
            "perk_whiteboard" -> "Haftalık +4 Araştırma Puanı (AP)."
            "perk_serverrack" -> "Haftalık +8 AP ve +8 Motor Teknik kalitesi."
            "perk_photo" -> "+8 çıkış hype'ı ve daha güçlü fragman etkisi."
            "perk_community" -> "+10 Hayran Sadakati ve organik hype artışı."
            "perk_oscillo" -> "Haftalık +8 AP ve daha sağlam konsol prototipleri."
            "perk_cleanroom" -> "Özel konsol birim üretim maliyetini %15 düşürür."
            else -> perk.description
        }
        else -> perk.description
    }

    fun campaignName(c: MarketingCampaignDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (c.id) {
            "mkt_zine" -> "Oyun Dergisi Ön İnceleme"
            "mkt_demo" -> "Oynanabilir Demo Kartuşu"
            "mkt_expo_local" -> "Yerel Oyun Fuarı Standı"
            "mkt_expo_global" -> "Uluslararası Oyun Fuarı Sahnesi"
            "mkt_tv_regional" -> "Bölgesel TV Tanıtım Spotu"
            "mkt_tv" -> "Prime-Time TV Reklamı"
            "mkt_viral_meme" -> "İnternet Viral Klip & Forum Dalgası"
            "mkt_stream" -> "Yayıncı & İnfluencer Canlı Yayını"
            "mkt_global" -> "Küresel Viral & Lansman Turu"
            else -> c.name
        }
        else -> c.name
    }

    fun campaignDesc(c: MarketingCampaignDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (c.id) {
            "mkt_zine" -> "OyunByte dergisinde tam sayfa piksel ekran görüntüleri ve röportaj."
            "mkt_demo" -> "Yerel oyun dükkanlarına oynanabilir demo stantları gönder."
            "mkt_expo_local" -> "Fuar alanında oynanabilir kabinler kur, oyuncularla buluş ve sadakat kazan."
            "mkt_expo_global" -> "Dev fuar sahnesinde canlı fragman gösterimi ve sahne demosu düzenle."
            "mkt_tv_regional" -> "Gençlik ve çizgi film kuşaklarında akılda kalıcı TV reklamı yayınla."
            "mkt_tv" -> "Akşam prime-time kuşağında yüksek enerjili 30 saniyelik TV reklamı."
            "mkt_viral_meme" -> "Oynanış klipleri, gizemli teaserlar ve topluluk yarışmalarıyla internette viral ol."
            "mkt_stream" -> "Popüler yayıncılara erken erişim kodu verip canlı yayın fırtınası başlat."
            "mkt_global" -> "Billboardlar, gece yarısı lansmanları ve küresel internet viral kampanyası."
            else -> c.description
        }
        else -> c.description
    }

    fun courseName(c: TrainingCourseDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (c.id) {
            "trn_code" -> "Temiz Kod Kampı"
            "trn_design" -> "Oyun Tasarımı Ustalığı"
            "trn_pixel" -> "16-Bit Piksel & Ses Atölyesi"
            "trn_speed" -> "Çevik Üretim Akışı"
            "trn_retreat" -> "Orman Kulübesi Tatili"
            else -> c.name
        }
        else -> c.name
    }

    fun courseDesc(c: TrainingCourseDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (c.id) {
            "trn_code" -> "Kodlama +8 ve Hız +4 artırır."
            "trn_design" -> "Tasarım +9 ve Sanat/Ses +3 artırır."
            "trn_pixel" -> "Sanat & Ses yeteneğini +10 artırır."
            "trn_speed" -> "Hız +8 artırır ve +25 Enerji yeniler."
            "trn_retreat" -> "Enerjiyi %100 doldurur ve tüm yeteneklere +3 ekler."
            else -> c.description
        }
        else -> c.description
    }

    fun trendTitle(tr: MarketTrend, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (tr.id) {
            "tr_rpg" -> "RPG Altın Çağı!"
            "tr_action" -> "Arcade Aksiyon Fırtınası!"
            "tr_cozy" -> "Huzurlu Simülasyon Dalgası!"
            "tr_scifi" -> "Siber ve Uzay Patlaması!"
            "tr_platform" -> "Maskot Platform Çılgınlığı!"
            "tr_racing" -> "Turbo Yarış Heyecanı!"
            "tr_mystery" -> "Dedektif & Gizem Modası!"
            else -> tr.title
        }
        else -> tr.title
    }

    fun trendDesc(tr: MarketTrend, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (tr.id) {
            "tr_rpg" -> "Oyuncular epik Fantastik & RYO oyunlarına akın ediyor (+%35 satış)."
            "tr_action" -> "Yüksek tempolu Aksiyon oyunları raflarda yok satıyor (+%30 satış)."
            "tr_cozy" -> "Çiftlik ve şehir kurma simülasyonları zirvede (+%35 satış)."
            "tr_scifi" -> "Bilim Kurgu ve Uzay stratejileri büyük ilgi görüyor (+%30 satış)."
            "tr_platform" -> "Renkli 16-bit Platform oyunları en çok istenen hediye (+%32 satış)."
            "tr_racing" -> "Yüksek hızlı Yarış oyunları salon rekorları kırıyor (+%30 satış)."
            "tr_mystery" -> "Zeki Macera ve Gizem hikayeleri kulaktan kulağa yayılıyor (+%28 satış)."
            else -> tr.description
        }
        else -> tr.description
    }

    fun reviewQuote(
        score: Int,
        title: String,
        synergy: SynergyRating,
        lang: AppLanguage,
        outletIndex: Int = 0
    ): String {
        val synText = synergyLabel(synergy, lang).lowercase()
        return when (lang) {
            AppLanguage.TR -> when {
                score >= 9 -> when (outletIndex % 4) {
                    0 -> "Anında klasikleşen bir 16-bit başyapıt! $title stüdyo çıtasını göklere çıkardı."
                    1 -> "Odak ayarları ve oynanış döngüsü kusursuz! $synText her sahnede parlıyor."
                    2 -> "Piksel sanat, ses ve akıcılık tek kelimeyle büyüleyici — yılın en güçlü adayı!"
                    else -> "Sabaha kadar başından kalkamadık. $title kesinlikle koleksiyonluk bir efsane!"
                }
                score >= 8 -> when (outletIndex % 4) {
                    0 -> "Harika işçilik ve bağımlılık yapan oynanış — $synText çok iyi işlenmiş."
                    1 -> "Stüdyo ne yaptığını biliyor! $title türün sevenlerini fazlasıyla mutlu edecek."
                    2 -> "Temiz teknik kalite, keyifli müzikler ve güçlü tempo. Kesinlikle öneriyoruz."
                    else -> "Küçük pürüzlere rağmen yılın en keyifli ve özenli yapımlarından biri."
                }
                score >= 7 -> when (outletIndex % 4) {
                    0 -> "Türün hayranlarının keyifle oynayacağı sağlam ve eğlenceli bir yapım."
                    1 -> "İyi bir temel kurulmuş; aşama odaklarını biraz daha keskinleştirseniz başyapıt olurdu."
                    2 -> "$title akıcı bir deneyim sunuyor ancak teknik derinlik biraz daha artırılabilir."
                    else -> "Fiyatını hak eden, sıcak ve tekrar oynanabilirliği yüksek bir kartuş."
                }
                score >= 5 -> when (outletIndex % 4) {
                    0 -> "$title güzel fikirlere sahip ama aşama dengeleri ve pürüzler puanı aşağı çekiyor."
                    1 -> "Potansiyel var ancak tür-tema uyumu ve slider odağı tam oturmamış."
                    2 -> "Ortalama bir deneyim; daha güçlü motor ve QA cilasıyla çok daha iyi olabilirdi."
                    else -> "Sıkı hayranlar şans verebilir ama genel oyuncu kitlesi için biraz eksik kalıyor."
                }
                else -> when (outletIndex % 4) {
                    0 -> "Daha fazla QA cilası şarttı — kalan hatalar oynanışı ciddi biçimde baltalıyor."
                    1 -> "Tür-tema kombinasyonu ve odak ayarları maalesef birbiriyle uyumsuz kalmış."
                    2 -> "Teknik sorunlar ve dağınık tempo yüzünden $title beklentilerin altında kaldı."
                    else -> "Aceleye getirilmiş bir çıkış. Bir sonraki projede hataları sıfırlamadan yayınlamayın."
                }
            }
            else -> when {
                score >= 9 -> when (outletIndex % 4) {
                    0 -> "An instant 16-bit masterpiece! $title sets a new benchmark for the genre."
                    1 -> "Spot-on focus sliders and addictive loop—$synText shines in every level."
                    2 -> "Gorgeous pixel craft, crisp audio, and razor-sharp polish. Award contender!"
                    else -> "We couldn't put the controller down. $title is pure retro perfection."
                }
                score >= 8 -> when (outletIndex % 4) {
                    0 -> "Brilliant craft and rewarding mechanics—$synText really clicks."
                    1 -> "Confident direction! $title delivers a memorable ride for fans."
                    2 -> "Clean technical execution, catchy tunes, and great pacing throughout."
                    else -> "A standout release that easily earns a spot on every shelf."
                }
                score >= 7 -> when (outletIndex % 4) {
                    0 -> "A solid, charming release that fans of the genre will happily replay."
                    1 -> "Strong fundamentals—sharper phase sliders could push this into classic territory."
                    2 -> "$title plays smoothly, though a bit more polish would elevate it further."
                    else -> "An enjoyable cartridge with good ideas and steady production value."
                }
                score >= 5 -> when (outletIndex % 4) {
                    0 -> "Fun ideas in $title, though uneven focus allocation holds it back."
                    1 -> "Shows promise, but the genre-topic fit and pacing feel slightly off."
                    2 -> "Decent effort, yet stronger tech and QA polish were needed."
                    else -> "Worth a look for genre diehards, though rough edges stand out."
                }
                else -> when (outletIndex % 4) {
                    0 -> "Needed much more QA polish—unfixed bugs severely hurt the experience."
                    1 -> "Awkward genre-topic combo and misaligned sliders drag the whole game down."
                    2 -> "Technical hiccups and shaky pacing leave $title far below expectations."
                    else -> "Feels rushed to stores. Squash those bugs before shipping next time."
                }
            }
        }
    }

    fun skillBranchLabel(branch: SkillBranch, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (branch) {
            SkillBranch.ENGINEERING -> "Mühendislik & Kod"
            SkillBranch.DESIGN_CRAFT -> "Tasarım & Sistemler"
            SkillBranch.ART_LEADERSHIP -> "Sanat, Ses & Liderlik"
        }
        else -> branch.label
    }

    fun skillName(node: StaffSkillNodeDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (node.id) {
            "sk_eng_1" -> "Temiz Assembly Kodu"
            "sk_eng_2" -> "Bellek Optimizasyonu"
            "sk_eng_3" -> "Sıfır Hata Motor Gurusu"
            "sk_des_1" -> "Temel Oynanış Döngüsü"
            "sk_des_2" -> "Dallanan Hikaye Mimarisi"
            "sk_des_3" -> "Vizyoner Oyun Direktörü"
            "sk_art_1" -> "16-Bit Palet Ustalığı"
            "sk_art_2" -> "Chiptune Melodi Uyumu"
            "sk_art_3" -> "Stüdyo Mentorluk Aurası"
            else -> node.name
        }
        else -> node.name
    }

    fun skillDesc(node: StaffSkillNodeDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (node.id) {
            "sk_eng_1" -> "+6 Kodlama ve -%6 hata oluşumu."
            "sk_eng_2" -> "+8 Kodlama, +4 Hız ve haftalık +1 AP."
            "sk_eng_3" -> "+10 Kodlama ve -%12 hata oluşumu."
            "sk_des_1" -> "+6 Tasarım ve +3 Hız."
            "sk_des_2" -> "+9 Tasarım ve +4 Sanat/Ses."
            "sk_des_3" -> "+10 Tasarım, +5 Kodlama ve haftalık +2 AP."
            "sk_art_1" -> "+7 Sanat & Ses yeteneği."
            "sk_art_2" -> "+9 Sanat/Ses ve +5 Hız."
            "sk_art_3" -> "+8 Sanat/Ses, +8 Hız ve haftalık +1 AP."
            else -> node.description
        }
        else -> node.description
    }

    fun certificateName(cert: StaffCertificateDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (cert.id) {
            "cert_code_architect" -> "16-Bit Kod Mimarı Sertifikası"
            "cert_lead_designer" -> "Baş Oyun Tasarımcısı Sertifikası"
            "cert_pixel_maestro" -> "Piksel Sanat Ustası Sertifikası"
            "cert_chiptune_virtuoso" -> "Chiptune Ses Virtüözü Sertifikası"
            "cert_qa_zero_bug" -> "Sıfır Hata QA Uzmanlığı"
            "cert_studio_fellow" -> "Üstün Stüdyo Liderlik Diploması"
            else -> cert.name
        }
        else -> cert.name
    }

    fun certificateDesc(cert: StaffCertificateDef, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (cert.id) {
            "cert_code_architect" -> "Düşük seviye motor optimizasyonu (+6 KOD, +2 HIZ, +0.12 kalite)."
            "cert_lead_designer" -> "Kusursuz tempo ve oynanış dengesi (+6 TAS, +2 SAN, +0.14 kalite)."
            "cert_pixel_maestro" -> "Usta 16-bit piksel sanat ve dünya tasarımı (+7 SAN, +0.12 kalite)."
            "cert_chiptune_virtuoso" -> "FM sentez ve oyun müziği yönetmenliği (+6 SAN, +3 HIZ, +0.12 kalite)."
            "cert_qa_zero_bug" -> "İleri hata yakalama ve cilalama uzmanlığı (+6 HIZ, +4 KOD, +0.10 kalite)."
            "cert_studio_fellow" -> "Tüm disiplinlerde üstün stüdyo diploması (+4 tüm yetenekler, +0.18 kalite)."
            else -> cert.description
        }
        else -> cert.description
    }

    fun prestigeRankName(rankIndex: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.TR -> when (rankIndex) {
            0 -> "Garaj Çaylağı"
            1 -> "Bağımsız Yıldız"
            2 -> "Altın Stüdyo"
            3 -> "Endüstri Devi"
            else -> "Efsanevi İmparatorluk"
        }
        AppLanguage.DE -> when (rankIndex) {
            0 -> "Garagen-Neuling"
            1 -> "Indie-Aufsteiger"
            2 -> "Goldenes Studio"
            3 -> "Branchenriese"
            else -> "Legendäres Imperium"
        }
        AppLanguage.ES -> when (rankIndex) {
            0 -> "Novato de Garaje"
            1 -> "Estrella Indie"
            2 -> "Estudio Dorado"
            3 -> "Gigante de la Industria"
            else -> "Imperio Legendario"
        }
        AppLanguage.FR -> when (rankIndex) {
            0 -> "Débutant de Garage"
            1 -> "Étoile Indé"
            2 -> "Studio Doré"
            3 -> "Géant du Secteur"
            else -> "Empire Légendaire"
        }
        AppLanguage.EN -> when (rankIndex) {
            0 -> "Garage Rookie"
            1 -> "Indie Rising Star"
            2 -> "Golden Studio"
            3 -> "Industry Titan"
            else -> "Legendary Empire"
        }
    }
}
