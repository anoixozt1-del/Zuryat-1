package com.zuryat.chickens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private const val VW = 360f
private const val VH = 250f
private val WATER = Color(0xFF4FC3F7)
private val FEED = Color(0xFFD9A441)
private val STEEL = Color(0xFF9AA3BF)
private val METAL = Color(0xFF7C84A6)
private val FLOOR = Color(0xFF55507E)
private val WALL = Color(0xFF3F3866)
private val HEN_RED = Color(0xFFE53935)
private val ORANGE = Color(0xFFFF9F1C)

// ======================= ekran =======================

@Composable
fun GameScreen(store: Store, holder: MutableState<Sim?>) {
    val sim = holder.value
    if (sim == null) {
        SetupScreen { h, r, l -> holder.value = Sim(h, r, l) }
    } else {
        PlayScreen(store, sim) {
            store.sim = ""
            holder.value = null
        }
    }
}

@Composable
private fun SetupScreen(onStart: (Int, Int, Int) -> Unit) {
    var hens by remember { mutableIntStateOf(30000) }
    var rows by remember { mutableIntStateOf(4) }
    var len by remember { mutableIntStateOf(75) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🏭 Towuk ferma simulýatory", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Egg)
        Text(
            "4 etajly setka ketekler, her bölekde 9–10 towuk. Howa, suw we iým awtomat. Ferma gurup başla.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Panel {
            Text("Towuk sany", fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(20000, 30000, 40000, 50000).forEach {
                    FilterChip(selected = hens == it, onClick = { hens = it }, label = { Text("${it / 1000} müň") })
                }
            }
            Text("Hatar sany (4 etajly)", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 5).forEach {
                    FilterChip(selected = rows == it, onClick = { rows = it }, label = { Text("$it hatar") })
                }
            }
            Text("Hataryň uzynlygy", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(70, 75, 80).forEach {
                    FilterChip(selected = len == it, onClick = { len = it }, label = { Text("$it m") })
                }
            }
            val perRow = hens / rows
            Text(
                "Her hatarda ≈ ${fmtNum(perRow.toLong())} towuk, ≈ ${fmtNum((perRow / 9.5).toLong() / 4)} bölek ketek (her etajda).",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
            )
        }
        Button(onClick = { onStart(hens, rows, len) }, modifier = Modifier.fillMaxWidth()) { Text("🐔 Fermany başla") }
    }
}

private fun hhmm(s: Sim): String = String.format(Locale.US, "%02d:%02d", s.hour(), s.minute())
private fun f1(v: Double): String = String.format(Locale.US, "%.1f", v)

