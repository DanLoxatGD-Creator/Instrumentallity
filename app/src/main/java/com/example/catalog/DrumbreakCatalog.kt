package com.example.catalog

import com.example.model.DrumVoiceRole
import com.example.model.DrumbreakCategory
import com.example.model.DrumbreakPreset

object DrumbreakCatalog {

    const val TOTAL_COUNT = 400
    const val URI_PREFIX = "drumbreak://"

    private data class SeedArchetype(
        val title: String,
        val inspiredBy: String,
        val baseBpm: Float,
        val baseSwing: Float,
        val kickMask: Int,
        val snareMask: Int,
        val clapMask: Int,
        val chhMask: Int,
        val ohhMask: Int,
        val tomMask: Int,
        val rimMask: Int,
        val percMask: Int,
        val rollSteps: Set<Int> = emptySet(),
        val kitRange: IntRange = 1..90
    )

    private fun maskToSteps(mask: Int): List<Boolean> =
        List(16) { step -> ((mask shr step) and 1) == 1 }

    // 16-step bitmask builder: step 0..15 -> bit 0..15
    private fun bits(vararg activeSteps: Int): Int {
        var m = 0
        for (s in activeSteps) {
            if (s in 0..15) m = m or (1 shl s)
        }
        return m
    }

    private val classicFunkSeeds = listOf(
        SeedArchetype(
            "Amen Brother 1969", "The Winstons — Amen, Brother", 136f, 0.07f,
            kickMask = bits(0, 2, 10, 11),
            snareMask = bits(4, 7, 9, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 12, 14),
            ohhMask = bits(10),
            tomMask = 0,
            rimMask = bits(7, 9),
            percMask = bits(2, 6, 14),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Funky Drummer Pocket", "James Brown / Clyde Stubblefield", 100f, 0.14f,
            kickMask = bits(0, 2, 6, 10, 13),
            snareMask = bits(4, 7, 9, 11, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 1, 2, 3, 4, 5, 6, 8, 9, 10, 12, 14, 15),
            ohhMask = bits(7, 13),
            tomMask = 0,
            rimMask = bits(7, 11, 15),
            percMask = bits(8),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Think (About It)", "Lyn Collins — Think Break", 112f, 0.11f,
            kickMask = bits(0, 3, 6, 8, 11),
            snareMask = bits(4, 12, 14),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 10, 15),
            tomMask = bits(14, 15),
            rimMask = bits(5, 9),
            percMask = bits(0, 4, 8, 12),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Apache Bongo Break", "Incredible Bongo Band — Apache", 115f, 0.09f,
            kickMask = bits(0, 3, 8, 10),
            snareMask = bits(4, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(6, 14),
            tomMask = bits(2, 6, 9, 11, 14),
            rimMask = bits(1, 5, 13),
            percMask = bits(0, 2, 5, 7, 10, 13),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Impeach The President", "The Honey Drippers — Open Snare", 96f, 0.16f,
            kickMask = bits(0, 7, 8, 14),
            snareMask = bits(4, 12),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(10),
            tomMask = 0,
            rimMask = bits(15),
            percMask = bits(6),
            kitRange = 31..40
        ),
        SeedArchetype(
            "Ashley's Roachclip", "The Soul Searchers — Tight Groove", 98f, 0.13f,
            kickMask = bits(0, 3, 8, 10, 15),
            snareMask = bits(4, 12),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 14),
            tomMask = bits(13),
            rimMask = bits(1, 5, 9, 13),
            percMask = bits(3, 7, 11, 15),
            kitRange = 71..80
        ),
        SeedArchetype(
            "It's A New Day", "Skull Snaps — Crisp Snap", 95f, 0.12f,
            kickMask = bits(0, 2, 8, 11),
            snareMask = bits(4, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(14),
            tomMask = 0,
            rimMask = bits(9),
            percMask = 0,
            kitRange = 71..80
        ),
        SeedArchetype(
            "Synthetic Substitution", "Melvin Bliss — Stomp Break", 92f, 0.15f,
            kickMask = bits(0, 3, 5, 8, 10),
            snareMask = bits(4, 12, 14),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(7, 15),
            tomMask = bits(13, 15),
            rimMask = 0,
            percMask = bits(2, 10),
            kitRange = 61..70
        ),
        SeedArchetype(
            "Cold Sweat Swing", "James Brown — Purdie Heritage", 104f, 0.18f,
            kickMask = bits(0, 6, 10),
            snareMask = bits(4, 9, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 2, 3, 4, 6, 8, 10, 11, 12, 14),
            ohhMask = bits(2, 10),
            tomMask = bits(14),
            rimMask = bits(7, 11),
            percMask = bits(5),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Hot Pants Ride", "Bobby Byrd — Funk Ride Break", 108f, 0.12f,
            kickMask = bits(0, 3, 8, 10),
            snareMask = bits(4, 7, 12, 15),
            clapMask = bits(4, 12),
            chhMask = bits(0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 14),
            ohhMask = bits(6, 14),
            tomMask = 0,
            rimMask = bits(3, 11),
            percMask = bits(1, 5, 9, 13),
            kitRange = 71..80
        )
    )

