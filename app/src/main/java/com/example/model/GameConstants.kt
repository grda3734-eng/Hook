package com.example.model

object GameConstants {
    const val MEDKIT_HEAL_AMOUNT = 65f
    const val MEDKIT_USE_DURATION = 1.25f
    const val MAX_MEDKITS = 3

    const val PLAYER_EYE_HEIGHT = 1.72f
    const val PLAYER_CROUCH_HEIGHT = 1.08f
    const val PLAYER_SLIDE_HEIGHT = 0.78f
    const val PLAYER_DEATH_EYE_HEIGHT = 0.32f
    const val PLAYER_RADIUS = 0.42f
    const val PLAYER_WALK_SPEED = 7.6f
    const val PLAYER_SPRINT_SPEED = 11.4f
    const val PLAYER_CROUCH_SPEED = 4.8f
    const val PLAYER_SLIDE_SPEED = 15.6f
    const val PLAYER_SLIDE_DURATION = 0.56f
    const val PLAYER_JUMP_VELOCITY = 8.2f
    const val GRAVITY = 21.5f
    const val MATCH_DURATION_SECONDS = 480f

    val DEFAULT_HUD_LAYOUT: HudLayoutConfig = mapOf(
        HudControlId.STICK to HudControlPlacement(14f, 74f, 1f),
        HudControlId.FIRE to HudControlPlacement(86f, 70f, 1f),
        HudControlId.ADS to HudControlPlacement(74f, 66f, 1f),
        HudControlId.JUMP to HudControlPlacement(91f, 52f, 1f),
        HudControlId.CROUCH to HudControlPlacement(80f, 83f, 1f),
        HudControlId.RELOAD to HudControlPlacement(69f, 81f, 1f),
        HudControlId.HEAL to HudControlPlacement(50f, 65f, 1f),
        HudControlId.INTERACT to HudControlPlacement(50f, 54f, 1f),
        HudControlId.SLOTS to HudControlPlacement(50f, 89f, 1f)
    )

    val HUD_CONTROL_LABELS: Map<HudControlId, String> = mapOf(
        HudControlId.STICK to "جوی‌استیک حرکت",
        HudControlId.FIRE to "دکمه شلیک (FIRE)",
        HudControlId.ADS to "نشانه / ایم (ADS)",
        HudControlId.JUMP to "دکمه پرش (JUMP)",
        HudControlId.CROUCH to "اسلاید / نشستن",
        HudControlId.RELOAD to "تعویض خشاب (RELOAD)",
        HudControlId.HEAL to "افزایش HP (درمان)",
        HudControlId.INTERACT to "باز کردن جعبه / برداشتن",
        HudControlId.SLOTS to "نوار اسلحه و HP"
    )

    val GRAPHICS_PRESETS = listOf(
        Triple(GraphicsQuality.LOW, "کم", "حداکثر فریم‌ریت و ابرهای سبک"),
        Triple(GraphicsQuality.MEDIUM, "متوسط", "سایه‌های استاندارد و ابرهای آسمان"),
        Triple(GraphicsQuality.HIGH, "زیاد", "سایه‌های نرم و ابرهای حجمی"),
        Triple(GraphicsQuality.ULTRA, "خیلی زیاد", "کیفیت کامل و جزئیات بالا")
    )

    val FPS_OPTIONS = listOf(30, 60, 90, 120)

    val BOT_DIFFICULTY_ORDER = listOf(
        BotDifficulty.EASY,
        BotDifficulty.NORMAL,
        BotDifficulty.HARD,
        BotDifficulty.VETERAN
    )

