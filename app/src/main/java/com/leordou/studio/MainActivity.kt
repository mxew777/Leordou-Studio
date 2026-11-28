package com.leordou.studio

import android.app.Activity
import android.content.Intent
import android.content.ActivityNotFoundException
import android.app.AlertDialog
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.*

class MainActivity : Activity() {
    private val selectedImages = mutableListOf<Uri>()
    private lateinit var countText: TextView
    private lateinit var statusText: TextView
    private lateinit var packNameInput: EditText
    private lateinit var publisherInput: EditText
    private lateinit var convertButton: Button
    private lateinit var addButton: Button
    private val prefs by lazy { getSharedPreferences("studio_settings", MODE_PRIVATE) }
    private val packPrefs by lazy { getSharedPreferences("sticker_packs", MODE_PRIVATE) }
    private var latestPackId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 8, 8)
        window.navigationBarColor = Color.rgb(8, 8, 8)
        buildScreen()
    }

    private fun buildScreen() {
        val root = FrameLayout(this)
        val backgroundImage = ImageView(this).apply {
            setImageBitmap(BitmapFactory.decodeResource(resources, R.drawable.studio_background))
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.62f
            if (Build.VERSION.SDK_INT >= 31) {
                setRenderEffect(RenderEffect.createBlurEffect(dp(10).toFloat(), dp(10).toFloat(), Shader.TileMode.CLAMP))
            }
        }
        root.addView(backgroundImage, FrameLayout.LayoutParams(-1, -1))
        root.addView(View(this).apply { setBackgroundColor(Color.argb(150, 0, 0, 0)) },
            FrameLayout.LayoutParams(-1, -1))
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(Color.TRANSPARENT)
        }
        val scroll = ScrollView(this).apply { addView(page); setBackgroundColor(Color.TRANSPARENT) }
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        page.addView(label("✣  L E O R D O U  ✣", 12, "#A7A7A7", true))
        page.addView(space(10))
        page.addView(label("𝐋𝐞𝐨𝐫𝐝𝐨𝐮 ⃟⛧", 32, "#F2F2F2", true))
        page.addView(label("S T U D I O", 15, "#B8B8B8", true))
        page.addView(space(8))
        page.addView(space(24))
        page.addView(label("STICKER ARCHIVE  /  02", 11, "#929292", true))
        page.addView(space(8))
        val inscription = label("───━━━━━⪻⛧⪼━━━━━───\n福      生      玄        黄      仙      尊\n───━━━━━⪻⛧⪼━━━━━───", 15, "#F4F4F4", true).apply {
            gravity = Gravity.END
            textAlignment = View.TEXT_ALIGNMENT_VIEW_END
        }
        page.addView(inscription)
        page.addView(space(22))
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
        page.addView(space(20))
        page.addView(label("اسم الحزمة", 12, "#B8B8B8", true))
        packNameInput = edit(prefs.getString("pack_name", "Leordou Stickers") ?: "Leordou Stickers", "اسم الحزمة")
        page.addView(packNameInput, LinearLayout.LayoutParams(-1, dp(52)))
        page.addView(space(12))
        page.addView(label("اسم الناشر", 12, "#B8B8B8", true))
        publisherInput = edit(prefs.getString("publisher", "Leordou Studio") ?: "Leordou Studio", "اسم الناشر")
        page.addView(publisherInput, LinearLayout.LayoutParams(-1, dp(52)))
        page.addView(space(8))
        page.addView(label("512 × 512  •  WebP  •  حد واتساب 100KB للملصق", 11, "#8F8F8F", false))
        page.addView(space(22))
        convertButton = actionButton("✣   إنشاء حزمة الملصقات")
        convertButton.isEnabled = false
        convertButton.alpha = 0.45f
        convertButton.setOnClickListener { createStickerPacks() }
        page.addView(convertButton)
        page.addView(space(12))
        addButton = actionButton("＋   إضافة الحزمة إلى WhatsApp")
        addButton.isEnabled = false
        addButton.alpha = 0.45f
        addButton.setOnClickListener { latestPackId?.let { addPackToWhatsApp(it) } }
        page.addView(addButton)
        page.addView(space(18))
        statusText = label("READY  /  بانتظار الصور", 12, "#AFAFAF", false)
        page.addView(statusText)
        page.addView(space(28))
        page.addView(label("✦  BLACK INK • ARCHIVE • 2026  ✦", 10, "#666666", true))
        setContentView(root)
    }

    private fun edit(value: String, hintText: String) = EditText(this).apply {
        setText(value); setHint(hintText); setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        textSize = 15f; setSingleLine(true); setPadding(dp(14), dp(10), dp(14), dp(10))
        setBackgroundColor(Color.rgb(27, 27, 27))
    }

    private fun createStickerPacks() {
        if (selectedImages.isEmpty()) return
        val packName = packNameInput.text.toString().trim().ifBlank { "Leordou Stickers" }
        val publisher = publisherInput.text.toString().trim().ifBlank { "Leordou Studio" }
        prefs.edit().putString("pack_name", packName).putString("publisher", publisher).apply()
        convertButton.isEnabled = false
        addButton.isEnabled = false
        statusText.text = "PROCESSING  /  جارٍ إنشاء الحزم..."
        Thread {
            var saved = 0
            var failed = 0
            val allPackRecords = JSONArray(packPrefs.getString("packs", "[]") ?: "[]")
            var firstPackId: String? = null
            selectedImages.chunked(30).forEachIndexed { packIndex, uris ->
                val id = "leordou_" + UUID.randomUUID().toString().replace("-", "").take(16)
                val dir = File(filesDir, "sticker_packs/$id").apply { mkdirs() }
                val names = JSONArray()
                val bitmaps = mutableListOf<Bitmap>()
                uris.forEachIndexed { index, uri ->
                    try {
                        val source = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                            ?: throw IllegalStateException("Cannot decode image")
                        val sticker = fitInsideSquare(source, 512)
                        source.recycle()
                        val fileName = "sticker_${(index + 1).toString().padStart(3, '0')}.webp"
                        val bytes = encodeUnderLimit(sticker, 100 * 1024)
                        File(dir, fileName).writeBytes(bytes)
                        names.put(fileName)
                        bitmaps.add(sticker)
                        saved++
                    } catch (_: Exception) { failed++ }
                }
                if (names.length() > 0) {
                    val trayBitmap = Bitmap.createScaledBitmap(bitmaps.first(), 96, 96, true)
                    File(dir, "tray.png").outputStream().use { trayBitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    trayBitmap.recycle()
                    bitmaps.forEach { it.recycle() }
                    val record = JSONObject().put("id", id)
                        .put("name", if (packIndex == 0) packName else "$packName ${packIndex + 1}")
                        .put("publisher", publisher).put("files", names)
                    allPackRecords.put(record)
                    if (firstPackId == null && names.length() >= 3) firstPackId = id
                }
            }
            packPrefs.edit().putString("packs", allPackRecords.toString()).apply()
            runOnUiThread {
                latestPackId = firstPackId
                convertButton.isEnabled = selectedImages.isNotEmpty()
                convertButton.alpha = 1f
                addButton.isEnabled = firstPackId != null
                addButton.alpha = if (firstPackId != null) 1f else 0.45f
                statusText.text = "DONE  /  ملصقات: $saved  •  تعذّر: $failed" +
                    if (firstPackId == null) "  •  يلزم 3 ملصقات على الأقل للإضافة" else "  •  الحزمة جاهزة لواتساب"
                Toast.makeText(this, "تم تجهيز $saved ملصق. اضغط إضافة إلى WhatsApp.", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun encodeUnderLimit(bitmap: Bitmap, maxBytes: Int): ByteArray {
        for (quality in intArrayOf(92, 85, 78, 70, 62, 54, 46, 38, 30, 22, 15, 8)) {
            val out = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            bitmap.compress(format, quality, out)
            val bytes = out.toByteArray()
            if (bytes.size <= maxBytes) return bytes
        }
        throw IllegalStateException("Sticker cannot be compressed below 100KB")
    }

    private fun addPackToWhatsApp(id: String) {
        val all = JSONArray(packPrefs.getString("packs", "[]") ?: "[]")
        val record = (0 until all.length()).map { all.getJSONObject(it) }
            .firstOrNull { it.optString("id") == id } ?: return

        val intent = Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK").apply {
            putExtra("sticker_pack_id", id)
            putExtra("sticker_pack_authority", StickerContentProvider.AUTHORITY)
            putExtra("sticker_pack_name", record.optString("name"))
        }

        fun installed(packageName: String): Boolean = try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) { false }

        val consumer = installed("com.whatsapp")
        val business = installed("com.whatsapp.w4b")

        if (!consumer && !business) {
            Toast.makeText(this, "ثبّت WhatsApp أو WhatsApp Business أولاً", Toast.LENGTH_LONG).show()
            return
        }

        try {
            statusText.text = "WAITING  /  في انتظار رد WhatsApp..."
            when {
                consumer && business ->
                    startActivityForResult(Intent.createChooser(intent, "إضافة الحزمة إلى WhatsApp"), 200)
                consumer -> {
                    intent.setPackage("com.whatsapp")
                    startActivityForResult(intent, 200)
                }
                else -> {
                    intent.setPackage("com.whatsapp.w4b")
                    startActivityForResult(intent, 200)
                }
            }
        } catch (_: ActivityNotFoundException) {
            statusText.text = "ERROR  /  لم يتم العثور على شاشة إضافة الملصقات"
            Toast.makeText(this, "واتساب لا يوفّر شاشة إضافة الملصقات. حدّث التطبيق وحاول مجدداً.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            statusText.text = "ERROR  /  تعذّر فتح WhatsApp"
            Toast.makeText(this, "تعذّر فتح WhatsApp: ${e.message ?: "خطأ غير معروف"}", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Legacy activity result callback used by WhatsApp sticker API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            if (resultCode != RESULT_OK || data == null) return
            selectedImages.clear()
            data.clipData?.let { clip -> for (i in 0 until clip.itemCount) selectedImages.add(clip.getItemAt(i).uri) }
                ?: data.data?.let { selectedImages.add(it) }
            selectedImages.forEach { try { contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {} }
            updateSelection()
            return
        }
        if (requestCode != 200) return

        if (resultCode == RESULT_OK) {
            statusText.text = "SUCCESS  /  تمت إضافة الحزمة إلى WhatsApp"
            Toast.makeText(this, "تمت إضافة الحزمة بنجاح", Toast.LENGTH_LONG).show()
        } else {
            val validationError = data?.getStringExtra("validation_error")
            if (!validationError.isNullOrBlank()) {
                statusText.text = "REJECTED  /  WhatsApp رفض الحزمة"
                AlertDialog.Builder(this)
                    .setTitle("WhatsApp رفض الحزمة")
                    .setMessage(validationError)
                    .setPositiveButton("حسناً", null)
                    .show()
            } else {
                statusText.text = "CANCELLED  /  تم إلغاء العملية"
            }
        }
    }

    private fun fitInsideSquare(source: Bitmap, size: Int): Bitmap {
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output); canvas.drawColor(Color.TRANSPARENT)
        val scale = minOf(size.toFloat() / source.width, size.toFloat() / source.height)
        val width = source.width * scale; val height = source.height * scale
        val left = (size - width) / 2f; val top = (size - height) / 2f
        canvas.drawBitmap(source, null, RectF(left, top, left + width, top + height), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return output
    }

    private fun updateSelection() {
        countText.text = if (selectedImages.isEmpty()) "لم يتم اختيار صور بعد" else "تم اختيار ${selectedImages.size} صورة"
        convertButton.isEnabled = selectedImages.isNotEmpty()
        convertButton.alpha = if (selectedImages.isNotEmpty()) 1f else 0.45f
    }

    private fun label(value: String, size: Int, color: String, bold: Boolean) = TextView(this).apply {
        text = value; textSize = size.toFloat(); setTextColor(Color.parseColor(color)); gravity = Gravity.START
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setLineSpacing(dp(3).toFloat(), 1f)
    }
    private fun actionButton(value: String) = Button(this).apply {
        text = value; textSize = 14f; isAllCaps = false; setTextColor(Color.BLACK)
        setBackgroundColor(Color.rgb(225, 225, 225)); setPadding(dp(12), dp(10), dp(12), dp(10)); minHeight = dp(54)
    }
    private fun space(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(height)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
