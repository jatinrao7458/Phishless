package com.phishless.app.overlay

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.phishless.app.R
import com.phishless.app.data.ConsentText
import com.phishless.app.notifications.MemberWarningNotifier
import com.phishless.app.notifications.WarningResultPayload
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.math.min

/**
 * Reusable system overlay service that draws a calm, non-blocking warning over other apps.
 * - Two states: COLLAPSED (draggable shield bubble with saved position) and EXPANDED (verdict card).
 * - Never steals focus, never blocks underlying apps or keyboard, never shows message text/numbers.
 * - Runs only while an alert is active and stops itself immediately on dismiss.
 */
class PhishlessOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingQueue = ArrayDeque<OverlayAlertInput>()

    private var rootContainer: FrameLayout? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var activeAlert: OverlayAlertInput? = null
    private var isExpanded = true
    private var isWhyVisible = false
    private var isForegroundStarted = false

    private val autoCollapseRunnable = Runnable {
        if (activeAlert != null && isExpanded) {
            collapseToBubble()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // Pause auto-collapse while locked/pocketed so user does not miss the card.
                    mainHandler.removeCallbacks(autoCollapseRunnable)
                }

                Intent.ACTION_USER_PRESENT -> {
                    if (activeAlert != null) {
                        mainHandler.post {
                            renderCurrentState()
                            if (isExpanded) {
                                scheduleAutoCollapse(OverlayConfig.AUTO_COLLAPSE_AFTER_MS)
                            }
                        }
                    }
                }
            }
        }
    }
    private var receiverRegistered = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        receiverRegistered = runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            true
        }.getOrDefault(false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val incoming = OverlayAlertInput.fromIntent(intent)
        val runAsForeground = intent?.getBooleanExtra(EXTRA_AS_FOREGROUND, false) == true
        if (runAsForeground) {
            promoteToForeground(incoming?.language ?: "English")
        }

        if (!OverlayPermissionHelper.isOverlayGranted(this)) {
            Log.w(TAG, "Overlay permission missing; stopping service quietly.")
            teardownAndStop()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_DISMISS_ALL) {
            pendingQueue.clear()
            teardownAndStop()
            return START_NOT_STICKY
        }

        if (incoming == null) {
            if (activeAlert == null) teardownAndStop()
            return START_NOT_STICKY
        }

        val normalizedVerdict = incoming.verdict.lowercase()
        if (normalizedVerdict != "scam" && normalizedVerdict != "suspicious") {
            // Safe verdicts NEVER show an overlay.
            if (activeAlert == null) teardownAndStop()
            return START_NOT_STICKY
        }

        handleIncomingAlert(incoming)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        removeRootViewSafely()
        if (isForegroundStarted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            isForegroundStarted = false
        }
        pendingQueue.clear()
        activeAlert = null
        OverlayRuntimeStatus.markStoppedCleanly(this)
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep battery low and avoid orphaned floating windows if the user swipes app from Recents.
        teardownAndStop()
        super.onTaskRemoved(rootIntent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (activeAlert != null) {
            mainHandler.post { renderCurrentState() }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            trimQueueForLowMemory()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        trimQueueForLowMemory()
    }

    private fun trimQueueForLowMemory() {
        if (pendingQueue.size <= 1) return
        val topAlert = pendingQueue.firstOrNull { it.verdict == "scam" } ?: pendingQueue.peekFirst()
        pendingQueue.clear()
        if (topAlert != null) {
            pendingQueue.addLast(topAlert)
        }
        if (activeAlert != null) {
            mainHandler.post { renderCurrentState() }
        }
    }

    private fun handleIncomingAlert(incoming: OverlayAlertInput) {
        // Respect Do Not Disturb cleanly:
        // - Total Silence / Alarms Only: never pop up an overlay (notification stays quietly in drawer).
        // - Priority DND: show only high-urgency scams discreetly collapsed as a small bubble.
        val dndFilter = OverlayRuntimeStatus.getDndInterruptionFilter(this)
        if (dndFilter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            dndFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS
        ) {
            Log.i(TAG, "DND active (filter=$dndFilter): skipping overlay popup; notification remains silent safety net.")
            if (activeAlert == null) teardownAndStop()
            return
        }
        val startCollapsedForDnd = dndFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY
        if (startCollapsedForDnd && incoming.verdict != "scam") {
            Log.i(TAG, "Priority DND active: skipping suspicious overlay popup; notification remains safety net.")
            if (activeAlert == null) teardownAndStop()
            return
        }

        val current = activeAlert
        if (current == null) {
            activeAlert = incoming
            isExpanded = !startCollapsedForDnd
            isWhyVisible = false
            OverlayRuntimeStatus.markStarted(this)
            renderCurrentState()
            if (isExpanded && !isDeviceLocked()) {
                scheduleAutoCollapse(OverlayConfig.AUTO_COLLAPSE_AFTER_MS)
            }
            return
        }

        // Single overlay at a time: promote urgent scam over suspicious, otherwise queue (bounded).
        if (incoming.verdict == "scam" && current.verdict != "scam") {
            enqueueBounded(current)
            activeAlert = incoming
            isExpanded = !startCollapsedForDnd
            isWhyVisible = false
            renderCurrentState()
            if (isExpanded && !isDeviceLocked()) {
                scheduleAutoCollapse(OverlayConfig.AUTO_COLLAPSE_AFTER_MS)
            }
        } else {
            enqueueBounded(incoming)
            // Refresh indicator (+N more) if currently expanded without disrupting reading
            renderCurrentState()
        }
    }

    private fun isDeviceLocked(): Boolean {
        val km = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isKeyguardLocked
    }

    private fun enqueueBounded(alert: OverlayAlertInput) {
        if (pendingQueue.size >= OverlayConfig.MAX_QUEUED_ALERTS) {
            val idxSuspicious = pendingQueue.indexOfFirst { it.verdict != "scam" }
            if (idxSuspicious >= 0) {
                val kept = pendingQueue.toMutableList()
                kept.removeAt(idxSuspicious)
                pendingQueue.clear()
                pendingQueue.addAll(kept)
            } else {
                pendingQueue.pollFirst()
            }
        }
        pendingQueue.addLast(alert)
    }

    private fun dismissCurrentOrAdvance() {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        val next = pendingQueue.pollFirst()
        if (next != null) {
            activeAlert = next
            isExpanded = true
            isWhyVisible = false
            renderCurrentState()
            scheduleAutoCollapse(OverlayConfig.AUTO_COLLAPSE_AFTER_MS)
        } else {
            teardownAndStop()
        }
    }

    private fun collapseToBubble() {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        if (activeAlert == null) return
        isExpanded = false
        isWhyVisible = false
        renderCurrentState()
    }

    private fun expandCard() {
        if (activeAlert == null) return
        isExpanded = true
        renderCurrentState()
        scheduleAutoCollapse(OverlayConfig.AUTO_COLLAPSE_AFTER_MS)
    }

    private fun scheduleAutoCollapse(delayMs: Long) {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        if (delayMs > 0L) {
            mainHandler.postDelayed(autoCollapseRunnable, delayMs)
        }
    }

    private fun teardownAndStop() {
        mainHandler.removeCallbacks(autoCollapseRunnable)
        removeRootViewSafely()
        activeAlert = null
        OverlayRuntimeStatus.markStoppedCleanly(this)
        if (isForegroundStarted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            isForegroundStarted = false
        }
        stopSelf()
    }

    private fun promoteToForeground(language: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(FG_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                FG_CHANNEL_ID,
                "Active Overlay Alert",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shown briefly while a Phishless scam warning overlay is open."
            }
            manager.createNotificationChannel(channel)
        }

        val copy = ConsentText.overlayCopy(language)
        val notification = NotificationCompat.Builder(this, FG_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle(copy.foregroundNoticeTitle)
            .setContentText(copy.foregroundNoticeBody)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    FG_NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(FG_NOTIF_ID, notification)
            }
            isForegroundStarted = true
        }.onFailure { err ->
            Log.w(TAG, "Could not promote overlay service to foreground (${err.javaClass.simpleName})")
        }
    }

    private fun removeRootViewSafely() {
        val view = rootContainer ?: return
        runCatching { windowManager.removeViewImmediate(view) }
            .onFailure { runCatching { windowManager.removeView(view) } }
        rootContainer = null
        windowParams = null
    }

    private fun renderCurrentState() {
        val alert = activeAlert ?: return
        if (!OverlayPermissionHelper.isOverlayGranted(this)) {
            teardownAndStop()
            return
        }

        val container = rootContainer ?: FrameLayout(this).also { rootContainer = it }
        container.removeAllViews()

        val bounds = getUsableBounds()
        val copy = ConsentText.overlayCopy(alert.language)

        if (isExpanded) {
            val usableHeight = (bounds.safeBottomPx - bounds.safeTopPx - bounds.marginPx * 2)
                .coerceAtLeast(dp(180))
            val maxCardHeight = (usableHeight * 0.72f).toInt().coerceAtLeast(dp(180))
            val card = buildExpandedCard(alert, copy, bounds.widthPx)
            val scrollWrap = ScrollView(this).apply {
                isVerticalScrollBarEnabled = true
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                addView(card)
            }
            container.addView(scrollWrap)

            val cardW = min(bounds.widthPx - bounds.marginPx * 2, dp(380)).coerceAtLeast(dp(220))
            val params = ensureWindowParams(
                x = bounds.marginPx,
                y = bounds.safeTopPx + dp(8),
                width = cardW,
            )
            scrollWrap.measure(
                View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(maxCardHeight, View.MeasureSpec.AT_MOST),
            )
            params.width = cardW
            params.height = scrollWrap.measuredHeight.coerceIn(dp(120), maxCardHeight)
            params.x = ((bounds.widthPx - cardW) / 2).coerceAtLeast(bounds.marginPx)
            val maxY = (bounds.safeBottomPx - params.height - bounds.marginPx).coerceAtLeast(bounds.safeTopPx)
            params.y = (bounds.safeTopPx + dp(8)).coerceAtMost(maxY)
            attachOrUpdateContainer(container, params)
        } else {
            val bubble = buildCollapsedBubble(alert, copy)
            container.addView(bubble)
            val saved = loadBubblePosition(bounds)
            val params = ensureWindowParams(
                x = saved.first,
                y = saved.second,
                width = WindowManager.LayoutParams.WRAP_CONTENT,
            )
            params.width = WindowManager.LayoutParams.WRAP_CONTENT
            params.height = WindowManager.LayoutParams.WRAP_CONTENT
            params.x = saved.first
            params.y = saved.second
            attachBubbleDragHandler(bubble, params, bounds)
            attachOrUpdateContainer(container, params)
        }
    }

    private fun ensureWindowParams(x: Int, y: Int, width: Int): WindowManager.LayoutParams {
        val existing = windowParams
        if (existing != null) return existing
        return WindowManager.LayoutParams(
            width,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // FLAG_NOT_FOCUSABLE ensures taps outside go to the app underneath, keyboard stays usable,
            // and system dialogs remain above and interactive.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }.also { windowParams = it }
    }

    private fun attachOrUpdateContainer(container: FrameLayout, params: WindowManager.LayoutParams) {
        val result = if (container.isAttachedToWindow) {
            runCatching { windowManager.updateViewLayout(container, params) }
        } else {
            runCatching { windowManager.addView(container, params) }
        }
        if (result.isFailure) {
            Log.w(TAG, "Unable to display overlay (${result.exceptionOrNull()?.javaClass?.simpleName}).")
            teardownAndStop()
        }
    }

    private fun buildCollapsedBubble(
        alert: OverlayAlertInput,
        copy: ConsentText.OverlayCopy,
    ): View {
        val isScam = alert.verdict == "scam"
        val accentColor = if (isScam) COLOR_SCAM_RED else COLOR_SUSPICIOUS_AMBER
        val levelLabel = if (isScam) copy.scamBadge else copy.suspiciousBadge
        val shortLabel = if (isScam) copy.bubbleScamShort else copy.bubbleSuspiciousShort
        val iconRes = if (isScam) R.drawable.ic_shield_scam else R.drawable.ic_shield_suspicious

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(48)
            setPadding(dp(12), dp(8), dp(14), dp(8))
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26).toFloat()
                setColor(accentColor)
                setStroke(dp(2), Color.WHITE)
            }
            contentDescription = copy.bubbleContentDescription(levelLabel)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            isClickable = true
            isFocusable = true

            addView(
                ImageView(this@PhishlessOverlayService).apply {
                    setImageDrawable(ContextCompat.getDrawable(context, iconRes))
                    setColorFilter(Color.WHITE)
                    layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                        marginEnd = dp(6)
                    }
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
            )
            addView(
                TextView(this@PhishlessOverlayService).apply {
                    text = if (pendingQueue.isNotEmpty()) {
                        "$shortLabel (${pendingQueue.size + 1})"
                    } else {
                        shortLabel
                    }
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTypeface(null, Typeface.BOLD)
                },
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBubbleDragHandler(
        bubble: View,
        params: WindowManager.LayoutParams,
        bounds: UsableBounds,
    ) {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0
        var startY = 0
        var downRawX = 0f
        var downRawY = 0f
        var dragging = false

        bubble.setOnClickListener {
            expandCard()
        }

        bubble.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        val bubbleW = v.width.takeIf { it > 0 } ?: dp(110)
                        val bubbleH = v.height.takeIf { it > 0 } ?: dp(50)
                        val maxX = (bounds.widthPx - bubbleW - bounds.marginPx).coerceAtLeast(bounds.marginPx)
                        val maxY = (bounds.safeBottomPx - bubbleH - bounds.marginPx).coerceAtLeast(bounds.safeTopPx)
                        params.x = (startX + dx).coerceIn(bounds.marginPx, maxX)
                        params.y = (startY + dy).coerceIn(bounds.safeTopPx, maxY)
                        runCatching {
                            rootContainer?.let { windowManager.updateViewLayout(it, params) }
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        saveBubblePosition(params.x, params.y)
                    } else {
                        v.performClick()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun buildExpandedCard(
        alert: OverlayAlertInput,
        copy: ConsentText.OverlayCopy,
        screenWidthPx: Int,
    ): View {
        val isScam = alert.verdict == "scam"
        val accentColor = if (isScam) COLOR_SCAM_RED else COLOR_SUSPICIOUS_AMBER
        val badgeBg = if (isScam) COLOR_SCAM_LIGHT_BG else COLOR_SUSPICIOUS_LIGHT_BG
        val levelLabel = if (isScam) copy.scamBadge else copy.suspiciousBadge
        val iconRes = if (isScam) R.drawable.ic_shield_scam else R.drawable.ic_shield_suspicious

        val reasonSentence = sanitizeOverlayText(
            alert.reason.ifBlank {
                if (isScam) copy.defaultScamReason else copy.defaultSuspiciousReason
            },
        )
        val adviceSentence = sanitizeOverlayText(
            alert.advice.ifBlank { copy.defaultAdvice },
        )

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            elevation = dp(10).toFloat()
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(16).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), accentColor)
            }
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

        // 1. Header row: Icon + cautious verdict label + queued badge + collapse button
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        val badgeIconWrap = FrameLayout(this).apply {
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentColor)
            }
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                marginEnd = dp(10)
            }
            addView(
                ImageView(this@PhishlessOverlayService).apply {
                    setImageDrawable(ContextCompat.getDrawable(context, iconRes))
                    setColorFilter(Color.WHITE)
                    layoutParams = FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
            )
        }

        val titleColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(
                TextView(this@PhishlessOverlayService).apply {
                    text = levelLabel
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                    setTypeface(null, Typeface.BOLD)
                },
            )
            if (pendingQueue.isNotEmpty()) {
                addView(
                    TextView(this@PhishlessOverlayService).apply {
                        text = copy.queuedSuffix(pendingQueue.size)
                        setTextColor(COLOR_MUTED_DARK)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTypeface(null, Typeface.BOLD)
                    },
                )
            }
        }

        val collapseButton = Button(this).apply {
            text = "—"
            contentDescription = "Minimize warning to bubble"
            setTextColor(COLOR_TEXT_DARK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            minimumWidth = dp(48)
            minimumHeight = dp(48)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(badgeBg)
            }
            setOnClickListener { collapseToBubble() }
        }

        header.addView(badgeIconWrap)
        header.addView(titleColumn)
        header.addView(collapseButton)

        // Tapping the card header or summary opens the full WarningResultScreen in the app.
        val tapArea = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            setOnClickListener { openWarningResultScreen(alert) }
        }
        tapArea.addView(header)

        // 2. Reason (1 plain sentence, high-contrast large text)
        tapArea.addView(
            TextView(this).apply {
                text = reasonSentence
                setTextColor(COLOR_TEXT_DARK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setPadding(0, dp(10), 0, dp(6))
            },
        )

        // 3. Clear next step / advice
        tapArea.addView(
            TextView(this).apply {
                text = adviceSentence
                setTextColor(COLOR_TEXT_DARK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 0, 0, dp(6))
            },
        )
        card.addView(tapArea)

        // 4. Cybercrime helpline 1930 mention
        card.addView(
            TextView(this).apply {
                text = copy.helplineNote
                setTextColor(COLOR_MUTED_DARK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setPadding(0, 0, 0, dp(10))
            },
        )

        // 5. Optional expandable Red Flags ("Why?") box + link to open full WarningResultScreen
        val redFlagsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (isWhyVisible) View.VISIBLE else View.GONE
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(badgeBg)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(10)
            }

            if (alert.redFlags.isEmpty()) {
                addView(
                    TextView(this@PhishlessOverlayService).apply {
                        text = copy.noExtraFlags
                        setTextColor(COLOR_TEXT_DARK)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    },
                )
            } else {
                alert.redFlags.take(4).forEach { flag ->
                    addView(
                        TextView(this@PhishlessOverlayService).apply {
                            text = "• ${sanitizeOverlayText(flag)}"
                            setTextColor(COLOR_TEXT_DARK)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                            setPadding(0, dp(2), 0, dp(2))
                        },
                    )
                }
            }

            addView(
                TextView(this@PhishlessOverlayService).apply {
                    text = copy.openDetailsButton
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                    setTypeface(null, Typeface.BOLD)
                    setPadding(0, dp(8), 0, dp(2))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { openWarningResultScreen(alert) }
                },
            )
        }
        card.addView(redFlagsBox)

        // 6. Action buttons row: "Why?", "Report", "Dismiss" (large 48dp targets)
        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        val whyButton = Button(this).apply {
            text = if (isWhyVisible) copy.hideWhyButton else copy.whyButton
            isAllCaps = false
            setTextColor(COLOR_TEXT_DARK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(null, Typeface.BOLD)
            minimumHeight = dp(48)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(COLOR_BUTTON_NEUTRAL_BG)
                setStroke(dp(1), COLOR_BORDER_NEUTRAL)
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                isWhyVisible = !isWhyVisible
                redFlagsBox.visibility = if (isWhyVisible) View.VISIBLE else View.GONE
                text = if (isWhyVisible) copy.hideWhyButton else copy.whyButton
                // Give older users extra reading time after expanding Why?
                scheduleAutoCollapse(OverlayConfig.INTERACTION_AUTO_COLLAPSE_MS)
            }
        }

        val reportButton = Button(this).apply {
            text = copy.reportButton
            isAllCaps = false
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(null, Typeface.BOLD)
            minimumHeight = dp(48)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), accentColor)
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                openCybercrimePortal()
                collapseToBubble()
            }
        }

        val dismissButton = Button(this).apply {
            text = copy.dismissButton
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(null, Typeface.BOLD)
            minimumHeight = dp(48)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(accentColor)
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                dismissCurrentOrAdvance()
            }
        }

        buttonRow.addView(whyButton)
        buttonRow.addView(reportButton)
        buttonRow.addView(dismissButton)
        card.addView(buttonRow)

        // Ensure card stays nicely readable on narrower screens too
        card.minimumWidth = min(screenWidthPx - dp(32), dp(300))
        return card
    }

    private fun openCybercrimePortal() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OverlayConfig.CYBERCRIME_PORTAL_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }
    }

    private fun openWarningResultScreen(alert: OverlayAlertInput) {
        val copy = ConsentText.overlayCopy(alert.language)
        val fallbackReason = if (alert.verdict == "scam") copy.defaultScamReason else copy.defaultSuspiciousReason
        val payload = WarningResultPayload(
            verdict = alert.verdict,
            confidence = alert.confidence,
            scamType = alert.scamType,
            redFlags = alert.redFlags,
            explanationEn = alert.explanationEn.ifBlank { alert.reason.ifBlank { fallbackReason } },
            explanationHi = alert.explanationHi,
            advice = alert.advice.ifBlank { copy.defaultAdvice },
            preferredLanguage = alert.language,
            sourceLabel = alert.sourceLabel,
        )
        val intent = MemberWarningNotifier.createWarningResultIntent(this, payload)
        runCatching { startActivity(intent) }
            .onFailure { err ->
                Log.w(TAG, "Could not open result screen from overlay (${err.javaClass.simpleName})")
            }
        teardownAndStop()
    }

    private fun loadBubblePosition(bounds: UsableBounds): Pair<Int, Int> {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val defaultX = (bounds.widthPx - dp(120)).coerceAtLeast(bounds.marginPx)
        val defaultY = bounds.safeTopPx + dp(24)
        val rawX = prefs.getInt(KEY_BUBBLE_X, defaultX)
        val rawY = prefs.getInt(KEY_BUBBLE_Y, defaultY)
        val clampedX = rawX.coerceIn(bounds.marginPx, (bounds.widthPx - dp(110) - bounds.marginPx).coerceAtLeast(bounds.marginPx))
        val clampedY = rawY.coerceIn(bounds.safeTopPx, (bounds.safeBottomPx - dp(60) - bounds.marginPx).coerceAtLeast(bounds.safeTopPx))
        return clampedX to clampedY
    }

    private fun saveBubblePosition(x: Int, y: Int) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putInt(KEY_BUBBLE_X, x)
            .putInt(KEY_BUBBLE_Y, y)
            .apply()
    }

    private data class UsableBounds(
        val widthPx: Int,
        val safeTopPx: Int,
        val safeBottomPx: Int,
        val marginPx: Int,
    )

    private fun getUsableBounds(): UsableBounds {
        val margin = dp(12)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            val b = metrics.bounds
            UsableBounds(
                widthPx = b.width(),
                safeTopPx = insets.top + dp(4),
                safeBottomPx = b.height() - insets.bottom,
                marginPx = margin,
            )
        } else {
            val dm = resources.displayMetrics
            UsableBounds(
                widthPx = dm.widthPixels,
                safeTopPx = dp(28),
                safeBottomPx = dm.heightPixels - dp(48),
                marginPx = margin,
            )
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).toInt()

    companion object {
        private const val TAG = "PhishlessOverlay"
        private const val PREFS_NAME = "phishless_overlay_prefs"
        private const val KEY_BUBBLE_X = "bubble_x"
        private const val KEY_BUBBLE_Y = "bubble_y"
        private const val FG_CHANNEL_ID = "phishless_overlay_active"
        private const val FG_NOTIF_ID = 4109
        private const val EXTRA_AS_FOREGROUND = "ov_as_foreground"

        const val ACTION_SHOW_ALERT = "com.phishless.app.overlay.SHOW_ALERT"
        const val ACTION_DISMISS_ALL = "com.phishless.app.overlay.DISMISS_ALL"

        private const val COLOR_SCAM_RED = 0xFFB71C1C.toInt()
        private const val COLOR_SCAM_LIGHT_BG = 0xFFFEE2E2.toInt()
        private const val COLOR_SUSPICIOUS_AMBER = 0xFFB45309.toInt()
        private const val COLOR_SUSPICIOUS_LIGHT_BG = 0xFFFEF3C7.toInt()
        private const val COLOR_TEXT_DARK = 0xFF111827.toInt()
        private const val COLOR_MUTED_DARK = 0xFF374151.toInt()
        private const val COLOR_BUTTON_NEUTRAL_BG = 0xFFF3F4F6.toInt()
        private const val COLOR_BORDER_NEUTRAL = 0xFFD1D5DB.toInt()

        /**
         * Defense-in-depth guard: keep only a single short sentence and strip URLs or phone digits.
         */
        private fun sanitizeOverlayText(raw: String): String {
            val cleaned = raw
                .replace(Regex("""https?://\S+""", RegexOption.IGNORE_CASE), "[link]")
                .replace(Regex("""\+?\d[\d\s\-]{7,}\d"""), "[number]")
                .trim()
            val firstSentence = cleaned.split(Regex("""(?<=[.!?।])\s+"""), limit = 2).firstOrNull().orEmpty()
            return if (firstSentence.length > 160) {
                firstSentence.take(157).trimEnd() + "..."
            } else {
                firstSentence
            }
        }

        /**
         * Reusable entry point for any trigger (SMS, RCS notification, test buttons, or future calls).
         * Returns true if the overlay service was started, false if permission is off, verdict is safe, or blocked.
         */
        fun showAlert(context: Context, input: OverlayAlertInput): Boolean {
            val v = input.verdict.lowercase()
            if (v != "scam" && v != "suspicious") {
                return false
            }
            if (!OverlayPermissionHelper.isOverlayGranted(context)) {
                return false
            }
            val intent = Intent(context, PhishlessOverlayService::class.java).apply {
                action = ACTION_SHOW_ALERT
                input.writeToIntent(this)
            }
            return try {
                context.startService(intent)
                true
            } catch (_: IllegalStateException) {
                // App is closed/in background on Android 8+: use foreground service (permitted with SYSTEM_ALERT_WINDOW).
                runCatching {
                    intent.putExtra(EXTRA_AS_FOREGROUND, true)
                    ContextCompat.startForegroundService(context, intent)
                    true
                }.onFailure { err ->
                    Log.w(TAG, "Background overlay service start blocked (${err.javaClass.simpleName})")
                }.getOrDefault(false)
            } catch (err: Exception) {
                Log.w(TAG, "Failed to start overlay service (${err.javaClass.simpleName})")
                false
            }
        }
    }
}
