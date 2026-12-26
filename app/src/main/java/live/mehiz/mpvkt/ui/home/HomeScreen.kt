package live.mehiz.mpvkt.ui.home

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.FloatingActionButton
import live.mehiz.mpvkt.App
import live.mehiz.mpvkt.preferences.preference.collectAsState
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import `is`.xyz.mpv.Utils.PROTOCOLS
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import live.mehiz.mpvkt.presentation.Screen
import live.mehiz.mpvkt.ui.player.PlayerActivity
import live.mehiz.mpvkt.ui.preferences.PreferencesScreen
import live.mehiz.mpvkt.ui.utils.LocalBackStack

@Serializable
object HomeScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val scope = rememberCoroutineScope()

    val requiredPermission = remember {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
      } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
      }
    }

    var hasPermission by remember {
      mutableStateOf(
        ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED,
      )
    }

    var allVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState { 2 } // 0 = All Videos, 1 = Folders
    val selectedTab = pagerState.currentPage
    val playerPreferences = App.graph.playerPreferences
    val lastUri by playerPreferences.lastPlayedUri.collectAsState()
    val lastTitle by playerPreferences.lastPlayedTitle.collectAsState()
    val pinned by playerPreferences.pinnedFolders.collectAsState()
    fun togglePin(path: String) {
      playerPreferences.pinnedFolders.set(if (path in pinned) pinned - path else pinned + path)
    }
    var selectedFolderPath by remember { mutableStateOf<String?>(null) }

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortBy by remember { mutableStateOf(MediaSortBy.DATE) }
    var sortOrder by remember { mutableStateOf(MediaSortOrder.DESCENDING) }
    var isGridView by remember { mutableStateOf(false) }

    var showSortDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }
    var pendingDeleteVideo by remember { mutableStateOf<VideoItem?>(null) }

    fun refreshVideos() {
      if (!hasPermission) return
      scope.launch {
        isLoading = true
        allVideos = MediaLibraryRepository.loadVideos(context)
        isLoading = false
      }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.RequestPermission(),
    ) { granted ->
      hasPermission = granted
      if (granted) refreshVideos()
    }

    val documentPicker = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) playFile(uri.toString(), context)
    }

    val deleteLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        refreshVideos()
      }
      pendingDeleteVideo = null
    }

    // Request permission automatically on first launch if not granted
    LaunchedEffect(Unit) {
      if (!hasPermission) {
        permissionLauncher.launch(requiredPermission)
      } else {
        refreshVideos()
      }
    }

    // Auto-refresh whenever Android MediaStore detects new/removed videos (like Next Player)
    DisposableEffect(hasPermission) {
      if (!hasPermission) return@DisposableEffect onDispose {}
      val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          refreshVideos()
        }
      }
      context.contentResolver.registerContentObserver(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        true,
        observer,
      )
      onDispose {
        context.contentResolver.unregisterContentObserver(observer)
      }
    }

    BackHandler(enabled = selectedFolderPath != null || isSearchActive) {
      when {
        isSearchActive -> {
          isSearchActive = false
          searchQuery = ""
        }
        selectedFolderPath != null -> {
          selectedFolderPath = null
        }
      }
    }

    val folders = remember(allVideos, searchQuery, sortBy, sortOrder, pinned) {
      val grouped = MediaLibraryRepository.groupByFolder(allVideos)
      val filtered = if (searchQuery.isBlank()) {
        grouped
      } else {
        grouped.filter { it.name.contains(searchQuery, ignoreCase = true) }
      }
      MediaLibraryRepository.sortFolders(filtered, sortBy, sortOrder).sortedBy { it.path !in pinned }
    }

    val currentFolder = remember(folders, selectedFolderPath) {
      if (selectedFolderPath == null) null
      else MediaLibraryRepository.groupByFolder(allVideos).find { it.path == selectedFolderPath }
    }

    val visibleVideos = remember(allVideos, selectedFolderPath, searchQuery, sortBy, sortOrder) {
      val base = if (selectedFolderPath != null) {
        allVideos.filter { it.folderPath == selectedFolderPath }
      } else {
        allVideos
      }
      val filtered = if (searchQuery.isBlank()) {
        base
      } else {
        base.filter {
          it.name.contains(searchQuery, ignoreCase = true) ||
            it.folderName.contains(searchQuery, ignoreCase = true)
        }
      }
      MediaLibraryRepository.sortVideos(filtered, sortBy, sortOrder)
    }

    fun requestDeleteVideo(video: VideoItem) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        try {
          val pendingIntent = MediaStore.createDeleteRequest(
            context.contentResolver,
            listOf(video.uri),
          )
          pendingDeleteVideo = video
          deleteLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        } catch (_: Exception) {
          pendingDeleteVideo = null
        }
      } else {
        pendingDeleteVideo = video
      }
    }

    Scaffold(
      floatingActionButton = {
        if (lastUri.isNotEmpty()) {
          FloatingActionButton(onClick = { playFile(lastUri, context, lastTitle) }) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Play last video")
          }
        }
      },
      topBar = {
        if (isSearchActive) {
          TopAppBar(
            title = {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text(if (selectedTab == 1 && selectedFolderPath == null) "Search folders..." else "Search videos...")
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            },
            navigationIcon = {
              IconButton(
                onClick = {
                  isSearchActive = false
                  searchQuery = ""
                },
              ) {
                Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Close search")
              }
            },
            actions = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Default.Close, contentDescription = "Clear search")
                }
              }
            },
          )
        } else {
          TopAppBar(
            title = {
              Text(
                text = currentFolder?.name ?: "mpvKt",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold,
              )
            },
            navigationIcon = {
              if (currentFolder != null) {
                IconButton(onClick = { selectedFolderPath = null }) {
                  Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Back to folders")
                }
              }
            },
            actions = {
              if (hasPermission) {
                IconButton(onClick = { isSearchActive = true }) {
                  Icon(Icons.Default.Search, contentDescription = "Search")
                }
                IconButton(onClick = { showSortDialog = true }) {
                  Icon(Icons.AutoMirrored.Default.Sort, contentDescription = "Sort")
                }
                IconButton(onClick = { isGridView = !isGridView }) {
                  Icon(
                    imageVector = if (isGridView) Icons.AutoMirrored.Default.ViewList else Icons.Default.GridView,
                    contentDescription = if (isGridView) "List view" else "Grid view",
                  )
                }
              }
              Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                  Icon(Icons.Default.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(
                  expanded = showOverflowMenu,
                  onDismissRequest = { showOverflowMenu = false },
                ) {
                  if (hasPermission) {
                    DropdownMenuItem(
                      text = { Text("Refresh") },
                      leadingIcon = { Icon(Icons.Default.Refresh, null) },
                      onClick = {
                        showOverflowMenu = false
                        refreshVideos()
                      },
                    )
                  }
                  DropdownMenuItem(
                    text = { Text("Open file") },
                    leadingIcon = { Icon(Icons.Default.FileOpen, null) },
                    onClick = {
                      showOverflowMenu = false
                      documentPicker.launch(arrayOf("video/*", "*/*"))
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Open URL") },
                    leadingIcon = { Icon(Icons.Default.Link, null) },
                    onClick = {
                      showOverflowMenu = false
                      showUrlDialog = true
                    },
                  )
                  HorizontalDivider()
                  DropdownMenuItem(
                    text = { Text("Settings") },
                    leadingIcon = { Icon(Icons.Default.Settings, null) },
                    onClick = {
                      showOverflowMenu = false
                      backstack.add(PreferencesScreen)
                    },
                  )
                }
              }
            },
          )
        }
      },
    ) { padding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) {
        if (!hasPermission) {
          PermissionPrompt(
            onRequestPermission = { permissionLauncher.launch(requiredPermission) },
            onOpenSettings = {
              val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
              }
              context.startActivity(intent)
            },
            onOpenFile = { documentPicker.launch(arrayOf("video/*", "*/*")) },
          )
          return@Column
        }

        val library: @Composable (Int) -> Unit = { page ->
        when {
          isLoading && allVideos.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          page == 1 && selectedFolderPath == null -> {
            if (folders.isEmpty()) {
              EmptyLibraryState(
                message = if (searchQuery.isNotBlank()) "No folders match \"$searchQuery\"" else "No video folders found",
                onRefresh = ::refreshVideos,
              )
            } else if (isGridView) {
              LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(folders, key = { it.path }) { folder ->
                  FolderGridItem(
                    folder = folder,
                    onClick = { selectedFolderPath = folder.path },
                    pinned = folder.path in pinned,
                    onLongClick = { togglePin(folder.path) },
                  )
                }
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(folders, key = { it.path }) { folder ->
                  FolderListItem(
                    folder = folder,
                    onClick = { selectedFolderPath = folder.path },
                    pinned = folder.path in pinned,
                    onLongClick = { togglePin(folder.path) },
                  )
                }
              }
            }
          }
          else -> {
            if (visibleVideos.isEmpty()) {
              EmptyLibraryState(
                message = if (searchQuery.isNotBlank()) "No videos match \"$searchQuery\"" else "No videos found",
                onRefresh = ::refreshVideos,
              )
            } else if (isGridView) {
              LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(visibleVideos, key = { it.id }) { video ->
                  VideoGridItem(
                    video = video,
                    onClick = { playFile(video.uri.toString(), context, video.name) },
                    onInfoClick = { infoVideo = video },
                    onShareClick = { shareVideo(video, context) },
                    onDeleteClick = { requestDeleteVideo(video) },
                  )
                }
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(vertical = 6.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(visibleVideos, key = { it.id }) { video ->
                  VideoListItem(
                    video = video,
                    onClick = { playFile(video.uri.toString(), context, video.name) },
                    onInfoClick = { infoVideo = video },
                    onShareClick = { shareVideo(video, context) },
                    onDeleteClick = { requestDeleteVideo(video) },
                  )
                }
              }
            }
          }
        }
        }

        if (selectedFolderPath == null) {
          TabRow(selectedTabIndex = selectedTab) {
            listOf(Icons.Default.VideoLibrary to "All videos", Icons.Default.Folder to "Folders")
              .forEachIndexed { index, (icon, label) ->
                Tab(
                  selected = selectedTab == index,
                  onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                  modifier = Modifier.height(36.dp),
                ) {
                  Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
                }
              }
          }
          HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { library(it) }
        } else {
          library(0)
        }
      }
    }

    if (showSortDialog) {
      SortDialog(
        currentSortBy = sortBy,
        currentSortOrder = sortOrder,
        isFoldersView = selectedTab == 1 && selectedFolderPath == null,
        onDismiss = { showSortDialog = false },
        onApply = { newBy, newOrder ->
          sortBy = newBy
          sortOrder = newOrder
          showSortDialog = false
        },
      )
    }

    if (showUrlDialog) {
      OpenUrlDialog(
        onDismiss = { showUrlDialog = false },
        onOpen = { url ->
          showUrlDialog = false
          playFile(url, context)
        },
      )
    }

    infoVideo?.let { video ->
      VideoInfoDialog(
        video = video,
        onDismiss = { infoVideo = null },
      )
    }

    // Legacy Android 10 and below delete confirmation dialog
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && pendingDeleteVideo != null) {
      val target = pendingDeleteVideo!!
      AlertDialog(
        onDismissRequest = { pendingDeleteVideo = null },
        title = { Text("Delete video?") },
        text = { Text("Delete \"${target.name}\" from your device?") },
        confirmButton = {
          TextButton(
            onClick = {
              try {
                context.contentResolver.delete(target.uri, null, null)
              } catch (_: Exception) {
              }
              pendingDeleteVideo = null
              refreshVideos()
            },
          ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
          TextButton(onClick = { pendingDeleteVideo = null }) { Text("Cancel") }
        },
      )
    }
  }

  private fun isURLValid(url: String): Boolean {
    val uri = url.toUri()
    return uri.isHierarchical && !uri.isRelative &&
      !(uri.host.isNullOrBlank() && uri.path.isNullOrBlank()) &&
      PROTOCOLS.contains(uri.scheme)
  }

  private fun shareVideo(video: VideoItem, context: Context) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "video/*"
      putExtra(Intent.EXTRA_STREAM, video.uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share video"))
  }

  fun playFile(filepath: String, context: Context, title: String? = null) {
    val i = Intent(Intent.ACTION_VIEW, filepath.toUri())
    i.setClass(context, PlayerActivity::class.java)
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (!title.isNullOrBlank()) i.putExtra("title", title)
    context.startActivity(i)
  }
}

