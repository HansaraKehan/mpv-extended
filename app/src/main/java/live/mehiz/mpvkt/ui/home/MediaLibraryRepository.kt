package live.mehiz.mpvkt.ui.home

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VideoItem(
  val id: Long,
  val uri: Uri,
  val name: String,
  val path: String,
  val folderPath: String,
  val folderName: String,
  val durationMs: Long,
  val sizeBytes: Long,
  val dateModifiedSec: Long,
  val width: Int,
  val height: Int,
)

data class VideoFolder(
  val path: String,
  val name: String,
  val videos: List<VideoItem>,
  val totalSizeBytes: Long,
  val latestDateModifiedSec: Long,
) {
  val count: Int get() = videos.size
  val thumbnailUri: Uri? get() = videos.firstOrNull()?.uri
  val thumbnailId: Long? get() = videos.firstOrNull()?.id
}

enum class MediaSortBy(val label: String) {
  DATE("Date"),
  NAME("Name"),
  SIZE("Size"),
  DURATION("Duration"),
}

enum class MediaSortOrder(val label: String) {
  DESCENDING("Descending"),
  ASCENDING("Ascending"),
}

object MediaLibraryRepository {
  private val thumbnailCache = object : LruCache<Long, Bitmap>(64) {}

  suspend fun loadVideos(context: Context): List<VideoItem> = withContext(Dispatchers.IO) {
    val videos = mutableListOf<VideoItem>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
      MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }

    val projection = mutableListOf(
      MediaStore.Video.Media._ID,
      MediaStore.Video.Media.DISPLAY_NAME,
      MediaStore.Video.Media.DATA,
      MediaStore.Video.Media.DURATION,
      MediaStore.Video.Media.SIZE,
      MediaStore.Video.Media.DATE_MODIFIED,
      MediaStore.Video.Media.WIDTH,
      MediaStore.Video.Media.HEIGHT,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      projection.add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
    }

    val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

    try {
      context.contentResolver.query(
        collection,
        projection.toTypedArray(),
        null,
        null,
        sortOrder,
      )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
        val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
        val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
        val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
        } else {
          -1
        }

        while (cursor.moveToNext()) {
          val id = cursor.getLong(idCol)
          val path = cursor.getString(dataCol) ?: continue
          val name = cursor.getString(nameCol) ?: File(path).name
          val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
          val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
          val dateModifiedSec = cursor.getLong(dateCol).coerceAtLeast(0L)
          val width = cursor.getInt(widthCol).coerceAtLeast(0)
          val height = cursor.getInt(heightCol).coerceAtLeast(0)

          val parentFile = File(path).parentFile
          val folderPath = parentFile?.absolutePath ?: "/"
          val bucketName = if (bucketCol >= 0) cursor.getString(bucketCol) else null
          val folderName = bucketName?.takeIf { it.isNotBlank() }
            ?: parentFile?.name?.takeIf { it.isNotBlank() }
            ?: "Internal Storage"

          val contentUri = ContentUris.withAppendedId(collection, id)

          videos.add(
            VideoItem(
              id = id,
              uri = contentUri,
              name = name,
              path = path,
              folderPath = folderPath,
              folderName = folderName,
              durationMs = durationMs,
              sizeBytes = sizeBytes,
              dateModifiedSec = dateModifiedSec,
              width = width,
              height = height,
            ),
          )
        }
      }
    } catch (_: Exception) {
      // Return whatever was collected if a query error occurs.
    }

    videos
  }

  fun groupByFolder(videos: List<VideoItem>): List<VideoFolder> {
    return videos
      .groupBy { it.folderPath }
      .map { (path, items) ->
        VideoFolder(
          path = path,
          name = items.first().folderName,
          videos = items,
          totalSizeBytes = items.sumOf { it.sizeBytes },
          latestDateModifiedSec = items.maxOfOrNull { it.dateModifiedSec } ?: 0L,
        )
      }
  }

  fun sortVideos(
    videos: List<VideoItem>,
    sortBy: MediaSortBy,
    sortOrder: MediaSortOrder,
  ): List<VideoItem> {
    val comparator = when (sortBy) {
      MediaSortBy.NAME -> compareBy<VideoItem> { it.name.lowercase(Locale.getDefault()) }
      MediaSortBy.DATE -> compareBy<VideoItem> { it.dateModifiedSec }
      MediaSortBy.SIZE -> compareBy<VideoItem> { it.sizeBytes }
      MediaSortBy.DURATION -> compareBy<VideoItem> { it.durationMs }
    }
    return if (sortOrder == MediaSortOrder.DESCENDING) {
      videos.sortedWith(comparator.reversed())
    } else {
      videos.sortedWith(comparator)
    }
  }

  fun sortFolders(
    folders: List<VideoFolder>,
    sortBy: MediaSortBy,
    sortOrder: MediaSortOrder,
  ): List<VideoFolder> {
    val comparator = when (sortBy) {
      MediaSortBy.NAME -> compareBy<VideoFolder> { it.name.lowercase(Locale.getDefault()) }
      MediaSortBy.DATE -> compareBy<VideoFolder> { it.latestDateModifiedSec }
      MediaSortBy.SIZE -> compareBy<VideoFolder> { it.totalSizeBytes }
      MediaSortBy.DURATION -> compareBy<VideoFolder> { it.count }
    }
    return if (sortOrder == MediaSortOrder.DESCENDING) {
      folders.sortedWith(comparator.reversed())
    } else {
      folders.sortedWith(comparator)
    }
  }

  @Suppress("DEPRECATION")
  suspend fun loadThumbnail(context: Context, videoId: Long, uri: Uri): Bitmap? {
    thumbnailCache.get(videoId)?.let { return it }
    return withContext(Dispatchers.IO) {
      val bitmap = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          context.contentResolver.loadThumbnail(uri, Size(320, 180), null)
        } else {
          MediaStore.Video.Thumbnails.getThumbnail(
            context.contentResolver,
            videoId,
            MediaStore.Video.Thumbnails.MINI_KIND,
            null,
          )
        }
      } catch (_: Exception) {
        null
      }
      if (bitmap != null) {
        thumbnailCache.put(videoId, bitmap)
      }
      bitmap
    }
  }

  fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
  }

  fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
      gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
      mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
      kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
      else -> "$bytes B"
    }
  }

  fun formatDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return formatter.format(Date(epochSeconds * 1000L))
  }
}
