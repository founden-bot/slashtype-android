package co.slashtype.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

/** Types what a test sends it, letter by letter, the way real keyboards do: letters as an unfinished word, then the word. */
public class TestKeyboard extends InputMethodService {
    private final Handler main = new Handler(Looper.getMainLooper());
    private String word = "";
    private final BroadcastReceiver orders = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String text = i.getStringExtra("text");
            long gap = i.getLongExtra("gap", 60);
            if (i.getBooleanExtra("paste", false)) { InputConnection to = getCurrentInputConnection(); if (to != null) to.commitText(text, 1); return; }
            for (int n = 0; n < text.length(); n++) { char ch = text.charAt(n); main.postDelayed(() -> key(ch), gap * (n + 1)); }
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        IntentFilter f = new IntentFilter("co.slashtype.test.TYPE");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(orders, f, Context.RECEIVER_EXPORTED); else registerReceiver(orders, f);
    }

    @Override public void onDestroy() { unregisterReceiver(orders); super.onDestroy(); }

    private void key(char c) {
        InputConnection to = getCurrentInputConnection();
        if (to == null) return;
        if (Character.isLetterOrDigit(c)) { word += c; to.setComposingText(word, 1); return; }
        if (c == '\b') {
            if (!word.isEmpty()) { word = word.substring(0, word.length() - 1); to.setComposingText(word, 1); } else to.deleteSurroundingText(1, 0);
            return;
        }
        if (!word.isEmpty()) { to.commitText(word, 1); word = ""; }
        to.commitText(String.valueOf(c), 1);
    }

    /** As real keyboards do: when the field no longer holds the unfinished word, it is forgotten. */
    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        if (cs >= 0 || word.isEmpty()) return;
        InputConnection to = getCurrentInputConnection();
        CharSequence there = to == null ? null : to.getTextBeforeCursor(word.length(), 0);
        if (there == null || !word.contentEquals(there)) word = "";
    }

    @Override public void onStartInput(EditorInfo info, boolean again) { super.onStartInput(info, again); word = ""; }

    @Override public View onCreateInputView() {
        View v = new View(this) { @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (240 * getResources().getDisplayMetrics().density)); } };
        v.setBackgroundColor(Color.LTGRAY);
        return v;
    }
    @Override public boolean onEvaluateFullscreenMode() { return false; }
}