@Composable
private fun PlayScreen(store: Store, sim: Sim, onReset: () -> Unit) {
    LaunchedEffect(sim) {
        var last = 0L
        var saveT = 0f
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                    sim.update(dt)
                    saveT += dt
                    if (saveT > 5f) {
                        saveT = 0f
                        store.sim = sim.serialize()
                    }
                }
                last = now
            }
        }
    }
    DisposableEffect(sim) { onDispose { store.sim = sim.serialize() } }

    val ui = sim.ui // 4 gezek/sek täzelenýär
    var view by remember { mutableIntStateOf(0) }
    var priceText by remember { mutableStateOf(store.price) }
    var confirmReset by remember { mutableStateOf(false) }
    var lastSale by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ýokarky zolak
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Gün ${sim.day} · ${hhmm(sim)}", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Egg)
                Text("💰 ${fmtMoney(java.math.BigDecimal.valueOf(sim.money))} manat", fontSize = 13.sp)
            }
            FilterChip(selected = sim.paused, onClick = { sim.paused = !sim.paused }, label = { Text(if (sim.paused) "▶" else "⏸") })
            listOf(1, 2, 4).forEach { sp ->
                FilterChip(selected = sim.speed == sp, onClick = { sim.speed = sp }, label = { Text("x$sp") })
            }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Kesim", "Hatar (uzynlygyna)", "Ýokardan").forEachIndexed { i, t ->
                FilterChip(selected = view == i, onClick = { view = i }, label = { Text(t) })
            }
        }

        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(VW / VH)) {
                sim.frame
                val s = min(size.width / VW, size.height / VH)
                drawRect(Color(0xFF2A2542))
                translate((size.width - VW * s) / 2f, (size.height - VH * s) / 2f) {
                    scale(s, Offset.Zero) {
                        when (view) {
                            0 -> drawCross(sim)
                            1 -> drawLong(sim)
                            else -> drawPlan(sim)
                        }
                    }
                }
            }
            Text(
                "🌡 ${f1(sim.inTemp)}°C  🐔 ${fmtNum(sim.alive.toLong())}",
                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    .background(Color(0x88000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
            )
            Text(
                when (view) {
                    0 -> "Kesim · ${sim.rows} hatar × 4 etaj"
                    1 -> "Silo ◀ ${sim.length} m ▶"
                    else -> "Plan · ${sim.rows} hatar"
                },
                fontSize = 11.sp, color = Cream,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                    .background(Color(0x88000000), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // duýduryşlar
        val warns = buildList {
            if (sim.inTemp > 28) add("🔥 Fermada gyzgyn: ${f1(sim.inTemp)}°C")
            if (sim.inTemp < 16) add("❄ Fermada sowuk: ${f1(sim.inTemp)}°C")
            if (sim.ammonia > 25) add("☣ Ammiak ýokary: ${f1(sim.ammonia)} ppm")
            if (sim.empty || (sim.cState == 0 && sim.hopper < 1.0)) add("🌾 Iým gutardy – yzyna gaýt, zapravka ediler")
            if (sim.silo < sim.hopperCap * sim.rows) add("📦 Silosda iým az – iým getir")
            if (sim.tank <= 0.0) add("💧 Suw gutardy!")
            else if (sim.tank < sim.tankCap * 0.15) add("💧 Suw tanky az")
            if (sim.meanTrough() < 0.03f && sim.cState == 0) add("🍽 Towuklar aç – iým ber")
        }
        if (warns.isNotEmpty()) {
            Panel {
                warns.forEach { Text(it, color = Bad, fontWeight = FontWeight.Medium, fontSize = 14.sp) }
            }
        }

        // ---- howa ----
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌡 Mikroiklimat", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Awto", fontSize = 13.sp)
                Spacer(Modifier.width(6.dp))
                Switch(checked = sim.autoClimate, onCheckedChange = { sim.autoClimate = it })
            }
            Text("Içerde ${f1(sim.inTemp)}°C · Daşarda ${f1(sim.outTemp)}°C")
            Text(
                "Ventilýator ${(sim.fan * 100).toInt()} %" + (if (sim.pad) " · 💦 sowadyjy panel" else "") +
                    (if (sim.heat > 0.2) " · 🔥 gyzdyryjy" else ""),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Ammiak: ${f1(sim.ammonia)} ppm", color = if (sim.ammonia > 25) Bad else Good)
            if (sim.autoClimate) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Maksat temperatura:", modifier = Modifier.weight(1f))
                    TextButton(onClick = { sim.targetTemp = (sim.targetTemp - 1).coerceAtLeast(18.0) }) { Text("−", fontSize = 20.sp) }
                    Text("${sim.targetTemp.toInt()}°C", fontWeight = FontWeight.Bold, color = Egg)
                    TextButton(onClick = { sim.targetTemp = (sim.targetTemp + 1).coerceAtMost(28.0) }) { Text("+", fontSize = 20.sp) }
                }
            } else {
                Text("Ventilýator (el bilen)")
                Slider(value = sim.manualFan.toFloat(), onValueChange = { sim.manualFan = it.toDouble() })
            }
        }

        // ---- iým ----
        Panel {
            Text("🌾 Iým bermek (awtomat arabaçy)", fontWeight = FontWeight.Bold)
            val st = when (sim.cState) {
                0 -> "Stansiýada, taýyn"
                1 -> "Iým berip barýar ▶"
                2 -> if (sim.empty) "⚠ Iým gutardy, durdy" else "Hataryň ahyrynda"
                3 -> "Yzyna gaýdýar ◀"
                else -> "Zapravka: bunker iým bilen doldurylýar"
            }
            Text(st, color = Egg, fontWeight = FontWeight.Medium)
            Text("Bunker: ${fmtNum(sim.hopper.toLong())} / ${fmtNum(sim.hopperCap.toLong())} kg (her hatarda)", fontSize = 13.sp)
            LinearProgressIndicator(
                progress = { (sim.hopper / sim.hopperCap).toFloat().coerceIn(0f, 1f) },
                color = ORANGE, trackColor = PurpleLight, modifier = Modifier.fillMaxWidth()
            )
            Text("Silo: ${f1(sim.silo / 1000)} / ${f1(sim.siloCap / 1000)} t", fontSize = 13.sp)
            LinearProgressIndicator(
                progress = { (sim.silo / sim.siloCap).toFloat().coerceIn(0f, 1f) },
                color = FEED, trackColor = PurpleLight, modifier = Modifier.fillMaxWidth()
            )
            Text("Çelekdäki iým: ${(sim.meanTrough() * 100).toInt()} %", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { sim.startFeed() }, enabled = sim.cState == 0 && sim.hopper > 1.0, modifier = Modifier.weight(1f)) {
                    Text("▶ Iým ber")
                }
                OutlinedButton(onClick = { sim.returnHome() }, enabled = sim.cState == 1 || sim.cState == 2, modifier = Modifier.weight(1f)) {
                    Text("↩ Yzyna gaýt")
                }
            }
            OutlinedButton(onClick = { sim.buyFeed() }, enabled = sim.canBuyFeed(), modifier = Modifier.fillMaxWidth()) {
                Text("🚚 Iým getir +10 t (${fmtNum((FEED_TRUCK_KG * FEED_PRICE_KG).toLong())} manat)")
            }
        }

        // ---- suw ----
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💧 Damjaly suw ulgamy", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Awto nasos", fontSize = 13.sp)
                Spacer(Modifier.width(6.dp))
                Switch(checked = sim.waterAuto, onCheckedChange = { sim.waterAuto = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Damja ventili (niplel)", modifier = Modifier.weight(1f))
                Switch(checked = sim.valve, onCheckedChange = { sim.valve = it })
            }
            Text("Tank: ${fmtNum(sim.tank.toLong())} / ${fmtNum(sim.tankCap.toLong())} L" + if (sim.pumping) " · nasos işleýär" else "", fontSize = 13.sp)
            LinearProgressIndicator(
                progress = { (sim.tank / sim.tankCap).toFloat().coerceIn(0f, 1f) },
                color = WATER, trackColor = PurpleLight, modifier = Modifier.fillMaxWidth()
            )
            if (!sim.waterAuto) {
                OutlinedButton(onClick = { sim.tank = min(sim.tankCap, sim.tank + sim.tankCap * 0.25) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tanky el bilen dolduryp (+25 %)")
                }
            }
        }

        // ---- ýumurtga ----
        Panel {
            Text("🥚 Ýumurtga we satyş", fontWeight = FontWeight.Bold)
            Text("Ammarda: ${fmtNum(sim.latok)} latok (${fmtNum(sim.eggs.toLong())} ýumurtga)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Egg)
            Text("Şu gün: ${fmtNum((sim.eggsToday / 30).toLong())} latok · Berijilik ${(sim.layRate * 100).toInt()} % · Saglyk ${(sim.health * 100).toInt()} %", fontSize = 13.sp)
            NumField(
                priceText,
                { s -> priceText = s.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(10); store.price = priceText },
                "1 latok bahasy (manat)", Modifier.fillMaxWidth(), decimal = true
            )
            Button(
                onClick = {
                    val price = priceText.toBD()
                    val n = sim.sell(price.toDouble())
                    lastSale = "Satyldy: ${fmtNum(n)} latok = ${fmtMoney(price.multiply(java.math.BigDecimal(n)))} manat"
                },
                enabled = sim.latok > 0 && priceText.toBD().signum() > 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("💰 Hemmesini sat") }
            if (lastSale.isNotEmpty()) Text(lastSale, color = Good, fontSize = 13.sp)
        }

        TextButton(onClick = { confirmReset = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Täze ferma gur", color = Bad)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Purple,
            title = { Text("Täze ferma?") },
            text = { Text("Häzirki ferma pozular.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; onReset() }) { Text("Hawa", color = Bad) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Ýok") } }
        )
    }
}

