package com.example.model

object GameCatalogs {
    val heroes: List<HeroDefinition> = listOf(
        HeroDefinition(
            id = "vex",
            name = "VEX",
            rarity = Rarity.EPIC,
            role = HeroRole.SPEED_ASSAULT,
            atk = 85, spd = 100, def = 55, sup = 40,
            activeName = "OVERDRIVE",
            activeDescEn = "+45% movement speed surge for 5s",
            activeDescAr = "اندفاع سرعة +45% لمدة 5 ثوانٍ",
            passiveDescEn = "Faster sprint recovery",
            passiveDescAr = "استعادة أسرع للركض",
            cooldownSec = 18f,
            durationSec = 5f,
            primaryColorHex = 0xFF00E5FF,
            accentColorHex = 0xFF102035,
            visorColorHex = 0xFF00FFFF,
            voiceLine = "Overdrive engaged. Catch me if you can!",
            priceGold = 0
        ),
        HeroDefinition(
            id = "titan",
            name = "TITAN",
            rarity = Rarity.LEGENDARY,
            role = HeroRole.TANK_DEFENSE,
            atk = 65, spd = 35, def = 100, sup = 70,
            activeName = "IRON SHIELD",
            activeDescEn = "Deploys a 3D frontal energy barrier",
            activeDescAr = "ينشر درع طاقة ثلاثي الأبعاد",
            passiveDescEn = "15% incoming damage resistance",
            passiveDescAr = "مقاومة 15% من الضرر الوارد",
            cooldownSec = 22f,
            durationSec = 6f,
            primaryColorHex = 0xFFE67E22,
            accentColorHex = 0xFF33261E,
            visorColorHex = 0xFFFFB703,
            voiceLine = "Hold the line. Nothing breaks through!",
            priceGold = 4500
        ),
        HeroDefinition(
            id = "shadow",
            name = "SHADOW",
            rarity = Rarity.EPIC,
            role = HeroRole.STEALTH,
            atk = 80, spd = 90, def = 55, sup = 60,
            activeName = "GHOST MODE",
            activeDescEn = "Stealth camouflage for 5s",
            activeDescAr = "تمويه شبحي لمدة 5 ثوانٍ",
            passiveDescEn = "Silent footsteps",
            passiveDescAr = "خطوات صامتة",
            cooldownSec = 20f,
            durationSec = 5f,
            primaryColorHex = 0xFF7B2CBF,
            accentColorHex = 0xFF14111F,
            visorColorHex = 0xFFE0AAFF,
            voiceLine = "Now you see me... now you don't.",
            priceGold = 3500
        ),
        HeroDefinition(
            id = "nova",
            name = "NOVA",
            rarity = Rarity.LEGENDARY,
            role = HeroRole.MOBILITY,
            atk = 70, spd = 95, def = 60, sup = 85,
            activeName = "PHASE SHIFT",
            activeDescEn = "Instant short-range 3D teleport forward",
            activeDescAr = "انتقال فوري ثلاثي الأبعاد للأمام",
            passiveDescEn = "15% faster skill cooldowns",
            passiveDescAr = "تبريد أسرع للمهارات بنسبة 15%",
            cooldownSec = 14f,
            durationSec = 1.2f,
            primaryColorHex = 0xFFFF2A85,
            accentColorHex = 0xFF21132A,
            visorColorHex = 0xFF00F5D4,
            voiceLine = "Bending space. Moving to flank!",
            priceGold = 5000
        ),
        HeroDefinition(
            id = "medix",
            name = "MEDIX",
            rarity = Rarity.EPIC,
            role = HeroRole.SUPPORT_HEALING,
            atk = 50, spd = 65, def = 65, sup = 100,
            activeName = "HEALING FIELD",
            activeDescEn = "Projects a 3D healing aura restoring HP",
            activeDescAr = "هالة علاج ثلاثية الأبعاد تستعيد الصحة",
            passiveDescEn = "+30% faster Medkit healing",
            passiveDescAr = "علاج أسرع بنسبة 30%",
            cooldownSec = 20f,
            durationSec = 6f,
            primaryColorHex = 0xFF00E676,
            accentColorHex = 0xFF132D22,
            visorColorHex = 0xFFA7F3D0,
            voiceLine = "Stay close, healing field active!",
            priceGold = 3000
        ),
        HeroDefinition(
            id = "frost",
            name = "FROST",
            rarity = Rarity.LEGENDARY,
            role = HeroRole.DEFENSE_CONTROL,
            atk = 75, spd = 60, def = 90, sup = 75,
            activeName = "ICE WALL",
            activeDescEn = "Spawns solid 3D Ice/Gloo cover wall",
            activeDescAr = "ينشئ جدار جليد صلب للحماية",
            passiveDescEn = "Extra armor regeneration behind cover",
            passiveDescAr = "درع إضافي خلف الساتر",
            cooldownSec = 16f,
            durationSec = 10f,
            primaryColorHex = 0xFF38BDF8,
            accentColorHex = 0xFF0F2537,
            visorColorHex = 0xFFE0F2FE,
            voiceLine = "Frozen solid. Take cover!",
            priceGold = 4800
        ),
        HeroDefinition(
            id = "volt",
            name = "VOLT",
            rarity = Rarity.EPIC,
            role = HeroRole.ASSAULT,
            atk = 90, spd = 80, def = 55, sup = 50,
            activeName = "ELECTRO PULSE",
            activeDescEn = "Emits a 3D electric shockwave damaging foes",
            activeDescAr = "موجة صدمة كهربائية تضر الأعداء",
            passiveDescEn = "25% faster weapon reload",
            passiveDescAr = "إعادة تلقيم أسرع بنسبة 25%",
            cooldownSec = 18f,
            durationSec = 2f,
            primaryColorHex = 0xFFFACC15,
            accentColorHex = 0xFF1E202C,
            visorColorHex = 0xFF38BDF8,
            voiceLine = "High voltage! Feel the surge!",
            priceGold = 3800
        ),
        HeroDefinition(
            id = "phantom",
            name = "PHANTOM",
            rarity = Rarity.LEGENDARY,
            role = HeroRole.TACTICAL,
            atk = 80, spd = 85, def = 60, sup = 85,
            activeName = "MIRAGE",
            activeDescEn = "Deploys a 3D holographic running decoy",
            activeDescAr = "يطلق نسخة هولوجرامية تركض لتشتيت العدو",
            passiveDescEn = "Faster tactical recharge",
            passiveDescAr = "شحن تكتيكي أسرع",
            cooldownSec = 17f,
            durationSec = 6f,
            primaryColorHex = 0xFF818CF8,
            accentColorHex = 0xFF181936,
            visorColorHex = 0xFF22D3EE,
            voiceLine = "Which one is real? Decide fast!",
            priceGold = 5200
        ),
        HeroDefinition(
            id = "reaper",
            name = "REAPER",
            rarity = Rarity.MYTHIC,
            role = HeroRole.ASSAULT,
            atk = 100, spd = 85, def = 75, sup = 40,
            activeName = "DARK SURGE",
            activeDescEn = "Combat fury: +30% weapon damage & aura",
            activeDescAr = "غضب قتالي: +30% ضرر الأسلحة",
            passiveDescEn = "Speed burst on every elimination",
            passiveDescAr = "اندفاع سرعة عند كل إقصاء",
            cooldownSec = 24f,
            durationSec = 6f,
            primaryColorHex = 0xFFFF3355,
            accentColorHex = 0xFF140B10,
            visorColorHex = 0xFFFF0033,
            voiceLine = "The arena belongs to the Reaper!",
            priceGold = 8000
        ),
        HeroDefinition(
            id = "aurex",
            name = "AUREX",
            rarity = Rarity.MYTHIC,
            role = HeroRole.SUPPORT_DEFENSE,
            atk = 75, spd = 75, def = 100, sup = 100,
            activeName = "CELESTIAL AURA",
            activeDescEn = "Golden protective dome + shield regen",
            activeDescAr = "قبة حماية ذهبية مع تجديد الدرع",
            passiveDescEn = "Continuous passive shield regeneration",
            passiveDescAr = "تجديد تلقائي مستمر للدرع",
            cooldownSec = 25f,
            durationSec = 6f,
            primaryColorHex = 0xFFF5B82E,
            accentColorHex = 0xFF241D0F,
            visorColorHex = 0xFFFFFFFF,
            voiceLine = "Golden light protects the squad!",
            priceGold = 8500
        )
    )

