package com.example.tagsspace.data

import com.example.tagsspace.model.*

object MockTagsData {

    val currentUser = BondUser(
        id = "usr_vivan_01",
        name = "Vivan",
        avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400&auto=format&fit=crop&q=80",
        initials = "V",
        badgeTitle = "CP Master"
    )

    val cpPartner = BondUser(
        id = "usr_zaalim_02",
        name = "zaalim✈",
        avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
        initials = "Z",
        badgeTitle = "Loyal Partner"
    )

    val exclusivePartner = BondUser(
        id = "usr_ishara_03",
        name = "Ishara~",
        avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
        initials = "I",
        badgeTitle = "Soulmate"
    )

    val cpBond = ExclusiveBond(
        id = "bond_cp_vivan_zaalim",
        partnerA = currentUser,
        partnerB = cpPartner,
        bannerImageUrl = "https://images.unsplash.com/photo-1518199266791-5375a83190b7?w=1200&auto=format&fit=crop&q=80",
        daysTogether = 20,
        level = 10,
        bondType = BondType.CP,
        intimacyPoints = 3730529L,
        title = "CP LV10",
        anniversaryText = "Become CP already 20 days",
        customQuote = "Forever intertwined in light and fire"
    )

    val exclusiveBond = ExclusiveBond(
        id = "bond_exclusive_vivan_ishara",
        partnerA = currentUser,
        partnerB = exclusivePartner,
        bannerImageUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=1200&auto=format&fit=crop&q=80",
        daysTogether = 10,
        level = 7,
        bondType = BondType.CONFIDENT,
        intimacyPoints = 29766813L,
        title = "Exclusive relationship",
        anniversaryText = "Confident since 14 Dec 2026",
        customQuote = "\"\" ⚡"
    )

