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
            if (i.getBooleanExtra("ready", false)) {
                EditorInfo info = getCurrentInputEditorInfo();
                if (getCurrentInputConnection() != null && info != null && info.packageName != null && info.packageName.equals(i.getStringExtra("editor"))) setResultData("ready");
                return;
            }
            String text = i.getStringExtra("text");
            long gap = i.getLongExtra("gap", 60);
            if (i.getBooleanExtra("paste", false)) { InputConnection to = getCurrentInputConnection(); if (to != null) to.commitText(text, 1); word = ""; return; }
            for (int n = 0; n < text.length(); n++) { char ch = text.charAt(n); main.postDelayed(() -> key(ch), gap * (n + 1)); }
            // Choosing a candidate is part of composing the word. Use the same
            // connection as the letters and leave the composing span in place.
            String candidate = i.getStringExtra("candidate");
            if (candidate != null) main.postDelayed(() -> {
                InputConnection to = getCurrentInputConnection();
                if (to != null) to.commitText(candidate, 1);
                word = "";
            }, gap * text.length() + 850);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        IntentFilter f = new IntentFilter("co.slashtype.test.TYPE");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(orders, f, Context.RECEIVER_EXPORTED); else registerReceiver(orders, f);
    }

    @Override public void onDestroy() { unregisterReceiver(orders); super.onDestroy(); }

    /** Where the keyboard believes the cursor is, as real keyboards keep it. */
    private int at = 0;

    private void key(char c) {
        InputConnection to = getCurrentInputConnection();
        if (to == null) return;
        if (Character.isLetterOrDigit(c)) { word += c; at++; to.setComposingText(word, 1); return; }
        if (!word.isEmpty()) { to.commitText(word, 1); word = ""; }
        at++;
        to.commitText(String.valueOf(c), 1);
    }

    /**
     * As Android's own keyboard does (isBelatedExpectedUpdate): news of its own typing that comes late is let pass; a
     * cursor somewhere else means someone else changed the text, and the unfinished word is finished as it is.
     */
    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        if (at == ns) return;
        if (at != os && ns == ne && (long) (ns - os) * (at - ns) >= 0) return;
        at = ns;
        if (word.isEmpty()) return;
        word = "";
        InputConnection to = getCurrentInputConnection();
        if (to != null) to.finishComposingText();
    }

    @Override public void onStartInput(EditorInfo info, boolean again) { super.onStartInput(info, again); word = ""; at = Math.max(0, info.initialSelEnd); }

    @Override public View onCreateInputView() {
        View v = new View(this) { @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (240 * getResources().getDisplayMetrics().density)); } };
        v.setBackgroundColor(Color.LTGRAY);
        return v;
    }
    @Override public boolean onEvaluateFullscreenMode() { return false; }
}
