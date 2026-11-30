package com.adel.subha.keys

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.snapshotFlow
import com.adel.subha.MainActivity
import com.adel.subha.R
import com.adel.subha.audio.Feedback
import com.adel.subha.data.AppState
import com.adel.subha.data.Tick
import com.adel.subha.data.ar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** جسر بين أزرار الصوت والشاشة الرئيسية حين تكون ظاهرة (لتسقط الخرزة بحركتها). */
object VolumeKeys {
    @Volatile var onKey: (() -> Unit)? = null

    /** عدّة واحدة بلا واجهة (الشاشة مطفأة أو التطبيق في الخلفية)، بالمنطق نفسه للشاشة الرئيسية. */
    fun countHeadless(state: AppState, fb: Feedback) {
        val cur = state.current
        if (state.autoNext && state.adhkar.size > 1 && cur.target > 0 && cur.count >= cur.target) {
            state.goNext(); state.tick()
            if (state.vibrate) fb.tick()
            return
        }
        val reached = state.tick() == Tick.REACHED
        if (state.sound) fb.clack()
        if (state.vibrate) { if (reached) fb.reached() else fb.tick() }
        if (reached) {
            if (state.sound) fb.done()
            if (state.autoNext && state.adhkar.size > 1) {
                val id = state.currentId
                Handler(Looper.getMainLooper()).postDelayed({ if (state.currentId == id) state.goNext() }, 1100)
            }
        }
    }

    fun start(context: Context) {
        val i = Intent(context, KeyCounterService::class.java)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(i) else context.startService(i)
    }

    fun stop(context: Context) { context.stopService(Intent(context, KeyCounterService::class.java)) }
}

/**
 * خدمة أمامية تشغّل صوتًا صامتًا، فيوجّه النظام زرَّي الصوت إلى صوت الوسائط ولو كانت الشاشة مطفأة؛
 * تلتقط الخدمة كل تغيير فتعدّه وتعيد المستوى كما كان.
 */
class KeyCounterService : Service() {
    private lateinit var state: AppState
    private lateinit var fb: Feedback
    private lateinit var am: android.media.AudioManager
    private var receiver: android.content.BroadcastReceiver? = null
    private var userVol = 0
    private var home = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var last = 0L
    @Volatile private var silentOn = true
    private var silent: Thread? = null

    /** صوت صامت متواصل: يجعل النظام يعدّ التطبيق «يشغّل صوتًا» فيرسل إليه زرَّي الصوت والشاشة مطفأة. */
    private fun startSilence() {
        silent = Thread {
            val rate = 8000
            val buf = ShortArray(rate / 10)
            val track = android.media.AudioTrack.Builder()
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build()
                )
                .setAudioFormat(
                    android.media.AudioFormat.Builder().setSampleRate(rate)
                        .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build()
                )
                .setBufferSizeInBytes(buf.size * 4)
                .setTransferMode(android.media.AudioTrack.MODE_STREAM)
                .build()
            try {
                track.play()
                while (silentOn) track.write(buf, 0, buf.size)
            } catch (_: Exception) {
            } finally {
                runCatching { track.stop() }; track.release()
            }
        }.apply { isDaemon = true; start() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        state = AppState.get(this)
        fb = Feedback(applicationContext) { state.volume }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "العدّ بأزرار الصوت", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false); setSound(null, null); enableVibration(false)
        })
        if (Build.VERSION.SDK_INT >= 29) startForeground(ID, build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(ID, build())

        // كل ضغطة على زر الصوت تغيّر مستوى صوت الوسائط (لأن الصوت الصامت يعمل): نعدّها ثم نعيد المستوى
        am = getSystemService(android.media.AudioManager::class.java)
        val st = android.media.AudioManager.STREAM_MUSIC
        val max = am.getStreamMaxVolume(st)
        userVol = am.getStreamVolume(st)
        home = userVol.coerceIn(1, max - 1)
        if (home != userVol) am.setStreamVolume(st, home, 0)
        receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                android.util.Log.i("SubhaKeys", "vol change stream=${i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)} v=${am.getStreamVolume(st)}")
                if (i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1) != st) return
                val v = am.getStreamVolume(st)
                if (v == home) return                    // إرجاعنا نحن للمستوى
                val now = SystemClock.uptimeMillis()
                am.setStreamVolume(st, home, 0)
                if (now - last < 160) return
                last = now
                VolumeKeys.countHeadless(state, fb)
            }
        }
        val f = android.content.IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED) else registerReceiver(receiver, f)
        startSilence()
        // تحديث الإشعار مع كل تغيّر في العدد أو الذكر
        scope.launch {
            snapshotFlow { state.current.let { Triple(it.id, it.count, it.target) } }
                .distinctUntilChanged()
                .collect { nm.notify(ID, build()) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            state.changeVolumeKeys(false)
            stopSelf()
        }
        return START_STICKY
    }

    private fun build(): Notification {
        val d = state.current
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, KeyCounterService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
        val count = if (d.target > 0) "${d.count.ar()} من ${d.target.ar()}" else d.count.ar()
        return Notification.Builder(this, CH)
            .setSmallIcon(R.drawable.ic_stat_bead)
            .setContentTitle(d.text)
            .setContentText("$count  ·  اضغط زر الصوت للعدّ")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(Notification.Action.Builder(null, "إيقاف", stop).build())
            .build()
    }

    override fun onDestroy() {
        silentOn = false
        scope.cancel()
        receiver?.let { runCatching { unregisterReceiver(it) } }
        if (::am.isInitialized && am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC) == home)
            am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, userVol, 0)
        fb.release()
        super.onDestroy()
    }

    companion object {
        private const val CH = "keys"
        private const val ID = 33
        const val ACTION_STOP = "com.adel.subha.STOP_KEYS"
    }
}
