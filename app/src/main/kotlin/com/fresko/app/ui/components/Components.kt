package com.fresko.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.fresko.core.model.SourceId

/** Referer des couvertures par source (fourni par l'activité ; vide dans les captures). */
val LocalCoverReferers = staticCompositionLocalOf<Map<SourceId, String>> { emptyMap() }

/** Couverture ; initiale du titre pendant le chargement ou sans image. */
@Composable
fun Cover(url: String?, title: String, sourceId: SourceId, width: Dp, height: Dp) {
    Box(
        Modifier
            .size(width, height)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Cadenas : le chapitre est en accès anticipé. */
@Composable
fun EarlyAccessIcon(modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.Lock,
        contentDescription = "Accès anticipé",
        modifier = modifier.size(13.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
