package com.aura.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aura.core.designsystem.AuraColors
import com.aura.domain.model.UserRole

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onNavigateToAdmin: () -> Unit = {},
    onNavigateToDownloads: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val user = uiState.user

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AuraColors.Background)
            .padding(16.dp),
    ) {
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AuraColors.Accent)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                // Avatar Icon
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(AuraColors.Surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = AuraColors.Accent,
                        modifier = Modifier.size(54.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Name & Email
                Text(
                    text = user?.displayName ?: "Melody User",
                    color = AuraColors.PrimaryText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = user?.email ?: "user@melody.music",
                    color = AuraColors.SecondaryText,
                    fontSize = 14.sp,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Role Badge
                val isAdmin = user?.role == UserRole.ADMIN
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AuraColors.Surface)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = AuraColors.Accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAdmin) "ADMINISTRATOR" else "MEMBER",
                            color = AuraColors.Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Quick Navigation Options
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isAdmin) {
                        ProfileOptionRow(
                            title = "Admin Catalog Dashboard",
                            subtitle = "Upload tracks & view server metrics",
                            icon = Icons.Default.AdminPanelSettings,
                            iconTint = AuraColors.Accent,
                            onClick = onNavigateToAdmin,
                        )
                    }

                    ProfileOptionRow(
                        title = "Offline Downloads",
                        subtitle = "Manage downloaded tracks",
                        icon = Icons.Default.Download,
                        iconTint = AuraColors.Accent,
                        onClick = onNavigateToDownloads,
                    )

                    ProfileOptionRow(
                        title = "Your Library & Playlists",
                        subtitle = "Liked songs and custom playlists",
                        icon = Icons.Default.LibraryMusic,
                        iconTint = AuraColors.Accent,
                        onClick = onNavigateToLibrary,
                    )
                }

                Spacer(modifier = Modifier.height(36.dp))

                // Logout Button
                Button(
                    onClick = viewModel::logout,
                    enabled = !uiState.isLoggingOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuraColors.ButtonBg,
                        contentColor = AuraColors.ButtonContent,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    if (uiState.isLoggingOut) {
                        CircularProgressIndicator(
                            color = AuraColors.ButtonContent,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = null,
                                tint = AuraColors.ButtonContent,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign Out of Melody",
                                color = AuraColors.ButtonContent,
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
private fun ProfileOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AuraColors.Surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AuraColors.InputBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AuraColors.SurfaceText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                color = AuraColors.SecondaryText,
                fontSize = 12.sp,
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = AuraColors.SecondaryText,
        )
    }
}

