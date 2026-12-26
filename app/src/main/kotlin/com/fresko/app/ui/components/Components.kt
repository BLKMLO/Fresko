package com.fresko.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fresko.core.model.SourceId

/** Referer des couvertures par source (fourni par l'activité ; vide dans les captures). */
val LocalCoverReferers = staticCompositionLocalOf<Map<SourceId, String>> { emptyMap() }

/** Couverture ; initiale du titre pendant le chargement ou sans image. */
@Composable
fun Cover(url: String?, title: String, sourceId: SourceId, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        if (url != null) {
            val referer = LocalCoverReferers.current[sourceId]
            val context = LocalContext.current
            val request = remember(url, referer) {
                ImageRequest.Builder(context).data(url)
                    .apply { if (referer != null) setHeader("Referer", referer) }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Couverture d'une œuvre suivie et son dernier chapitre dans un cartouche, comme une case de
 * narration de BD : jaune si le chapitre est à lire, neutre sinon.
 */
@Composable
fun CoverWithChapter(
    url: String?,
    title: String,
    sourceId: SourceId,
    chapter: String?,
    unread: Boolean,
    early: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (unread) colors.onTertiaryContainer else colors.onSurface
    Box(modifier) {
        Cover(url, title, sourceId, Modifier.fillMaxSize())
        if (chapter != null) Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(end = 6.dp)
                .offset(x = (-5).dp, y = (-10).dp)
                .background(if (unread) colors.tertiaryContainer else colors.surface, RoundedCornerShape(3.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                chapter,
                style = if (unread) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (early) EarlyAccessIcon(Modifier.padding(start = 4.dp), tint = ink)
        }
    }
}

/** Cadenas : le chapitre est en accès anticipé. */
@Composable
fun EarlyAccessIcon(modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(Icons.Filled.Lock, contentDescription = "Accès anticipé", modifier = modifier.size(13.dp), tint = tint)
}

/** Action principale, en jaune, posée sur le bloc bleu. */
@Composable
fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier.fillMaxWidth().height(52.dp),
    ) { Text(text, style = MaterialTheme.typography.titleMedium) }
}

/** Bloc gris pulsé, pour les résultats en cours de chargement. */
@Composable
fun Placeholder(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "placeholder")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(
        modifier
            .alpha(alpha)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}
