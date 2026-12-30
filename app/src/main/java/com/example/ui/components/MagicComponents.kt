package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.MagicAccentGradient
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary

@Composable
fun MagicHeroBackground(
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.55f
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_splash_hero)
    } else null

    Box(modifier = modifier.background(MagicObsidian)) {
        AsyncImage(
            model = R.drawable.img_splash_hero,
            contentDescription = stringResource(R.string.cd_hero_background),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MagicObsidian.copy(alpha = scrimAlpha * 0.7f),
                            MagicObsidian.copy(alpha = scrimAlpha),
                            MagicObsidian
                        )
                    )
                )
        )
    }
}

@Composable
fun MagicLogoMark(
    size: Dp,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_magic_tv_logo)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MagicElectricBlue.copy(alpha = 0.30f),
                        MagicPurple.copy(alpha = 0.18f),
                        Color.Transparent
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_magic_tv_logo,
            contentDescription = stringResource(R.string.cd_magic_logo),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.88f)
                .clip(RoundedCornerShape(size * 0.24f))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MagicElectricBlue.copy(alpha = 0.65f),
                            MagicPurple.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(size * 0.24f)
                )
        )
    }
}

@Composable
fun MagicTvBannerPreview(
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tv_banner)
    } else null

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MagicObsidian,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(MagicElectricBlue.copy(alpha = 0.55f), MagicPurple.copy(alpha = 0.55f))
            )
        ),
        tonalElevation = 6.dp
    ) {
        AsyncImage(
            model = R.drawable.img_tv_banner,
            contentDescription = stringResource(R.string.cd_tv_banner),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )
    }
}

@Composable
fun MagicPrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTv: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && isTv) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "primary_btn_scale"
    )
    val shape: Shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = if (isTv) 52.dp else 48.dp)
            .clip(shape)
            .background(MagicAccentGradient)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) MagicCyanGlow else Color.White.copy(alpha = 0.22f),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (isTv) 22.dp else 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (isTv) 22.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = if (isTv) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MagicSecondaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTv: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && isTv) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "secondary_btn_scale"
    )
    val shape = RoundedCornerShape(14.dp)

    Surface(
        modifier = modifier
            .scale(scale)
            .heightIn(min = if (isTv) 52.dp else 48.dp)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MagicElectricBlue),
                role = Role.Button,
                onClick = onClick
            ),
        shape = shape,
        color = if (isFocused) MagicCardElevated else MagicCardSlate.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) MagicElectricBlue else MagicBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isTv) 20.dp else 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) MagicCyanGlow else MagicTextSecondary,
                modifier = Modifier.size(if (isTv) 21.dp else 18.dp)
            )
            if (text.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = text,
                    style = if (isTv) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = MagicTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MagicSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTv: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused && isTv) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "chip_scale"
    )
    val shape = RoundedCornerShape(12.dp)

    val bgBrush = when {
        selected -> MagicAccentGradient
        else -> Brush.linearGradient(
            listOf(
                if (isFocused) MagicCardElevated else MagicSurfaceNavy.copy(alpha = 0.9f),
                if (isFocused) MagicCardElevated else MagicSurfaceNavy.copy(alpha = 0.9f)
            )
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = when {
                    isFocused -> MagicCyanGlow
                    selected -> Color.White.copy(alpha = 0.30f)
                    else -> MagicBorderSubtle
                },
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MagicCyanGlow),
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = if (isTv) 18.dp else 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (isTv) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MagicTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MagicGlassCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.dp)
    val scale by animateFloatAsState(
        targetValue = if (isFocused && onClick != null) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f),
        label = "card_scale"
    )

    val cardModifier = if (onClick != null) {
        modifier
            .scale(scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = MagicElectricBlue),
                onClick = onClick
            )
            .onFocusChanged { }
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = if (isFocused && onClick != null) {
            MagicCardElevated.copy(alpha = 0.96f)
        } else {
            MagicSurfaceNavy.copy(alpha = 0.86f)
        },
        border = BorderStroke(
            width = if (isFocused && onClick != null) 2.5.dp else 1.dp,
            color = if (isFocused && onClick != null) MagicCyanGlow else MagicBorderSubtle.copy(alpha = 0.75f)
        ),
        tonalElevation = 4.dp
    ) {
        Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}