@Composable
private fun PermissionPrompt(
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenFile: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Default.VideoLibrary,
      contentDescription = null,
      modifier = Modifier.size(64.dp),
      tint = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = "Allow access to videos",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Grant Files and media permission so mpvKt can quickly list and manage all videos on your phone using Android's MediaStore.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(20.dp))
    Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
      Text("Grant permission")
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
      Text("Open app settings")
    }
    Spacer(modifier = Modifier.height(8.dp))
    TextButton(onClick = onOpenFile) {
      Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Or pick a single file")
    }
  }
}

@Composable
private fun EmptyLibraryState(message: String, onRefresh: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Default.VideoLibrary,
      contentDescription = null,
      modifier = Modifier.size(48.dp),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text(text = message, style = MaterialTheme.typography.bodyLarge)
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(onClick = onRefresh) {
      Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Refresh")
    }
  }
}

@Composable
private fun VideoThumbnailBox(
  videoId: Long?,
  uri: Uri?,
  durationMs: Long?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val bitmap by produceState<Bitmap?>(initialValue = null, key1 = videoId, key2 = uri) {
    value = if (videoId != null && uri != null) {
      MediaLibraryRepository.loadThumbnail(context, videoId, uri)
    } else {
      null
    }
  }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    contentAlignment = Alignment.Center,
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap!!.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Default.PlayArrow,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(28.dp),
      )
    }
    if (durationMs != null && durationMs > 0L) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(4.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color.Black.copy(alpha = 0.78f))
          .padding(horizontal = 5.dp, vertical = 1.dp),
      ) {
        Text(
          text = MediaLibraryRepository.formatDuration(durationMs),
          color = Color.White,
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
        )
      }
    }
  }
}