    private val jungleDnbSeeds = listOf(
        SeedArchetype(
            "Amen Jungle Roller", "94 UK Ragga Amen Chop", 172f, 0.04f,
            kickMask = bits(0, 2, 10),
            snareMask = bits(4, 7, 9, 12, 14, 15),
            clapMask = 0,
            chhMask = bits(0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 13, 14),
            ohhMask = bits(6, 14),
            tomMask = 0,
            rimMask = bits(7, 9),
            percMask = bits(11),
            rollSteps = setOf(14, 15),
            kitRange = 41..50
        ),
        SeedArchetype(
            "Two-Step Liquid DnB", "Hospital-Style Rolling Break", 174f, 0.03f,
            kickMask = bits(0, 10),
            snareMask = bits(4, 12),
            clapMask = bits(4),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = 0,
            rimMask = bits(7, 9, 15),
            percMask = bits(3, 11, 13),
            kitRange = 41..50
        ),
        SeedArchetype(
            "Tramen Neurofunk", "Trace & Dom Amen-Think Hybrid", 174f, 0.02f,
            kickMask = bits(0, 6, 10),
            snareMask = bits(4, 7, 12, 15),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 3, 4, 6, 8, 10, 11, 12, 14),
            ohhMask = bits(2, 14),
            tomMask = bits(13),
            rimMask = bits(9, 15),
            percMask = bits(1, 5, 13),
            rollSteps = setOf(15),
            kitRange = 41..50
        ),
        SeedArchetype(
            "Think Jungle Rush", "Lyn Collins High-Tempo Sliced", 170f, 0.05f,
            kickMask = bits(0, 3, 10),
            snareMask = bits(4, 9, 12, 14),
            clapMask = bits(4, 12),
            chhMask = bits(0, 1, 2, 4, 6, 8, 9, 10, 12, 14, 15),
            ohhMask = bits(6, 15),
            tomMask = 0,
            rimMask = bits(7, 11),
            percMask = bits(0, 4, 8, 12),
            rollSteps = setOf(12, 14),
            kitRange = 41..50
        ),
        SeedArchetype(
            "Darkcore Mentasm Step", "93 Warehouse Breakbeat", 166f, 0.06f,
            kickMask = bits(0, 3, 6, 11),
            snareMask = bits(4, 12, 15),
            clapMask = bits(12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(14),
            tomMask = bits(8, 9, 14),
            rimMask = bits(7),
            percMask = bits(2, 10),
            kitRange = 41..50
        )
    )

