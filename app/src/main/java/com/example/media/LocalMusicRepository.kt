package com.example.media

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.core.content.edit
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Zero-Permission Local Music Folder Scanner & Persistence Manager.
 * Uses Android Storage Access Framework (`OpenDocumentTree`) pre-targeted at the user's
 * standard `Music` directory (`primary:Music`) without declaring `READ_MEDIA_AUDIO` or
 * `READ_EXTERNAL_STORAGE`.
 */
class LocalMusicRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _selectedFolderUri = MutableStateFlow(loadSavedTreeUri())
    val selectedFolderUri: StateFlow<String?> = _selectedFolderUri.asStateFlow()

    private val _folderDisplayName = MutableStateFlow(extractFolderLabel(_selectedFolderUri.value))
    val folderDisplayName: StateFlow<String> = _folderDisplayName.asStateFlow()

    private val _tracks = MutableStateFlow<List<LocalAudioTrack>>(emptyList())
    val tracks: StateFlow<List<LocalAudioTrack>> = _tracks.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private fun loadSavedTreeUri(): String? {
        return prefs.getString(KEY_TREE_URI, null)?.takeIf { it.isNotBlank() }
    }

    fun hasConfiguredFolder(): Boolean = !_selectedFolderUri.value.isNullOrBlank()

    suspend fun setMusicFolderUri(treeUri: Uri): List<LocalAudioTrack> {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
            Log.w("LocalMusicRepo", "Persistable URI grant skipped/unavailable: ${e.message}")
        }

        val uriStr = treeUri.toString()
        prefs.edit { putString(KEY_TREE_URI, uriStr) }
        _selectedFolderUri.value = uriStr
        _folderDisplayName.value = extractFolderLabel(uriStr)
        return rescanSelectedFolder()
    }

    fun clearFolderSelection() {
        _selectedFolderUri.value?.let { oldStr ->
            try {
                appContext.contentResolver.releasePersistableUriPermission(
                    oldStr.toUri(),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }
        prefs.edit { remove(KEY_TREE_URI) }
        _selectedFolderUri.value = null
        _folderDisplayName.value = DEFAULT_FOLDER_LABEL
        _tracks.value = emptyList()
    }

    suspend fun rescanSelectedFolder(): List<LocalAudioTrack> = withContext(Dispatchers.IO) {
        val treeUriStr = _selectedFolderUri.value ?: run {
            _tracks.value = emptyList()
            return@withContext emptyList()
        }

        _isScanning.value = true
        try {
            val treeUri = treeUriStr.toUri()
            val rootDocId = try {
                DocumentsContract.getTreeDocumentId(treeUri)
            } catch (e: Exception) {
                Log.w("LocalMusicRepo", "Invalid tree URI: $treeUriStr", e)
                _tracks.value = emptyList()
                return@withContext emptyList()
            }

            val scanned = scanTreeDocuments(treeUri, rootDocId)
            _tracks.value = scanned
            scanned
        } catch (sec: SecurityException) {
            Log.w("LocalMusicRepo", "Lost SAF folder permission for $treeUriStr", sec)
            _tracks.value = emptyList()
            emptyList()
        } catch (e: Exception) {
            Log.w("LocalMusicRepo", "Error scanning local Music folder", e)
            emptyList()
        } finally {
            _isScanning.value = false
        }
    }

    private fun scanTreeDocuments(treeUri: Uri, rootDocId: String): List<LocalAudioTrack> {
        val resolver = appContext.contentResolver
        val found = mutableListOf<LocalAudioTrack>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(rootDocId to 0)

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        while (queue.isNotEmpty() && found.size < MAX_TRACKS_SCAN) {
            val (docId, depth) = queue.removeFirst()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)

            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                while (cursor.moveToNext() && found.size < MAX_TRACKS_SCAN) {
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    val displayName = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "" else ""
                    val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L

                    if (childId.isNullOrBlank() || displayName.startsWith(".")) continue

                    if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < MAX_SUBFOLDER_DEPTH) {
                            queue.add(childId to (depth + 1))
                        }
                        continue
                    }

                    val ext = resolveSupportedExtension(displayName, mimeType) ?: continue
                    val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val (metaTitle, metaArtist, metaDurationMs) = extractAudioMetadata(itemUri, displayName)

                    found.add(
                        LocalAudioTrack(
                            id = childId,
                            title = metaTitle,
                            artist = metaArtist,
                            uriString = itemUri.toString(),
                            fileName = displayName,
                            extension = ext,
                            formatLabel = formatLabelForExtension(ext),
                            isLossless = isLosslessExtension(ext),
                            durationMs = metaDurationMs,
                            sizeBytes = sizeBytes
                        )
                    )
                }
            }
        }

        return found.sortedBy { it.title.lowercase(Locale.US) }
    }

    private fun extractAudioMetadata(itemUri: Uri, fallbackFileName: String): Triple<String, String, Long> {
        val cleanFallbackTitle = cleanTitleFromFileName(fallbackFileName)
        var title = cleanFallbackTitle
        var artist = "Local Music"
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(appContext, itemUri)
            val embeddedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
            val embeddedArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)

            if (!embeddedTitle.isNullOrBlank()) {
                title = embeddedTitle
            }
            if (!embeddedArtist.isNullOrBlank()) {
                artist = embeddedArtist
            }
            durationMs = durStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            // Fallback cleanly to filename metadata when container metadata is absent
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        return Triple(title, artist, durationMs)
    }

    companion object {
        private const val PREFS_NAME = "voicegem_local_music_prefs"
        private const val KEY_TREE_URI = "music_folder_tree_uri"
        private const val DEFAULT_FOLDER_LABEL = "Music"
        private const val MAX_TRACKS_SCAN = 350
        private const val MAX_SUBFOLDER_DEPTH = 2

        /**
         * Pre-aimed SAF URI pointing at `/Music` on primary external storage.
         */
        val MUSIC_FOLDER_INITIAL_URI: Uri =
            "content://com.android.externalstorage.documents/document/primary%3AMusic".toUri()

        val SUPPORTED_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "ogg", "opus", "amr", "3gp", "flac", "wav"
        )

        val LOSSLESS_EXTENSIONS = setOf("flac", "wav")

        private val MIME_TO_EXTENSION = mapOf(
            "audio/mpeg" to "mp3",
            "audio/mp3" to "mp3",
            "audio/mp4" to "m4a",
            "audio/x-m4a" to "m4a",
            "audio/aac" to "aac",
            "audio/aacp" to "aac",
            "audio/ogg" to "ogg",
            "application/ogg" to "ogg",
            "audio/opus" to "opus",
            "audio/amr" to "amr",
            "audio/3gpp" to "3gp",
            "audio/flac" to "flac",
            "audio/x-flac" to "flac",
            "audio/wav" to "wav",
            "audio/x-wav" to "wav",
            "audio/vnd.wave" to "wav"
        )

        fun resolveSupportedExtension(fileName: String, mimeType: String?): String? {
            val dotIdx = fileName.lastIndexOf('.')
            if (dotIdx > 0 && dotIdx < fileName.length - 1) {
                val ext = fileName.substring(dotIdx + 1).lowercase(Locale.US)
                if (SUPPORTED_EXTENSIONS.contains(ext)) {
                    return ext
                }
                // Explicit non-audio extension rejected even if MIME is generic
                return null
            }

            val lowerMime = mimeType?.lowercase(Locale.US) ?: return null
            return MIME_TO_EXTENSION[lowerMime]
        }

        fun isLosslessExtension(ext: String): Boolean {
            return LOSSLESS_EXTENSIONS.contains(ext.lowercase(Locale.US))
        }

        fun formatLabelForExtension(ext: String): String {
            return when (ext.lowercase(Locale.US)) {
                "flac" -> "FLAC • Lossless"
                "wav" -> "WAV • Lossless"
                "m4a" -> "M4A / AAC"
                "aac" -> "AAC"
                "ogg" -> "OGG Vorbis"
                "opus" -> "OPUS"
                "amr" -> "AMR"
                "3gp" -> "3GP Audio"
                else -> "MP3"
            }
        }

        fun cleanTitleFromFileName(fileName: String): String {
            val base = fileName.substringBeforeLast('.')
                .replace('_', ' ')
                .replace(Regex("""^\d{1,3}\s*[-.]\s*"""), "")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
            return base.ifBlank { fileName }
        }

        fun extractFolderLabel(treeUriString: String?): String {
            if (treeUriString.isNullOrBlank()) return DEFAULT_FOLDER_LABEL
            return try {
                val decoded = Uri.decode(treeUriString)
                val afterColon = decoded.substringAfterLast(':', decoded)
                val leaf = afterColon.substringAfterLast('/', afterColon).trim()
                leaf.ifBlank { DEFAULT_FOLDER_LABEL }
            } catch (_: Exception) {
                DEFAULT_FOLDER_LABEL
            }
        }
    }
}