    val bondTags = listOf(
        // LV 7
        BondTag(
            id = "tag_surya_01",
            userId = "usr_surya",
            name = "▼SURYA★",
            avatarUrl = "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 5240190L,
            nextLevelPoints = 5240190L,
            startedAt = "10 Dec 2026",
            daysTogether = 14,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_shubham_02",
            userId = "usr_shubham",
            name = "ṢHUBHAM✈",
            avatarUrl = "https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 4890200L,
            nextLevelPoints = 4890200L,
            startedAt = "12 Dec 2026",
            daysTogether = 12,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_thyansh_03",
            userId = "usr_thyansh",
            name = "Thyansh",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 4610500L,
            nextLevelPoints = 4610500L,
            startedAt = "13 Dec 2026",
            daysTogether = 11,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_ishara_confident_04",
            userId = "usr_ishara_03",
            name = "Ishara~",
            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.CONFIDENT,
            level = 7,
            intimacyPoints = 29766813L,
            nextLevelPoints = 29766813L,
            startedAt = "14 Dec 2026",
            daysTogether = 10,
            isTopLevel = true,
            note = "\"\" ⚡"
        ),
        BondTag(
            id = "tag_kamyaar_05",
            userId = "usr_kamyaar",
            name = "KAMYAAR",
            avatarUrl = "https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 4524284L,
            nextLevelPoints = 4524284L,
            startedAt = "18 Dec 2026",
            daysTogether = 6,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_zaalim_06",
            userId = "usr_zaalim_02",
            name = "zaalim✈",
            avatarUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 3950000L,
            nextLevelPoints = 3950000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_ishara_bestie_07",
            userId = "usr_ishara_03",
            name = "Ishara~",
            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BESTIE,
            level = 7,
            intimacyPoints = 3800210L,
            nextLevelPoints = 3800210L,
            startedAt = "14 Dec 2026",
            daysTogether = 10,
            isTopLevel = true
        ),
        BondTag(
            id = "tag_batman_08",
            userId = "usr_batman",
            name = "BATMAN 🚬",
            avatarUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 7,
            intimacyPoints = 3620000L,
            nextLevelPoints = 3620000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = true
        ),

        // LV 5
        BondTag(
            id = "tag_devta_09",
            userId = "usr_devta",
            name = "DEVTA",
            avatarUrl = "https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 5,
            intimacyPoints = 265000L,
            nextLevelPoints = 300000L,
            startedAt = "05 Dec 2026",
            daysTogether = 19,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_kukiee_10",
            userId = "usr_kukiee",
            name = "kukiee🍪",
            avatarUrl = "https://images.unsplash.com/photo-1524504388940-b1c1722653e1?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.LUCKY,
            level = 5,
            intimacyPoints = 233038L,
            nextLevelPoints = 300000L,
            startedAt = "01 Dec 2026",
            daysTogether = 22,
            isTopLevel = false
        ),

        // LV 4
        BondTag(
            id = "tag_grace_11",
            userId = "usr_grace",
            name = "GRACE🖤",
            avatarUrl = "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BESTIE,
            level = 4,
            intimacyPoints = 145000L,
            nextLevelPoints = 180000L,
            startedAt = "08 Dec 2026",
            daysTogether = 16,
            isTopLevel = false
        ),

        // LV 3
        BondTag(
            id = "tag_crisma_12",
            userId = "usr_crisma",
            name = "Crisma",
            avatarUrl = "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.LUCKY,
            level = 3,
            intimacyPoints = 68500L,
            nextLevelPoints = 90000L,
            startedAt = "12 Dec 2026",
            daysTogether = 12,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_sandyyy_13",
            userId = "usr_sandyyy",
            name = "SANDYYY💸",
            avatarUrl = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 3,
            intimacyPoints = 72153L,
            nextLevelPoints = 90000L,
            startedAt = "14 Dec 2026",
            daysTogether = 10,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_albert_14",
            userId = "usr_albert",
            name = "Albert🥂",
            avatarUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 3,
            intimacyPoints = 61000L,
            nextLevelPoints = 90000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_heartless_15",
            userId = "usr_heartless",
            name = "HEARTLESS",
            avatarUrl = "https://images.unsplash.com/photo-1480429370139-e0132c086e2a?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 3,
            intimacyPoints = 59000L,
            nextLevelPoints = 90000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_hardy_16",
            userId = "usr_hardy",
            name = "1 • Hardy • ew",
            avatarUrl = "https://images.unsplash.com/photo-1522075469751-3a6694fb2f61?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 3,
            intimacyPoints = 57400L,
            nextLevelPoints = 90000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_ankieee_17",
            userId = "usr_ankieee",
            name = "Ankieee⚡",
            avatarUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BESTIE,
            level = 3,
            intimacyPoints = 56000L,
            nextLevelPoints = 90000L,
            startedAt = "15 Dec 2026",
            daysTogether = 9,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_shes_paglu_18",
            userId = "usr_shes_paglu",
            name = "She's Paglu",
            avatarUrl = "https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 3,
            intimacyPoints = 52000L,
            nextLevelPoints = 90000L,
            startedAt = "16 Dec 2026",
            daysTogether = 8,
            isTopLevel = false
        ),

        // LV 2
        BondTag(
            id = "tag_chishiya_19",
            userId = "usr_chishiya",
            name = "Chishiya🐺",
            avatarUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 2,
            intimacyPoints = 34000L,
            nextLevelPoints = 45000L,
            startedAt = "19 Dec 2026",
            daysTogether = 5,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_jeet_20",
            userId = "usr_jeet",
            name = "JEET",
            avatarUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 2,
            intimacyPoints = 28500L,
            nextLevelPoints = 45000L,
            startedAt = "20 Dec 2026",
            daysTogether = 4,
            isTopLevel = false
        ),
        BondTag(
            id = "tag_tgs_sandy_21",
            userId = "usr_tgs_sandy",
            name = "Tgs.SANDY",
            avatarUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=300&auto=format&fit=crop&q=80",
            bondType = BondType.BRO,
            level = 2,
            intimacyPoints = 21000L,
            nextLevelPoints = 45000L,
            startedAt = "21 Dec 2026",
            daysTogether = 3,
            isTopLevel = false
        )
    )