    val BOT_DIFFICULTY_CONFIGS: Map<BotDifficulty, BotDifficultyConfig> = mapOf(
        BotDifficulty.EASY to BotDifficultyConfig(
            id = BotDifficulty.EASY,
            nameFa = "آسان",
            nameEn = "RECRUIT",
            descFa = "واکنش آرام و دقت پایین‌تر برای تمرین",
            reactionTime = 0.56f,
            aimSpreadMult = 1.55f,
            hitAccuracyMult = 0.52f,
            turnSpeed = 5.5f,
            moveSpeedMult = 0.88f,
            evadeChance = 0.12f,
            slideChance = 0f,
            crouchPeekChance = 0.08f,
            leadTarget = 0f,
            burstMax = 3,
            memoryDuration = 2.2f,
            visionRange = 38f
        ),
        BotDifficulty.NORMAL to BotDifficultyConfig(
            id = BotDifficulty.NORMAL,
            nameFa = "متوسط",
            nameEn = "REGULAR",
            descFa = "نبرد متعادل با پناهگیری و حرکت تاکتیکی",
            reactionTime = 0.30f,
            aimSpreadMult = 1.0f,
            hitAccuracyMult = 0.88f,
            turnSpeed = 8.8f,
            moveSpeedMult = 1.0f,
            evadeChance = 0.35f,
            slideChance = 0.14f,
            crouchPeekChance = 0.25f,
            leadTarget = 0.35f,
            burstMax = 5,
            memoryDuration = 3.8f,
            visionRange = 48f
        ),
        BotDifficulty.HARD to BotDifficultyConfig(
            id = BotDifficulty.HARD,
            nameFa = "سخت",
            nameEn = "HARDENED",
            descFa = "دقت بالا، اسلاید فرار و تعقیب هوشمند",
            reactionTime = 0.18f,
            aimSpreadMult = 0.65f,
            hitAccuracyMult = 1.18f,
            turnSpeed = 12.2f,
            moveSpeedMult = 1.12f,
            evadeChance = 0.62f,
            slideChance = 0.34f,
            crouchPeekChance = 0.52f,
            leadTarget = 0.72f,
            burstMax = 7,
            memoryDuration = 5.2f,
            visionRange = 56f
        ),
        BotDifficulty.VETERAN to BotDifficultyConfig(
            id = BotDifficulty.VETERAN,
            nameFa = "حرفه‌ای",
            nameEn = "VETERAN",
            descFa = "واکنش برق‌آسا، پیش‌بینی حرکت و تیراندازی مرگبار",
            reactionTime = 0.11f,
            aimSpreadMult = 0.42f,
            hitAccuracyMult = 1.44f,
            turnSpeed = 16.0f,
            moveSpeedMult = 1.2f,
            evadeChance = 0.85f,
            slideChance = 0.52f,
            crouchPeekChance = 0.72f,
            leadTarget = 0.96f,
            burstMax = 9,
            memoryDuration = 6.8f,
            visionRange = 64f
        )
    )

