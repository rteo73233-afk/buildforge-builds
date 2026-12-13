package com.game.dls37.engine

import androidx.compose.ui.graphics.Color
import com.game.dls37.model.BALL_RADIUS
import com.game.dls37.model.Ball
import com.game.dls37.model.GOAL_WIDTH
import com.game.dls37.model.GameState
import com.game.dls37.model.HALF_DURATION_SECONDS
import com.game.dls37.model.MatchPhase
import com.game.dls37.model.MatchStats
import com.game.dls37.model.PITCH_HEIGHT
import com.game.dls37.model.PITCH_MARGIN
import com.game.dls37.model.PITCH_WIDTH
import com.game.dls37.model.PLAYER_RADIUS
import com.game.dls37.model.Particle
import com.game.dls37.model.Player
import com.game.dls37.model.PlayerRole
import com.game.dls37.model.Team
import com.game.dls37.model.Vec2
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class FootballEngine {

    fun createInitialState(phase: MatchPhase = MatchPhase.MENU): GameState {
        return GameState(
            phase = phase,
            half = 1,
            matchTimeSeconds = 0f,
            phaseTimer = 1.2f,
            players = createLineup(),
            controlledPlayerId = 5,
            ball = Ball(pos = Vec2(PITCH_WIDTH / 2f, PITCH_HEIGHT / 2f)),
            stats = MatchStats(),
            bannerText = "COUP D'ENVOI"
        )
    }

    private fun createLineup(): List<Player> {
        val cy = PITCH_HEIGHT / 2f
        val homePlayers = listOf(
            Player(1, 1, Team.HOME, PlayerRole.GK, Vec2(PITCH_MARGIN + 26f, cy), Vec2(PITCH_MARGIN + 26f, cy)),
            Player(2, 4, Team.HOME, PlayerRole.DEF, Vec2(280f, cy - 130f), Vec2(280f, cy - 130f)),
            Player(3, 5, Team.HOME, PlayerRole.DEF, Vec2(280f, cy + 130f), Vec2(280f, cy + 130f)),
            Player(4, 8, Team.HOME, PlayerRole.MID, Vec2(450f, cy - 60f), Vec2(450f, cy - 60f)),
            Player(5, 10, Team.HOME, PlayerRole.FWD, Vec2(555f, cy), Vec2(555f, cy))
        )
        val awayPlayers = listOf(
            Player(6, 1, Team.AWAY, PlayerRole.GK, Vec2(PITCH_WIDTH - PITCH_MARGIN - 26f, cy), Vec2(PITCH_WIDTH - PITCH_MARGIN - 26f, cy)),
            Player(7, 3, Team.AWAY, PlayerRole.DEF, Vec2(PITCH_WIDTH - 280f, cy - 130f), Vec2(PITCH_WIDTH - 280f, cy - 130f)),
            Player(8, 6, Team.AWAY, PlayerRole.DEF, Vec2(PITCH_WIDTH - 280f, cy + 130f), Vec2(PITCH_WIDTH - 280f, cy + 130f)),
            Player(9, 7, Team.AWAY, PlayerRole.MID, Vec2(PITCH_WIDTH - 450f, cy + 60f), Vec2(PITCH_WIDTH - 450f, cy + 60f)),
            Player(10, 9, Team.AWAY, PlayerRole.FWD, Vec2(PITCH_WIDTH - 555f, cy), Vec2(PITCH_WIDTH - 555f, cy))
        )
        return homePlayers + awayPlayers
    }

    private fun resetPositions(state: GameState, nextPhase: MatchPhase, banner: String): GameState {
        return state.copy(
            phase = nextPhase,
            phaseTimer = 1.4f,
            players = createLineup(),
            controlledPlayerId = 5,
            ball = Ball(pos = Vec2(PITCH_WIDTH / 2f, PITCH_HEIGHT / 2f)),
            bannerText = banner
        )
    }

    fun update(
        state: GameState,
        dt: Float,
        joystick: Vec2,
        sprint: Boolean,
        passPressed: Boolean,
        shootPressed: Boolean,
        switchPressed: Boolean
    ): GameState {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        val updatedParticles = updateParticles(state.particles, clampedDt)

        return when (state.phase) {
            MatchPhase.MENU, MatchPhase.HALFTIME, MatchPhase.FULLTIME -> {
                state.copy(particles = updatedParticles)
            }

            MatchPhase.KICKOFF -> {
                val timer = state.phaseTimer - clampedDt
                if (timer <= 0f) {
                    state.copy(
                        phase = MatchPhase.PLAYING,
                        phaseTimer = 0f,
                        bannerText = "",
                        particles = updatedParticles
                    )
                } else {
                    state.copy(phaseTimer = timer, particles = updatedParticles)
                }
            }

            MatchPhase.GOAL_SCORED -> {
                val timer = state.phaseTimer - clampedDt
                val movedBall = updateBallPhysics(state.ball, clampedDt)
                if (timer <= 0f) {
                    resetPositions(
                        state.copy(particles = updatedParticles),
                        MatchPhase.KICKOFF,
                        "REPRISE DU JEU"
                    )
                } else {
                    state.copy(
                        phaseTimer = timer,
                        ball = movedBall,
                        particles = updatedParticles
                    )
                }
            }

            MatchPhase.PLAYING -> {
                updatePlaying(
                    state.copy(particles = updatedParticles),
                    clampedDt,
                    joystick,
                    sprint,
                    passPressed,
                    shootPressed,
                    switchPressed
                )
            }
        }
    }

    private fun updatePlaying(
        state: GameState,
        dt: Float,
        joystick: Vec2,
        sprint: Boolean,
        passPressed: Boolean,
        shootPressed: Boolean,
        switchPressed: Boolean
    ): GameState {
        val newTime = state.matchTimeSeconds + dt
        if (newTime >= HALF_DURATION_SECONDS) {
            return if (state.half == 1) {
                resetPositions(
                    state.copy(
                        half = 2,
                        matchTimeSeconds = 0f,
                        bannerText = "MI-TEMPS"
                    ),
                    MatchPhase.HALFTIME,
                    "MI-TEMPS"
                )
            } else {
                state.copy(
                    phase = MatchPhase.FULLTIME,
                    matchTimeSeconds = HALF_DURATION_SECONDS,
                    bannerText = "FIN DU MATCH"
                )
            }
        }

        var controlledId = state.controlledPlayerId
        if (switchPressed) {
            controlledId = findBestSwitchPlayer(state.players, state.ball.pos, controlledId)
        }

        var ball = state.ball
        var stats = state.stats
        var particles = state.particles
        val updatedPlayers = mutableListOf<Player>()

        val homeHasBall = ball.lastTouchTeam == Team.HOME &&
            state.players.any { it.team == Team.HOME && it.pos.distanceTo(ball.pos) < 42f }

        for (player in state.players) {
            val pCooldown = max(0f, player.kickCooldown - dt)
            val tCooldown = max(0f, player.tackleCooldown - dt)

            val moved = if (player.id == controlledId) {
                updateControlledPlayer(player.copy(kickCooldown = pCooldown, tackleCooldown = tCooldown), dt, joystick, sprint)
            } else {
                updateAiPlayer(player.copy(kickCooldown = pCooldown, tackleCooldown = tCooldown), dt, ball, homeHasBall)
            }

            val distToBall = moved.pos.distanceTo(ball.pos)
            var finalPlayer = moved

            if (distToBall < PLAYER_RADIUS + BALL_RADIUS + 4f && moved.kickCooldown <= 0f && ball.height < 28f) {
                if (moved.id == controlledId) {
                    if (shootPressed) {
                        val goalTarget = Vec2(PITCH_WIDTH - PITCH_MARGIN, PITCH_HEIGHT / 2f + Random.nextFloat() * 90f - 45f)
                        val dir = if (joystick.length() > 0.25f) {
                            Vec2(max(0.35f, joystick.x), joystick.y).normalized()
                        } else {
                            (goalTarget - moved.pos).normalized()
                        }
                        ball = ball.copy(
                            vel = dir * 680f,
                            vz = 175f,
                            lastTouchTeam = Team.HOME,
                            lastTouchPlayerId = moved.id
                        )
                        finalPlayer = moved.copy(kickCooldown = 0.35f, facing = dir)
                        particles = particles + spawnKickParticles(ball.pos, Color(0xFFFFD54F), 10)
                        if (moved.pos.x > PITCH_WIDTH * 0.45f) {
                            stats = stats.copy(homeShotsOnTarget = stats.homeShotsOnTarget + 1)
                        }
                    } else if (passPressed) {
                        val target = findPassTarget(moved, state.players, joystick)
                        val dir = if (target != null) {
                            (target.pos + target.vel * 0.22f - moved.pos).normalized()
                        } else {
                            moved.facing
                        }
                        val passSpeed = if (target != null) {
                            (moved.pos.distanceTo(target.pos) * 1.45f).coerceIn(340f, 560f)
                        } else {
                            420f
                        }
                        ball = ball.copy(
                            vel = dir * passSpeed,
                            vz = 45f,
                            lastTouchTeam = Team.HOME,
                            lastTouchPlayerId = moved.id
                        )
                        finalPlayer = moved.copy(kickCooldown = 0.28f, facing = dir)
                        particles = particles + spawnKickParticles(ball.pos, Color.White, 6)
                        stats = stats.copy(homePasses = stats.homePasses + 1)
                    } else {
                        val dribbleDir = if (moved.vel.length() > 10f) moved.vel.normalized() else moved.facing
                        val targetBallPos = moved.pos + dribbleDir * (PLAYER_RADIUS + BALL_RADIUS + 2f)
                        ball = ball.copy(
                            pos = targetBallPos,
                            vel = moved.vel * 1.05f,
                            lastTouchTeam = Team.HOME,
                            lastTouchPlayerId = moved.id
                        )
                    }
                } else {
                    val aiResult = handleAiBallTouch(moved, ball, state.players)
                    ball = aiResult.first
                    finalPlayer = aiResult.second
                    if (aiResult.third) {
                        stats = stats.copy(awayShotsOnTarget = stats.awayShotsOnTarget + 1)
                    }
                }
            }

            updatedPlayers.add(finalPlayer)
        }

        ball = updateBallPhysics(ball, dt)

        val goalScored = checkGoal(ball)
        if (goalScored != null) {
            val newStats = if (goalScored == Team.HOME) {
                stats.copy(homeGoals = stats.homeGoals + 1)
            } else {
                stats.copy(awayGoals = stats.awayGoals + 1)
            }
            val goalParticles = spawnKickParticles(
                ball.pos,
                if (goalScored == Team.HOME) Color(0xFF00E676) else Color(0xFFFF5252),
                28
            )
            return state.copy(
                phase = MatchPhase.GOAL_SCORED,
                phaseTimer = 2.0f,
                matchTimeSeconds = newTime,
                players = updatedPlayers,
                controlledPlayerId = controlledId,
                ball = ball.copy(vel = ball.vel * 0.25f),
                particles = particles + goalParticles,
                stats = newStats,
                lastScorerTeam = goalScored,
                bannerText = if (goalScored == Team.HOME) "BUT ! FC CODESCOPE 37" else "BUT ADVERSE !"
            )
        }

        return state.copy(
            matchTimeSeconds = newTime,
            players = updatedPlayers,
            controlledPlayerId = controlledId,
            ball = ball,
            particles = particles,
            stats = stats
        )
    }

    private fun updateControlledPlayer(
        player: Player,
        dt: Float,
        joystick: Vec2,
        sprint: Boolean
    ): Player {
        val inputLen = joystick.length()
        val canSprint = sprint && player.stamina > 0.08f && inputLen > 0.1f
        val maxSpeed = if (canSprint) 275f else 195f
        val newStamina = if (canSprint) {
            max(0f, player.stamina - dt * 0.34f)
        } else {
            min(1f, player.stamina + dt * 0.18f)
        }

        val desiredVel = if (inputLen > 0.08f) joystick.normalized() * (maxSpeed * min(1f, inputLen)) else Vec2()
        val newPos = clampToPitch(player.pos + desiredVel * dt)
        val newFacing = if (desiredVel.length() > 10f) desiredVel.normalized() else player.facing

        return player.copy(
            pos = newPos,
            vel = desiredVel,
            facing = newFacing,
            stamina = newStamina
        )
    }

    private fun updateAiPlayer(
        player: Player,
        dt: Float,
        ball: Ball,
        homeHasBall: Boolean
    ): Player {
        val cy = PITCH_HEIGHT / 2f
        val targetPos = when (player.role) {
            PlayerRole.GK -> {
                val gkX = if (player.team == Team.HOME) PITCH_MARGIN + 26f else PITCH_WIDTH - PITCH_MARGIN - 26f
                val gkY = ball.pos.y.coerceIn(cy - GOAL_WIDTH / 2f + 16f, cy + GOAL_WIDTH / 2f - 16f)
                Vec2(gkX, gkY)
            }
            else -> {
                val distToBall = player.pos.distanceTo(ball.pos)
                val isTeamInPossession = (player.team == Team.HOME && homeHasBall) || (player.team == Team.AWAY && !homeHasBall)
                if (player.team == Team.AWAY && distToBall < 210f) {
                    ball.pos
                } else if (player.team == Team.HOME && !homeHasBall && distToBall < 140f) {
                    ball.pos
                } else {
                    val shiftX = if (isTeamInPossession) {
                        if (player.team == Team.HOME) 140f else -140f
                    } else {
                        if (player.team == Team.HOME) -60f else 60f
                    }
                    val ballInfluenceY = (ball.pos.y - cy) * 0.35f
                    Vec2(
                        (player.homeAnchor.x + shiftX).coerceIn(PITCH_MARGIN + 50f, PITCH_WIDTH - PITCH_MARGIN - 50f),
                        (player.homeAnchor.y + ballInfluenceY).coerceIn(PITCH_MARGIN + 30f, PITCH_HEIGHT - PITCH_MARGIN - 30f)
                    )
                }
            }
        }

        val diff = targetPos - player.pos
        val speed = if (player.role == PlayerRole.GK) 165f else 172f
        val vel = if (diff.length() > 8f) diff.normalized() * speed else Vec2()
        val newPos = clampToPitch(player.pos + vel * dt)
        val facing = if (vel.length() > 5f) vel.normalized() else (ball.pos - newPos).normalized()

        return player.copy(pos = newPos, vel = vel, facing = facing)
    }

    private fun handleAiBallTouch(
        player: Player,
        ball: Ball,
        allPlayers: List<Player>
    ): Triple<Ball, Player, Boolean> {
        if (player.team == Team.HOME) {
            val target = findPassTarget(player, allPlayers, Vec2(1f, 0f))
            val dir = if (target != null) (target.pos - player.pos).normalized() else Vec2(1f, 0f)
            return Triple(
                ball.copy(vel = dir * 420f, vz = 35f, lastTouchTeam = Team.HOME, lastTouchPlayerId = player.id),
                player.copy(kickCooldown = 0.45f, facing = dir),
                false
            )
        } else {
            val homeGoal = Vec2(PITCH_MARGIN, PITCH_HEIGHT / 2f)
            val distToGoal = player.pos.distanceTo(homeGoal)
            return if (player.role == PlayerRole.GK) {
                val clearDir = Vec2(-1f, (Random.nextFloat() - 0.5f) * 0.8f).normalized()
                Triple(
                    ball.copy(vel = clearDir * 520f, vz = 130f, lastTouchTeam = Team.AWAY, lastTouchPlayerId = player.id),
                    player.copy(kickCooldown = 0.6f, facing = clearDir),
                    false
                )
            } else if (distToGoal < 360f) {
                val shootDir = (homeGoal + Vec2(0f, (Random.nextFloat() - 0.5f) * 80f) - player.pos).normalized()
                Triple(
                    ball.copy(vel = shootDir * 560f, vz = 110f, lastTouchTeam = Team.AWAY, lastTouchPlayerId = player.id),
                    player.copy(kickCooldown = 0.55f, facing = shootDir),
                    true
                )
            } else {
                val dribbleDir = (homeGoal - player.pos).normalized()
                Triple(
                    ball.copy(
                        pos = player.pos + dribbleDir * (PLAYER_RADIUS + BALL_RADIUS + 2f),
                        vel = dribbleDir * 220f,
                        lastTouchTeam = Team.AWAY,
                        lastTouchPlayerId = player.id
                    ),
                    player.copy(kickCooldown = 0.12f, facing = dribbleDir),
                    false
                )
            }
        }
    }

    private fun updateBallPhysics(ball: Ball, dt: Float): Ball {
        var pos = ball.pos + ball.vel * dt
        var vel = ball.vel * (1f - 1.65f * dt).coerceAtLeast(0.85f)
        var height = ball.height + ball.vz * dt
        var vz = ball.vz - 520f * dt

        if (height <= 0f) {
            height = 0f
            vz = if (abs(vz) > 45f) -vz * 0.45f else 0f
        }

        val cy = PITCH_HEIGHT / 2f
        val inGoalY = pos.y > cy - GOAL_WIDTH / 2f && pos.y < cy + GOAL_WIDTH / 2f

        if (pos.y < PITCH_MARGIN + BALL_RADIUS) {
            pos = pos.copy(y = PITCH_MARGIN + BALL_RADIUS)
            vel = vel.copy(y = abs(vel.y) * 0.72f)
        } else if (pos.y > PITCH_HEIGHT - PITCH_MARGIN - BALL_RADIUS) {
            pos = pos.copy(y = PITCH_HEIGHT - PITCH_MARGIN - BALL_RADIUS)
            vel = vel.copy(y = -abs(vel.y) * 0.72f)
        }

        if (!inGoalY) {
            if (pos.x < PITCH_MARGIN + BALL_RADIUS) {
                pos = pos.copy(x = PITCH_MARGIN + BALL_RADIUS)
                vel = vel.copy(x = abs(vel.x) * 0.72f)
            } else if (pos.x > PITCH_WIDTH - PITCH_MARGIN - BALL_RADIUS) {
                pos = pos.copy(x = PITCH_WIDTH - PITCH_MARGIN - BALL_RADIUS)
                vel = vel.copy(x = -abs(vel.x) * 0.72f)
            }
        }

        return ball.copy(pos = pos, vel = vel, height = height, vz = vz)
    }

    private fun checkGoal(ball: Ball): Team? {
        val cy = PITCH_HEIGHT / 2f
        val inGoalY = ball.pos.y > cy - GOAL_WIDTH / 2f && ball.pos.y < cy + GOAL_WIDTH / 2f
        if (!inGoalY) return null
        return when {
            ball.pos.x < PITCH_MARGIN - 8f -> Team.AWAY
            ball.pos.x > PITCH_WIDTH - PITCH_MARGIN + 8f -> Team.HOME
            else -> null
        }
    }

    private fun findBestSwitchPlayer(players: List<Player>, ballPos: Vec2, currentId: Int): Int {
        return players
            .filter { it.team == Team.HOME && it.role != PlayerRole.GK && it.id != currentId }
            .minByOrNull { it.pos.distanceTo(ballPos) }
            ?.id ?: currentId
    }

    private fun findPassTarget(passer: Player, players: List<Player>, joystick: Vec2): Player? {
        val teammates = players.filter { it.team == passer.team && it.id != passer.id }
        val aim = if (joystick.length() > 0.2f) joystick.normalized() else passer.facing
        return teammates.maxByOrNull { mate ->
            val toMate = (mate.pos - passer.pos).normalized()
            val dot = toMate.x * aim.x + toMate.y * aim.y
            val distPenalty = passer.pos.distanceTo(mate.pos) / 1000f
            dot - distPenalty * 0.35f
        }
    }

    private fun clampToPitch(pos: Vec2): Vec2 {
        return Vec2(
            pos.x.coerceIn(PITCH_MARGIN, PITCH_WIDTH - PITCH_MARGIN),
            pos.y.coerceIn(PITCH_MARGIN, PITCH_HEIGHT - PITCH_MARGIN)
        )
    }

    private fun spawnKickParticles(origin: Vec2, color: Color, count: Int): List<Particle> {
        return List(count) {
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val speed = 60f + Random.nextFloat() * 140f
            val life = 0.28f + Random.nextFloat() * 0.25f
            Particle(
                pos = origin,
                vel = Vec2(kotlin.math.cos(angle) * speed, kotlin.math.sin(angle) * speed),
                color = color,
                radius = 3f + Random.nextFloat() * 3.5f,
                life = life,
                maxLife = life
            )
        }
    }

    private fun updateParticles(particles: List<Particle>, dt: Float): List<Particle> {
        return particles.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(pos = p.pos + p.vel * dt, vel = p.vel * 0.92f, life = nextLife)
        }
    }
}