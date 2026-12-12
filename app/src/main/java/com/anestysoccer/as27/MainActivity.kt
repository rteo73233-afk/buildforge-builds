package com.anestysoccer.as27

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    var gameState by remember { mutableStateOf(GameState.MENU) }

                    when (gameState) {
                        GameState.MENU -> MainMenuScreen(
                            onStartMatch = { gameState = GameState.MATCH }
                        )
                        GameState.MATCH -> GameScreen(
                            onGameOver = { gameState = GameState.GAME_OVER }
                        )
                        GameState.PAUSED -> {}
                        GameState.GAME_OVER -> {}
                    }
                }
            }
        }
    }
}

@Composable
fun MainMenuScreen(onStartMatch: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A237E)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "ANESTY SOCCER (AS27)",
                color = Color.White,
                fontSize = 42.sp,
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "AS27 • ANDROID FOOTBALL",
                color = Color.Yellow,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onStartMatch,
                modifier = Modifier.width(200.dp).height(55.dp)
            ) {
                Text(text = "JOUER LE MATCH", fontSize = 18.sp)
            }
        }
    }
}
