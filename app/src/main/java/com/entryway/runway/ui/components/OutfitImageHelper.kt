package com.entryway.runway.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import java.io.File

@Composable
fun rememberDrawableId(name: String?): Int {
    val ctx = LocalContext.current
    return remember(name) {
        if (name.isNullOrBlank()) 0
        else resolveDrawableId(ctx, name)
    }
}

fun resolveDrawableId(context: Context, name: String): Int {
    return context.resources.getIdentifier(name, "drawable", context.packageName)
}

@Composable
fun OutfitRecordVisual(
    record: OutfitRecord,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.BottomCenter
) {
    val filePath = if (record.saveType == SaveType.CUTOUT) record.cutoutPath ?: record.originalPath else record.originalPath ?: record.cutoutPath
    if (!filePath.isNullOrBlank() && File(filePath).exists()) {
        AsyncImage(
            model = File(filePath),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment
        )
    } else {
        val resId = rememberDrawableId(record.drawableName ?: "sample_outfit_1")
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                alignment = alignment
            )
        }
    }
}

@Composable
fun CandidateVisual(
    candidate: ImportCandidate,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.BottomCenter
) {
    if (!candidate.contentUri.isNullOrBlank()) {
        AsyncImage(
            model = Uri.parse(candidate.contentUri),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            alignment = alignment
        )
    } else {
        val resId = rememberDrawableId(candidate.sampleDrawableName ?: "sample_outfit_1")
        if (resId != 0) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                alignment = alignment
            )
        }
    }
}