// ======================= çyzmak =======================

private fun DrawScope.miniHen(x: Float, y: Float, t: Float, peck: Boolean, k: Float, sc: Float) {
    scale(sc, Offset(x, y)) {
        val bob = if (peck) abs(sin(t * 6f + k)) * 1.8f else sin(t * 2f + k) * 0.4f
        drawOval(Color.White, Offset(x - 6f, y - 4f), Size(12f, 8f))
        drawOval(Color(0xFFE3E3EE), Offset(x - 3f, y - 2f), Size(7f, 4f))
        drawCircle(Color.White, 2.7f, Offset(x + 5f, y - 5f + bob))
        drawCircle(HEN_RED, 1.5f, Offset(x + 5.4f, y - 8f + bob))
        drawCircle(HEN_RED, 1.1f, Offset(x + 3.8f, y - 7.6f + bob))
        drawCircle(ORANGE, 0.9f, Offset(x + 8f, y - 5f + bob))
        drawCircle(Color(0xFF2A2542), 0.6f, Offset(x + 5.9f, y - 5.4f + bob))
    }
}

private fun DrawScope.fanBlades(cx: Float, cy: Float, r: Float, angle: Float) {
    drawCircle(Color(0xFF2A2542), r, Offset(cx, cy))
    drawCircle(STEEL, r, Offset(cx, cy), style = Stroke(1.5f))
    rotate(angle, Offset(cx, cy)) {
        for (b in 0 until 3) {
            rotate(b * 120f, Offset(cx, cy)) {
                drawLine(Cream, Offset(cx, cy), Offset(cx, cy - r + 2f), 2.4f)
            }
        }
    }
}