    val weapons: List<WeaponDefinition> = listOf(
        WeaponDefinition(
            id = "ak47",
            name = "AK-47",
            category = WeaponCategory.AR,
            damage = 38,
            fireRateMs = 115L,
            range = 95f,
            magSize = 30,
            reloadSec = 2.0f,
            accuracy = 0.80f,
            recoil = 0.045f,
            maxScopeZoom = 4,
            skins = listOf(
                WeaponSkin("ak_default", "Obsidian Steel", 0xFF3A3F4B, 0xFF8C5E3C, 0),
                WeaponSkin("ak_dragon", "Crimson Dragon", 0xFFD90429, 0xFFF5B82E, 250),
                WeaponSkin("ak_cyber", "Neon Fang", 0xFF00E5FF, 0xFF7B2CBF, 400)
            )
        ),
        WeaponDefinition(
            id = "m4a1",
            name = "M4A1",
            category = WeaponCategory.AR,
            damage = 31,
            fireRateMs = 92L,
            range = 90f,
            magSize = 30,
            reloadSec = 1.8f,
            accuracy = 0.91f,
            recoil = 0.025f,
            maxScopeZoom = 4,
            skins = listOf(
                WeaponSkin("m4_default", "Tactical Carbon", 0xFF2B303A, 0xFF5A6577, 0),
                WeaponSkin("m4_gold", "Royal Sovereign", 0xFFF5B82E, 0xFF1A1A24, 220),
                WeaponSkin("m4_venom", "Emerald Strike", 0xFF00E676, 0xFF102820, 350)
            )
        ),
        WeaponDefinition(
            id = "mp40",
            name = "MP40",
            category = WeaponCategory.SMG,
            damage = 22,
            fireRateMs = 62L,
            range = 52f,
            magSize = 28,
            reloadSec = 1.5f,
            accuracy = 0.84f,
            recoil = 0.022f,
            maxScopeZoom = 2,
            skins = listOf(
                WeaponSkin("mp40_default", "Chrome Blitz", 0xFF495057, 0xFF212529, 0),
                WeaponSkin("mp40_cobra", "Cobra Venom", 0xFFFF3355, 0xFF0D0F18, 280),
                WeaponSkin("mp40_poker", "Flushing Gold", 0xFFFFD166, 0xFF073B4C, 380)
            )
        ),
        WeaponDefinition(
            id = "m1887",
            name = "M1887",
            category = WeaponCategory.SHOTGUN,
            damage = 88,
            fireRateMs = 680L,
            range = 24f,
            magSize = 2,
            reloadSec = 1.4f,
            accuracy = 0.72f,
            recoil = 0.08f,
            maxScopeZoom = 1,
            skins = listOf(
                WeaponSkin("m1887_default", "Classic Lever", 0xFF5C4033, 0xFF8D99AE, 0),
                WeaponSkin("m1887_onepunch", "Solar Flare", 0xFFFF6D00, 0xFFFFEA00, 320),
                WeaponSkin("m1887_ice", "Glacier Burst", 0xFF38BDF8, 0xFFE0F2FE, 360)
            )
        ),
        WeaponDefinition(
            id = "awm",
            name = "AWM",
            category = WeaponCategory.SNIPER,
            damage = 140,
            fireRateMs = 1150L,
            range = 190f,
            magSize = 5,
            reloadSec = 2.4f,
            accuracy = 0.99f,
            recoil = 0.09f,
            maxScopeZoom = 8,
            skins = listOf(
                WeaponSkin("awm_default", "Arctic Hunter", 0xFF3A5A40, 0xFF1B262C, 0),
                WeaponSkin("awm_duke", "Golden Duke", 0xFFF5B82E, 0xFF8C1C13, 450),
                WeaponSkin("awm_cyber", "Quantum Rail", 0xFF00E5FF, 0xFF111827, 500)
            )
        ),
        WeaponDefinition(
            id = "rpg7",
            name = "M79-X",
            category = WeaponCategory.LAUNCHER,
            damage = 145,
            fireRateMs = 1350L,
            range = 110f,
            magSize = 1,
            reloadSec = 2.2f,
            accuracy = 0.94f,
            recoil = 0.10f,
            maxScopeZoom = 2,
            skins = listOf(
                WeaponSkin("rpg_default", "Ordnance Olive", 0xFF3F6212, 0xFFF5B82E, 0),
                WeaponSkin("rpg_apex", "Solar Warhead", 0xFFFF3355, 0xFFFFD166, 420),
                WeaponSkin("rpg_cyber", "Plasma Tube", 0xFF00E5FF, 0xFF0F172A, 480)
            )
        ),
        WeaponDefinition(
            id = "katana",
            name = "KATANA",
            category = WeaponCategory.MELEE,
            damage = 95,
            fireRateMs = 420L,
            range = 3.8f,
            magSize = 1,
            reloadSec = 0.4f,
            accuracy = 1.0f,
            recoil = 0.03f,
            maxScopeZoom = 1,
            skins = listOf(
                WeaponSkin("katana_default", "Cyber Edge", 0xFF38BDF8, 0xFF0F172A, 0),
                WeaponSkin("katana_crimson", "Oni Crimson", 0xFFFF3355, 0xFFF5B82E, 350),
                WeaponSkin("katana_gold", "Shogun Gold", 0xFFF5B82E, 0xFF1E293B, 450)
            )
        )
    )

