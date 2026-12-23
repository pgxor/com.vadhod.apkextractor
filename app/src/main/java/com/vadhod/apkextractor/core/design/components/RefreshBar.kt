package com.vadhod.apkextractor.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vadhod.apkextractor.R
import kotlin.math.roundToInt

/**
 * A labelled bar that opens as the user pulls and says what is happening: pull, release, refreshing,
 * done. It takes up real space, so the content below slides down with it.
 *
 * [fraction] is how far the pull has gone; 1 means letting go will refresh. It is a lambda so that
 * dragging only re-runs layout, not composition.
 */
@Composable
fun RefreshBar(
    fraction: () -> Float,
    refreshing: Boolean,
    done: Boolean,
    modifier: Modifier = Modifier,
) {
    val armed by remember { derivedStateOf { fraction() >= 1f } }
    val visible by remember { derivedStateOf { fraction() > 0f } }
    if (!visible && !refreshing) return
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val open = (placeable.height * fraction().coerceIn(0f, 1f)).roundToInt()
                // Bottom-aligned, so the bar slides out from under the search box.
                layout(placeable.width, open) { placeable.place(0, open - placeable.height) }
            }
            .then(modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconModifier = Modifier.size(22.dp)
            when {
                done -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = iconModifier)
                refreshing -> CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    strokeWidth = 3.dp,
                    modifier = iconModifier,
                )
                else -> Icon(
                    Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    // Turns to point up once letting go will refresh.
                    modifier = iconModifier.graphicsLayer { rotationZ = fraction().coerceIn(0f, 1f) * 180f },
                )
            }
            Text(
                stringResource(
                    when {
                        done -> R.string.list_refreshed
                        refreshing -> R.string.refreshing_apps
                        armed -> R.string.release_to_refresh
                        else -> R.string.pull_to_refresh
                    },
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
