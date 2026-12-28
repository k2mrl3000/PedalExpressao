package com.pedal.expressao;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.TextView;
import android.widget.Toast;

public class PedalService extends AccessibilityService {
    // Posicao do controle Shift, medida numa tela de 1080 x 2400
    private static final float X_ZERO = 540f / 1080f;
    private static final float X_MAX = 975f / 1080f;
    private static final float Y = 1226f / 2400f;

    private TextView bar;
    private boolean holding = false;   // modo segurar
    private boolean latched = false;   // modo liga/desliga

    @Override
    protected void onServiceConnected() {
        bar = new TextView(this);
        bar.setGravity(Gravity.CENTER);
        bar.setTextSize(24);
        bar.setTextColor(Color.WHITE);
        show(false);
        bar.setOnTouchListener((v, e) -> {
            int action = e.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) press();
            else if (action == MotionEvent.ACTION_UP) release(true);
            else if (action == MotionEvent.ACTION_CANCEL) release(false);
            return true;
        });

        Point size = screen();
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                (int) (size.x * 0.9f), (int) (size.y * 0.12f),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.y = (int) (size.y * 0.68f);
        ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(bar, p);
    }

    private Point screen() {
        Point size = new Point();
        ((WindowManager) getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealSize(size);
        return size;
    }

    private void show(boolean on) {
        bar.setText(on ? "+12" : "0");
        bar.setBackgroundColor(on ? 0xEEC62828 : 0xCC333333);
    }

    private void press() {
        AccessibilityNodeInfo slider = findSlider();
        if (slider != null && setSlider(slider, true)) {
            holding = true;
            show(true);
        }
    }

    private void release(boolean finished) {
        if (holding) {
            holding = false;
            AccessibilityNodeInfo slider = findSlider();
            if (slider != null) setSlider(slider, false);
            show(false);
        } else if (finished) {
            // Sem acesso direto ao controle: um toque liga, outro desliga.
            // O gesto so sai depois de soltar, senao o Android o cancela.
            if (!inBandLab()) {
                Toast.makeText(this, "Abra o BandLab no Pitch Shifter", Toast.LENGTH_SHORT).show();
                return;
            }
            latched = !latched;
            drag(latched ? X_ZERO : X_MAX, latched ? X_MAX : X_ZERO);
            show(latched);
        }
    }

    private boolean setSlider(AccessibilityNodeInfo node, boolean max) {
        AccessibilityNodeInfo.RangeInfo r = node.getRangeInfo();
        float value = max ? r.getMax() : (r.getMin() + r.getMax()) / 2f;
        Bundle args = new Bundle();
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value);
        return node.performAction(
                AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(), args);
    }

    private AccessibilityNodeInfo bandLabRoot() {
        for (AccessibilityWindowInfo w : getWindows()) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            AccessibilityNodeInfo root = w.getRoot();
            if (root != null && root.getPackageName() != null
                    && root.getPackageName().toString().contains("bandlab")) return root;
        }
        return null;
    }

    private boolean inBandLab() {
        return bandLabRoot() != null;
    }

    private AccessibilityNodeInfo findSlider() {
        AccessibilityNodeInfo root = bandLabRoot();
        return root == null ? null : search(root, (int) (screen().y * Y));
    }

    private AccessibilityNodeInfo search(AccessibilityNodeInfo node, int y) {
        Rect b = new Rect();
        node.getBoundsInScreen(b);
        int slack = screen().y / 60;
        if (node.getRangeInfo() != null && y >= b.top - slack && y <= b.bottom + slack) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = search(child, y);
            if (found != null) return found;
        }
        return null;
    }

    private void drag(float from, float to) {
        Point s = screen();
        Path path = new Path();
        path.moveTo(from * s.x, Y * s.y);
        path.lineTo(to * s.x, Y * s.y);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 80))
                .build(), null, null);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        if (bar != null) ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(bar);
        super.onDestroy();
    }
}
