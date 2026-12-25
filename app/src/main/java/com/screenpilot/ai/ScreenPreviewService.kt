package com.screenpilot.ai

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.*
import android.hardware.display.*
import android.media.ImageReader
import android.media.projection.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.ImageView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

class ScreenPreviewService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var wm: WindowManager? = null
    private var preview: ImageView? = null
    private var thread: HandlerThread? = null
    private var worker: Handler? = null
    private var last = 0L
    private var params: WindowManager.LayoutParams? = null
    private var oldBitmap: Bitmap? = null
    private var captureWidth = 0
    private var captureHeight = 0
    private var displayManager: DisplayManager? = null
    private var displayListener: DisplayManager.DisplayListener? = null
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val ocrBusy = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "PAUSE") {
            display?.setSurface(null)
            OverlayService.status(this, "Preview paused • OCR paused")
            return START_STICKY
        }
        if (intent?.action == "RESUME") {
            display?.setSurface(reader?.surface)
            OverlayService.status(this, "Preview resumed • OCR active")
            return START_STICKY
        }
        if (projection != null) return START_NOT_STICKY
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        val code = intent?.getIntExtra(CODE, 0) ?: 0
        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(DATA, Intent::class.java)
            else intent?.getParcelableExtra(DATA) as? Intent
        if (code == 0 || data == null) { stopSelf(); return START_NOT_STICKY }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel("sp_capture", "ScreenPilot capture", NotificationManager.IMPORTANCE_LOW))
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "sp_capture") else Notification.Builder(this)
        val notification = builder.setContentTitle("ScreenPilot AI").setContentText("Live preview and on-device text recognition active")
            .setSmallIcon(android.R.drawable.ic_menu_view).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(10, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(10, notification)
        try {
            projection = (getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(code, data)
            val width = resources.displayMetrics.widthPixels.coerceAtLeast(1)
            val height = resources.displayMetrics.heightPixels.coerceAtLeast(1)
            val dpi = resources.displayMetrics.densityDpi
            captureWidth = width; captureHeight = height
            thread = HandlerThread("ScreenPilot-OCR").apply { start() }
            worker = Handler(thread!!.looper)
            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
            reader?.setOnImageAvailableListener({ imageReader -> drawFrame(imageReader) }, worker)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopSelf() }
            }, worker)
            display = projection?.createVirtualDisplay("ScreenPilotPreview", width, height, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, worker)
            displayManager = getSystemService(DISPLAY_SERVICE) as DisplayManager
            displayListener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(id: Int) {}
                override fun onDisplayRemoved(id: Int) {}
                override fun onDisplayChanged(id: Int) { if (id == Display.DEFAULT_DISPLAY) resizeCapture() }
            }
            displayManager?.registerDisplayListener(displayListener, worker)
            attach()
            OverlayService.status(this, "Live preview • local OCR scanning")
        } catch (error: Exception) {
            OverlayService.status(this, "Preview failed: " + error.javaClass.simpleName)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun attach() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val width = AppPrefs.previewWidth(this)
        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(0xDD101820.toInt())
            contentDescription = "Live screen preview"
            setOnTouchListener(object : View.OnTouchListener {
                var startX = 0f; var startY = 0f; var originX = 0; var originY = 0
                override fun onTouch(view: View, event: MotionEvent): Boolean {
                    val layout = params ?: return false
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> { startX = event.rawX; startY = event.rawY; originX = layout.x; originY = layout.y; return true }
                        MotionEvent.ACTION_MOVE -> {
                            layout.x = originX + (event.rawX - startX).toInt()
                            layout.y = originY + (event.rawY - startY).toInt()
                            wm?.updateViewLayout(view, layout)
                            return true
                        }
                    }
                    return true
                }
            })
        }
        params = WindowManager.LayoutParams(width,
            (width * resources.displayMetrics.heightPixels.toFloat() / resources.displayMetrics.widthPixels).toInt().coerceAtLeast(100),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 10; y = 100 }
        wm?.addView(preview, params)
    }

    private fun resizeCapture() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.coerceAtLeast(1)
        val height = metrics.heightPixels.coerceAtLeast(1)
        if (width == captureWidth && height == captureHeight) return
        val next = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        next.setOnImageAvailableListener({ imageReader -> drawFrame(imageReader) }, worker)
        val old = reader
        try { display?.resize(width, height, metrics.densityDpi); display?.setSurface(next.surface) }
        catch (_: Exception) { next.close(); return }
        reader = next; captureWidth = width; captureHeight = height
        old?.setOnImageAvailableListener(null, null); old?.close()
        params?.let { layout ->
            layout.height = (layout.width * height.toFloat() / width).toInt().coerceAtLeast(100)
            preview?.let { wm?.updateViewLayout(it, layout) }
        }
    }

    private fun runOcr(bitmap: Bitmap) {
        if (!ocrBusy.compareAndSet(false, true)) { bitmap.recycle(); return }
        try {
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    val boxes = result.textBlocks.mapNotNull { block ->
                        val rect = block.boundingBox
                        val value = block.text.trim()
                        if (rect != null && value.length >= 2 && rect.width() > 4 && rect.height() > 4) value to Rect(rect) else null
                    }
                    NodeCatalog.setOcrTargets(this, boxes)
                    OverlayService.setTargets(this, NodeCatalog.allTargets(this))
                }
                .addOnFailureListener { ActionLog.add(this, "OCR_ERROR", it.javaClass.simpleName) }
                .addOnCompleteListener {
                    ocrBusy.set(false)
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
        } catch (error: Exception) {
            ocrBusy.set(false)
            if (!bitmap.isRecycled) bitmap.recycle()
            ActionLog.add(this, "OCR_ERROR", error.javaClass.simpleName)
        }
    }

    private fun drawFrame(imageReader: ImageReader) {
        val image = try { imageReader.acquireLatestImage() } catch (_: Exception) { null } ?: return
        try {
            if (System.currentTimeMillis() - last < 1100L) return
            last = System.currentTimeMillis()
            val plane = image.planes[0]
            val padding = (plane.rowStride - plane.pixelStride * image.width) / plane.pixelStride
            val full = Bitmap.createBitmap(image.width + padding, image.height, Bitmap.Config.ARGB_8888)
            plane.buffer.rewind()
            full.copyPixelsFromBuffer(plane.buffer)
            val crop = Bitmap.createBitmap(full, 0, 0, image.width, image.height)
            if (crop !== full) full.recycle()
            val scanCopy = crop.copy(Bitmap.Config.ARGB_8888, false)
            runOcr(scanCopy)
            val previewWidth = AppPrefs.previewWidth(this)
            val previewHeight = (crop.height * previewWidth.toFloat() / crop.width).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(crop, previewWidth, previewHeight, true)
            if (scaled !== crop) crop.recycle()
            Handler(mainLooper).post {
                val previous = oldBitmap
                oldBitmap = scaled
                preview?.setImageBitmap(scaled)
                if (previous != null && previous !== scaled && !previous.isRecycled) previous.recycle()
            }
        } catch (error: Exception) {
            ActionLog.add(this, "CAPTURE_ERROR", error.javaClass.simpleName)
        } finally { image.close() }
    }

    override fun onDestroy() {
        try {
            displayManager?.unregisterDisplayListener(displayListener)
            display?.release()
            reader?.setOnImageAvailableListener(null, null)
            reader?.close()
            projection?.stop()
            preview?.let { wm?.removeView(it) }
            oldBitmap?.recycle()
            if (ocrBusy.get()) ActionLog.add(this, "OCR_STOP", "OCR task may finish while service shuts down")
            recognizer.close()
        } catch (_: Exception) {}
        thread?.quitSafely()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object { const val CODE = "capture_code"; const val DATA = "capture_data" }
}