private fun DrawScope.drawCross(sim: Sim) {
    val t = sim.time
    val mean = sim.meanTrough()
    val peck = mean > 0.03f
    // bina
    val roof = Path().apply {
        moveTo(-4f, 50f); lineTo(180f, 4f); lineTo(364f, 50f); close()
    }
    drawPath(roof, Color(0xFF2A2542))
    drawLine(Color(0xFF8E85B8), Offset(-4f, 50f), Offset(180f, 4f), 2f)
    drawLine(Color(0xFF8E85B8), Offset(364f, 50f), Offset(180f, 4f), 2f)
    drawRect(WALL, Offset(0f, 50f), Size(VW, 164f))
    drawRect(FLOOR, Offset(0f, 214f), Size(VW, 36f))

    // howa girişi (çep) / sowadyjy panel
    if (sim.pad) drawRect(WATER.copy(alpha = 0.55f), Offset(0f, 80f), Size(8f, 110f))
    else for (i in 0 until 6) drawLine(STEEL, Offset(1f, 84f + i * 18f), Offset(8f, 90f + i * 18f), 2f)

    val rows = sim.rows
    val gap = (300f - rows * 46f) / (rows + 1)
    for (i in 0 until rows) {
        val x0 = 14f + gap + i * (46f + gap)
        // reler we bunker
        drawLine(STEEL, Offset(x0 - 2f, 60f), Offset(x0 + 48f, 60f), 2f)
        val moving = sim.cState == 1 || sim.cState == 3
        drawRoundRect(if (moving) ORANGE else METAL, Offset(x0 + 6f, 44f), Size(34f, 14f), CornerRadius(3f, 3f))
        val fill = (sim.hopper / sim.hopperCap).toFloat().coerceIn(0f, 1f)
        drawRect(FEED, Offset(x0 + 8f, 56f - 10f * fill), Size(30f, 10f * fill))
        for (k in 0 until 4) {
            val y0 = 70f + k * 36f
            drawRect(Color(0x22FFFFFF), Offset(x0, y0), Size(46f, 32f))
            for (m in 1 until 8) drawLine(Color(0x33FFFFFF), Offset(x0 + m * 5.75f, y0), Offset(x0 + m * 5.75f, y0 + 30f), 0.6f)
            drawRect(STEEL, Offset(x0, y0), Size(46f, 32f), style = Stroke(1f))
            // suw turbasy + damjalar
            drawLine(WATER, Offset(x0 + 2f, y0 + 3f), Offset(x0 + 44f, y0 + 3f), 1.6f)
            val flowing = sim.valve && sim.tank > 0.0
            for (n in 0 until 2) {
                val nx = x0 + 12f + n * 20f
                drawCircle(WATER, 1.1f, Offset(nx, y0 + 4.5f))
                if (flowing) {
                    val dy = (t * 14f + k * 3f + i * 2f + n * 5f) % 12f
                    drawCircle(WATER, 1f, Offset(nx, y0 + 5f + dy))
                }
            }
            miniHen(x0 + 12f, y0 + 25f, t, peck, i * 1.3f + k, 1.1f)
            miniHen(x0 + 32f, y0 + 25f, t, peck, i * 0.7f + k * 2f, 1.1f)
            // iým çelegi
            drawRect(lerp(FLOOR, FEED, mean), Offset(x0, y0 + 28.5f), Size(46f, 3.5f))
            // ýumurtga lentasy
            drawLine(Cream.copy(alpha = 0.5f), Offset(x0 + 2f, y0 + 34f), Offset(x0 + 44f, y0 + 34f), 1.2f)
            val ex = x0 + 3f + (t * 6f + i * 9f + k * 13f) % 40f
            drawCircle(Cream, 1.5f, Offset(ex, y0 + 33.2f))
        }
    }

    // ventilýatorlar (sag)
    val ang = t * 360f * (0.3f + sim.fan.toFloat() * 2f)
    for (j in 0 until 3) fanBlades(338f, 88f + j * 44f, 12f, ang)

    // howa akymy
    if (sim.fan > 0.05) {
        for (a in 0 until 7) {
            val y = 80f + a * 20f
            val x = (t * 60f * sim.fan.toFloat() + a * 53f) % 320f + 8f
            drawLine(WATER.copy(alpha = 0.4f), Offset(x, y), Offset(x + 9f, y), 1.2f)
        }
    }
    // temperatura tony
    val tint = when {
        sim.inTemp > 27 -> Color(0xFFFF5252).copy(alpha = min(0.18f, ((sim.inTemp - 27) * 0.04).toFloat()))
        sim.inTemp < 18 -> Color(0xFF40C4FF).copy(alpha = min(0.18f, ((18 - sim.inTemp) * 0.04).toFloat()))
        else -> Color.Transparent
    }
    drawRect(tint, Offset(0f, 0f), Size(VW, VH))
}

