package app.timers

import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.media.RingtoneManager
import org.json.JSONArray
import org.json.JSONObject

class Alarm : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val pending = goAsync()
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ pending.finish() }, 9000)
        val boot = i.action == Intent.ACTION_BOOT_COMPLETED
        for (t in list(prefs(c).getString("json", "[]")!!)) {
            val end = t.optLong("end")
            if (end == 0L || t.optBoolean("done")) continue
            if (end <= System.currentTimeMillis()) notify(c, t, boot)
            else if (boot) schedule(c, t)
        }
    }

    companion object {
        private fun prefs(c: Context) = c.getSharedPreferences("timers", Context.MODE_PRIVATE)
        private fun list(s: String): List<JSONObject> = JSONArray(s).let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
        private fun pending(c: Context, id: Int) = PendingIntent.getBroadcast(c, id, Intent(c, Alarm::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        private fun schedule(c: Context, t: JSONObject) {
            val am = c.getSystemService(AlarmManager::class.java)
            val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            am.setAlarmClock(AlarmManager.AlarmClockInfo(t.getLong("end"), open), pending(c, t.getString("id").hashCode()))
        }

        fun sync(c: Context, json: String) {
            val am = c.getSystemService(AlarmManager::class.java)
            for (t in list(prefs(c).getString("json", "[]")!!)) am.cancel(pending(c, t.getString("id").hashCode()))
            prefs(c).edit().putString("json", json).apply()
            for (t in list(json)) {
                val end = t.optLong("end")
                if (end > System.currentTimeMillis()) schedule(c, t) else if (end > 0) notify(c, t, false)
            }
        }

        private fun play(c: Context) {
            val file = java.io.File(c.filesDir, "sound")
            val uri = if (file.exists()) android.net.Uri.fromFile(file) else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val p = android.media.MediaPlayer()
            try {
                p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                p.setDataSource(c, uri)
                val v = prefs(c).getInt("volume", 80) / 100f
                p.setVolume(v, v)
                p.prepare()
                p.start()
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ p.release() }, 8500)
            } catch (e: Exception) { p.release() }
        }

        private fun notify(c: Context, t: JSONObject, short: Boolean) {
            val key = "${t.getString("id").hashCode()}:${t.getLong("end")}"
            if (prefs(c).getBoolean(key, false)) return
            prefs(c).edit().putBoolean(key, true).apply()
            val nm = c.getSystemService(NotificationManager::class.java)
            val ch = if (short) "missed" else "silent"
            if (!short) play(c.applicationContext)
            val type = if (short) RingtoneManager.TYPE_NOTIFICATION else RingtoneManager.TYPE_ALARM
            val channel = NotificationChannel(ch, if (short) "Пропущенные" else "Окончание", NotificationManager.IMPORTANCE_HIGH)
            val usage = if (short) AudioAttributes.USAGE_NOTIFICATION else AudioAttributes.USAGE_ALARM
            channel.setSound(if (short) RingtoneManager.getDefaultUri(type) else null, AudioAttributes.Builder().setUsage(usage).build())
            nm.createNotificationChannel(channel)
            nm.notify(t.getString("id").hashCode(), Notification.Builder(c, ch)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(t.getString("name")).setContentText("Таймер закончился")
                .setLargeIcon(android.graphics.BitmapFactory.decodeResource(c.resources, R.drawable.logo))
                .setAutoCancel(true).build())
        }
    }
}
