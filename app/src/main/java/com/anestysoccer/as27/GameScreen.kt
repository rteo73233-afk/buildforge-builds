package com.anestysoccer.as27

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withFrameNanos

@Composable
fun GameScreen(onGameOver: () -> Unit) {
    val engine = remember { GameEngine() }

    var joystickCenter by remember { mutableStateOf(Offset.Zero) }
    var joystickOffset by remember { mutableStateOf(Offset.Zero) }
    var actionPass by remember { mutableStateOf(false) }
    var actionShoot by remember { mutableStateOf(false) }
    var actionSprint by remember { mutableStateOf(false) }
    var frameCounter by remember { mutableIntStateOf(0) }

    // Boucle de jeu 60 FPS
    LaunchedEffect(Unit) {
        var lastTime = System.nanoTime()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                val deltaTime = (frameTimeNanos - lastTime) / 1_000_000_000f
                lastTime = frameTimeNanos

                val joyVec = Vector2D(joystickOffset.x / 50f, joystickOffset.y / 50f)
                engine.update(joyVec, actionPass, actionShoot, actionSprint, deltaTime.coerceAtMost(0.1f))
                frameCounter++ // force UI redraw so players and ball stay animated

                // Reset tap actions after frame
                actionPass = false
                actionShoot = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Canvas de rendu du terrain et des entités
        Canvas(modifier = Modifier.fillMaxSize()) {
            frameCounter // observe frame updates from the game loop
            drawFootballField(engine)
        }

        // HUD Supérieur (Score, Chrono)
        MatchHUD(engine.matchState)

        // Contrôles Tactiles (Joystick virtuel & Boutons A/B/C)
        ControlsOverlay(
            joystickCenter = joystickCenter,
            joystickOffset = joystickOffset,
            onJoystickMove = { center, offset ->
                joystickCenter = center
                joystickOffset = offset
            },
            onJoystickRelease = {
                joystickOffset = Offset.Zero
            },
            onPass = { actionPass = true },
            onShoot = { actionShoot = true },
            onSprintChange = { actionSprint = it }
        )
    }
}

fun DrawScope.drawFootballField(engine: GameEngine) {
    val w = size.width
    val h = size.height
    val scaleX = w / engine.fieldWidth
    val scaleY = h / engine.fieldHeight

    // Pelouse Verte DLS style
    drawRect(color = Color(0xFF2E7D32))

    // Lignes du terrain
    val paintLine = Paint().apply {
        color = Color.White.copy(alpha = 0.7f)
        strokeWidth = 4f
    }

    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val lPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            strokeWidth = 3f
            style = android.graphics.Paint.Style.STROKE
        }

        // Ligne médiane
        native.drawLine(engine.fieldWidth / 2f * scaleX, 0f, engine.fieldWidth / 2f * scaleX, h, lPaint)
        // Cercle central
        native.drawCircle(engine.fieldWidth / 2f * scaleX, engine.fieldHeight / 2f * scaleY, 80f, lPaint)
        // Buts
        native.drawRect(0f, engine.fieldHeight / 2f * scaleY - 100f, 30f * scaleX, engine.fieldHeight / 2f * scaleY + 100f, lPaint)
        native.drawRect(engine.fieldWidth * scaleX - 30f * scaleX, engine.fieldHeight / 2f * scaleY - 100f, engine.fieldWidth * scaleX, engine.fieldHeight / 2f * scaleY + 100f, lPaint)

        // Dessiner les joueurs Home (Bleu)
        val homePaint = android.graphics.Paint().apply { color = android.graphics.Color.BLUE }
        for (p in engine.homePlayers) {
            native.drawCircle(p.position.x * scaleX, p.position.y * scaleY, 18f, homePaint)
        }

        // Dessiner les joueurs Away (Rouge)
        val awayPaint = android.graphics.Paint().apply { color = android.graphics.Color.RED }
        for (p in engine.awayPlayers) {
            native.drawCircle(p.position.x * scaleX, p.position.y * scaleY, 18f, awayPaint)
        }

        // Dessiner le Ballon (Blanc/Noir)
        val ballPaint = android.graphics.Paint().apply { color = android.graphics.Color.WHITE }
        native.drawCircle(engine.ball.position.x * scaleX, engine.ball.position.y * scaleY, 10f, ballPaint)
    }
}

@Composable
fun MatchHUD(matchState: MatchState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "HOME ${matchState.homeScore}", color = Color.White, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = "${matchState.matchTime.toInt()} s", color = Color.Yellow, fontSize = 22.sp)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = "${matchState.awayScore} AWAY", color = Color.White, fontSize = 20.sp)
    }
}

@Composable
fun ControlsOverlay(
    joystickCenter: Offset,
    joystickOffset: Offset,
    onJoystickMove: (Offset, Offset) -> Unit,
    onJoystickRelease: () -> Unit,
    onPass: () -> Unit,
    onShoot: () -> Unit,
    onSprintChange: (Boolean) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Zone Joystick Virtuel (Gauche)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.4f)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset -> onJoystickMove(offset, Offset.Zero) },
                        onDrag = { change, dragAmount ->
                            val newOffset = joystickOffset.plus(dragAmount)
                            if (newOffset.getDistance() < 60f) {
                                onJoystickMove(joystickCenter, newOffset)
                            }
                        },
                        onDragEnd = { onJoystickRelease() }
                    )
                }
        ) {
            // Dessin du joystick si actif
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (joystickCenter != Offset.Zero) {
                    drawCircle(Color.White.copy(alpha = 0.3f), radius = 60f, center = joystickCenter)
                    drawCircle(Color.White.copy(alpha = 0.7f), radius = 25f, center = joystickCenter.plus(joystickOffset))
                }
            }
        }

        // Boutons Action (Droite : Pass, Shoot, Sprint)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(32.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Button(onClick = onPass) {
                Text(text = "C (Pass)")
            }
            androidx.compose.material3.Button(onClick = onShoot) {
                Text(text = "B (Shoot)")
            }
            androidx.compose.material3.Button(
                onClick = {},
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onSprintChange(true)
                            tryAwaitRelease()
                            onSprintChange(false)
                        }
                    )
                }
            ) {
                Text(text = "A (Sprint)")
            }
        }
    }
}