    val WEAPONS: Map<WeaponId, WeaponConfig> = mapOf(
        WeaponId.M4A1 to WeaponConfig(
            id = WeaponId.M4A1,
            name = "M4A1",
            categoryFa = "تفنگ تهاجمی",
            descriptionFa = "تعادل عالی بین قدرت، دقت و سرعت شلیک همراه با دوربین رفلکس هولوگرافیک.",
            slot = 1,
            damage = 27,
            headshotMultiplier = 1.8f,
            rpm = 690,
            automatic = true,
            magSize = 30,
            reserveAmmo = 150,
            reloadTime = 1.75f,
            adsFov = 52f,
            adsSpeed = 12f,
            moveSpeedMult = 1.0f,
            hipSpread = 0.022f,
            adsSpread = 0.0024f,
            recoilPitch = 0.016f,
            recoilYaw = 0.0085f,
            range = 135f,
            isSniperScope = false,
            stats = WeaponStats(72, 78, 84, 76)
        ),
        WeaponId.AK47 to WeaponConfig(
            id = WeaponId.AK47,
            name = "AK-47",
            categoryFa = "رایفل سنگین",
            descriptionFa = "کالیبر ۷.۶۲ با قدرت تخریب بسیار بالا، خشاب موزی و لگد کنترل‌شدنی.",
            slot = 1,
            damage = 35,
            headshotMultiplier = 1.9f,
            rpm = 560,
            automatic = true,
            magSize = 30,
            reserveAmmo = 150,
            reloadTime = 1.9f,
            adsFov = 52f,
            adsSpeed = 11f,
            moveSpeedMult = 0.96f,
            hipSpread = 0.028f,
            adsSpread = 0.0032f,
            recoilPitch = 0.022f,
            recoilYaw = 0.012f,
            range = 140f,
            isSniperScope = false,
            stats = WeaponStats(85, 66, 76, 71)
        ),
        WeaponId.AK47_MYTHIC to WeaponConfig(
            id = WeaponId.AK47_MYTHIC,
            name = "AK-47 RADIANCE",
            categoryFa = "رایفل متیک • MYTHIC",
            descriptionFa = "نسخه افسانه‌ای متیک با هسته پلاسمای بنفش، خشاب کریستالی الماس‌گون، رگبار تقویت‌شده و انفجار کریستالی دشمنان.",
            isMythic = true,
            slot = 1,
            damage = 42,
            headshotMultiplier = 2.0f,
            rpm = 620,
            automatic = true,
            magSize = 38,
            reserveAmmo = 190,
            reloadTime = 1.65f,
            adsFov = 50f,
            adsSpeed = 13f,
            moveSpeedMult = 0.99f,
            hipSpread = 0.02f,
            adsSpread = 0.0018f,
            recoilPitch = 0.017f,
            recoilYaw = 0.0085f,
            range = 150f,
            isSniperScope = false,
            stats = WeaponStats(94, 76, 88, 78)
        ),
        WeaponId.MP5 to WeaponConfig(
            id = WeaponId.MP5,
            name = "MP5",
            categoryFa = "مسلسل دستی SMG",
            descriptionFa = "نرخ شلیک بالا و تحرک فوق‌العاده با صداخفه‌کن تاکتیکی برای نبردهای نزدیک.",
            slot = 2,
            damage = 21,
            headshotMultiplier = 1.65f,
            rpm = 900,
            automatic = true,
            magSize = 35,
            reserveAmmo = 175,
            reloadTime = 1.45f,
            adsFov = 58f,
            adsSpeed = 15f,
            moveSpeedMult = 1.12f,
            hipSpread = 0.017f,
            adsSpread = 0.0042f,
            recoilPitch = 0.0115f,
            recoilYaw = 0.01f,
            range = 88f,
            isSniperScope = false,
            stats = WeaponStats(58, 92, 72, 94)
        ),
        WeaponId.P90 to WeaponConfig(
            id = WeaponId.P90,
            name = "P90 PDW",
            categoryFa = "مسلسل تاکتیکی SMG",
            descriptionFa = "طراحی بول‌پاپ ارگونومیک با خشاب ۵۰ تیری و سرعت شلیک رگبار فوق‌العاده.",
            slot = 2,
            damage = 19,
            headshotMultiplier = 1.6f,
            rpm = 980,
            automatic = true,
            magSize = 50,
            reserveAmmo = 200,
            reloadTime = 1.65f,
            adsFov = 58f,
            adsSpeed = 15f,
            moveSpeedMult = 1.14f,
            hipSpread = 0.015f,
            adsSpread = 0.0048f,
            recoilPitch = 0.01f,
            recoilYaw = 0.011f,
            range = 82f,
            isSniperScope = false,
            stats = WeaponStats(54, 98, 70, 96)
        ),
        WeaponId.SHOTGUN to WeaponConfig(
            id = WeaponId.SHOTGUN,
            name = "M870 TAC",
            categoryFa = "شاتگان پامپ‌اکشن",
            descriptionFa = "شلیک ۸ ساچمه همزمان با قدرت نابودکننده در درگیری‌های داخل ساختمان و نزدیک.",
            slot = 2,
            damage = 18,
            headshotMultiplier = 1.5f,
            rpm = 76,
            automatic = false,
            pellets = 8,
            magSize = 8,
            reserveAmmo = 40,
            reloadTime = 2.05f,
            adsFov = 60f,
            adsSpeed = 13f,
            moveSpeedMult = 1.04f,
            hipSpread = 0.088f,
            adsSpread = 0.056f,
            recoilPitch = 0.048f,
            recoilYaw = 0.018f,
            range = 38f,
            isSniperScope = false,
            stats = WeaponStats(96, 30, 48, 84)
        ),
        WeaponId.AWP to WeaponConfig(
            id = WeaponId.AWP,
            name = "AWP",
            categoryFa = "تک‌تیرانداز",
            descriptionFa = "تخریب مرگبار تک‌تیر با دوربین زوم نرم و حرفه‌ای برای حذف اهداف دوربرد.",
            slot = 3,
            damage = 98,
            headshotMultiplier = 2.0f,
            rpm = 52,
            automatic = false,
            magSize = 5,
            reserveAmmo = 30,
            reloadTime = 2.45f,
            adsFov = 22f,
            adsSpeed = 7.5f,
            moveSpeedMult = 0.85f,
            hipSpread = 0.065f,
            adsSpread = 0.0004f,
            recoilPitch = 0.055f,
            recoilYaw = 0.018f,
            range = 210f,
            isSniperScope = true,
            stats = WeaponStats(99, 24, 97, 54)
        ),
        WeaponId.DEAGLE to WeaponConfig(
            id = WeaponId.DEAGLE,
            name = "DESERT EAGLE",
            categoryFa = "کلت کمری سنگین",
            descriptionFa = "تپانچه کالیبر ۵۰ بسیار سریع با جابجایی فوری، دقت بالا و هدشات مرگبار.",
            slot = 2,
            damage = 52,
            headshotMultiplier = 2.0f,
            rpm = 240,
            automatic = false,
            magSize = 7,
            reserveAmmo = 49,
            reloadTime = 1.25f,
            adsFov = 62f,
            adsSpeed = 18f,
            moveSpeedMult = 1.18f,
            hipSpread = 0.018f,
            adsSpread = 0.0018f,
            recoilPitch = 0.032f,
            recoilYaw = 0.012f,
            range = 95f,
            isSniperScope = false,
            stats = WeaponStats(86, 52, 86, 99)
        )
    )