    val ringBox = listOf(
        RingItem("ring_01", "Royal Crimson Rose Ring", "https://images.unsplash.com/photo-1605100804763-247f67b3557e?w=200", RingTier.EPIC, unlocked = true, equipped = false, "Enchanted blooming rose on gold band.", 15),
        RingItem("ring_02", "Four-Leaf Emerald Tiara Ring", "https://images.unsplash.com/photo-1603561591411-07134e71a2a9?w=200", RingTier.RARE, unlocked = true, equipped = false, "Forged from pure emerald four-leaf clovers.", 10),
        RingItem("ring_03", "Azure Sea Whale Cloud Ring", "https://images.unsplash.com/photo-1598560917505-59a3ad559071?w=200", RingTier.RARE, unlocked = true, equipped = false, "A celestial whale diving through cloud mist.", 10),
        RingItem("ring_04", "Imperial Blood Ruby Tiara Ring", "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?w=200", RingTier.EPIC, unlocked = true, equipped = false, "Regal Gothic crown with deep rubies.", 18),
        RingItem("ring_05", "Poseidon Ocean Trident Ring", "https://images.unsplash.com/photo-1605100804763-247f67b3557e?w=200", RingTier.EPIC, unlocked = true, equipped = false, "Golden tridents and aquamarine gems.", 18),
        RingItem("ring_06", "Glacier Frost Wolf Ring", "https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?w=200", RingTier.LEGENDARY, unlocked = true, equipped = false, "Primordial glacier ice with wolf spirit eyes.", 25),
        RingItem("ring_07", "Twin Celestial Koi Ring", "https://images.unsplash.com/photo-1602751584552-8ba73aad10e1?w=200", RingTier.EPIC, unlocked = true, equipped = false, "Twin gold and violet koi in yin-yang flow.", 20),
        RingItem("ring_08", "Crystal Palace Sovereign Ring", "https://images.unsplash.com/photo-1605100804763-247f67b3557e?w=200", RingTier.MYTHIC, unlocked = true, equipped = false, "Architectural fairytale crystal cathedral.", 30),
        RingItem("ring_09", "Cherry Blossom Lantern Ring", "https://images.unsplash.com/photo-1603561591411-07134e71a2a9?w=200", RingTier.RARE, unlocked = true, equipped = false, "Delicate sakura with hanging paper lantern.", 12),
        RingItem("ring_10", "Cosmic Nebula Sphere Ring", "https://images.unsplash.com/photo-1598560917505-59a3ad559071?w=200", RingTier.MYTHIC, unlocked = true, equipped = false, "Swirling miniature galaxy in crystal.", 35),
        RingItem("ring_11", "Royal Twin Swan Gem Ring", "https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?w=200", RingTier.EPIC, unlocked = true, equipped = false, "Bowing pink swans forming a heart diamond.", 22),
        RingItem("ring_12", "Ember & Ice Dual Diamond Ring", "https://images.unsplash.com/photo-1515562141207-7a88fb7ce338?w=200", RingTier.MYTHIC, unlocked = true, equipped = true, "One wing of fire and one of glacial diamond.", 40),
        RingItem("ring_13", "Starlight Constellation Band", "https://images.unsplash.com/photo-1602751584552-8ba73aad10e1?w=200", RingTier.LEGENDARY, unlocked = true, equipped = false, "Inlaid with constellation diamonds.", 28),
        RingItem("ring_14", "Eternal Phoenix Heart Ring", "https://images.unsplash.com/photo-1605100804763-247f67b3557e?w=200", RingTier.MYTHIC, unlocked = true, equipped = false, "A rebirth flame embracing a brilliant ruby.", 38)
    )