@Composable
private fun VideoListItem(
  video: VideoItem,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
  onShareClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .combinedClickable(
        onClick = onClick,
        onLongClick = { showMenu = true },
      )
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    VideoThumbnailBox(
      videoId = video.id,
      uri = video.uri,
      durationMs = video.durationMs,
      modifier = Modifier
        .width(120.dp)
        .height(68.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = video.name,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      val metaParts = buildList {
        add(MediaLibraryRepository.formatFileSize(video.sizeBytes))
        if (video.height > 0) add("${video.height}p")
        val date = MediaLibraryRepository.formatDate(video.dateModifiedSec)
        if (date.isNotEmpty()) add(date)
      }
      Text(
        text = metaParts.joinToString(" • "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Box {
      IconButton(onClick = { showMenu = true }) {
        Icon(Icons.Default.MoreVert, contentDescription = "Video options")
      }
      VideoItemMenu(
        expanded = showMenu,
        onDismiss = { showMenu = false },
        onPlay = onClick,
        onShare = onShareClick,
        onInfo = onInfoClick,
        onDelete = onDeleteClick,
      )
    }
  }
}

@Composable
private fun VideoGridItem(
  video: VideoItem,
  onClick: () -> Unit,
  onInfoClick: () -> Unit,
  onShareClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = { showMenu = true },
      )
      .padding(bottom = 4.dp),
  ) {
    VideoThumbnailBox(
      videoId = video.id,
      uri = video.uri,
      durationMs = video.durationMs,
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f),
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 6.dp, start = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = video.name,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = MediaLibraryRepository.formatFileSize(video.sizeBytes),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Box {
        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Default.MoreVert, contentDescription = "Video options", modifier = Modifier.size(18.dp))
        }
        VideoItemMenu(
          expanded = showMenu,
          onDismiss = { showMenu = false },
          onPlay = onClick,
          onShare = onShareClick,
          onInfo = onInfoClick,
          onDelete = onDeleteClick,
        )
      }
    }
  }
}

