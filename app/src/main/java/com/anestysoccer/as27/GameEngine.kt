package com.anestysoccer.as27

import kotlin.math.*

class GameEngine {
    val fieldWidth = 1200f
    val fieldHeight = 700f

    val ball = Ball(position = Vector2D(fieldWidth / 2f, fieldHeight / 2f))
    val matchState = MatchState()

    val homePlayers = mutableListOf<Player>()
    val awayPlayers = mutableListOf<Player>()

    init {
        resetPositions()
    }

    fun resetPositions() {
        homePlayers.clear()
        awayPlayers.clear()

        // Home Team (Gauche)
        homePlayers.add(Player(1, "GK Lloris", TeamSide.HOME, Vector2D(80f, fieldHeight / 2f), Vector2D(0f, 0f), Vector2D(80f, fieldHeight / 2f), role = PlayerRole.GK))
        homePlayers.add(Player(2, "DEF Varane", TeamSide.HOME, Vector2D(250f, 200f), Vector2D(0f, 0f), Vector2D(250f, 200f), role = PlayerRole.DEF))
        homePlayers.add(Player(3, "DEF Saliba", TeamSide.HOME, Vector2D(250f, 500f), Vector2D(0f, 0f), Vector2D(250f, 500f), role = PlayerRole.DEF))
        homePlayers.add(Player(4, "MID Kanté", TeamSide.HOME, Vector2D(450f, 350f), Vector2D(0f, 0f), Vector2D(450f, 350f), role = PlayerRole.MID))
        homePlayers.add(Player(5, "FWD Mbappé", TeamSide.HOME, Vector2D(600f, 350f), Vector2D(0f, 0f), Vector2D(600f, 350f), role = PlayerRole.FWD))

        // Away Team (Droite - IA)
        awayPlayers.add(Player(101, "GK Alisson", TeamSide.AWAY, Vector2D(fieldWidth - 80f, fieldHeight / 2f), Vector2D(0f, 0f), Vector2D(fieldWidth - 80f, fieldHeight / 2f), role = PlayerRole.GK))
        awayPlayers.add(Player(102, "DEF Van Dijk", TeamSide.AWAY, Vector2D(fieldWidth - 250f, 200f), Vector2D(0f, 0f), Vector2D(fieldWidth - 250f, 200f), role = PlayerRole.DEF))
        awayPlayers.add(Player(103, "DEF Dias", TeamSide.AWAY, Vector2D(fieldWidth - 250f, 500f), Vector2D(0f, 0f), Vector2D(fieldWidth - 250f, 500f), role = PlayerRole.DEF))
        awayPlayers.add(Player(104, "MID De Bruyne", TeamSide.AWAY, Vector2D(fieldWidth - 450f, 350f), Vector2D(0f, 0f), Vector2D(fieldWidth - 450f, 350f), role = PlayerRole.MID))
        awayPlayers.add(Player(105, "FWD Haaland", TeamSide.AWAY, Vector2D(fieldWidth - 600f, 350f), Vector2D(0f, 0f), Vector2D(fieldWidth - 600f, 350f), role = PlayerRole.FWD))

        ball.position = Vector2D(fieldWidth / 2f, fieldHeight / 2f)
        ball.velocity = Vector2D(0f, 0f)
        ball.height = 0f
        ball.zVelocity = 0f
    }

