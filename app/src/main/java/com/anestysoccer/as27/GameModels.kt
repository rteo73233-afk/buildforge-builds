package com.anestysoccer.as27

enum class GameState {
    MENU, MATCH, PAUSED, GAME_OVER
}

enum class TeamSide {
    HOME, AWAY
}

data class Vector2D(var x: Float, var y: Float) {
    fun plus(v: Vector2D) = Vector2D(x + v.x, y + v.y)
    fun minus(v: Vector2D) = Vector2D(x - v.x, y - v.y)
    fun times(scalar: Float) = Vector2D(x * scalar, y * scalar)
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun normalize(): Vector2D {
        val len = length()
        return if (len > 0f) Vector2D(x / len, y / len) else Vector2D(0f, 0f)
    }
    fun distanceTo(other: Vector2D): Float = minus(other).length()
}

data class Player(
    val id: Int,
    val name: String,
    val side: TeamSide,
    var position: Vector2D,
    var velocity: Vector2D = Vector2D(0f, 0f),
    val homePosition: Vector2D,
    var stamina: Float = 100f,
    var hasBall: Boolean = false,
    val speed: Float = 4.2f,
    val role: PlayerRole
)

enum class PlayerRole {
    GK, DEF, MID, FWD
}

data class Ball(
    var position: Vector2D,
    var velocity: Vector2D = Vector2D(0f, 0f),
    var height: Float = 0f,
    var zVelocity: Float = 0f,
    var lastHolderId: Int = -1
)

data class MatchState(
    var homeScore: Int = 0,
    var awayScore: Int = 0,
    var matchTime: Float = 0f, // en secondes, ex: 90s pour un match complet
    var half: Int = 1,
    var possessionHome: Int = 50,
    var activePlayerId: Int = 10 // ID du joueur contrôlé
)
