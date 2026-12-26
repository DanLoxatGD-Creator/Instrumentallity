package com.example.model

import androidx.compose.runtime.Immutable

enum class DrumbreakCategory(val label: String, val bpmRangeLabel: String) {
    CLASSIC_FUNK_SOUL("Classic Funk & Soul", "86–118 BPM"),
    JUNGLE_DNB("Jungle & DnB", "165–178 BPM"),
    BOOMBAP_HIPHOP("Boom-Bap & Hip-Hop", "80–98 BPM"),
    DUBSTEP_DRUMSTEP("Dubstep & Drumstep", "140 / 172 BPM"),
    GLITCH_ELECTRO("Glitch & Electro", "108–132 BPM"),
    HOUSE_NUDISCO("House & Nu-Disco", "118–128 BPM"),
    TRAP_UKG("Trap & UK Garage", "130–145 BPM"),
    ROCK_WORLD("Rock, Afro & World", "95–138 BPM")
}

@Immutable
data class DrumbreakPreset(
    val id: String,
    val index: Int,
    val name: String,
    val category: DrumbreakCategory,
    val inspiredBy: String,
    val bpm: Float,
    val swing: Float,
    val kitId: String,
    val drive: Float,
    val steps: Map<DrumVoiceRole, List<Boolean>>,
    val stepRepeats: Map<DrumVoiceRole, List<Int>> = emptyMap(),
    val tags: List<String> = emptyList()
)