private fun DrawScope.drawLong(sim: Sim) {
    val t = sim.time
    val x0 = 74f
    val w = 276f
    val peck = sim.meanTrough() > 0.03f
    drawRect(WALL, Offset(0f, 30f), Size(VW, 184f))
    drawRect(FLOOR, Offset(0f, 214f), Size(VW, 36f))
    drawRect(Color(0xFF2A2542), Offset(0f, 0f), Size(VW, 30f))

    // silo
    drawRoundRect(METAL, Offset(8f, 22f), Size(36f, 148f), CornerRadius(4f, 4f))
    val sf = (sim.silo / sim.siloCap).toFloat().coerceIn(0f, 1f)
    drawRect(FEED, Offset(10f, 168f - 144f * sf), Size(32f, 144f * sf))
    drawRoundRect(STEEL, Offset(8f, 22f), Size(36f, 148f), CornerRadius(4f, 4f), style = Stroke(1.5f))
    val cone = Path().apply { moveTo(8f, 170f); lineTo(44f, 170f); lineTo(31f, 196f); lineTo(21f, 196f); close() }
    drawPath(cone, METAL)
    drawLine(STEEL, Offset(26f, 196f), Offset(26f, 204f), 3f)
    // zapravka stansiýasy
    drawRoundRect(METAL, Offset(46f, 176f), Size(24f, 38f), CornerRadius(3f, 3f))
    drawRect(if (sim.cState == 4) ORANGE else STEEL, Offset(50f, 184f), Size(16f, 6f))
    drawLine(STEEL, Offset(26f, 204f), Offset(58f, 204f), 3f)

    // rels
    drawLine(STEEL, Offset(x0 - 6f, 58f), Offset(x0 + w, 58f), 2.5f)

    val segW = w / SEGS
    val cageN = 13
    val cageW = w / cageN
    for (k in 0 until 4) {
        val y0 = 62f + k * 38f
        for (c in 0 until cageN) {
            val cx0 = x0 + c * cageW
            drawRect(Color(0x22FFFFFF), Offset(cx0 + 0.5f, y0), Size(cageW - 1f, 32f))
            drawRect(STEEL, Offset(cx0 + 0.5f, y0), Size(cageW - 1f, 32f), style = Stroke(0.8f))
            miniHen(cx0 + 6f, y0 + 25f, t, peck, c * 0.9f + k, 0.85f)
            miniHen(cx0 + 15f, y0 + 25f, t, peck, c * 0.5f + k * 2f, 0.85f)
        }
        // suw turbasy
        drawLine(WATER, Offset(x0, y0 + 2f), Offset(x0 + w, y0 + 2f), 1.5f)
        if (sim.valve && sim.tank > 0.0) {
            for (n in 0 until 26) {
                val dx = x0 + 5f + n * (w / 26f)
                val dy = (t * 12f + n * 1.7f + k * 3f) % 10f
                drawCircle(WATER, 0.9f, Offset(dx, y0 + 4f + dy))
            }
        }
        // çelek
        for (i in 0 until SEGS) {
            drawRect(lerp(FLOOR, FEED, sim.trough[i]), Offset(x0 + i * segW, y0 + 28.5f), Size(segW + 0.3f, 3.5f))
        }
    }

    // arabaçy
    val cxp = x0 + sim.cx * w
    val drop = Path().apply { moveTo(cxp - 11f, 36f); lineTo(cxp + 11f, 36f); lineTo(cxp + 6f, 56f); lineTo(cxp - 6f, 56f); close() }
    drawPath(drop, ORANGE)
    val fill = (sim.hopper / sim.hopperCap).toFloat().coerceIn(0f, 1f)
    if (fill > 0f) drawRect(FEED, Offset(cxp - 8f, 54f - 16f * fill), Size(16f, 16f * fill))
    drawCircle(Color(0xFF2A2542), 3f, Offset(cxp - 7f, 58f))
    drawCircle(Color(0xFF2A2542), 3f, Offset(cxp + 7f, 58f))
    drawLine(ORANGE.copy(alpha = 0.6f), Offset(cxp, 56f), Offset(cxp, 62f + 3 * 38f + 30f), 1.2f)
    if (sim.cState == 1 && !sim.empty) {
        for (a in 0 until 6) {
            val y = 60f + (t * 70f + a * 29f) % 170f
            drawCircle(FEED, 1.4f, Offset(cxp + (a % 2) * 2f - 1f, y))
        }
    }
}

