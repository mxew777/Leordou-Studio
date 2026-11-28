package com.leordou.studio

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.content.res.AssetFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import org.json.JSONArray
import org.json.JSONObject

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
        val raw = context!!.getSharedPreferences("sticker_packs", 0)
            .getString("packs", "[]") ?: "[]"
        val array = JSONArray(raw)
        return (0 until array.length()).map { array.getJSONObject(it) }
    }

    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        return when (matcher.match(uri)) {
            META, ONE_META -> {
                val selected = if (matcher.match(uri) == META) packs()
                    else packs().filter { it.optString("id") == uri.lastPathSegment }
                val columns = arrayOf(
                    "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher",
                    "sticker_pack_icon", "android_play_store_link", "ios_app_download_link",
                    "sticker_pack_publisher_email", "sticker_pack_publisher_website",
                    "sticker_pack_privacy_policy_website", "sticker_pack_license_agreement_website",
                    "image_data_version", "whatsapp_will_not_cache_stickers", "animated_sticker_pack"
                )
                MatrixCursor(columns).also { cursor ->
                    selected.forEach { pack ->
                        cursor.addRow(arrayOf(
                            pack.optString("id"), pack.optString("name"),
                            if (context!!.getSharedPreferences("studio_settings", 0).getBoolean("show_publisher", true)) pack.optString("publisher", "Leordou Studio") else "", "tray.png",
                            "", "", "", "", "", "", "1", 0, 0
                        ))
                    }
                    cursor.setNotificationUri(context!!.contentResolver, uri)
                }
            }
            STICKERS -> {
                val id = uri.lastPathSegment
                val selected = packs().firstOrNull { it.optString("id") == id }
                    ?: throw FileNotFoundException("Sticker pack not found: $id")
                val cursor = MatrixCursor(arrayOf(
                    "sticker_file_name", "sticker_emoji", "sticker_accessibility_text"
                ))
                val files = selected.getJSONArray("files")
                for (i in 0 until files.length()) {
                    cursor.addRow(arrayOf(files.getString(i), "✨", selected.optString("name")))
                }
                cursor.setNotificationUri(context!!.contentResolver, uri)
                cursor
            }
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    private fun resolveAsset(uri: Uri): File {
        if (matcher.match(uri) != ASSET || uri.pathSegments.size != 3) {
            throw FileNotFoundException("Unknown sticker asset: $uri")
        }
        val id = uri.pathSegments[1]
        val name = uri.pathSegments[2]
        val pack = packs().firstOrNull { it.optString("id") == id }
            ?: throw FileNotFoundException("Sticker pack not found: $id")
        val allowed = name == "tray.png" ||
            (0 until pack.getJSONArray("files").length()).any {
                pack.getJSONArray("files").getString(it) == name
            }
        if (!allowed) throw FileNotFoundException("Asset not listed in pack: $name")
        val file = File(File(context!!.filesDir, "sticker_packs/$id"), name)
        if (!file.isFile || file.length() <= 0L) throw FileNotFoundException(file.absolutePath)
        return file
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read-only provider")
        return ParcelFileDescriptor.open(resolveAsset(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
        val file = resolveAsset(uri)
        if (mode != "r") throw FileNotFoundException("Read-only provider")
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(descriptor, 0, file.length())
    }

    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        META -> "vnd.android.cursor.dir/vnd.$AUTHORITY.metadata"
        ONE_META -> "vnd.android.cursor.item/vnd.$AUTHORITY.metadata"
        STICKERS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.stickers"
        ASSET -> if (uri.lastPathSegment == "tray.png") "image/png" else "image/webp"
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }

    override fun insert(uri: Uri, values: ContentValues?) = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = throw UnsupportedOperationException()
}
