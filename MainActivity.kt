package com.example.mytelepromptercam

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var scriptText: TextView
    private lateinit var scriptScroll: ScrollView
    private lateinit var cameraExecutor: ExecutorService
    private val handler = Handler(Looper.getMainLooper())
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var frontCamera = true
    private var scrolling = false
    private var scrollSpeed = 2
    private var textSizeSp = 25f
    private var audioEnabled = true

    private val defaultScript = "नमस्कार दोस्तों!\\n\\nआप देख रहे हैं My Teleprompter Cam.\\n\\nयहाँ अपनी वीडियो की स्क्रिप्ट पढ़ें और कैमरे की तरफ देखते हुए रिकॉर्डिंग करें।\\n\\nशुभकामनाएँ!"
    private val scrollTask = object : Runnable {
        override fun run() {
            if (scrolling) {
                scriptScroll.smoothScrollBy(0, scrollSpeed)
                handler.postDelayed(this, 45)
            }
        }
    }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (hasCameraPermission()) startCamera()
            else Toast.makeText(this, "कैमरा अनुमति के बिना ऐप काम नहीं कर सकता।", Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cameraExecutor = Executors.newSingleThreadExecutor()
        buildInterface()
        if (hasCameraPermission()) startCamera() else requestPermissionsNow()
    }

    private fun buildInterface() {
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF101010.toInt()) }
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        val shade = View(this).apply { setBackgroundColor(0x66000000) }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(18), dp(14), dp(12))
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        val title = TextView(this).apply {
            text = "MY TELEPROMPTER CAM"
            textSize = 17f
            setTextColor(-1)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(smallButton("स्क्रिप्ट") { editScript() })
        header.addView(smallButton("कैमरा ↻") { switchCamera() })
        column.addView(header)

        scriptScroll = ScrollView(this).apply {
            isFillViewport = false
            setBackgroundColor(0x66000000)
            clipToPadding = false
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        scriptText = TextView(this).apply {
            text = defaultScript
            textSize = textSizeSp
            setTextColor(0xFFFFF4D6.toInt())
            gravity = Gravity.CENTER
            setLineSpacing(dp(9).toFloat(), 1.05f)
            setPadding(dp(8), dp(80), dp(8), dp(260))
            setShadowLayer(4f, 1f, 1f, 0xFF000000.toInt())
        }
        scriptScroll.addView(scriptText)
        val scrollParams = LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        }
        column.addView(scriptScroll, scrollParams)

        val speedRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        speedRow.addView(label("गति"), LinearLayout.LayoutParams(dp(42), -2))
        val speedSeek = SeekBar(this).apply {
            max = 9
            progress = 1
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { scrollSpeed = p + 1 }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        speedRow.addView(speedSeek, LinearLayout.LayoutParams(0, dp(40), 1f))
        speedRow.addView(smallButton("A−") { changeTextSize(-2f) })
        speedRow.addView(smallButton("A+") { changeTextSize(2f) })
        column.addView(speedRow)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(actionButton("शुरू करें") { toggleScroll() }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(5) })
        controls.addView(actionButton("रिकॉर्ड") { toggleRecording() }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(5) })
        column.addView(controls)
        root.addView(column, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun requestPermissionsNow() {
        val permissions = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HD))
                .build()
            videoCapture = VideoCapture.withOutput(recorder)
            try {
                provider.unbindAll()
                val selector = if (frontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                provider.bindToLifecycle(this, selector, preview, videoCapture)
            } catch (e: Exception) {
                Toast.makeText(this, "कैमरा शुरू नहीं हो सका: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun toggleScroll() {
        scrolling = !scrolling
        if (scrolling) {
            scriptScroll.post { handler.removeCallbacks(scrollTask); handler.post(scrollTask) }
            Toast.makeText(this, "टेक्स्ट स्क्रॉल शुरू", Toast.LENGTH_SHORT).show()
        } else {
            handler.removeCallbacks(scrollTask)
            Toast.makeText(this, "स्क्रॉल रोक दिया गया", Toast.LENGTH_SHORT).show()
        }
    }

    private fun changeTextSize(delta: Float) {
        textSizeSp = (textSizeSp + delta).coerceIn(16f, 42f)
        scriptText.textSize = textSizeSp
    }

    private fun editScript() {
        val input = EditText(this).apply {
            setText(scriptText.text)
            minLines = 6
            gravity = Gravity.TOP
            textSize = 16f
            hint = "अपनी स्क्रिप्ट यहाँ लिखें या पेस्ट करें"
        }
        val container = FrameLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input, FrameLayout.LayoutParams(-1, dp(260)))
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("अपनी स्क्रिप्ट")
            .setView(container)
            .setPositiveButton("सेव करें") { _, _ ->
                scriptText.text = input.text.toString()
                scriptScroll.scrollTo(0, 0)
            }
            .setNegativeButton("रद्द", null)
            .show()
    }

    private fun switchCamera() {
        if (recording != null) {
            Toast.makeText(this, "रिकॉर्डिंग के दौरान कैमरा नहीं बदल सकते।", Toast.LENGTH_SHORT).show()
            return
        }
        frontCamera = !frontCamera
        startCamera()
    }

    private fun toggleRecording() {
        if (recording != null) {
            recording?.stop()
            recording = null
            Toast.makeText(this, "रिकॉर्डिंग सेव की जा रही है…", Toast.LENGTH_SHORT).show()
            return
        }
        val capture = videoCapture ?: run {
            Toast.makeText(this, "कैमरा अभी तैयार नहीं है।", Toast.LENGTH_SHORT).show()
            return
        }
        val name = "MyTeleprompter_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis())}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/My Teleprompter Cam")
            }
        }
        val output = MediaStoreOutputOptions.Builder(contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(values).build()
        var pending = capture.output.prepareRecording(this, output)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pending = pending.withAudioEnabled()
        }
        recording = pending.start(ContextCompat.getMainExecutor(this)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> Toast.makeText(this, "रिकॉर्डिंग शुरू", Toast.LENGTH_SHORT).show()
                is VideoRecordEvent.Finalize -> {
                    recording = null
                    if (!event.hasError()) Toast.makeText(this, "वीडियो गैलरी में सेव हो गया।", Toast.LENGTH_LONG).show()
                    else Toast.makeText(this, "रिकॉर्डिंग में त्रुटि: ${event.error}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun smallButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 11f
        isAllCaps = false
        setPadding(dp(5), 0, dp(5), 0)
        setOnClickListener { action() }
    }

    private fun actionButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 15f
        setOnClickListener { action() }
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTextColor(-1)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        cameraExecutor.shutdown()
        recording?.stop()
        super.onDestroy()
    }
}
