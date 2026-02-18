package com.example.myapplication

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast

class FloatingWindowService : Service() {
    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var mainHandler: Handler = Handler(Looper.getMainLooper())
    private var isDragging = false
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isCapturing = false

    companion object {
        const val NOTIFICATION_ID = 1
        const val CHANNEL_ID = "floating_window_channel"
        const val ACTION_STOP = "com.example.myapplication.STOP"
        
        private const val INVALID_CODE = Int.MIN_VALUE
        
        private var projectionResultCode: Int = INVALID_CODE
        private var projectionData: Intent? = null
        
        fun setProjectionData(resultCode: Int, data: Intent) {
            projectionResultCode = resultCode
            projectionData = data
        }
        
        fun start(context: Context) {
            val intent = Intent(context, FloatingWindowService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        initWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!isCapturing && projectionResultCode != INVALID_CODE && projectionData != null) {
            startCapture(projectionResultCode, projectionData!!)
        } else if (!isCapturing) {
            Toast.makeText(this, "授权数据无效: code=$projectionResultCode, data=$projectionData", Toast.LENGTH_LONG).show()
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "悬浮窗服务",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "用于屏幕截图的悬浮窗服务"
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("悬浮窗服务运行中")
            .setContentText("显示屏幕中心区域截图")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .addAction(0, "停止", stopPendingIntent)
            .build()
    }

    private fun initWindow() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_window, null)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )

        params?.gravity = Gravity.TOP or Gravity.START
        params?.x = 0
        params?.y = 100

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        floatingView?.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = false
                    initialX = params?.x ?: 0
                    initialY = params?.y ?: 0
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    params?.x = initialX + dx
                    params?.y = initialY + dy
                    windowManager?.updateViewLayout(floatingView, params)
                    isDragging = true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                    }
                }
            }
            true
        }

        try {
            windowManager?.addView(floatingView, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        isCapturing = true

        handlerThread = HandlerThread("ScreenCapture")
        handlerThread?.start()
        handler = Handler(handlerThread!!.looper)

        try {
            val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = projectionManager.getMediaProjection(resultCode, data)

            if (mediaProjection == null) {
                Toast.makeText(this, "MediaProjection创建失败", Toast.LENGTH_SHORT).show()
                isCapturing = false
                return
            }

            mediaProjection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    handler?.post {
                        Toast.makeText(this@FloatingWindowService, "屏幕捕获已停止", Toast.LENGTH_SHORT).show()
                        stopSelf()
                    }
                }
            }, handler)

            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(metrics)

            val screenWidth = metrics.widthPixels
            val screenHeight = metrics.heightPixels

            val captureWidth = screenWidth / 4
            val captureHeight = screenHeight / 4

            imageReader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2)

            virtualDisplay = mediaProjection?.createVirtualDisplay(
                "FloatingWindow",
                screenWidth,
                screenHeight,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                handler
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage()
                if (image != null) {
                    val planes = image.planes
                    val buffer = planes[0].buffer
                    val pixelStride = planes[0].pixelStride
                    val rowStride = planes[0].rowStride
                    val rowPadding = rowStride - pixelStride * screenWidth

                    val bitmap = Bitmap.createBitmap(
                        screenWidth + rowPadding / pixelStride,
                        screenHeight,
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.copyPixelsFromBuffer(buffer)

                    val croppedBitmap = Bitmap.createBitmap(
                        bitmap,
                        rowPadding / (2 * pixelStride),
                        0,
                        screenWidth,
                        screenHeight
                    )

                    if (bitmap != croppedBitmap) {
                        bitmap.recycle()
                    }

                    val centerX = (screenWidth - captureWidth) / 2
                    val centerY = (screenHeight - captureHeight) / 2

                    val centerBitmap = Bitmap.createBitmap(
                        croppedBitmap,
                        centerX,
                        centerY,
                        captureWidth,
                        captureHeight
                    )

                    if (croppedBitmap != centerBitmap) {
                        croppedBitmap.recycle()
                    }

                    val matrix = Matrix()
                    matrix.postScale(1f, -1f)
                    val flippedBitmap = Bitmap.createBitmap(
                        centerBitmap,
                        0,
                        0,
                        captureWidth,
                        captureHeight,
                        matrix,
                        true
                    )

                    if (centerBitmap != flippedBitmap) {
                        centerBitmap.recycle()
                    }

                    mainHandler.post {
                        val imageView = floatingView?.findViewById<ImageView>(R.id.screenshot_image)
                        imageView?.setImageBitmap(flippedBitmap)
                    }

                    image.close()
                }
            }, handler)

            Toast.makeText(this, "截图服务已启动", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "截图失败: ${e.message}", Toast.LENGTH_SHORT).show()
            isCapturing = false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        handlerThread?.quitSafely()
        floatingView?.let {
            windowManager?.removeView(it)
        }
    }
}
