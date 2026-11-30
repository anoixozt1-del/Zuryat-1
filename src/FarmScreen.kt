package com.zuryat.chickens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TYPES = listOf("🥚 Ýygnaldy", "💰 Satyş", "🌾 Ýem", "🧾 Çykdajy")

private fun fmtD(d: Double): String = fmtMoney(BigDecimal.valueOf(d))

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun FarmScreen(store: Store) {
    var entries by remember { mutableStateOf(store.entries()) }
    var chickens by remember { mutableStateOf(store.chickens) }
    var showAdd by remember { mutableStateOf(false) }
    val df = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    val collected = entries.filter { it.type == 0 }.sumOf { it.qty }
    val sold = entries.filter { it.type == 1 }.sumOf { it.qty }
    val income = entries.filter { it.type == 1 }.sumOf { it.money }
    val spent = entries.filter { it.type >= 2 }.sumOf { it.money }
    val profit = income - spent
    val stock = collected - sold
    val ch = chickens.toLongOrNull() ?: 0L
    val last = entries.filter { it.type == 0 }.maxByOrNull { it.ts }
    val rate = if (ch > 0 && last != null) last.qty * 30.0 / ch * 100.0 else null

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().imePadding()
        ) {
            item {
                Text("🐔 Ferma depderi", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Egg)
                Text("Ýygnamak, satyş we çykdajylar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Panel {
                    NumField(
                        chickens,
                        { s -> chickens = s.filter { c -> c.isDigit() }.take(7); store.chickens = chickens },
                        "Towuk sany", Modifier.fillMaxWidth()
                    )
                    if (rate != null) Text("Soňky ýygnamada berijilik: ${"%.1f".format(Locale.US, rate)} %", color = Good, fontWeight = FontWeight.Medium)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("Ýygnalan", "${fmtNum(collected.toLong())} latok", Cream, Modifier.weight(1f))
                    Stat("Satylan", "${fmtNum(sold.toLong())} latok", Cream, Modifier.weight(1f))
                }
            }
            item {
                Stat("Ammarda galan", "${fmtNum(stock.toLong())} latok  (${fmtNum((stock * 30).toLong())} ýumurtga)", Egg, Modifier.fillMaxWidth())
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("Girdeji", fmtD(income), Good, Modifier.weight(1f))
                    Stat("Çykdajy", fmtD(spent), Bad, Modifier.weight(1f))
                }
            }
            item {
                Stat("Arassa peýda (manat)", fmtD(profit), if (profit >= 0) Good else Bad, Modifier.fillMaxWidth())
            }
            if (entries.isEmpty()) {
                item { Text("Entek ýazgy ýok. Aşakdaky + düwmesini bas.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(entries.sortedByDescending { it.ts }) { en ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(TYPES[en.type.coerceIn(0, 3)], fontWeight = FontWeight.Bold)
                            val detail = when (en.type) {
                                0 -> "${fmtNum(en.qty.toLong())} latok"
                                1 -> "${fmtNum(en.qty.toLong())} latok · ${fmtD(en.money)} manat"
                                else -> "${fmtD(en.money)} manat"
                            }
                            Text(detail, color = if (en.type >= 2) Bad else Egg, fontWeight = FontWeight.Medium)
                            if (en.note.isNotBlank()) Text(en.note, fontSize = 13.sp)
                            Text(df.format(Date(en.ts)), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            entries = entries.filter { it !== en }
                            store.saveEntries(entries)
                        }) { Icon(Icons.Default.Delete, contentDescription = "Poz", tint = Bad) }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = Egg,
            contentColor = Purple,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) { Icon(Icons.Default.Add, contentDescription = "Goş") }
    }

    if (showAdd) {
        AddDialog(
            defaultPrice = store.price,
            onDismiss = { showAdd = false },
            onAdd = { en ->
                entries = entries + en
                store.saveEntries(entries)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddDialog(defaultPrice: String, onDismiss: () -> Unit, onAdd: (Entry) -> Unit) {
    var type by remember { mutableIntStateOf(0) }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf(defaultPrice) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val q = qty.toLongOrNull() ?: 0L
    val money = when (type) {
        1 -> price.toBD().multiply(BigDecimal(q)).toDouble()
        2, 3 -> amount.toBD().toDouble()
        else -> 0.0
    }
    val valid = if (type <= 1) q > 0 && (type == 0 || price.toBD().signum() > 0) else money > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Purple,
        title = { Text("Täze ýazgy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TYPES.forEachIndexed { i, t ->
                        FilterChip(selected = type == i, onClick = { type = i }, label = { Text(t) })
                    }
                }
                if (type <= 1) NumField(qty, { s -> qty = s.filter { c -> c.isDigit() }.take(7) }, "Latok sany", Modifier.fillMaxWidth())
                if (type == 1) NumField(price, { s -> price = s.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(10) }, "1 latok bahasy (manat)", Modifier.fillMaxWidth(), decimal = true)
                if (type >= 2) NumField(amount, { s -> amount = s.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(12) }, "Möçberi (manat)", Modifier.fillMaxWidth(), decimal = true)
                if (type == 1 && money > 0) Text("Jemi: ${fmtD(money)} manat", color = Egg, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(60) },
                    label = { Text("Bellik (hökmany däl)") }, singleLine = true,
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onAdd(Entry(System.currentTimeMillis(), type, if (type <= 1) q.toDouble() else 0.0, money, note.trim())) }
            ) { Text("Sakla") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ýatyr") } }
    )
}
