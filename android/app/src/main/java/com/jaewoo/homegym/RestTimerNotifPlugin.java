package com.jaewoo.homegym;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * 휴식 중 상단바에 남은 시간을 계속 보여주는 알림.
 * 안드로이드가 직접 초를 세므로(카운트다운 크로노미터) 앱을 내리거나 화면이 꺼져도 정확하다.
 * 소리·진동은 없고, 휴식이 끝나면 자동으로 사라진다(종료 알림은 LocalNotifications가 따로 울림).
 */
@CapacitorPlugin(name = "RestTimerNotif")
public class RestTimerNotifPlugin extends Plugin {
    private static final String CHANNEL_ID = "rest-countdown";
    private static final int NOTIF_ID = 6001;

    private void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "휴식 남은 시간", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("휴식 중 남은 시간을 상단바에 표시합니다 (소리·진동 없음)");
                ch.setShowBadge(false);
                ch.enableVibration(false);
                ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            }
        }
    }

    @PluginMethod
    public void show(PluginCall call) {
        Context ctx = getContext();
        // JS의 Date.now() 값은 13자리 정수라 Long으로 들어온다 (getDouble은 Long이면 null을 돌려줌)
        long endTime = call.getData().optLong("endTime", 0L);
        if (endTime <= 0) { call.reject("endTime required"); return; }
        long left = endTime - System.currentTimeMillis();
        if (left <= 0) { hideNow(); call.resolve(new JSObject()); return; }
        try {
            if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                call.reject("notifications disabled");
                return;
            }
            ensureChannel(ctx);
            Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
            PendingIntent pi = null;
            if (launch != null) {
                launch.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                pi = PendingIntent.getActivity(ctx, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }
            NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle(call.getString("title", "⏱ 휴식 중"))
                .setContentText(call.getString("body", ""))
                .setWhen(endTime)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setTimeoutAfter(left + 500);
            if (pi != null) b.setContentIntent(pi);
            NotificationManagerCompat.from(ctx).notify(NOTIF_ID, b.build());
            call.resolve(new JSObject());
        } catch (SecurityException e) {
            call.reject("permission: " + e.getMessage());
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void hide(PluginCall call) {
        hideNow();
        call.resolve(new JSObject());
    }

    private void hideNow() {
        try { NotificationManagerCompat.from(getContext()).cancel(NOTIF_ID); } catch (Exception ignored) {}
    }
}