    val WEAPON_ORDER = listOf(
        WeaponId.M4A1,
        WeaponId.AK47,
        WeaponId.AK47_MYTHIC,
        WeaponId.MP5,
        WeaponId.P90,
        WeaponId.SHOTGUN,
        WeaponId.AWP,
        WeaponId.DEAGLE
    )

    val MELEES: Map<MeleeId, MeleeConfig> = mapOf(
        MeleeId.KNIFE to MeleeConfig(
            id = MeleeId.KNIFE,
            name = "COMBAT KNIFE",
            nameFa = "چاقو تاکتیکی",
            categoryFa = "سلاح سرد سریع",
            descriptionFa = "ضربات برق‌آسا و حرکت بسیار سریع؛ برد دقیق ۱.۶۵ متر (یک میلی‌متر عقب‌تر اصابت نمی‌کند).",
            damage = 55,
            heavyDamage = 90,
            headshotMultiplier = 1.85f,
            cooldown = 0.40f,
            heavyCooldown = 0.62f,
            reach = 1.65f,
            moveSpeedMult = 1.24f,
            stats = MeleeStats(64, 96, 56, 99)
        ),
        MeleeId.WRENCH to MeleeConfig(
            id = MeleeId.WRENCH,
            name = "HEAVY WRENCH",
            nameFa = "آچار سنگین",
            categoryFa = "سلاح سرد کوبنده",
            descriptionFa = "آچار فولادی مهندسی با ضربه سهمگین و برد دقیق ۱.۸۲ متر برای درگیری تن‌به‌تن.",
            damage = 78,
            heavyDamage = 112,
            headshotMultiplier = 1.75f,
            cooldown = 0.56f,
            heavyCooldown = 0.80f,
            reach = 1.82f,
            moveSpeedMult = 1.18f,
            stats = MeleeStats(84, 74, 72, 90)
        ),
        MeleeId.KATANA to MeleeConfig(
            id = MeleeId.KATANA,
            name = "KATANA",
            nameFa = "کاتانا سامورایی",
            categoryFa = "شمشیر بلند",
            descriptionFa = "شمشیر ژاپنی با لبه برنده مرگبار و بیشترین برد دقیق ۲.۳۵ متر (۱۰۰ دمیج تک‌ضرب).",
            damage = 100,
            heavyDamage = 145,
            headshotMultiplier = 1.65f,
            cooldown = 0.66f,
            heavyCooldown = 0.88f,
            reach = 2.35f,
            moveSpeedMult = 1.22f,
            stats = MeleeStats(100, 68, 96, 94)
        )
    )

    val MELEE_ORDER = listOf(MeleeId.KNIFE, MeleeId.WRENCH, MeleeId.KATANA)

    val SKINS: Map<SkinId, SkinConfig> = mapOf(
        SkinId.MATTE_BLACK to SkinConfig(
            id = SkinId.MATTE_BLACK,
            nameFa = "مشکی تاکتیکی مات",
            nameEn = "Obsidian Ops",
            swatchColor = 0xFF1C2026,
            accentColor = 0xFF56606E
        ),
        SkinId.GOLD to SkinConfig(
            id = SkinId.GOLD,
            nameFa = "طلایی براق",
            nameEn = "Gold Camo",
            swatchColor = 0xFFD4AF37,
            accentColor = 0xFFFFF1A8
        ),
        SkinId.RED_TIGER to SkinConfig(
            id = SkinId.RED_TIGER,
            nameFa = "استتار قرمز",
            nameEn = "Red Tiger",
            swatchColor = 0xFF9E1C24,
            accentColor = 0xFFFF3B47
        ),
        SkinId.CYBER_NEON to SkinConfig(
            id = SkinId.CYBER_NEON,
            nameFa = "نئون آبی سایبری",
            nameEn = "Cyber Neon",
            swatchColor = 0xFF0C2338,
            accentColor = 0xFF00E5FF
        )
    )

    val SKIN_ORDER = listOf(SkinId.MATTE_BLACK, SkinId.GOLD, SkinId.RED_TIGER, SkinId.CYBER_NEON)