@Composable
private fun VideoItemMenu(
  expanded: Boolean,
  onDismiss: () -> Unit,
  onPlay: () -> Unit,
  onShare: () -> Unit,
  onInfo: () -> Unit,
  onDelete: () -> Unit,
) {
  DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
    DropdownMenuItem(
      text = { Text("Play") },
      leadingIcon = { Icon(Icons.Default.PlayArrow, null) },
      onClick = {
        onDismiss()
        onPlay()
      },
    )
    DropdownMenuItem(
      text = { Text("Share") },
      leadingIcon = { Icon(Icons.Default.Share, null) },
      onClick = {
        onDismiss()
        onShare()
      },
    )
    DropdownMenuItem(
      text = { Text("Info") },
      leadingIcon = { Icon(Icons.Default.Info, null) },
      onClick = {
        onDismiss()
        onInfo()
      },
    )
    HorizontalDivider()
    DropdownMenuItem(
      text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
      leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
      onClick = {
        onDismiss()
        onDelete()
      },
    )
  }
}

@Composable
private fun FolderListItem(folder: VideoFolder, pinned: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .combinedClickable(onClick = onClick, onLongClick = onLongClick)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(width = 72.dp, height = 52.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.secondaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Default.Folder,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(32.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = if (pinned) "📌 ${folder.name}" else folder.name,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      val label = if (folder.count == 1) "1 video" else "${folder.count} videos"
      Text(
        text = "$label • ${MediaLibraryRepository.formatFileSize(folder.totalSizeBytes)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun FolderGridItem(folder: VideoFolder, pinned: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .combinedClickable(onClick = onClick, onLongClick = onLongClick)
      .background(MaterialTheme.colorScheme.surfaceContainerLow)
      .padding(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Default.Folder,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(56.dp),
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = if (pinned) "📌 ${folder.name}" else folder.name,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    val label = if (folder.count == 1) "1 video" else "${folder.count} videos"
    Text(
      text = "$label • ${MediaLibraryRepository.formatFileSize(folder.totalSizeBytes)}",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
private fun SortDialog(
  currentSortBy: MediaSortBy,
  currentSortOrder: MediaSortOrder,
  isFoldersView: Boolean,
  onDismiss: () -> Unit,
  onApply: (MediaSortBy, MediaSortOrder) -> Unit,
) {
  var selectedBy by remember { mutableStateOf(currentSortBy) }
  var selectedOrder by remember { mutableStateOf(currentSortOrder) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Sort by") },
    text = {
      Column {
        MediaSortBy.entries.forEach { option ->
          val label = if (isFoldersView && option == MediaSortBy.DURATION) "Video count" else option.label
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(onClick = { selectedBy = option })
              .padding(vertical = 4.dp),
          ) {
            RadioButton(selected = selectedBy == option, onClick = { selectedBy = option })
            Text(label, modifier = Modifier.padding(start = 8.dp))
          }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        MediaSortOrder.entries.forEach { order ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .combinedClickable(onClick = { selectedOrder = order })
              .padding(vertical = 4.dp),
          ) {
            RadioButton(selected = selectedOrder == order, onClick = { selectedOrder = order })
            Text(order.label, modifier = Modifier.padding(start = 8.dp))
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onApply(selectedBy, selectedOrder) }) { Text("Apply") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun OpenUrlDialog(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
  var url by remember { mutableStateOf("") }
  val isValid = remember(url) {
    val trimmed = url.trim()
    trimmed.isNotEmpty() && run {
      val uri = trimmed.toUri()
      uri.isHierarchical && !uri.isRelative &&
        !(uri.host.isNullOrBlank() && uri.path.isNullOrBlank()) &&
        PROTOCOLS.contains(uri.scheme)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Open URL") },
    text = {
      OutlinedTextField(
        value = url,
        onValueChange = { url = it },
        label = { Text("Stream URL") },
        singleLine = true,
        isError = url.isNotBlank() && !isValid,
        supportingText = {
          if (url.isNotBlank() && !isValid) Text("Invalid protocol")
        },
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(onClick = { onOpen(url.trim()) }, enabled = isValid) { Text("Open") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun VideoInfoDialog(video: VideoItem, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = video.name,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Folder: ${video.folderName}", style = MaterialTheme.typography.bodySmall)
        Text("Size: ${MediaLibraryRepository.formatFileSize(video.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
        Text("Duration: ${MediaLibraryRepository.formatDuration(video.durationMs)}", style = MaterialTheme.typography.bodySmall)
        if (video.width > 0 && video.height > 0) {
          Text("Resolution: ${video.width} × ${video.height}", style = MaterialTheme.typography.bodySmall)
        }
        val date = MediaLibraryRepository.formatDate(video.dateModifiedSec)
        if (date.isNotEmpty()) {
          Text("Modified: $date", style = MaterialTheme.typography.bodySmall)
        }
        Text("Path: ${video.path}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}
