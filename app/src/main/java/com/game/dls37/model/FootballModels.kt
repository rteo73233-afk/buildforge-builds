package com.game.dls37.model

import androidx.compose.ui.graphics.Color
import kotlin.math.hypot

data class Vec2(val x: Float = 0f, val y: Float = 0f) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vec2(x * scalar, y * scalar)

    fun length(): Float = hypot(x, y)

    fun normalized(): Vec2 {
        val len = length()
        return if (len > 0.0001f) Vec2(x / len, y / len) else Vec2(0f, 0f)
    }

    fun distanceTo(other: Vec2): Float = (other - this).length()
}

enum class Team {
    HOME, AWAY
}

enum class PlayerRole {
    GK, DEF, MID, FWD
}

enum class MatchPhase {
    MENU,
    KICKOFF,
    PLAYING,
    GOAL_SCORED,
    HALFTIME,
    FULLTIME
}

data class Player(
    val id: Int,
    val number: Int,
    val team: Team,
    val role: PlayerRole,
    val homeAnchor: Vec2,
    val pos: Vec2,
    val vel: Vec2 = Vec2(),
    val facing: Vec2 = if (team == Team.HOME) Vec2(1f, 0f) else Vec2(-1f, 0f),
    val stamina: Float = 1f,
    val kickCooldown: Float = 0f,
    val tackleCooldown: Float = 0f
)

data class Ball(
    val pos: Vec2 = Vec2(PITCH_WIDTH / 2f, PITCH_HEIGHT / 2f),
    val vel: Vec2 = Vec2(),
    val height: Float = 0f,
    val vz: Float = 0f,
    val lastTouchTeam: Team? = null,
    val lastTouchPlayerId: Int? = null
)

data class Particle(
    val pos: Vec2,
    val vel: Vec2,
    val color: Color,
    val radius: Float,
    val life: Float,
    val maxLife: Float
)

data class MatchStats(
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val homePasses: Int = 0,
    val homeShotsOnTarget: Int = 0,
    val awayShotsOnTarget: Int = 0
) {
    fun scoreMatch(): Int {
        return homeGoals * 100 + homePasses * 5 + homeShotsOnTarget * 15
    }
}

data class GameState(
    val phase: MatchPhase = MatchPhase.MENU,
    val half: Int = 1,
    val matchTimeSeconds: Float = 0f,
    val phaseTimer: Float = 0f,
    val players: List<Player> = emptyList(),
    val controlledPlayerId: Int = 5,
    val ball: Ball = Ball(),
    val particles: List<Particle> = emptyList(),
    val stats: MatchStats = MatchStats(),
    val bannerText: String = "",
    val lastScorerTeam: Team? = null
)

const val PITCH_WIDTH = 1200f
const val PITCH_HEIGHT = 720f
const val PITCH_MARGIN = 60f
const val GOAL_WIDTH = 180f
const val GOAL_DEPTH = 38f
const val PLAYER_RADIUS = 16f
const val BALL_RADIUS = 9f
const val HALF_DURATION_SECONDS = 60f