package com.backupmymedia.app.ui.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.backupmymedia.app.data.model.Photo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoDetailScreen(photo: Photo, onDismiss: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        photo.name,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleSmall,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Full-resolution image (loads orig_url)
            AsyncImage(
                model = photo.origUrl,
                contentDescription = photo.name,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(modifier = Modifier.padding(16.dp)) {
                MetaRow("Camera", "${photo.make} ${photo.camera}".trim())
                MetaRow("Date", formatDate(photo.dateTaken))
                if (!photo.location.isNullOrBlank()) {
                    MetaRow("Location", photo.location)
                }
                if (photo.fileSize > 0) {
                    MetaRow("Size", formatSize(photo.fileSize))
                }

                if (photo.tags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Tags", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        photo.tags.forEach { tag ->
                            AssistChip(
                                onClick = {},
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    if (value.isBlank() || value == "Unknown" || value == " ") return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(90.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Convert EXIF "YYYY:MM:DD HH:MM:SS" to readable "15 Jul 2023, 14:22" */
private fun formatDate(raw: String): String {
    return try {
        // "2023:07:15 14:22:01" -> "15 Jul 2023, 14:22"
        val parts = raw.split(" ")
        val dateParts = parts[0].split(":")
        val timeParts = parts.getOrNull(1)?.split(":") ?: emptyList()
        val months = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
        val month = months.getOrElse(dateParts[1].toInt() - 1) { dateParts[1] }
        val time = if (timeParts.size >= 2) ", ${timeParts[0]}:${timeParts[1]}" else ""
        "${dateParts[2]} $month ${dateParts[0]}$time"
    } catch (e: Exception) {
        raw
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1_073_741_824 -> "%.1f GB".format(bytes / 1_073_741_824.0)
        bytes >= 1_048_576     -> "%.1f MB".format(bytes / 1_048_576.0)
        bytes >= 1_024         -> "%.1f KB".format(bytes / 1_024.0)
        else                   -> "$bytes B"
    }
}