    val recentGifts = mutableListOf(
        GiftItem("gift_01", "zaalim✈", cpPartner.avatarUrl, "Celestial Seraphim Wings", "https://images.unsplash.com/photo-1579783902614-a3fb3927b675?w=300", "16/12 09:58", 99999L),
        GiftItem("gift_02", "zaalim✈", cpPartner.avatarUrl, "Thunder Shadow Warrior", "https://images.unsplash.com/photo-1563089145-599997674d42?w=300", "16/12 09:58", 66666L),
        GiftItem("gift_03", "zaalim✈", cpPartner.avatarUrl, "Celestial Seraphim Wings", "https://images.unsplash.com/photo-1579783902614-a3fb3927b675?w=300", "16/12 09:58", 99999L),
        GiftItem("gift_04", "Vivan", currentUser.avatarUrl, "Lantern Festival Fireworks", "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=300", "11/12 11:07", 50000L),
        GiftItem("gift_05", "Vivan", currentUser.avatarUrl, "Lantern Festival Fireworks", "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=300", "11/12 11:04", 50000L),
        GiftItem("gift_06", "Vivan", currentUser.avatarUrl, "Moonlight Palace Goddess", "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=300", "11/12 11:04", 88888L),
        GiftItem("gift_07", "zaalim✈", cpPartner.avatarUrl, "Bioluminescent Jellyfish Dream", "https://images.unsplash.com/photo-1544551763-46a013bb70d5?w=300", "10/12 21:50", 33333L),
        GiftItem("gift_08", "zaalim✈", cpPartner.avatarUrl, "Grand City Sky Fireworks", "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=300", "10/12 20:15", 50000L)
    )

    val bffSpaceData = BffSpaceData(
        user = currentUser,
        totalBondsCount = 68,
        totalCpCount = 1,
        cpBond = cpBond,
        exclusiveBond = exclusiveBond,
        tags = bondTags
    )

    val initialCoinBalance = 650000L

    val coinGiftsCatalog = listOf(
        CoinGift(
            id = "coin_gift_01",
            name = "Rose Blossom",
            emoji = "🌹",
            coinCost = 5000L,
            intimacyGain = 5000L,
            imageUrl = "https://images.unsplash.com/photo-1518199266791-5375a83190b7?w=300",
            description = "A fresh blooming crimson rose."
        ),
        CoinGift(
            id = "coin_gift_02",
            name = "Bioluminescent Jellyfish",
            emoji = "🪼",
            coinCost = 33333L,
            intimacyGain = 33333L,
            imageUrl = "https://images.unsplash.com/photo-1544551763-46a013bb70d5?w=300",
            description = "Glows with mystical deep-sea light."
        ),
        CoinGift(
            id = "coin_gift_03",
            name = "Lantern Festival Fireworks",
            emoji = "🎆",
            coinCost = 50000L,
            intimacyGain = 50000L,
            imageUrl = "https://images.unsplash.com/photo-1514565131-fce0801e5785?w=300",
            description = "Grand sky explosion of radiant light."
        ),
        CoinGift(
            id = "coin_gift_04",
            name = "Thunder Shadow Warrior",
            emoji = "⚡",
            coinCost = 66666L,
            intimacyGain = 66666L,
            imageUrl = "https://images.unsplash.com/photo-1563089145-599997674d42?w=300",
            description = "Legendary warrior wielding lightning."
        ),
        CoinGift(
            id = "coin_gift_05",
            name = "Moonlight Palace Goddess",
            emoji = "🌙",
            coinCost = 88888L,
            intimacyGain = 88888L,
            imageUrl = "https://images.unsplash.com/photo-1534447677768-be436bb09401?w=300",
            description = "Blessed by the celestial full moon."
        ),
        CoinGift(
            id = "coin_gift_06",
            name = "Celestial Seraphim Wings",
            emoji = "🪽",
            coinCost = 99999L,
            intimacyGain = 99999L,
            imageUrl = "https://images.unsplash.com/photo-1579783902614-a3fb3927b675?w=300",
            description = "Blazing angel wings of divine devotion."
        ),
        CoinGift(
            id = "coin_gift_07",
            name = "Eternal Starlight Galaxy",
            emoji = "🌌",
            coinCost = 250000L,
            intimacyGain = 250000L,
            imageUrl = "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?w=300",
            description = "An entire cosmic galaxy in a bottle."
        )
    )

    val coupleHomeData = CoupleHomeData(
        coupleId = "cpl_vivan_zaalim_01",
        partnerA = currentUser,
        partnerB = cpPartner,
        anniversaryDate = "04/12/2026",
        daysTogether = 20,
        loveLevel = 10,
        lovePoints = 3730529L,
        blessingPoints = 276396L,
        rings = ringBox,
        recentGifts = recentGifts,
        equippedRing = ringBox.find { it.equipped }
    )
}