    val vehicles: List<VehicleDefinition> = listOf(
        VehicleDefinition(
            id = "veneno",
            name = "Crimson Veneno Hypercar",
            nameAr = "كريمسون فينينو الخارقة",
            typeLabel = "HYPERCAR",
            topSpeedKmh = 180,
            nitroBoostMultiplier = 1.38f,
            handling = 0.88f,
            maxArmor = 220,
            perkEn = "Fast Nitro | Low Armor",
            perkAr = "نيترو فائق السرعة | درع منخفض",
            bodyColorHex = 0xFFD90429,
            accentColorHex = 0xFFF5B82E,
            priceGold = 0
        ),
        VehicleDefinition(
            id = "kyanos",
            name = "Kyanos Purple Supercar",
            nameAr = "كيانوس البنفسجية الخارقة",
            typeLabel = "SUPERCAR",
            topSpeedKmh = 175,
            nitroBoostMultiplier = 1.28f,
            handling = 1.0f,
            maxArmor = 320,
            perkEn = "Drift Handling | Medium Armor",
            perkAr = "تحكم انجراف سلس | درع متوسط",
            bodyColorHex = 0xFF7B2CBF,
            accentColorHex = 0xFF00E5FF,
            priceGold = 2500
        ),
        VehicleDefinition(
            id = "mercenary",
            name = "Golden Mercenary Jeep",
            nameAr = "جيب المرتزقة الذهبية",
            typeLabel = "OFF-ROAD JEEP",
            topSpeedKmh = 120,
            nitroBoostMultiplier = 1.18f,
            handling = 0.82f,
            maxArmor = 520,
            perkEn = "All-Terrain Off-Road | High Armor",
            perkAr = "دفع رباعي لجميع التضاريس | درع عالٍ",
            bodyColorHex = 0xFFF5B82E,
            accentColorHex = 0xFF1E222E,
            isJeep = true,
            priceGold = 3200
        ),
        VehicleDefinition(
            id = "monster",
            name = "Neon Monster Truck",
            nameAr = "شاحنة الوحش النيون",
            typeLabel = "MONSTER TRUCK",
            topSpeedKmh = 110,
            nitroBoostMultiplier = 1.20f,
            handling = 0.72f,
            maxArmor = 800,
            perkEn = "Crushes Obstacles | Ultra Armor",
            perkAr = "تسحق العوائق | درع فائق",
            bodyColorHex = 0xFF111827,
            accentColorHex = 0xFF00E676,
            isMonsterTruck = true,
            priceGold = 4500
        )
    )

