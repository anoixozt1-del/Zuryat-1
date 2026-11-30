package com.zuryat.chickens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RowState(size: String, count: String) {
    var size by mutableStateOf(size)
    var count by mutableStateOf(count)
}

fun String.toBD(): BigDecimal =
    trim().replace(" ", "").replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO

fun fmtMoney(v: BigDecimal): String = String.format(Locale.US, "%,.2f", v).replace(',', ' ')
fun fmtNum(v: Long): String = String.format(Locale.US, "%,d", v).replace(',', ' ')

private fun breakdown(trays: Long, pal: Long, eggs: Long): String {
    val parts = mutableListOf<String>()
    var r = trays
    if (pal > 0) {
        val p = r / pal
        r %= pal
        if (p > 0) parts += "$p paddon ($pal)"
    }
    val c = r / 10
    r %= 10
    if (c > 0) parts += "$c sütün (10 latok)"
    if (r > 0) parts += "$r latok"
    if (eggs > 0) parts += "$eggs ýumurtga"
    return if (parts.isEmpty()) "—" else parts.joinToString(" + ")
}

private val PRESETS = listOf("1" to "Latok", "10" to "Sütün 10", "60" to "Paddon 60", "80" to "Paddon 80", "120" to "Paddon 120")

@Composable
fun CalcScreen(store: Store) {
    var priceText by remember { mutableStateOf(store.price) }
    val rows = remember { mutableStateListOf(RowState("1", "")) }
    var loose by remember { mutableStateOf("") }
    var palSize by remember { mutableIntStateOf(120) }
    var budget by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(store.history()) }

    val price = priceText.toBD()
    val rowTrays = rows.sumOf { (it.count.toLongOrNull() ?: 0L) * (it.size.toLongOrNull() ?: 0L) }
    val looseEggs = loose.toLongOrNull() ?: 0L
    val totalEggs = rowTrays * 30L + looseEggs
    val trays = totalEggs / 30L
    val leftEggs = totalEggs % 30L
    val money = price.multiply(BigDecimal(totalEggs)).divide(BigDecimal(30), 2, RoundingMode.HALF_UP)
    val eggPrice = price.divide(BigDecimal(30), 2, RoundingMode.HALF_UP)

    val budgetBd = budget.toBD()
    val bTrays = if (price.signum() > 0) budgetBd.divide(price, 0, RoundingMode.DOWN).toLong() else 0L
    val bRest = budgetBd.subtract(price.multiply(BigDecimal(bTrays)))
    val bEggs = if (price.signum() > 0) bRest.multiply(BigDecimal(30)).divide(price, 0, RoundingMode.DOWN).toLong() else 0L

    val df = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().imePadding()
    ) {
        item {
            Text("🧮 Ýumurtga hasaby", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Egg)
            Text("1 latok = 30 ýumurtga", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Panel {
                Text("Latok bahasy", fontWeight = FontWeight.Bold)
                NumField(
                    priceText,
                    { s -> priceText = s.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(10); store.price = priceText },
                    "1 latok = ? manat", Modifier.fillMaxWidth(), decimal = true
                )
                if (price.signum() > 0)
                    Text("1 ýumurtga ≈ ${fmtMoney(eggPrice)} manat", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(rows.size) { i ->
            if (i < rows.size) {
                val r = rows[i]
                val sub = (r.count.toLongOrNull() ?: 0L) * (r.size.toLongOrNull() ?: 0L)
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Hatar ${i + 1}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (rows.size > 1) TextButton(onClick = { rows.removeAt(i) }) { Text("Aýyr", color = Bad) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(r.count, { s -> r.count = s.filter { c -> c.isDigit() }.take(7) }, "Sany", Modifier.weight(1f))
                        NumField(r.size, { s -> r.size = s.filter { c -> c.isDigit() }.take(5) }, "Bir toplumda latok", Modifier.weight(1.3f))
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PRESETS.forEach { (v, label) ->
                            FilterChip(selected = r.size == v, onClick = { r.size = v }, label = { Text(label) })
                        }
                    }
                    if (sub > 0) Text("= ${fmtNum(sub)} latok", color = Egg, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            OutlinedButton(onClick = { rows.add(RowState("1", "")) }, modifier = Modifier.fillMaxWidth()) {
                Text("+ Başga hatar goş (garyşyk hasap)")
            }
        }
        item {
            Panel {
                Text("Aýry ýumurtga (latoga ýetmeýän)", fontWeight = FontWeight.Bold)
                NumField(loose, { s -> loose = s.filter { c -> c.isDigit() }.take(7) }, "Ýumurtga sany", Modifier.fillMaxWidth())
            }
        }
        item {
            Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("JEMI", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${fmtNum(trays)} latok" + if (leftEggs > 0) " + $leftEggs ýumurtga" else "",
                        fontSize = 22.sp, fontWeight = FontWeight.Bold
                    )
                    Text("🥚 ${fmtNum(totalEggs)} ýumurtga")
                    Text("${fmtMoney(money)} manat", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Egg)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text("Tertip (paddon görnüşi):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 80, 120).forEach { s ->
                            FilterChip(selected = palSize == s, onClick = { palSize = s }, label = { Text("$s") })
                        }
                    }
                    Text(breakdown(trays, palSize.toLong(), leftEggs), fontWeight = FontWeight.Medium)
                    Button(
                        onClick = {
                            store.addHistory("${fmtNum(trays)} latok × ${fmtMoney(price)} = ${fmtMoney(money)} manat")
                            history = store.history()
                        },
                        enabled = totalEggs > 0 && price.signum() > 0,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Taryhda sakla") }
                }
            }
        }
        item {
            Panel {
                Text("↩ Tersine hasap", fontWeight = FontWeight.Bold)
                Text("Pul näçe bolsa, näçe latok alyp bolýar?", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                NumField(budget, { s -> budget = s.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(12) }, "Pul (manat)", Modifier.fillMaxWidth(), decimal = true)
                if (budgetBd.signum() > 0 && price.signum() > 0) {
                    Text("${fmtNum(bTrays)} latok" + (if (bEggs > 0) " + $bEggs ýumurtga" else ""), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Egg)
                } else if (budgetBd.signum() > 0) {
                    Text("Ilki latok bahasyny giriz", color = Bad)
                }
            }
        }
        if (history.isNotEmpty()) {
            item {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🕘 Taryh", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { store.clearHistory(); history = emptyList() }) { Text("Arassala", color = Bad) }
                    }
                    history.forEach { (ts, text) ->
                        Column {
                            Text(text, fontWeight = FontWeight.Medium)
                            Text(df.format(Date(ts)), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