    fun update(joystick: Vector2D, actionPass: Boolean, actionShoot: Boolean, actionSprint: Boolean, deltaTime: Float) {
        matchState.matchTime += deltaTime

        // Chrono & mi-temps
        if (matchState.matchTime > 180f) {
            matchState.matchTime = 0f
            matchState.half = if (matchState.half == 1) 2 else 1
            resetPositions()
        }

        // Mouvement Joueur Actif (Home)
        val activePlayer = homePlayers.find { it.id == matchState.activePlayerId } ?: homePlayers.last()
        val speedMultiplier = if (actionSprint && activePlayer.stamina > 10f) {
            activePlayer.stamina -= deltaTime * 15f
            1.5f
        } else {
            if (activePlayer.stamina < 100f) activePlayer.stamina += deltaTime * 5f
            1.0f
        }

        if (joystick.length() > 0.1f) {
            activePlayer.velocity = joystick.normalize().times(activePlayer.speed * speedMultiplier * 60f * deltaTime)
            activePlayer.position = activePlayer.position.plus(activePlayer.velocity)
        } else {
            activePlayer.velocity = Vector2D(0f, 0f)
        }

        // Gestion du ballon collé si le joueur le possède
        if (activePlayer.hasBall) {
            ball.position = activePlayer.position.plus(Vector2D(15f, 0f))
            ball.velocity = Vector2D(0f, 0f)

            if (actionPass) {
                activePlayer.hasBall = false
                ball.velocity = Vector2D(12f, (Math.random() * 4 - 2).toFloat())
            } else if (actionShoot) {
                activePlayer.hasBall = false
                ball.velocity = Vector2D(22f, (Math.random() * 2 - 1).toFloat())
            }
        } else {
            // Physique de la balle
            ball.position = ball.position.plus(ball.velocity)
            ball.velocity = ball.velocity.times(0.98f) // Friction

            // Collision avec le joueur actif pour ramasser le ballon
            if (ball.position.distanceTo(activePlayer.position) < 25f) {
                activePlayer.hasBall = true
                homePlayers.forEach { if (it.id != activePlayer.id) it.hasBall = false }
                awayPlayers.forEach { it.hasBall = false }
            }
        }

        // IA Coéquipiers & Adversaires
        updateAI(deltaTime)

        // Limites du terrain
        constrainToField(activePlayer)
        constrainToField(ball)

        // Gestion Buts
        checkGoals()
    }

    private fun updateAI(deltaTime: Float) {
        // IA simple pour l'équipe adverse (Away)
        for (ai in awayPlayers) {
            val distToBall = ai.position.distanceTo(ball.position)
            if (distToBall < 300f) {
                // Suivre le ballon
                val dir = ball.position.minus(ai.position).normalize()
                ai.velocity = dir.times(ai.speed * 55f * deltaTime)
                ai.position = ai.position.plus(ai.velocity)

                if (distToBall < 25f) {
                    ai.hasBall = true
                    ball.position = ai.position.minus(Vector2D(15f, 0f))
                    ball.velocity = Vector2D(0f, 0f)
                    // Tirer vers le but adverse (gauche)
                    if (ai.position.x < fieldWidth / 2f) {
                        ai.hasBall = false
                        ball.velocity = Vector2D(-18f, -2f)
                    }
                }
            } else {
                // Retour position de base
                val dir = ai.homePosition.minus(ai.position)
                if (dir.length() > 5f) {
                    ai.position = ai.position.plus(dir.normalize().times(2f))
                }
            }
        }

        // IA Coéquipiers Home (sauf joueur actif)
        for (p in homePlayers) {
            if (p.id != matchState.activePlayerId) {
                val target = p.homePosition.plus(Vector2D(ball.position.x * 0.1f, 0f))
                val dir = target.minus(p.position)
                if (dir.length() > 5f) {
                    p.position = p.position.plus(dir.normalize().times(2.5f))
                }
            }
        }
    }

    private fun constrainToField(player: Player) {
        player.position.x = player.position.x.coerceIn(40f, fieldWidth - 40f)
        player.position.y = player.position.y.coerceIn(40f, fieldHeight - 40f)
    }

    private fun constrainToField(b: Ball) {
        b.position.x = b.position.x.coerceIn(20f, fieldWidth - 20f)
        b.position.y = b.position.y.coerceIn(20f, fieldHeight - 20f)
    }

    private fun checkGoals() {
        // But à droite (Home marque)
        if (ball.position.x > fieldWidth - 40f && ball.position.y in 250f..450f) {
            matchState.homeScore++
            resetPositions()
        }
        // But à gauche (Away marque)
        else if (ball.position.x < 40f && ball.position.y in 250f..450f) {
            matchState.awayScore++
            resetPositions()
        }
    }
}
