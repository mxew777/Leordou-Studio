package com.leordou.studio

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.content.UriMatcher
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import org.json.JSONObject
import org.json.JSONArray

class StickerContentProvider : ContentProvider() {
    companion object {
        const val AUTHORITY = "com.leordou.studio.stickercontentprovider"
        private const val META = 1
        private const val ONE_META = 2
        private const val STICKERS = 3
        private const val ASSET = 4
    }
    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, "metadata", META)
        addURI(AUTHORITY, "metadata/*", ONE_META)
        addURI(AUTHORITY, "stickers/*", STICKERS)
        addURI(AUTHORITY, "stickers_asset/*/*", ASSET)
    }
    private fun packs(): List<JSONObject> {
        val raw = context!!.getSharedPreferences("sticker_packs", 0).getString("packs", "[]") ?: "[]"
        val array = JSONArray(raw)
        return (0 until array.length()).map { array.getJSONObject(it) }
    }
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val code = matcher.match(uri)
        val selected = when (code) {
            META -> packs()
            ONE_META, STICKERS -> packs().filter { it.optString("id") == uri.lastPathSegment }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
        if (code == STICKERS) {
            val c = MatrixCursor(arrayOf("sticker_file_name", "sticker_emoji", "sticker_accessibility_text"))
            selected.forEach { pack ->
                val files = pack.getJSONArray("files")
                for (i in 0 until files.length()) c.addRow(arrayOf(files.getString(i), "✨", pack.optString("name")))
            }
            return c
        }
        val c = MatrixCursor(arrayOf("sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher",
            "sticker_pack_icon", "android_play_store_link", "ios_app_download_link", "sticker_pack_publisher_email",
            "sticker_pack_publisher_website", "sticker_pack_privacy_policy_website", "sticker_pack_license_agreement_website",
            "image_data_version", "whatsapp_will_not_cache_stickers", "animated_sticker_pack"))
        selected.forEach { pack ->
            c.addRow(arrayOf(pack.getString("id"), pack.getString("name"), pack.optString("publisher", "Leordou Studio"),
                "tray.png", "", "", "", "", "", "", "1", 0, 0))
        }
        return c
    }
    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        META -> "vnd.android.cursor.dir/vnd.$AUTHORITY.metadata"
        ONE_META -> "vnd.android.cursor.item/vnd.$AUTHORITY.metadata"
        STICKERS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.stickers"
        ASSET -> if (uri.lastPathSegment == "tray.png") "image/png" else "image/webp"
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (matcher.match(uri) != ASSET || uri.pathSegments.size != 3) throw FileNotFoundException(uri.toString())
        val id = uri.pathSegments[1]
        val name = uri.pathSegments[2]
        val pack = packs().firstOrNull { it.optString("id") == id } ?: throw FileNotFoundException(id)
        val files = pack.getJSONArray("files")
        val allowed = name == "tray.png" || (0 until files.length()).any { files.getString(it) == name }
        if (!allowed) throw FileNotFoundException(name)
        val file = File(File(context!!.filesDir, "sticker_packs/$id"), name)
        if (!file.isFile) throw FileNotFoundException(file.absolutePath)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun insert(uri: Uri, values: ContentValues?) = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
}
