package com.jaewoo.homegym;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.Window;

import androidx.activity.OnBackPressedCallback;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.getcapacitor.BridgeActivity;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

public class MainActivity extends BridgeActivity {

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(BarColorPlugin.class);
        registerPlugin(RestTimerNotifPlugin.class);
        super.onCreate(savedInstanceState);

        // 휴대폰 상단바(시계·배터리)와 하단바(제스처/버튼) 영역을 비워 두고
        // 그 사이에만 앱 화면을 그린다. 웹 화면이 시스템 바 밑으로 들어가 겹치지 않게 한다.
        View content = findViewById(android.R.id.content);
        content.setBackgroundColor(Color.parseColor("#080810"));
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(content);

        // 뒤로 가기: 운동 이미지 확대 창이 열려 있으면 그 창만 닫고, 아니면 원래 동작대로 처리한다.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                getBridge().getWebView().evaluateJavascript("!!(window.closeImageViewer && window.closeImageViewer())", closed -> {
                    if ("true".equals(closed)) return;
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                });
            }
        });
    }

    /** 앱 테마(라이트/다크)에 맞춰 시스템 바 배경색과 아이콘 색을 바꾼다. */
    @CapacitorPlugin(name = "BarColor")
    public static class BarColorPlugin extends Plugin {
        @PluginMethod
        public void set(PluginCall call) {
            final String color = call.getString("color", "#080810");
            final boolean lightBackground = Boolean.TRUE.equals(call.getBoolean("lightBackground", false));
            getActivity().runOnUiThread(() -> {
                try {
                    Window window = getActivity().getWindow();
                    View content = getActivity().findViewById(android.R.id.content);
                    content.setBackgroundColor(Color.parseColor(color));
                    WindowInsetsControllerCompat c = WindowCompat.getInsetsController(window, window.getDecorView());
                    // 밝은 배경이면 어두운 아이콘, 어두운 배경이면 밝은 아이콘
                    c.setAppearanceLightStatusBars(lightBackground);
                    c.setAppearanceLightNavigationBars(lightBackground);
                    call.resolve(new JSObject());
                } catch (Exception e) {
                    call.reject(e.getMessage());
                }
            });
        }
    }
}
