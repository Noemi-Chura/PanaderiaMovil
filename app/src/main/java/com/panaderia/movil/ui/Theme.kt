package com.panaderia.movil.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Misma paleta que custom.css de la web
val Cafe = Color(0xFFB5651D)
val CafeOscuro = Color(0xFF8F4F16)
val Crema = Color(0xFFFFF8EF)
val Texto = Color(0xFF3B2A1E)

@Composable
fun PanaderiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Cafe,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF3DFC8),
            onPrimaryContainer = CafeOscuro,
            background = Crema,
            surface = Color.White,
            onBackground = Texto,
            onSurface = Texto
        ),
        content = content
    )
}
