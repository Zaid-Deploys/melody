package com.aura.feature.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.core.designsystem.AuraColors
import com.aura.domain.model.AdminStats
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@Composable
fun AdminScreen(
    modifier: Modifier = Modifier,
    viewModel: AdminViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var songTitle by remember { mutableStateOf("") }
    var artistId by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("") }
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }
    var selectedArtworkName by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        selectedFileUri = uri
        selectedFileName = uri?.lastPathSegment ?: "Audio file selected"
    }

    val artworkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        selectedArtworkUri = uri
        selectedArtworkName = uri?.lastPathSegment ?: "Cover image selected"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraColors.Background)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AuraColors.Surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = AuraColors.Accent,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Admin Catalog Panel",
                        color = AuraColors.PrimaryText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Manage music library & server metrics",
                        color = AuraColors.SecondaryText,
                        fontSize = 13.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Stats KPI Grid
            if (uiState.isLoadingStats) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AuraColors.Accent)
                }
            } else {
                StatsGrid(stats = uiState.stats)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Feedback Banners
            if (!uiState.uploadSuccessMessage.isNullOrEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AuraColors.Surface)
                        .padding(14.dp),
                ) {
                    Text(
                        text = uiState.uploadSuccessMessage!!,
                        color = AuraColors.Accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (!uiState.error.isNullOrEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AuraColors.Error.copy(alpha = 0.2f))
                        .padding(14.dp),
                ) {
                    Text(
                        text = uiState.error!!,
                        color = AuraColors.Error,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            val textFieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AuraColors.Accent,
                unfocusedBorderColor = AuraColors.DividerBorder,
                focusedContainerColor = AuraColors.InputBg,
                unfocusedContainerColor = AuraColors.InputBg,
                focusedTextColor = AuraColors.PrimaryText,
                unfocusedTextColor = AuraColors.PrimaryText,
                focusedLabelColor = AuraColors.Accent,
                unfocusedLabelColor = AuraColors.SecondaryText,
            )

            // Track Upload Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AuraColors.Surface)
                    .padding(18.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = AuraColors.Accent,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Upload Track to Catalog",
                            color = AuraColors.SurfaceText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = songTitle,
                        onValueChange = { songTitle = it },
                        label = { Text("Track Title") },
                        singleLine = true,
                        colors = textFieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val isUuidValid = remember(artistId) {
                        artistId.isEmpty() || Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$").matches(artistId.trim())
                    }

                    OutlinedTextField(
                        value = artistId,
                        onValueChange = { artistId = it },
                        label = { Text("Artist ID (UUID)") },
                        singleLine = true,
                        isError = !isUuidValid,
                        colors = textFieldColors,
                        supportingText = {
                            if (!isUuidValid) {
                                Text(
                                    text = "Invalid UUID format (${artistId.trim().length}/36 chars). Must match 8-4-4-4-12 format.",
                                    color = AuraColors.Error,
                                    fontSize = 11.sp,
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Quick-Fill for existing artists
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { artistId = "b607ffcd-8f34-4e40-a1c1-095a5ad3846b" },
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = "✨ Atif Aslam",
                                fontSize = 11.sp,
                                color = AuraColors.Accent,
                            )
                        }
                        OutlinedButton(
                            onClick = { artistId = "a3c43f49-acf6-4f43-a417-4facb7fe5a80" },
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                text = "✨ Arijit Singh",
                                fontSize = 11.sp,
                                color = AuraColors.Accent,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = genre,
                            onValueChange = { genre = it },
                            label = { Text("Genre") },
                            singleLine = true,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedTextField(
                            value = language,
                            onValueChange = { language = it },
                            label = { Text("Language") },
                            singleLine = true,
                            colors = textFieldColors,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Audio File Picker Button
                    OutlinedButton(
                        onClick = { filePickerLauncher.launch("audio/*") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AudioFile,
                            contentDescription = null,
                            tint = AuraColors.Accent,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedFileName ?: "Select Audio File (.mp3, .flac)",
                            color = AuraColors.SurfaceText,
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Song Cover Image Picker Button
                    OutlinedButton(
                        onClick = { artworkPickerLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = null,
                            tint = AuraColors.Accent,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedArtworkName ?: "Select Song Cover Image (.jpg, .png)",
                            color = AuraColors.SurfaceText,
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Upload Action Button
                    Button(
                        onClick = {
                            if (songTitle.isNotBlank() && artistId.isNotBlank() && selectedFileUri != null) {
                                val tempAudioFile = copyUriToTempFile(context, selectedFileUri!!, "upload_audio_", ".mp3")
                                val tempArtworkFile = selectedArtworkUri?.let { copyUriToTempFile(context, it, "upload_artwork_", ".jpg") }
                                if (tempAudioFile != null) {
                                    viewModel.uploadSong(
                                        title = songTitle.trim(),
                                        artistId = artistId.trim(),
                                        genre = genre.trim().ifEmpty { null },
                                        language = language.trim().ifEmpty { null },
                                        audioFile = tempAudioFile,
                                        artworkFile = tempArtworkFile,
                                    )
                                }
                            }
                        },
                        enabled = songTitle.isNotBlank() && artistId.isNotBlank() && isUuidValid && selectedFileUri != null && !uiState.isUploading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuraColors.ButtonBg,
                            contentColor = AuraColors.ButtonContent,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        if (uiState.isUploading) {
                            CircularProgressIndicator(
                                color = AuraColors.ButtonContent,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Text(
                                text = "Upload Track to Catalog",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsGrid(stats: AdminStats) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(title = "Total Tracks", value = "${stats.totalSongs}", icon = Icons.Default.MusicNote, modifier = Modifier.weight(1f))
            StatCard(title = "Artists", value = "${stats.totalArtists}", icon = Icons.Default.Person, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(title = "Albums", value = "${stats.totalAlbums}", icon = Icons.Default.Album, modifier = Modifier.weight(1f))
            StatCard(title = "Users", value = "${stats.totalUsers}", icon = Icons.Default.People, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                title = "Storage: ${stats.storageProvider.uppercase()}",
                value = if (stats.awsKeysPresent) "Keys ✅" else "Keys ❌",
                icon = Icons.Default.Storage,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = "Catalog Size",
                value = formatBytes(stats.totalStorageBytes),
                icon = Icons.Default.Storage,
                modifier = Modifier.weight(1f),
            )
        }
        stats.awsBucket?.let { bucket ->
            StatCard(
                title = "AWS Bucket",
                value = bucket,
                icon = Icons.Default.CloudUpload,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AuraColors.Surface)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AuraColors.InputBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = AuraColors.Accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = value, color = AuraColors.SurfaceText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(text = title, color = AuraColors.SecondaryText, fontSize = 12.sp)
            }
        }
    }
}

private fun copyUriToTempFile(
    context: android.content.Context,
    uri: Uri,
    prefix: String = "upload_",
    suffix: String = ".mp3",
): File? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return null
        val tempFile = File.createTempFile(prefix, suffix, context.cacheDir)
        FileOutputStream(tempFile).use { outputStream ->
            inputStream.copyTo(outputStream)
        }
        tempFile
    } catch (e: Exception) {
        null
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb > 1024) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}