private fun DrawScope.drawPlan(sim: Sim) {
    val t = sim.time
    val x0 = 70f
    val w = 262f
    drawRect(WALL, Offset(0f, 14f), Size(VW, 208f))
    val rows = sim.rows
    val rh = 196f / rows
    val ang = t * 360f * (0.3f + sim.fan.toFloat() * 2f)
    for (i in 0 until rows) {
        val y = 20f + i * rh
        val bh = rh - 8f
        drawRoundRect(FLOOR, Offset(x0, y), Size(w, bh), CornerRadius(4f, 4f))
        for (j in 0 until 20) {
            drawCircle(Color.White, 1.8f, Offset(x0 + 8f + j * 13f, y + bh * 0.22f))
            drawCircle(Color.White, 1.8f, Offset(x0 + 8f + j * 13f, y + bh * 0.78f))
        }
        for (j in 0 until SEGS) {
            drawRect(lerp(METAL, FEED, sim.trough[j]), Offset(x0 + j * w / SEGS, y + bh / 2f - 2f), Size(w / SEGS + 0.3f, 4f))
        }
        val cxp = x0 + sim.cx * w
        drawRoundRect(ORANGE, Offset(cxp - 4f, y + 1f), Size(8f, bh - 2f), CornerRadius(2f, 2f))
        drawRoundRect(METAL, Offset(48f, y + 2f), Size(20f, bh - 4f), CornerRadius(3f, 3f))
        fanBlades(346f, y + bh / 2f, min(9f, bh / 2f - 1f), ang)
    }
    // silo (ýokardan)
    val sf = (sim.silo / sim.siloCap).toFloat().coerceIn(0f, 1f)
    drawCircle(METAL, 20f, Offset(24f, 60f))
    drawCircle(FEED, 18f * sf, Offset(24f, 60f))
    drawCircle(STEEL, 20f, Offset(24f, 60f), style = Stroke(1.5f))
    // suw tanky
    val wf = (sim.tank / sim.tankCap).toFloat().coerceIn(0f, 1f)
    drawRoundRect(METAL, Offset(6f, 130f), Size(40f, 70f), CornerRadius(6f, 6f))
    drawRect(WATER, Offset(8f, 198f - 66f * wf), Size(36f, 66f * wf))
    drawRoundRect(STEEL, Offset(6f, 130f), Size(40f, 70f), CornerRadius(6f, 6f), style = Stroke(1.5f))
    // suw liniýasy
    for (i in 0 until rows) {
        val y = 20f + i * rh + (rh - 8f) / 2f
        drawLine(WATER.copy(alpha = 0.5f), Offset(46f, 165f), Offset(52f, y), 1f)
    }
}
