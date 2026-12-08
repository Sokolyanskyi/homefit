package com.homefit.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.homefit.app.data.db.entities.ExerciseEntity
import com.homefit.app.domain.content.ExerciseDescriptions
import com.homefit.app.domain.content.ExerciseImageFetcher
import com.homefit.app.domain.model.MuscleGroups
import com.homefit.app.ui.theme.Fit
import java.net.URLEncoder

/** Нижний лист с описанием, техникой и картинкой упражнения. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    exercise: ExerciseEntity?,
    onDismiss: () -> Unit,
) {
    if (exercise == null) return

    ModalBottomSheet(onDismissRequest = onDismiss) {
        ExerciseDetailContent(
            exercise = exercise,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        )
    }
}

/**
 * Та же карточка деталей, но встроенная панелью: на широких экранах
 * библиотека показывает список и детали рядом, без шторки поверх.
 */
@Composable
fun ExerciseDetailPane(
    exercise: ExerciseEntity?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (exercise == null) return

    Surface(
        shape = Fit.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Box {
            ExerciseDetailContent(
                exercise = exercise,
                modifier = Modifier.padding(20.dp),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Закрыть")
            }
        }
    }
}

@Composable
private fun ExerciseDetailContent(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val accent = Fit.muscle(exercise.muscleGroup)
        Text(
            exercise.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 40.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DetailChip(MuscleGroups.label(exercise.muscleGroup), accent)
            DetailChip(exercise.kind.label(), MaterialTheme.colorScheme.onSurfaceVariant)
        }

        val context = LocalContext.current
        var imageUrl by remember(exercise.id) { mutableStateOf<String?>(null) }
        var imageLoading by remember(exercise.id) { mutableStateOf(true) }
        LaunchedEffect(exercise.id) {
            imageLoading = true
            imageUrl = ExerciseImageFetcher.fetchImageUrl(exercise.name)
            imageLoading = false
        }

        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.4f)
                .clip(Fit.card)
                .background(Fit.muscleContainer(exercise.muscleGroup)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                imageLoading -> CircularProgressIndicator(strokeWidth = 3.dp)
                imageUrl != null -> AsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(220)
                        .build(),
                    contentDescription = "Техника: ${exercise.name}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth(),
                )
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp),
                    )
                    Text(
                        "Фото техники недоступно",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        Text(
            ExerciseDescriptions.forName(exercise.name)
                ?: "Импортированное упражнение (${MuscleGroups.label(exercise.muscleGroup)}). " +
                    "Выполняйте в умеренном темпе: контролируйте амплитуду, дыхание и положение корпуса. " +
                    "Начните с лёгкого веса/облегчённой версии и наращивайте нагрузку постепенно.",
            style = MaterialTheme.typography.bodyLarge,
            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
        )

        val query = remember(exercise.name) {
            URLEncoder.encode("${exercise.name} техника выполнения", "UTF-8")
        }
        // primary-лайм на светлом фоне не читается — токен сам решает,
        // когда нужен onPrimaryContainer.
        val linkColor = Fit.accentTextOn(MaterialTheme.colorScheme.surfaceVariant)
        Surface(
            shape = Fit.pill,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    // Без обработчика ACTION_VIEW (урезанная прошивка,
                    // отключённый браузер) startActivity бросает исключение
                    // и роняет приложение.
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=$query&tbm=isch")
                    )
                    runCatching { context.startActivity(intent) }
                },
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = linkColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "Найти технику в интернете",
                    style = MaterialTheme.typography.bodyMedium,
                    color = linkColor,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailChip(text: String, color: androidx.compose.ui.graphics.Color) {
    // Текст чипа читаемый на светлой подложке: акцент только у подложки.
    val textColor = Fit.readableOn(
        MaterialTheme.colorScheme.surface,
        color,
        MaterialTheme.colorScheme.onSurface,
    )
    Surface(shape = Fit.pill, color = color.copy(alpha = 0.14f)) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}