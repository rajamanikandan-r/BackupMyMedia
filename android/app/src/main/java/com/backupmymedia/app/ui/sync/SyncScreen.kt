package com.backupmymedia.app.ui.sync

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun SyncScreen(
    onBack: () -> Unit,
    viewModel: SyncViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    // rememberPermissionState must be called unconditionally (Compose rules).
    // We always declare both; we only use the one appropriate for the runtime SDK.
    val mediaImagesPermission = rememberPermissionState(android.Manifest.permission.READ_MEDIA_IMAGES)
    val storagePermission = rememberPermissionState(android.Manifest.permission.READ_EXTERNAL_STORAGE)

    val mediaPermission: PermissionState =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) mediaImagesPermission
        else storagePermission

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sync Photos") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Filled.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Spacer(Modifier.height(24.dp))

            Text(
                "Backup Device Photos",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                uiState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(32.dp))

            if (uiState.isSyncing) {
                if (uiState.progressTotal > 0) {
                    val progress = uiState.progressDone.toFloat() / uiState.progressTotal.toFloat()
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${uiState.progressDone} / ${uiState.progressTotal}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(16.dp))

                if (uiState.uploaded > 0 || uiState.skipped > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        StatCard("Uploaded", uiState.uploaded)
                        StatCard("Skipped", uiState.skipped)
                    }
                }

                Spacer(Modifier.height(24.dp))

                OutlinedButton(onClick = viewModel::cancelSync) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cancel")
                }
            } else {
                when {
                    !mediaPermission.status.isGranted && mediaPermission.status.shouldShowRationale -> {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Storage permission is needed to scan photos on this device.",
                                modifier = Modifier.padding(16.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { mediaPermission.launchPermissionRequest() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Grant Permission")
                        }
                    }

                    !mediaPermission.status.isGranted -> {
                        Button(
                            onClick = { mediaPermission.launchPermissionRequest() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Grant Storage Permission")
                        }
                    }

                    else -> {
                        Button(
                            onClick = viewModel::startSync,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Sync")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int) {
    Surface(tonalElevation = 2.dp, shape = MaterialTheme.shapes.medium) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