    private val boombapSeeds = listOf(
        SeedArchetype(
            "MPC60 Dusty Crate", "Dilla Unquantized 90s Pocket", 88f, 0.24f,
            kickMask = bits(0, 3, 7, 10, 13),
            snareMask = bits(4, 12),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(14),
            tomMask = 0,
            rimMask = bits(9, 15),
            percMask = bits(5),
            kitRange = 31..40
        ),
        SeedArchetype(
            "Queensbridge Grime Break", "95 East Coast Hard Boom-Bap", 91f, 0.17f,
            kickMask = bits(0, 2, 8, 10, 11),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(6),
            tomMask = 0,
            rimMask = bits(15),
            percMask = bits(3, 13),
            kitRange = 31..40
        ),
        SeedArchetype(
            "Jazz Brush Vinyl Loop", "Blue Note Dusty Crate Chop", 84f, 0.26f,
            kickMask = bits(0, 6, 10, 14),
            snareMask = bits(4, 9, 12, 15),
            clapMask = 0,
            chhMask = bits(0, 2, 3, 4, 6, 8, 10, 11, 12, 14),
            ohhMask = bits(2, 10),
            tomMask = bits(13),
            rimMask = bits(7, 11),
            percMask = bits(1, 5),
            kitRange = 61..70
        ),
        SeedArchetype(
            "SP-1200 Crunch Chop", "12-Bit Grit Hip-Hop Break", 94f, 0.19f,
            kickMask = bits(0, 3, 8, 13),
            snareMask = bits(4, 12, 14),
            clapMask = bits(4),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(10, 15),
            tomMask = bits(15),
            rimMask = bits(7, 9),
            percMask = bits(6),
            kitRange = 31..40
        ),
        SeedArchetype(
            "West Coast G-Funk Break", "Cali Bounce 96 BPM", 96f, 0.20f,
            kickMask = bits(0, 7, 10, 14),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(14),
            tomMask = bits(11, 13),
            rimMask = bits(6),
            percMask = bits(2, 8),
            kitRange = 31..40
        )
    )

    private val dubstepDrumstepSeeds = listOf(
        SeedArchetype(
            "140 Half-Time Skank", "UK Croydon Dubstep Weight", 140f, 0.04f,
            kickMask = bits(0, 10),
            snareMask = bits(8),
            clapMask = bits(8),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(4, 12),
            tomMask = bits(14, 15),
            rimMask = bits(6, 13),
            percMask = bits(2, 10),
            kitRange = 1..10
        ),
        SeedArchetype(
            "Melodic Dubstep Acoustic", "Heavy Half-Time Live Fill", 142f, 0.03f,
            kickMask = bits(0, 3, 10, 14),
            snareMask = bits(8, 15),
            clapMask = bits(8),
            chhMask = bits(0, 1, 2, 4, 6, 8, 10, 12, 14, 15),
            ohhMask = bits(4, 12),
            tomMask = bits(13, 14, 15),
            rimMask = bits(5),
            percMask = bits(2, 6, 10),
            rollSteps = setOf(15),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Riddim Trench Bounce", "Quarter-Note Sub & Clap", 140f, 0.02f,
            kickMask = bits(0, 4, 12),
            snareMask = bits(8),
            clapMask = bits(8),
            chhMask = bits(2, 6, 10, 14),
            ohhMask = bits(0, 4, 12),
            tomMask = 0,
            rimMask = bits(15),
            percMask = bits(1, 5, 9, 13),
            kitRange = 1..10
        ),
        SeedArchetype(
            "Drumstep Half-Time Slam", "172 BPM Halftime Tearout", 172f, 0.03f,
            kickMask = bits(0, 6, 10, 14),
            snareMask = bits(8, 15),
            clapMask = bits(8),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(4, 12),
            tomMask = bits(14),
            rimMask = bits(3, 11),
            percMask = bits(2, 10),
            rollSteps = setOf(14, 15),
            kitRange = 41..50
        ),
        SeedArchetype(
            "Brostep Arena Stomp", "Compressed Room Kit 145", 145f, 0.02f,
            kickMask = bits(0, 3, 10),
            snareMask = bits(8, 13),
            clapMask = bits(8),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(6, 14),
            tomMask = bits(14, 15),
            rimMask = bits(11),
            percMask = bits(0, 8),
            kitRange = 21..30
        )
    )