    val avatars: List<AvatarOption> = listOf(
        AvatarOption("av_dragon", "Dragon Crest", 0xFFF5B82E, "S1"),
        AvatarOption("av_cyber", "Cyber Kitsune", 0xFF00E5FF, "PRO"),
        AvatarOption("av_reaper", "Crimson Oni", 0xFFFF3355, "MVP"),
        AvatarOption("av_nova", "Star Striker", 0xFF9D4EDD, "ACE"),
        AvatarOption("av_frost", "Arctic Wolf", 0xFF38BDF8, "VIP")
    )

    val emotes: List<EmoteOption> = listOf(
        EmoteOption("em_victory", "Champion Flex", "رقصة النصر"),
        EmoteOption("em_salute", "Tactical Salute", "تحية عسكرية"),
        EmoteOption("em_spin", "Booyah Spin", "دوران الأبطال"),
        EmoteOption("em_throne", "King's Aura", "هالة الملك")
    )

    val defaultDailyRewards: List<DailyReward> = listOf(
        DailyReward(1, "Newcomer Gold Pack", "حزمة ذهب المبتدئين", goldAmount = 1500),
        DailyReward(2, "Starter Diamonds", "ألماس البداية", diamondAmount = 120),
        DailyReward(3, "Unlock SHADOW Hero", "فتح البطل SHADOW", unlockHeroId = "shadow"),
        DailyReward(4, "AK-47 Crimson Dragon", "سلاح AK-47 التنين القرمزي", unlockSkinId = "ak_dragon"),
        DailyReward(5, "Arena Gold Chest", "صندوق الذهب الكبير", goldAmount = 3000),
        DailyReward(6, "MP40 Cobra Venom", "سلاح MP40 الكوبرا", unlockSkinId = "mp40_cobra"),
        DailyReward(7, "Mythic Welcome Drop", "هدية الترحيب الأسطورية", goldAmount = 5000, diamondAmount = 300, unlockHeroId = "titan")
    )

