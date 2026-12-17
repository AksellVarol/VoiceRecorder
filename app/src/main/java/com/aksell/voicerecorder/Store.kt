package com.aksell.voicerecorder
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File

data class RecordingItem(val name: String, val uri: Uri, val modified: Long, val isDocument: Boolean)

object Store {
    fun fallbackDir(ctx: Context): File =
        File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "recordings").apply { mkdirs() }

    /** Copy temp file into chosen folder; returns display location or null on failure. */
    fun saveToChosenFolder(ctx: Context, temp: File): String? {
        val tree = Prefs.folderUri(ctx) ?: return null
        return try {
            val treeUri = Uri.parse(tree)
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val created = DocumentsContract.createDocument(
                ctx.contentResolver, parent, "audio/mp4", temp.name) ?: return null
            ctx.contentResolver.openOutputStream(created)?.use { out ->
                temp.inputStream().use { it.copyTo(out) }
            } ?: return null
            temp.delete()
            temp.name
        } catch (e: Exception) { null }
    }

    fun list(ctx: Context): List<RecordingItem> {
        val out = mutableListOf<RecordingItem>()
        fallbackDir(ctx).listFiles()?.filter { it.name.endsWith(".m4a") }?.forEach {
            out += RecordingItem(it.name, Uri.fromFile(it), it.lastModified(), false)
        }
        val tree = Prefs.folderUri(ctx)
        if (tree != null) try {
            val treeUri = Uri.parse(tree)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri, DocumentsContract.getTreeDocumentId(treeUri))
            ctx.contentResolver.query(children, arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1) ?: continue
                    if (!name.endsWith(".m4a")) continue
                    val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, c.getString(0))
                    out += RecordingItem(name, uri, c.getLong(2), true)
                }
            }
        } catch (e: Exception) { }
        return out.sortedByDescending { it.modified }
    }

    fun delete(ctx: Context, item: RecordingItem): Boolean = try {
        if (item.isDocument) DocumentsContract.deleteDocument(ctx.contentResolver, item.uri)
        else File(item.uri.path ?: "").delete()
    } catch (e: Exception) { false }
}
