package com.leordou.studio

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.Build
import android.net.Uri
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val selectedImages = mutableListOf<android.net.Uri>()
    private lateinit var countText: TextView
    private lateinit var statusText: TextView
    private lateinit var packNameInput: EditText
    private lateinit var convertButton: Button
    private val prefs by lazy { getSharedPreferences("studio_settings", MODE_PRIVATE) }

    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 8, 8)
        window.navigationBarColor = Color.rgb(8, 8, 8)
        buildScreen()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(Color.rgb(8, 8, 8))
        }
        val scroll = ScrollView(this).apply { addView(page) }
        page.addView(label("✣  L E O R D O U  ✣", 12, "#A7A7A7", true))
        page.addView(space(10))
        page.addView(label("𝐋𝐞𝐨𝐫𝐝𝐨𝐮 ⃟⛧", 32, "#F2F2F2", true))
        page.addView(label("S T U D I O", 15, "#B8B8B8", true))
        page.addView(space(8))
        page.addView(label("━━━━━━━━━━━━━━━━━━━━", 13, "#666666", false))
        page.addView(space(24))
        page.addView(label("STICKER ARCHIVE  /  01", 11, "#929292", true))
        page.addView(space(8))
        page.addView(label("حوّل صورك إلى ملصقات", 23, "#F4F4F4", true))
        page.addView(space(8))
        page.addView(label("اختر مجموعة صور. سنحتفظ بالصورة كاملة ونضعها داخل مساحة مربعة دون قص.", 14, "#B5B5B5", false))
        page.addView(space(24))
        val chooseButton = actionButton("＋   اختيار الصور")
        chooseButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(intent, 1001)
        }
        page.addView(chooseButton)
        page.addView(space(12))
        countText = label("لم يتم اختيار صور بعد", 13, "#C8C8C8", false)
        page.addView(countText)
        page.addView(space(22))
        page.addView(label("اسم الحزمة", 12, "#B8B8B8", true))
        packNameInput = EditText(this).apply {
            setText(prefs.getString("pack_name", "Leordou Stickers"))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            hint = "اسم الحزمة"
            textSize = 15f
            singleLine = true
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackgroundColor(Color.rgb(27, 27, 27))
        }
        page.addView(packNameInput, LinearLayout.LayoutParams(-1, dp(52)))
        page.addView(space(8))
        page.addView(label("المقاس 512 × 512  •  WebP  •  بدون قص", 11, "#8F8F8F", false))
        page.addView(space(24))
        convertButton = actionButton("✣   إنشاء الملصقات")
        convertButton.isEnabled = false
        convertButton.alpha = 0.45f
        convertButton.setOnClickListener { convertSelectedImages() }
        page.addView(convertButton)
        page.addView(space(18))
        statusText = label("READY  /  بانتظار الصور", 12, "#AFAFAF", false)
        page.addView(statusText)
        page.addView(space(28))
        page.addView(label("✦  BLACK INK • ARCHIVE • 2026  ✦", 10, "#666666", true))
        setContentView(scroll)
    }

    @Deprecated("Use Activity Result APIs when migrating to ComponentActivity")\n    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {\n        super.onActivityResult(requestCode, resultCode, data)\n        if (requestCode != 1001 || resultCode != RESULT_OK || data == null) return\n        selectedImages.clear()\n        data.clipData?.let { clip ->\n            for (i in 0 until clip.itemCount) selectedImages.add(clip.getItemAt(i).uri)\n        } ?: data.data?.let { selectedImages.add(it) }\n        selectedImages.forEach { uri ->\n            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }\n            catch (_: Exception) { }\n        }\n        updateSelection()\n    }\n\n    private fun convertSelectedImages() {
        val packName = packNameInput.text.toString().trim().ifBlank { "Leordou Stickers" }
        prefs.edit().putString("pack_name", packName).apply()
        convertButton.isEnabled = false
        statusText.text = "PROCESSING  /  جارٍ تجهيز الصور..."
        Thread {
            var success = 0
            var failed = 0
            selectedImages.forEachIndexed { index, uri ->
                try {
                    val source = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        ?: throw IllegalStateException("Cannot decode image")
                    val sticker = fitInsideSquare(source, 512)
                    source.recycle()
                    saveWebp(sticker, packName, index + 1)
                    sticker.recycle()
                    success++
                } catch (_: Exception) { failed++ }
            }
            runOnUiThread {
                convertButton.isEnabled = selectedImages.isNotEmpty()
                convertButton.alpha = if (selectedImages.isNotEmpty()) 1f else 0.45f
                statusText.text = "COMPLETED  /  نجح: $success   •   تعذّر: $failed"
                Toast.makeText(this, "تم حفظ $success ملصق في Pictures/Leordou Studio", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    // Keep the whole source image, preserve its aspect ratio, and center it on a square canvas.
    private fun fitInsideSquare(source: Bitmap, size: Int): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.TRANSPARENT)
        val scale = minOf(size.toFloat() / source.width, size.toFloat() / source.height)
        val width = source.width * scale
        val height = source.height * scale
        val left = (size - width) / 2f
        val top = (size - height) / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, RectF(left, top, left + width, top + height), paint)
        return output
    }

    private fun saveWebp(bitmap: Bitmap, packName: String, number: Int) {
        val safePack = packName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Leordou_Stickers" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "${safePack}_${stamp}_${number.toString().padStart(3, '0')}.webp")
            put(MediaStore.Images.Media.MIME_TYPE, "image/webp")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Leordou Studio/$safePack")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Cannot create output file")
        try {
            contentResolver.openOutputStream(uri)?.use { stream ->
                val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP\n                if (!bitmap.compress(format, 95, stream)) {
                    throw IllegalStateException("WebP encoding failed")
                }
            } ?: throw IllegalStateException("Cannot open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            contentResolver.update(uri, values, null, null)
        } catch (e: Exception) {
            contentResolver.delete(uri, null, null)
            throw e
        }
    }

    private fun updateSelection() {
        countText.text = if (selectedImages.isEmpty()) "لم يتم اختيار صور بعد" else "تم اختيار ${selectedImages.size} صورة"
        convertButton.isEnabled = selectedImages.isNotEmpty()
        convertButton.alpha = if (selectedImages.isNotEmpty()) 1f else 0.45f
    }

    private fun label(value: String, size: Int, color: String, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(Color.parseColor(color))
            gravity = Gravity.START
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }

    private fun actionButton(value: String) = Button(this).apply {
        text = value
        textSize = 14f
        isAllCaps = false
        setTextColor(Color.BLACK)
        setBackgroundColor(Color.rgb(225, 225, 225))
        setPadding(dp(12), dp(10), dp(12), dp(10))
        minHeight = dp(54)
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
