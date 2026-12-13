package com.game.dls37.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.game.dls37.engine.FootballEngine
import com.game.dls37.model.BALL_RADIUS
import com.game.dls37.model.GOAL_DEPTH
import com.game.dls37.model.GOAL_WIDTH
import com.game.dls37.model.GameState
import com.game.dls37.model.HALF_DURATION_SECONDS
import com.game.dls37.model.MatchPhase
import com.game.dls37.model.PITCH_HEIGHT
import com.game.dls37.model.PITCH_MARGIN
import com.game.dls37.model.PITCH_WIDTH
import com.game.dls37.model.PLAYER_RADIUS
import com.game.dls37.model.Team
import com.game.dls37.model.Vec2
import kotlin.math.min

@Composable
fun FootballGameScreen() {
    val engine = remember { FootballEngine() }
    var gameState by remember { mutableStateOf(engine.createInitialState(MatchPhase.MENU)) }

    var joystickInput by remember { mutableStateOf(Vec2()) }
    var isSprinting by remember { mutableStateOf(false) }
    var passQueued by remember { mutableStateOf(false) }
    var shootQueued by remember { mutableStateOf(false) }
    var switchQueued by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    gameState = engine.update(
                        state = gameState,
                        dt = dt,
                        joystick = joystickInput,
                        sprint = isSprinting,
                        passPressed = passQueued,
                        shootPressed = shootQueued,
                        switchPressed = switchQueued
                    )
                    passQueued = false
                    shootQueued = false
                    switchQueued = false
                }
                lastNanos = frameNanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A141D))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width / PITCH_WIDTH
            val scaleY = size.height / PITCH_HEIGHT
            val scale = min(scaleX, scaleY)
            val offsetX = (size.width - PITCH_WIDTH * scale) / 2f
            val offsetY = (size.height - PITCH_HEIGHT * scale) / 2f

            drawPitch(scale, offsetX, offsetY)
            drawParticles(gameState, scale, offsetX, offsetY)
            drawPlayers(gameState, scale, offsetX, offsetY)
            drawBall(gameState, scale, offsetX, offsetY)
        }

        TopHud(
            state = gameState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 6.dp)
        )

        if (gameState.phase == MatchPhase.PLAYING || gameState.phase == MatchPhase.KICKOFF) {
            VirtualJoystick(
                onMove = { joystickInput = it },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 24.dp, bottom = 20.dp)
            )

            ActionButtons(
                isSprinting = isSprinting,
                onSprintChange = { isSprinting = it },
                onPass = { passQueued = true },
                onShoot = { shootQueued = true },
                onSwitch = { switchQueued = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 24.dp, bottom = 20.dp)
            )
        }

        if (gameState.bannerText.isNotEmpty() &&
            (gameState.phase == MatchPhase.KICKOFF || gameState.phase == MatchPhase.GOAL_SCORED)
        ) {
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xCC0D1B2A),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.border(2.dp, Color(0xFF00E676), RoundedCornerShape(16.dp))
                ) {
                    Text(
                        text = gameState.bannerText,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 14.dp)
                    )
                }
            }
        }

        when (gameState.phase) {
            MatchPhase.MENU -> {
                OverlayCard(
                    title = "DLS 37 • FC CODESCOPE",
                    subtitle = "Match 5v5 Arcade • SDK 37",
                    details = "Passes réussies: +5 pts | Tirs cadrés: +15 pts | Buts: +100 pts",
                    buttonText = "JOUER LE MATCH",
                    onAction = {
                        gameState = engine.createInitialState(MatchPhase.KICKOFF)
                    }
                )
            }
            MatchPhase.HALFTIME -> {
                OverlayCard(
                    title = "MI-TEMPS",
                    subtitle = "FC CodeScope ${gameState.stats.homeGoals} - ${gameState.stats.awayGoals} Rivals 37",
                    details = "Note actuelle : ${gameState.stats.scoreMatch()} pts",
                    buttonText = "2ÈME MI-TEMPS",
                    onAction = {
                        gameState = gameState.copy(
                            phase = MatchPhase.KICKOFF,
                            phaseTimer = 1.2f,
                            bannerText = "2ÈME MI-TEMPS"
                        )
                    }
                )
            }
            MatchPhase.FULLTIME -> {
                val note = gameState.stats.scoreMatch()
                val verdict = if (note >= 600) "Victoire éclatante !" else "Match intense !"
                OverlayCard(
                    title = "FIN DU MATCH",
                    subtitle = "FC CodeScope ${gameState.stats.homeGoals} - ${gameState.stats.awayGoals} Rivals 37",
                    details = "$verdict\nNote : $note pts • Passes : ${gameState.stats.homePasses} • Tirs : ${gameState.stats.homeShotsOnTarget}",
                    buttonText = "REJOUER",
                    onAction = {
                        gameState = engine.createInitialState(MatchPhase.KICKOFF)
                    }
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun TopHud(state: GameState, modifier: Modifier = Modifier) {
    val remaining = (HALF_DURATION_SECONDS - state.matchTimeSeconds).coerceAtLeast(0f).toInt()
    val mins = remaining / 60
    val secs = remaining % 60
    val controlled = state.players.find { it.id == state.controlledPlayerId }

    Surface(
        color = Color(0xCC0D1B2A),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Text("FC CODESCOPE", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                "${state.stats.homeGoals} - ${state.stats.awayGoals}",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )
            Text("RIVALS 37", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                "MT${state.half} • %02d:%02d".format(mins, secs),
                color = Color(0xFFB0BEC5),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                "NOTE: ${state.stats.scoreMatch()}",
                color = Color(0xFFFFD54F),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            if (controlled != null) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF263238))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(controlled.stamina.coerceIn(0f, 1f))
                            .height(8.dp)
                            .background(if (controlled.stamina > 0.3f) Color(0xFF00E676) else Color(0xFFFF9100))
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(onMove: (Vec2) -> Unit, modifier: Modifier = Modifier) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 56f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(130.dp)
            .clip(CircleShape)
            .background(Color(0x44000000))
            .border(2.dp, Color(0x55FFFFFF), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(Vec2())
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(Vec2())
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = next.getDistance()
                        val clamped = if (dist > maxRadius) next * (maxRadius / dist) else next
                        knobOffset = clamped
                        onMove(Vec2(clamped.x / maxRadius, clamped.y / maxRadius))
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xAAFFFFFF),
                radius = 24.dp.toPx(),
                center = center + knobOffset
            )
        }
    }
}