    val MAPS: Map<MapId, MapConfig> = mapOf(
        MapId.NUKETOWN to MapConfig(
            id = MapId.NUKETOWN,
            nameEn = "NUKETOWN",
            nameFa = "نوک‌تاون",
            subtitleFa = "دو خانه دوطبقه قابل ورود، پله داخلی و اتوبوس مدرسه",
            skyTop = 0x256CC4,
            skyBottom = 0xD9ECFA,
            fogColor = 0xCBE0EE,
            fogDensity = 0.006f,
            ambientSky = 0x99CBFF,
            ambientGround = 0x7C6850,
            sunColor = 0xFFF0D1,
            sunIntensity = 2.55f,
            sunPosition = Triple(-58f, 25f, 36f)
        ),
        MapId.CARGO to MapConfig(
            id = MapId.CARGO,
            nameEn = "CARGO",
            nameFa = "بندر کارگو",
            subtitleFa = "اسکله کانتینری با انبار قابل ورود، پل‌های مرتفع و جرثقیل",
            skyTop = 0x182B47,
            skyBottom = 0x627C98,
            fogColor = 0x32465C,
            fogDensity = 0.0082f,
            ambientSky = 0x739BC9,
            ambientGround = 0x28313C,
            sunColor = 0xFFC682,
            sunIntensity = 2.35f,
            sunPosition = Triple(-62f, 20f, 32f)
        ),
        MapId.KILLHOUSE to MapConfig(
            id = MapId.KILLHOUSE,
            nameEn = "KILLHOUSE",
            nameFa = "خانه نبرد CQB",
            subtitleFa = "ساختمان تودرتو، راهروهای آموزشی، برج دیده‌بانی و پل فلزی",
            skyTop = 0x2B5582,
            skyBottom = 0xC3D6E8,
            fogColor = 0x9FB4C7,
            fogDensity = 0.0068f,
            ambientSky = 0x9FC0DE,
            ambientGround = 0x52565C,
            sunColor = 0xFFEED6,
            sunIntensity = 2.45f,
            sunPosition = Triple(52f, 28f, -38f)
        ),
        MapId.BAZAAR to MapConfig(
            id = MapId.BAZAAR,
            nameEn = "BAZAAR",
            nameFa = "بازار کویری",
            subtitleFa = "کوچه‌های سنگی تودرتو، ساختمان‌های دوطبقه و پشت‌بام‌های متصل",
            skyTop = 0x1D68C2,
            skyBottom = 0xF0DBB4,
            fogColor = 0xDEC9A4,
            fogDensity = 0.0065f,
            ambientSky = 0xAAD2FF,
            ambientGround = 0x8C6D4A,
            sunColor = 0xFFE4AD,
            sunIntensity = 2.65f,
            sunPosition = Triple(-50f, 29f, -32f)
        )
    )

    val MAP_ORDER = listOf(MapId.NUKETOWN, MapId.CARGO, MapId.KILLHOUSE, MapId.BAZAAR)

    val GAME_MODE_ORDER = listOf(GameMode.TDM, GameMode.DEATHMATCH, GameMode.KNIVES)

    val GAME_MODES: Map<GameMode, GameModeConfig> = mapOf(
        GameMode.TDM to GameModeConfig(
            id = GameMode.TDM,
            nameFa = "نبرد تیمی 5v5",
            nameEn = "TEAM DEATHMATCH",
            targetScore = 30,
            descFa = "تیم آبی (شما + ۴ یار هوشمند) در مقابل تیم قرمز • امتیاز هدف: ۳۰"
        ),
        GameMode.DEATHMATCH to GameModeConfig(
            id = GameMode.DEATHMATCH,
            nameFa = "رقابت آزاد",
            nameEn = "FREE-FOR-ALL",
            targetScore = 20,
            descFa = "همه دشمن یکدیگرند • اولین نفر با ۲۰ امتیاز برنده می‌شود"
        ),
        GameMode.KNIVES to GameModeConfig(
            id = GameMode.KNIVES,
            nameFa = "جنگ نایف به نایف",
            nameEn = "KNIFE FIGHT",
            targetScore = 25,
            descFa = "همه بازیکنان فقط سلاح سرد دارند! نبرد تن‌به‌تن تیمی • امتیاز هدف: ۲۵"
        )
    )

    val BOT_NAMES_BLUE = listOf("GHOST-01", "SOAP-7", "PRICE-X", "ROACH-4")
    val BOT_NAMES_RED = listOf("VIPER-9", "REAPER", "SPECTRE", "KRAKEN", "PHANTOM")
    val BOT_NAMES_FFA = listOf("VIPER-9", "REAPER", "SPECTRE", "KRAKEN", "PHANTOM", "SHADOW-3", "APEX-2")
}
