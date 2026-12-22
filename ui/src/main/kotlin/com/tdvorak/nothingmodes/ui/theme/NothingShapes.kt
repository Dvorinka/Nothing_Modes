package com.tdvorak.nothingmodes.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object NothingShapes {
    val shapes =
        Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp),
        )

    val pill = RoundedCornerShape(999.dp)
    val technical = RoundedCornerShape(4.dp)
    val microTag = RoundedCornerShape(6.dp)
    val dayPill = RoundedCornerShape(10.dp)
    val compact = RoundedCornerShape(12.dp)
    val input = RoundedCornerShape(16.dp)
    val chip = RoundedCornerShape(16.dp)
    val iconChip = RoundedCornerShape(16.dp)
    val popover = RoundedCornerShape(18.dp)
    val railCard = RoundedCornerShape(18.dp)
    val cardCompact = RoundedCornerShape(20.dp)
    val card = RoundedCornerShape(24.dp)
    val cardLarge = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val dialog = RoundedCornerShape(28.dp)
}