@Composable
private fun ActionButtons(
    isSprinting: Boolean,
    onSprintChange: (Boolean) -> Unit,
    onPass: () -> Unit,
    onShoot: () -> Unit,
    onSwitch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GameActionCircle("SWITCH", Color(0xFF455A64), 56.dp, onClick = onSwitch)
            GameActionCircle(
                label = "SPRINT",
                color = if (isSprinting) Color(0xFFFF9100) else Color(0xFF37474F),
                size = 56.dp,
                onClick = { onSprintChange(!isSprinting) }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GameActionCircle("PASSE", Color(0xFF00B0FF), 68.dp, onClick = onPass)
            GameActionCircle("TIR", Color(0xFFFF5252), 74.dp, onClick = onShoot)
        }
    }
}

@Composable
private fun GameActionCircle(
    label: String,
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.85f))
            .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            }
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
    }
}

@Composable
private fun OverlayCard(
    title: String,
    subtitle: String,
    details: String,
    buttonText: String,
    onAction: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
    ) {
        Surface(
            color = Color(0xFF132232),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .padding(24.dp)
                .border(2.dp, Color(0xFF00E676), RoundedCornerShape(20.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 36.dp, vertical = 26.dp)
            ) {
                Text(title, color = Color(0xFF00E676), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Text(subtitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(details, color = Color(0xFFB0BEC5), fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
                ) {
                    Text(buttonText, color = Color(0xFF0A141D), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

private fun DrawScope.drawPitch(scale: Float, ox: Float, oy: Float) {
    fun pt(x: Float, y: Float) = Offset(ox + x * scale, oy + y * scale)

    val stripeCount = 10
    val playableW = PITCH_WIDTH - PITCH_MARGIN * 2
    val stripeW = playableW / stripeCount
    for (i in 0 until stripeCount) {
        val c = if (i % 2 == 0) Color(0xFF1E7E34) else Color(0xFF238B3A)
        drawRect(
            color = c,
            topLeft = pt(PITCH_MARGIN + i * stripeW, PITCH_MARGIN),
            size = Size(stripeW * scale + 1f, (PITCH_HEIGHT - PITCH_MARGIN * 2) * scale)
        )
    }

    val lineColor = Color.White.copy(alpha = 0.85f)
    val stroke = Stroke(width = 2.5f * scale)
    drawRect(
        color = lineColor,
        topLeft = pt(PITCH_MARGIN, PITCH_MARGIN),
        size = Size((PITCH_WIDTH - PITCH_MARGIN * 2) * scale, (PITCH_HEIGHT - PITCH_MARGIN * 2) * scale),
        style = stroke
    )

    val cx = PITCH_WIDTH / 2f
    val cy = PITCH_HEIGHT / 2f
    drawLine(lineColor, pt(cx, PITCH_MARGIN), pt(cx, PITCH_HEIGHT - PITCH_MARGIN), strokeWidth = 2.5f * scale)
    drawCircle(lineColor, radius = 85f * scale, center = pt(cx, cy), style = stroke)
    drawCircle(lineColor, radius = 5f * scale, center = pt(cx, cy))

    drawRect(
        color = lineColor,
        topLeft = pt(PITCH_MARGIN, cy - 150f),
        size = Size(135f * scale, 300f * scale),
        style = stroke
    )
    drawRect(
        color = lineColor,
        topLeft = pt(PITCH_WIDTH - PITCH_MARGIN - 135f, cy - 150f),
        size = Size(135f * scale, 300f * scale),
        style = stroke
    )

    drawRect(
        color = Color(0x55FFFFFF),
        topLeft = pt(PITCH_MARGIN - GOAL_DEPTH, cy - GOAL_WIDTH / 2f),
        size = Size(GOAL_DEPTH * scale, GOAL_WIDTH * scale),
        style = stroke
    )
    drawRect(
        color = Color(0x55FFFFFF),
        topLeft = pt(PITCH_WIDTH - PITCH_MARGIN, cy - GOAL_WIDTH / 2f),
        size = Size(GOAL_DEPTH * scale, GOAL_WIDTH * scale),
        style = stroke
    )
}

private fun DrawScope.drawPlayers(state: GameState, scale: Float, ox: Float, oy: Float) {
    for (p in state.players) {
        val center = Offset(ox + p.pos.x * scale, oy + p.pos.y * scale)
        drawCircle(Color(0x55000000), radius = PLAYER_RADIUS * scale, center = center + Offset(2f * scale, 4f * scale))

        if (p.id == state.controlledPlayerId) {
            drawCircle(
                color = Color(0xFFFFD54F),
                radius = (PLAYER_RADIUS + 6f) * scale,
                center = center,
                style = Stroke(width = 2.5f * scale)
            )
        }

        val jersey = if (p.team == Team.HOME) Color(0xFF00E676) else Color(0xFFFF5252)
        drawCircle(jersey, radius = PLAYER_RADIUS * scale, center = center)
        drawCircle(Color.White, radius = PLAYER_RADIUS * scale, center = center, style = Stroke(width = 2f * scale))
    }
}

private fun DrawScope.drawBall(state: GameState, scale: Float, ox: Float, oy: Float) {
    val b = state.ball
    val shadowCenter = Offset(ox + b.pos.x * scale, oy + b.pos.y * scale)
    drawCircle(Color(0x66000000), radius = BALL_RADIUS * scale, center = shadowCenter + Offset(2f * scale, 4f * scale))

    val ballCenter = Offset(ox + b.pos.x * scale, oy + (b.pos.y - b.height * 0.6f) * scale)
    val visualRadius = (BALL_RADIUS + b.height * 0.04f) * scale
    drawCircle(Color.White, radius = visualRadius, center = ballCenter)
    drawCircle(Color(0xFF212121), radius = visualRadius, center = ballCenter, style = Stroke(width = 1.8f * scale))
}

private fun DrawScope.drawParticles(state: GameState, scale: Float, ox: Float, oy: Float) {
    for (pt in state.particles) {
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = pt.color.copy(alpha = alpha),
            radius = pt.radius * scale,
            center = Offset(ox + pt.pos.x * scale, oy + pt.pos.y * scale)
        )
    }
}