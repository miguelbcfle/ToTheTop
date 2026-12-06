package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.BadgeId
import com.example.ui.theme.AntiqueBrassDeep
import com.example.ui.theme.AntiqueBrassLight
import com.example.ui.theme.AntiqueBrassMid
import com.example.ui.theme.AntiqueBronzeRim

@DrawableRes
fun BadgeId.paintedDrawableRes(): Int = when (this) {
    // 4-Win Pool
    BadgeId.THREE_FAW -> R.drawable.img_badge_three_faw
    BadgeId.TICKET_TO_RIDE -> R.drawable.img_badge_ticket_to_ride
    BadgeId.FAB_FOUR -> R.drawable.img_badge_fab_four
    BadgeId.DONT_LET_ME_DOWN -> R.drawable.img_badge_dont_let_me_down
    // 10-Win Pool
    BadgeId.GETTING_BETTER -> R.drawable.img_badge_getting_better
    BadgeId.PAPERBACK_WRITER -> R.drawable.img_badge_paperback_writer
    BadgeId.WALRUS -> R.drawable.img_badge_walrus
    BadgeId.YES_IT_IS -> R.drawable.img_badge_yes_it_is
    // 15-Win Pool
    BadgeId.LONG_LONG_LONG -> R.drawable.img_badge_long_long_long
    BadgeId.LONG_AND_WINDING_ROAD -> R.drawable.img_badge_long_and_winding_road
    // 20-Win Peak
    BadgeId.HELTER_SKELTER -> R.drawable.img_badge_helter_skelter
    // Streak Breaker Pool
    BadgeId.MAXWELLS_SILVER_HAMMER -> R.drawable.img_badge_maxwells_silver_hammer
    BadgeId.TAXMAN -> R.drawable.img_badge_taxman
    BadgeId.GET_BACK -> R.drawable.img_badge_get_back
    BadgeId.WARM_GUN -> R.drawable.img_badge_warm_gun
    BadgeId.HELLO_GOODBYE -> R.drawable.img_badge_hello_goodbye
    BadgeId.BESAME_MUCHO -> R.drawable.img_badge_besame_mucho
    // Nowhere Land Vault Pool
    BadgeId.HELP -> R.drawable.img_badge_help
    BadgeId.HIDE_YOUR_LOVE_AWAY -> R.drawable.img_badge_hide_your_love_away
    BadgeId.GOT_TO_GET_YOU_INTO_MY_LIFE -> R.drawable.img_badge_got_to_get_you_into_my_life
    BadgeId.HOLD_ME_TIGHT -> R.drawable.img_badge_hold_me_tight
    BadgeId.HONEY_PIE -> R.drawable.img_badge_honey_pie
}

/**
 * Showcases all 22 custom engraved antique brass medallions at full crisp fidelity,
 * preserving rim-breaking details (lasso rope, curling sheet music) with transparent
 * backgrounds and a warm golden spotlight aura behind unlocked medallions.
 */
@Composable
fun BadgeEmblemArt(
    badge: BadgeId,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    locked: Boolean = false,
    showAura: Boolean = true
) {
    val grayscaleFilter = if (locked) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.12f) })
    } else {
        null
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (!locked && showAura) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AntiqueBrassLight.copy(alpha = 0.42f),
                            AntiqueBrassMid.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.minDimension * 0.52f
                )
            }
        }

        Image(
            painter = painterResource(id = badge.paintedDrawableRes()),
            contentDescription = badge.badgeName,
            contentScale = ContentScale.Fit,
            colorFilter = grayscaleFilter,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (locked) 0.48f else 1f)
        )

        if (locked) {
            Surface(
                shape = CircleShape,
                color = AntiqueBronzeRim.copy(alpha = 0.88f),
                border = BorderStroke(1.5.dp, AntiqueBrassMid.copy(alpha = 0.75f)),
                shadowElevation = 4.dp,
                modifier = Modifier.size((size.value * 0.28f).coerceIn(28f, 52f).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Badge locked",
                        tint = AntiqueBrassLight,
                        modifier = Modifier.size((size.value * 0.15f).coerceIn(16f, 28f).dp)
                    )
                }
            }
        }
    }
}

/**
 * Displays the user's custom engraved brass safe medallion (Hide Your Love Away)
 * for the Nowhere Land Vault header and dock emblem so 100% of badge artwork comes from user assets.
 */
@Composable
fun NowhereLandVaultEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    Image(
        painter = painterResource(id = R.drawable.img_badge_hide_your_love_away),
        contentDescription = "Nowhere Land Vault Medallion",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