    val defaultMissions: List<MissionItem> = listOf(
        MissionItem("m1", "Play 1 Arena Match", "العب مباراة واحدة في الساحة", 0, 1, 800, 30),
        MissionItem("m2", "Eliminate 3 Opponents", "اقضِ على 3 خصوم", 0, 3, 1200, 50),
        MissionItem("m3", "Deploy 2 Ice/Gloo Walls", "انشر جدارين جليديين", 0, 2, 600, 25),
        MissionItem("m4", "Drive a Vehicle 200m", "قُد مركبة لمسافة 200 متر", 0, 1, 900, 40)
    )

    val storeItems: List<StoreItem> = listOf(
        StoreItem("st_ak_cyber", "AK-47 Neon Fang", "AK-47 ناب النيون", "WEAPONS", Rarity.EPIC, 0, 400, skinId = "ak_cyber"),
        StoreItem("st_awm_duke", "AWM Golden Duke", "AWM الدوق الذهبي", "WEAPONS", Rarity.LEGENDARY, 0, 450, skinId = "awm_duke"),
        StoreItem("st_m1887_solar", "M1887 Solar Flare", "M1887 التوهج الشمسي", "WEAPONS", Rarity.EPIC, 0, 320, skinId = "m1887_onepunch"),
        StoreItem("st_nova", "Hero: NOVA", "البطل: NOVA", "HEROES", Rarity.LEGENDARY, 5000, 0, heroId = "nova"),
        StoreItem("st_reaper", "Hero: REAPER", "البطل: REAPER", "HEROES", Rarity.MYTHIC, 8000, 0, heroId = "reaper"),
        StoreItem("st_aurex", "Hero: AUREX", "البطل: AUREX", "HEROES", Rarity.MYTHIC, 8500, 0, heroId = "aurex"),
        StoreItem("st_kyanos", "Kyanos Supercar", "سيارة كيانوس الخارقة", "VEHICLES", Rarity.EPIC, 2500, 0, vehicleId = "kyanos"),
        StoreItem("st_monster", "Neon Monster Truck", "شاحنة الوحش النيون", "VEHICLES", Rarity.LEGENDARY, 4500, 0, vehicleId = "monster"),
        StoreItem("st_emote_spin", "Emote: Booyah Spin", "رقصة: دوران الأبطال", "EMOTES", Rarity.RARE, 1200, 0, emoteId = "em_spin")
    )

    val parachutes: List<ParachuteSkin> = listOf(
        ParachuteSkin("para_azure", "Azure Vanguard", "طلائع أزور", 0xFF00B4D8, 0xFFFFFFFF, 0),
        ParachuteSkin("para_dragon", "Golden Dragon Wing", "جناح التنين الذهبي", 0xFFF5B82E, 0xFF9B2226, 1500),
        ParachuteSkin("para_cyber", "Cyber Neon Canopy", "مظلة النيون المستقبلية", 0xFF00E5FF, 0xFF7B2CBF, 2200),
        ParachuteSkin("para_crimson", "Crimson Phoenix", "عنقاء قرمزية", 0xFFFF3355, 0xFFFFDA63, 2800)
    )

    val pets: List<PetDefinition> = listOf(
        PetDefinition(
            id = "cyber_falcon",
            nameEn = "Cyber Falcon",
            nameAr = "الصقر السيبراني",
            perkTitleEn = "Radar Ping: Extended enemy minimap range",
            perkTitleAr = "رادار موسع: يكشف الأعداء من مسافة أبعد",
            bodyColorHex = 0xFF00E5FF,
            accentColorHex = 0xFF1E293B,
            isFlying = true,
            priceGold = 0
        ),
        PetDefinition(
            id = "mini_mecha",
            nameEn = "Mini Mecha Bot",
            nameAr = "الروبوت المصغر",
            perkTitleEn = "Fast Medkit: +35% extra healing power",
            perkTitleAr = "إسعاف معزز: +35% شفاء إضافي",
            bodyColorHex = 0xFFF5B82E,
            accentColorHex = 0xFF334155,
            isFlying = true,
            priceGold = 2000
        ),
        PetDefinition(
            id = "frost_wolf",
            nameEn = "Frost Wolf",
            nameAr = "ذئب الجليد",
            perkTitleEn = "Armor Boost: +20 bonus starting & max armor",
            perkTitleAr = "درع إضافي: +20 درع عند الهبوط والحد الأقصى",
            bodyColorHex = 0xFFE0F2FE,
            accentColorHex = 0xFF38BDF8,
            isWolf = true,
            priceGold = 2500
        )
    )
}
