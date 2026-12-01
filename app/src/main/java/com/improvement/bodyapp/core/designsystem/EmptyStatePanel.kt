package com.improvement.bodyapp.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.improvement.bodyapp.domain.ThemeMode
import com.improvement.bodyapp.ui.components.BodyPrimaryButton
import com.improvement.bodyapp.ui.components.BodySecondaryTonalButton
import com.improvement.bodyapp.ui.theme.BodyAppTheme
import com.improvement.bodyapp.ui.theme.BodyTokens

/**
 * Reusable flat Material 3 empty-state panel that eliminates dead ends by pairing an icon
 * illustration, clear message, and up to two accessible recovery actions.
 */
@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hasPrimaryAction = !actionLabel.isNullOrBlank() && onAction != null
    val hasSecondaryAction = !secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BodyTokens.CardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (hasPrimaryAction || hasSecondaryAction) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasPrimaryAction && hasSecondaryAction) {
                        BodyPrimaryButton(
                            onClick = onAction!!,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = actionLabel!!,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        BodySecondaryTonalButton(
                            onClick = onSecondaryAction!!,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = secondaryActionLabel!!,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (hasPrimaryAction) {
                        BodyPrimaryButton(onClick = onAction!!) {
                            Text(
                                text = actionLabel!!,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (hasSecondaryAction) {
                        BodySecondaryTonalButton(onClick = onSecondaryAction!!) {
                            Text(
                                text = secondaryActionLabel!!,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "EmptyState Light", showBackground = true)
@Composable
private fun EmptyStatePanelLightPreview() {
    BodyAppTheme(themeMode = ThemeMode.LIGHT) {
        Box(modifier = Modifier.padding(16.dp)) {
            EmptyStatePanel(
                icon = Icons.Rounded.Restaurant,
                title = "No meals logged yet today",
                subtitle = "Snap a quick photo for instant AI macro estimates or enter a meal manually.",
                actionLabel = "AI Scan Meal",
                onAction = {},
                secondaryActionLabel = "Manual",
                onSecondaryAction = {}
            )
        }
    }
}

@Preview(name = "EmptyState Dark", showBackground = true)
@Composable
private fun EmptyStatePanelDarkPreview() {
    BodyAppTheme(themeMode = ThemeMode.DARK) {
        Box(modifier = Modifier.padding(16.dp)) {
            EmptyStatePanel(
                icon = Icons.Rounded.Restaurant,
                title = "No meals logged yet today",
                subtitle = "Snap a quick photo for instant AI macro estimates or enter a meal manually.",
                actionLabel = "AI Scan Meal",
                onAction = {},
                secondaryActionLabel = "Manual",
                onSecondaryAction = {}
            )
        }
    }
}
