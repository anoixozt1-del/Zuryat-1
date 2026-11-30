package com.zuryat.chickens

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(0xFF373155.toInt()))
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val store = Store(applicationContext)
        setContent { ZuryatTheme { Root(store) } }
    }
}

@Composable
fun Root(store: Store) {
    var splash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (splash) {
            delay(5000)
            splash = false
        }
    }
    Crossfade(targetState = splash, animationSpec = tween(600), label = "root") { s ->
        if (s) Splash() else MainScreen(store)
    }
}

@Composable
fun Splash() {
    val a = remember { Animatable(0f) }
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(4800, easing = LinearEasing)) }
    val inf = rememberInfiniteTransition(label = "egg")
    val bob by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    Box(Modifier.fillMaxSize().background(Purple), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(a.value).scale(0.85f + 0.15f * a.value)
        ) {
            Text("🥚", fontSize = 64.sp, modifier = Modifier.offset(y = (-10 * bob).dp))
            Spacer(Modifier.height(16.dp))
            Text(
                "ZURYAT\nCHICKEN'S",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    lineHeight = 52.sp,
                    textAlign = TextAlign.Center
                )
            )
            Spacer(Modifier.height(12.dp))
            Text("Towuk ferma · Ýumurtga hasaby · Oýun", color = Cream.copy(alpha = 0.7f), fontSize = 13.sp)
        }
        LinearProgressIndicator(
            progress = { p.value },
            color = Egg,
            trackColor = PurpleLight,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = 48.dp).width(160.dp)
        )
    }
}

@Composable
fun MainScreen(store: Store) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val simHolder = remember { mutableStateOf<Sim?>(Sim.load(store.sim)) }
    val items = listOf("🧮" to "Hasap", "🐔" to "Ferma", "🎮" to "Oýun")
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = Purple) {
                items.forEachIndexed { i, (emoji, label) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(emoji, fontSize = 22.sp) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedTextColor = Egg,
                            unselectedTextColor = Cream.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.padding(inner).statusBarsPadding().fillMaxSize()) {
            when (tab) {
                0 -> CalcScreen(store)
                1 -> FarmScreen(store)
                else -> GameScreen(store, simHolder)
            }
        }
    }
}
