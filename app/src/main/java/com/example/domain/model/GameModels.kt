package com.example.domain.model

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी"),
    MARATHI("mr", "मराठी")
}

enum class GameMode(val activePlayersPerTeam: Int, val subsCount: Int, val defaultInningsSeconds: Int) {
    CLASSIC(activePlayersPerTeam = 9, subsCount = 3, defaultInningsSeconds = 180),
    QUICK(activePlayersPerTeam = 6, subsCount = 0, defaultInningsSeconds = 90),
    PRACTICE_CHASING(activePlayersPerTeam = 9, subsCount = 0, defaultInningsSeconds = 120),
    PRACTICE_DEFENDING(activePlayersPerTeam = 9, subsCount = 0, defaultInningsSeconds = 120)
}

enum class AiDifficulty {
    BEGINNER,
    INTERMEDIATE,
    ADVANCED
}

enum class PlayerRole {
    CHASER,
    DEFENDER,
    ALL_ROUNDER
}

enum class CameraMode {
    BROADCAST,
    FOLLOW,
    ACTION
}

data class PlayerAttributes(
    val speed: Int,        // 60..99
    val acceleration: Int,
    val stamina: Int,
    val agility: Int,
    val reaction: Int,
    val dodging: Int,
    val chasing: Int,
    val defending: Int,
    val turning: Int,
    val teamwork: Int
) {
    val overall: Int
        get() = (speed + acceleration + stamina + agility + reaction + dodging + chasing + defending + turning + teamwork) / 10
}

data class TeamPlayer(
    val id: String,
    val name: String,
    val jerseyNumber: Int,
    val role: PlayerRole,
    val isFemale: Boolean,
    val skinToneHex: Long,
    val attributes: PlayerAttributes
)

data class KhoTeam(
    val id: String,
    val name: String,
    val city: String,
    val shortCode: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val roster: List<TeamPlayer>,
    val startingIds: List<String>,
    val substituteIds: List<String>,
    val captainId: String
) {
    fun startingLineup(count: Int): List<TeamPlayer> {
        val starters = startingIds.mapNotNull { id -> roster.find { it.id == id } }
        return if (starters.size >= count) starters.take(count) else roster.take(count)
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val joystickScale: Float = 1.0f,       // 0.75f .. 1.35f
    val joystickSensitivity: Float = 1.0f, // 0.7f .. 1.5f
    val hapticsEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,          // 0f .. 1f
    val voiceCalloutsEnabled: Boolean = true,
    val highQualityGraphics: Boolean = true,
    val difficulty: AiDifficulty = AiDifficulty.INTERMEDIATE
)

data class MatchConfig(
    val mode: GameMode = GameMode.CLASSIC,
    val homeTeam: KhoTeam,
    val awayTeam: KhoTeam,
    val inningsDurationSeconds: Int = mode.defaultInningsSeconds,
    val difficulty: AiDifficulty = AiDifficulty.INTERMEDIATE,
    val playerChasesFirst: Boolean = true
)