    private val glitchElectroSeeds = listOf(
        SeedArchetype(
            "Glitch Hop Wonky 110", "Off-Grid Neuro Glitch Break", 110f, 0.19f,
            kickMask = bits(0, 3, 6, 11, 14),
            snareMask = bits(4, 12, 15),
            clapMask = bits(4, 12),
            chhMask = bits(1, 2, 5, 7, 9, 10, 13),
            ohhMask = bits(8),
            tomMask = bits(14),
            rimMask = bits(3, 7, 15),
            percMask = bits(0, 5, 11, 13),
            rollSteps = setOf(7, 15),
            kitRange = 81..90
        ),
        SeedArchetype(
            "Electro-Funk 808 Robot", "Planet Rock Cyborg Break", 126f, 0.02f,
            kickMask = bits(0, 3, 6, 10, 14),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12, 15),
            chhMask = bits(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
            ohhMask = bits(2, 10),
            tomMask = bits(13, 14, 15),
            rimMask = bits(1, 9),
            percMask = bits(0, 3, 6, 9, 12),
            kitRange = 51..60
        ),
        SeedArchetype(
            "IDM Modular Stutter", "Micro-Edit Ratchet Break", 128f, 0.08f,
            kickMask = bits(0, 5, 9, 14),
            snareMask = bits(4, 7, 12, 15),
            clapMask = bits(11),
            chhMask = bits(0, 1, 3, 6, 8, 10, 11, 13, 15),
            ohhMask = bits(2, 14),
            tomMask = bits(6, 13),
            rimMask = bits(2, 8, 10),
            percMask = bits(1, 4, 7, 12, 15),
            rollSteps = setOf(3, 11, 15),
            kitRange = 81..90
        ),
        SeedArchetype(
            "Electro House Snap", "Complextro Sidechain Break", 128f, 0.01f,
            kickMask = bits(0, 4, 8, 12),
            snareMask = bits(4, 12, 15),
            clapMask = bits(4, 12),
            chhMask = bits(1, 2, 5, 6, 9, 10, 13, 14),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = bits(14),
            rimMask = bits(7, 15),
            percMask = bits(3, 11),
            kitRange = 11..20
        ),
        SeedArchetype(
            "Miami Bass 808 Break", "Trunk Booming Electro Beat", 132f, 0.03f,
            kickMask = bits(0, 3, 6, 8, 11, 14),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 14),
            ohhMask = bits(7, 15),
            tomMask = bits(13, 15),
            rimMask = bits(3, 11),
            percMask = bits(2, 10),
            kitRange = 1..10
        )
    )

    private val houseNuDiscoSeeds = listOf(
        SeedArchetype(
            "French Touch Filter Loop", "Filtered 70s Disco Break", 122f, 0.10f,
            kickMask = bits(0, 4, 8, 12),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = bits(15),
            rimMask = bits(7, 11),
            percMask = bits(1, 5, 9, 13),
            kitRange = 11..20
        ),
        SeedArchetype(
            "Jackin' House Shuffle", "Chicago Swing Drum Loop", 125f, 0.18f,
            kickMask = bits(0, 4, 8, 12),
            snareMask = bits(4, 12, 15),
            clapMask = bits(4, 12),
            chhMask = bits(0, 1, 3, 4, 5, 7, 8, 9, 11, 12, 13, 15),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = bits(11, 14),
            rimMask = bits(3, 13),
            percMask = bits(6, 10),
            kitRange = 11..20
        ),
        SeedArchetype(
            "Nu-Disco Live Kit", "Tight Analog Studio Groove", 118f, 0.12f,
            kickMask = bits(0, 4, 8, 10, 12),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 3, 4, 6, 8, 10, 11, 12, 14),
            ohhMask = bits(2, 6, 14),
            tomMask = bits(14, 15),
            rimMask = bits(9),
            percMask = bits(1, 5, 9, 13),
            kitRange = 51..60
        ),
        SeedArchetype(
            "Afro-House Organic Top", "Tribal Conga & Shaker Break", 121f, 0.14f,
            kickMask = bits(0, 4, 8, 12),
            snareMask = bits(12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 10),
            tomMask = bits(3, 6, 11, 14),
            rimMask = bits(1, 5, 9, 13),
            percMask = bits(0, 3, 5, 7, 8, 11, 14, 15),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Garage Organ House Break", "909 Swing Hat Groove", 126f, 0.16f,
            kickMask = bits(0, 4, 7, 8, 12),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = bits(13),
            rimMask = bits(3, 11, 15),
            percMask = bits(5, 9),
            kitRange = 11..20
        )
    )

    private val trapUkgSeeds = listOf(
        SeedArchetype(
            "Atlanta 808 Hat-Roll", "Triplet Ratchet Trap Break", 140f, 0.04f,
            kickMask = bits(0, 3, 6, 10, 13),
            snareMask = bits(8),
            clapMask = bits(8),
            chhMask = bits(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
            ohhMask = bits(4, 12),
            tomMask = 0,
            rimMask = bits(6, 14),
            percMask = bits(3, 11, 15),
            rollSteps = setOf(5, 7, 13, 14),
            kitRange = 1..10
        ),
        SeedArchetype(
            "UK Garage 2-Step", "Skippy South London Shuffle", 132f, 0.22f,
            kickMask = bits(0, 6, 10),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 2, 3, 4, 6, 7, 8, 10, 11, 12, 14, 15),
            ohhMask = bits(2, 14),
            tomMask = bits(13),
            rimMask = bits(1, 5, 9, 13),
            percMask = bits(3, 11),
            kitRange = 11..20
        ),
        SeedArchetype(
            "Grime Eskimo 140", "London Sub & Rimshot Break", 140f, 0.05f,
            kickMask = bits(0, 3, 6, 11),
            snareMask = bits(8, 14),
            clapMask = bits(8),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(4, 12),
            tomMask = bits(15),
            rimMask = bits(2, 5, 10, 13),
            percMask = bits(1, 7, 9),
            kitRange = 1..10
        ),
        SeedArchetype(
            "Future Bass Arena Chop", "Lush Big-Snare Syncopated Break", 144f, 0.08f,
            kickMask = bits(0, 3, 6, 10, 14),
            snareMask = bits(8, 15),
            clapMask = bits(8),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 10),
            tomMask = bits(13, 14, 15),
            rimMask = bits(5, 11),
            percMask = bits(4, 12),
            rollSteps = setOf(14),
            kitRange = 51..60
        ),
        SeedArchetype(
            "UK Drill Sliding Hats", "Syncopated Snare on Beat 3.5", 142f, 0.06f,
            kickMask = bits(0, 3, 10, 14),
            snareMask = bits(6, 13),
            clapMask = bits(6, 13),
            chhMask = bits(0, 2, 3, 5, 6, 8, 9, 11, 12, 14, 15),
            ohhMask = bits(4, 10),
            tomMask = 0,
            rimMask = bits(7, 15),
            percMask = bits(1, 9),
            rollSteps = setOf(7, 11),
            kitRange = 1..10
        )
    )

    private val rockWorldSeeds = listOf(
        SeedArchetype(
            "When The Levee Kit", "Heavy Arena Bonham Room Break", 96f, 0.09f,
            kickMask = bits(0, 3, 7, 8, 10),
            snareMask = bits(4, 12),
            clapMask = 0,
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(6, 14),
            tomMask = bits(13, 15),
            rimMask = 0,
            percMask = bits(0, 8),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Billie Squier Big Beat", "Stadium Stomp & Clap Break", 92f, 0.05f,
            kickMask = bits(0, 2, 8, 10),
            snareMask = bits(4, 12),
            clapMask = bits(4, 12),
            chhMask = bits(0, 4, 8, 12),
            ohhMask = bits(2, 6, 10, 14),
            tomMask = bits(14, 15),
            rimMask = 0,
            percMask = bits(4, 12),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Lagos Afrobeat Tony", "Polyrhythmic Shekere & Rim Break", 116f, 0.14f,
            kickMask = bits(0, 4, 8, 10, 12),
            snareMask = bits(3, 6, 11, 14),
            clapMask = 0,
            chhMask = bits(0, 1, 2, 4, 5, 6, 8, 9, 10, 12, 13, 14),
            ohhMask = bits(7, 15),
            tomMask = bits(2, 9, 13),
            rimMask = bits(0, 3, 6, 10, 12),
            percMask = bits(1, 5, 8, 11, 14),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Latin Timbales Break", "Salsa-Funk Montuno Groove", 114f, 0.12f,
            kickMask = bits(0, 6, 8, 14),
            snareMask = bits(4, 10, 12),
            clapMask = bits(3, 6, 12),
            chhMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            ohhMask = bits(2, 10),
            tomMask = bits(5, 7, 13, 15),
            rimMask = bits(0, 3, 6, 10, 12),
            percMask = bits(1, 4, 9, 11, 14),
            kitRange = 71..80
        ),
        SeedArchetype(
            "Motorik Kraut Drive", "Straight 8th Analog Pulse Break", 132f, 0.01f,
            kickMask = bits(0, 2, 4, 6, 8, 10, 12, 14),
            snareMask = bits(4, 12),
            clapMask = 0,
            chhMask = bits(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
            ohhMask = bits(14),
            tomMask = bits(15),
            rimMask = bits(7, 15),
            percMask = bits(2, 10),
            kitRange = 51..60
        )
    )

    private val crateModifiers = listOf(
        "Original Tape", "Dry Studio", "Tape Saturate", "Ghost Shift", "Double Kick",
        "Hat Shuffle", "Crunch 12-Bit", "Tight Gate", "Fill End", "Clean Vinyl"
    )

    private val studioFlavors = listOf(
        "Vault", "Crate", "Reel", "Dub", "Chop",
        "Bus", "Raw", "Plate", "Mono", "Sub"
    )

    val allDrumbreaks: List<DrumbreakPreset> by lazy { buildCatalog400() }

    val byId: Map<String, DrumbreakPreset> by lazy {
        allDrumbreaks.associateBy { it.id }
    }

    fun uriFor(id: String): String = "$URI_PREFIX$id"

    fun extractIdFromUri(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith(URI_PREFIX)) path.removePrefix(URI_PREFIX).trim() else null
    }

    fun findById(id: String?): DrumbreakPreset? = if (id.isNullOrBlank()) null else byId[id]

    fun findByUri(path: String?): DrumbreakPreset? = findById(extractIdFromUri(path))

    fun byCategory(category: DrumbreakCategory): List<DrumbreakPreset> =
        allDrumbreaks.filter { it.category == category }

    private fun buildCatalog400(): List<DrumbreakPreset> {
        val result = ArrayList<DrumbreakPreset>(TOTAL_COUNT)
        val categoriesAndSeeds = listOf(
            DrumbreakCategory.CLASSIC_FUNK_SOUL to classicFunkSeeds,
            DrumbreakCategory.JUNGLE_DNB to jungleDnbSeeds,
            DrumbreakCategory.BOOMBAP_HIPHOP to boombapSeeds,
            DrumbreakCategory.DUBSTEP_DRUMSTEP to dubstepDrumstepSeeds,
            DrumbreakCategory.GLITCH_ELECTRO to glitchElectroSeeds,
            DrumbreakCategory.HOUSE_NUDISCO to houseNuDiscoSeeds,
            DrumbreakCategory.TRAP_UKG to trapUkgSeeds,
            DrumbreakCategory.ROCK_WORLD to rockWorldSeeds
        )

        var globalIdx = 1
        for ((category, seeds) in categoriesAndSeeds) {
            // Exactly 50 drumbreaks per category -> 8 * 50 = 400
            for (localIdx in 0 until 50) {
                val seed = seeds[localIdx % seeds.size]
                val cycle = localIdx / seeds.size // 0..9 when 5 seeds, or 0..4 when 10 seeds
                val modIdx = (localIdx * 3 + cycle) % crateModifiers.size
                val flavorIdx = (localIdx / 2 + cycle) % studioFlavors.size

                val variantLabel = if (localIdx < seeds.size) {
                    "Master"
                } else {
                    "${crateModifiers[modIdx]} • ${studioFlavors[flavorIdx]} ${(cycle + 1)}"
                }

                // Deterministically vary BPM, swing, kit, drive, and 16-step groove per entry
                val bpmDelta = ((localIdx * 5 + cycle * 3) % 9) - 4
                val bpm = (seed.baseBpm + bpmDelta).coerceIn(72f, 185f)
                val swing = (seed.baseSwing + ((localIdx % 5) - 2) * 0.02f).coerceIn(0f, 0.35f)
                val kitSpan = (seed.kitRange.last - seed.kitRange.first + 1).coerceAtLeast(1)
                val kitNum = seed.kitRange.first + ((localIdx * 7 + cycle) % kitSpan)
                val kitId = "kit_${kitNum.coerceIn(1, 90).toString().padStart(2, '0')}"
                val drive = (0.06f + ((localIdx % 7) * 0.045f)).coerceIn(0.05f, 0.42f)

                val kickArr = maskToSteps(seed.kickMask).toMutableList()
                val snareArr = maskToSteps(seed.snareMask).toMutableList()
                val clapArr = maskToSteps(seed.clapMask).toMutableList()
                val chhArr = maskToSteps(seed.chhMask).toMutableList()
                val ohhArr = maskToSteps(seed.ohhMask).toMutableList()
                val tomArr = maskToSteps(seed.tomMask).toMutableList()
                val rimArr = maskToSteps(seed.rimMask).toMutableList()
                val percArr = maskToSteps(seed.percMask).toMutableList()

                // Apply musical groove mutations so all 400 drumbreaks feel unique yet stay in-pocket
                val mut = localIdx % 10
                when (mut) {
                    1 -> {
                        snareArr[7] = true
                        snareArr[15] = !snareArr[15]
                    }
                    2 -> {
                        kickArr[10] = true
                        kickArr[14] = true
                    }
                    3 -> {
                        ohhArr[6] = true
                        ohhArr[14] = true
                        chhArr[6] = false
                    }
                    4 -> {
                        rimArr[3] = true
                        rimArr[11] = true
                        percArr[5] = true
                    }
                    5 -> {
                        tomArr[13] = true
                        tomArr[14] = true
                        tomArr[15] = true
                    }
                    6 -> {
                        kickArr[2] = !kickArr[2]
                        snareArr[9] = true
                    }
                    7 -> {
                        clapArr[4] = true
                        clapArr[12] = true
                        ohhArr[10] = true
                    }
                    8 -> {
                        for (s in listOf(1, 5, 9, 13)) chhArr[s] = true
                        percArr[15] = true
                    }
                    9 -> {
                        kickArr[6] = true
                        snareArr[14] = true
                        rimArr[7] = true
                    }
                }

                // Secondary cycle twist so repeats across cycles never mirror exact masks
                if (cycle > 0) {
                    val altStep = (cycle * 3 + 1) % 16
                    if (altStep != 0 && altStep != 4 && altStep != 8 && altStep != 12) {
                        percArr[altStep] = !percArr[altStep]
                    }
                    if (cycle % 2 == 1) {
                        chhArr[(cycle * 2 + 1) % 16] = true
                    }
                }

                val repeatSteps = if (seed.rollSteps.isNotEmpty() || category == DrumbreakCategory.TRAP_UKG || category == DrumbreakCategory.JUNGLE_DNB) {
                    val hatRepeats = MutableList(16) { step ->
                        when {
                            step in seed.rollSteps -> if (cycle % 2 == 0) 3 else 2
                            category == DrumbreakCategory.TRAP_UKG && step == (7 + cycle * 2) % 16 -> 3
                            category == DrumbreakCategory.JUNGLE_DNB && step == 15 -> 2
                            else -> 1
                        }
                    }
                    val snareRepeats = MutableList(16) { step ->
                        if (step == 15 && (mut == 5 || category == DrumbreakCategory.JUNGLE_DNB)) 2 else 1
                    }
                    mapOf(
                        DrumVoiceRole.CLOSED_HAT to hatRepeats,
                        DrumVoiceRole.SNARE to snareRepeats
                    )
                } else emptyMap()

                val stepMap = mapOf(
                    DrumVoiceRole.KICK to kickArr,
                    DrumVoiceRole.SNARE to snareArr,
                    DrumVoiceRole.CLAP to clapArr,
                    DrumVoiceRole.CLOSED_HAT to chhArr,
                    DrumVoiceRole.OPEN_HAT to ohhArr,
                    DrumVoiceRole.LOW_TOM to tomArr,
                    DrumVoiceRole.RIM to rimArr,
                    DrumVoiceRole.PERC to percArr
                )

                val id = "brk_${globalIdx.toString().padStart(3, '0')}"
                val name = "${seed.title} — $variantLabel"
                result.add(
                    DrumbreakPreset(
                        id = id,
                        index = globalIdx,
                        name = name,
                        category = category,
                        inspiredBy = seed.inspiredBy,
                        bpm = bpm,
                        swing = swing,
                        kitId = kitId,
                        drive = drive,
                        steps = stepMap,
                        stepRepeats = repeatSteps,
                        tags = listOf(category.label, "${bpm.toInt()} BPM", studioFlavors[flavorIdx])
                    )
                )
                globalIdx++
            }
        }
        return result
    }
}
