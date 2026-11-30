package com.zuryat.chickens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

val Purple = Color(0xFF373155)
val PurpleDark = Color(0xFF2A2542)
val PurpleLight = Color(0xFF4A4370)
val Egg = Color(0xFFFFC857)
val Cream = Color(0xFFFFF3D6)
val Pink = Color(0xFFFF8FAB)
val Good = Color(0xFF7BE0A4)
val Bad = Color(0xFFFF6B6B)

private val Scheme = darkColorScheme(
    primary = Egg, onPrimary = Purple,
    secondary = Pink, onSecondary = Purple,
    tertiary = Good,
    background = PurpleDark, onBackground = Cream,
    surface = Purple, onSurface = Cream,
    surfaceVariant = PurpleLight, onSurfaceVariant = Color(0xFFD9D2F2),
    primaryContainer = PurpleLight, onPrimaryContainer = Cream,
    secondaryContainer = Color(0xFF5A5190), onSecondaryContainer = Cream,
    outline = Color(0xFF8E85B8),
    error = Bad
)

@Composable
fun ZuryatTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun NumField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    )
}
