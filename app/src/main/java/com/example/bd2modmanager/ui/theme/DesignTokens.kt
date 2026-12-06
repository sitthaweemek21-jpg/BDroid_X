package com.example.bd2modmanager.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Three-layer design tokens: primitive -> semantic -> component.
 * Colors come from MaterialTheme.colorScheme, so light/dark and dynamic color keep working.
 */

// Layer 1: primitive (raw values)
private object Primitive {
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val radius12 = 12.dp
    val radius16 = 16.dp
    val radius20 = 20.dp
    val elev0 = 0.dp
    val elev1 = 1.dp
    val elev3 = 3.dp
}

// Layer 2: semantic (purpose aliases)
object Tokens {
    val spaceXs = Primitive.space4
    val spaceSm = Primitive.space8
    val spaceMd = Primitive.space12
    val spaceLg = Primitive.space16

    val shapeCard = RoundedCornerShape(Primitive.radius16)
    val shapeThumb = RoundedCornerShape(Primitive.radius12)
    val shapePill = RoundedCornerShape(Primitive.radius20)

    val elevationRest = Primitive.elev1
    val elevationSelected = Primitive.elev3
    val elevationFlat = Primitive.elev0
}

// Layer 3: component
object ModCardTokens {
    val shape = Tokens.shapeCard
    val outerPaddingH = Tokens.spaceLg
    val outerPaddingV = Tokens.spaceXs
    val innerPaddingEnd = Tokens.spaceMd
    val thumbSize = 48.dp
    val thumbShape = Tokens.shapeThumb
    val selectedBorder = 1.5.dp
    val typeBadgeIcon = 14.dp
    val typeBadgePaddingH = Tokens.spaceSm
    val typeBadgePaddingV = Tokens.spaceXs
    val elevationRest = Tokens.elevationRest
    val elevationSelected = Tokens.elevationSelected
}

object FilterRowTokens {
    val shape = Tokens.shapePill
    val gap = Tokens.spaceSm
    val paddingH = Tokens.spaceLg
    val paddingV = Tokens.spaceSm
}
