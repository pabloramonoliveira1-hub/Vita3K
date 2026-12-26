package org.vita3k.emulator.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.vita3k.emulator.R
import org.vita3k.emulator.data.AppInfo
import org.vita3k.emulator.data.FirmwareInstallState
import org.vita3k.emulator.data.UpdateCheckResult
import org.vita3k.emulator.ui.viewmodel.AppAction
import org.vita3k.emulator.data.SortOption
import org.vita3k.emulator.data.ViewMode

data class CetusGameItem(
    val titleId: String,
    val title: String,
    val iconBitmap: ImageBitmap?
)

@Composable
fun AppsListScreen(
    apps: List<AppInfo>,
    initialized: Boolean,
    loading: Boolean,
    appVersion: String,
    searchQuery: String,
    sortOption: SortOption,
    viewMode: ViewMode,
    updateCheckInProgress: Boolean,
    updateCheckResult: UpdateCheckResult?,
    firmwareInstallState: FirmwareInstallState,
    actionInProgress: Boolean,
    actionResultMessage: String?,
    selectionMode: Boolean,
    selectedAppIds: Set<String>,
    resolveAvailableActions: (AppInfo) -> Set<AppAction>,
    onAppSelected: (AppInfo) -> Unit,
    onRunAppAction: (AppInfo, AppAction) -> Unit,
    onPrepareAppActions: (AppInfo) -> Unit,
    onShowAppInfo: (AppInfo) -> Unit,
    onToggleAppSelection: (AppInfo) -> Unit,
    onSetSelectionMode: (Boolean) -> Unit,
    onSelectAllVisible: () -> Unit,
    onRunBatchDeleteSelected: () -> Unit,
    onDismissActionResult: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSortChanged: (SortOption) -> Unit,
    onViewModeToggle: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismissUpdateCheckResult: () -> Unit,
    onRefresh: () -> Unit,
    onInstallClick: () -> Unit,
    onDownloadMainFirmware: () -> Unit,
    onDownloadFontPackage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenTrophyManager: () -> Unit,
    onOpenUserManagement: () -> Unit,
    onOpenWelcomeScreen: () -> Unit,
    onOpenCustomConfig: (AppInfo) -> Unit,
    onCreateAppShortcut: (AppInfo) -> Unit
) {
    val cetusGames = remember(apps) {
        apps.map { app ->
            CetusGameItem(
                titleId = app.titleId,
                title = app.title,
                iconBitmap = app.iconPath?.let { path ->
                    try {
                        BitmapFactory.decodeFile(path)?.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                }
            )
        }
    }

    CetusHomeScreen(
        games = cetusGames,
        performanceModeLabel = "Desempenho Máximo",
        onLaunchGame = { item ->
            apps.firstOrNull { it.titleId == item.titleId }?.let { onAppSelected(it) }
        },
        onInstallGame = onInstallClick,
        onOpenPerformanceMenu = onOpenSettings,
        onOpenChat = onOpenUserManagement,
        onOpenSettings = onOpenSettings,
        onOpenVip = onOpenVip,
        onOpenProfile = onOpenUserManagement,
        onOpenAbout = onOpenWelcomeScreen
    )
}
@Composable
private fun CetusHomeScreen(
    games: List<CetusGameItem>,
    performanceModeLabel: String,
    onLaunchGame: (CetusGameItem) -> Unit,
    onInstallGame: () -> Unit,
    onOpenPerformanceMenu: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    var customWallpaperUri by remember { mutableStateOf(CetusWallpaperManager.getWallpaperUri(context)) }
    var customBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(customWallpaperUri) {
        customBitmap = withContext(Dispatchers.IO) {
            customWallpaperUri?.let { uri ->
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            CetusWallpaperManager.saveWallpaperUri(context, uri)
            customWallpaperUri = uri
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D131B))
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = "Tema de fundo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (customWallpaperUri == null) {
            Image(
                painter = painterResource(id = R.drawable.theme_vip_kraken),
                contentDescription = "Fundo padrão CetusX",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.65f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "CetusX",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CetusX",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    onClick = onOpenPerformanceMenu,
                    shape = CircleShape,
                    color = Color(0xFF1E293B).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = performanceModeLabel,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = "Chat",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chat",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Mais opções",
                            tint = Color.White
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color(0xFF1A222B))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Adicionar Tema",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF4FC3F7)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                wallpaperPickerLauncher.launch(arrayOf("image/*"))
                            }
                        )

                        if (customWallpaperUri != null) {
                            DropdownMenuItem(
                                text = { Text("Restaurar Tema Padrão", color = Color.LightGray) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = Color.LightGray
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    CetusWallpaperManager.saveWallpaperUri(context, null)
                                    customWallpaperUri = null
                                }
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Adicionar Jogo",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF4FC3F7)
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onInstallGame()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Configurações", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenSettings()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("VIP", color = Color(0xFFFFD700)) },
                            leadingIcon = {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700))
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenVip()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Perfil de Usuário", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenProfile()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Sobre o App", color = Color.White) },
                            leadingIcon = {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color.White)
                            },
                            onClick = {
                                menuExpanded = false
                                onOpenAbout()
                            }
                        )
                    }
                }
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
        ) {
            items(games, key = { it.titleId }) { game ->
                CetusGameCard(
                    game = game,
                    onClick = { onLaunchGame(game) }
                )
            }
        }
    }
}
@Composable
private fun CetusGameCard(
    game: CetusGameItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF182026).copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1419)),
                contentAlignment = Alignment.Center
            ) {
                if (game.iconBitmap != null) {
                    Image(
                        bitmap = game.iconBitmap,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = game.title.take(2).uppercase(),
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = game.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

object CetusWallpaperManager {
    private const val PREFS_NAME = "cetusx_wallpaper_prefs"
    private const val KEY_WALLPAPER_URI = "custom_wallpaper_uri"

    fun saveWallpaperUri(context: Context, uri: Uri?) {
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            if (uri != null) {
                putString(KEY_WALLPAPER_URI, uri.toString())
            } else {
                remove(KEY_WALLPAPER_URI)
            }
        }
    }

    fun getWallpaperUri(context: Context): Uri? {
        val uriString = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_WALLPAPER_URI, null)
        return uriString?.let { Uri.parse(it) }
    }
}

@Composable
fun AppIcon(
    app: AppInfo,
    modifier: Modifier = Modifier,
    size: Int = 56
) {
    val bitmap = remember(app.iconPath) {
        app.iconPath?.let { path ->
            try {
                BitmapFactory.decodeFile(path)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }

    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1419)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.title.take(2).uppercase(),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CompatBadge(
    app: AppInfo,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color(0xFF4CAF50).copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color(0xFF4CAF50).copy(alpha = 0.6f))
    ) {
        Text(
            text = "PS Vita",
            color = Color(0xFF4CAF50),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
