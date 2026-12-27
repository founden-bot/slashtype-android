package co.slashtype.android;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import org.json.JSONTokener;

/** One field at a time, filling the screen, in an app that is not Slashtype. */
public class TestFields extends Activity {
    private View field;
    private final BroadcastReceiver orders = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if ("co.slashtype.test.SHOW_KEYBOARD".equals(i.getAction())) {
                if (field != null && field.hasWindowFocus()) {
                    field.requestFocus();
                    getSystemService(InputMethodManager.class).restartInput(field);
                    keyboard(field);
                }
                return;
            }
            if (field instanceof EditText) { setResultData(((EditText) field).getText().toString()); return; }
            PendingResult r = goAsync();
            ((WebView) field).evaluateJavascript("(function(){var f=document.getElementById('f');return f.value!==undefined?f.value:f.innerHTML})()", v -> {
                try { r.setResultData(String.valueOf(new JSONTokener(v).nextValue())); } catch (Exception e) { r.setResultData("?" + v); }
                r.finish();
            });
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        IntentFilter f = new IntentFilter("co.slashtype.test.READ");
        f.addAction("co.slashtype.test.SHOW_KEYBOARD");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(orders, f, Context.RECEIVER_EXPORTED); else registerReceiver(orders, f);
        show(getIntent());
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); show(i); }
    @Override protected void onDestroy() { unregisterReceiver(orders); super.onDestroy(); }

    private void show(Intent i) {
        String kind = i.getStringExtra("kind"), start = i.getStringExtra("start");
        if (start == null) start = "";
        if (kind.startsWith("web")) {
            WebView w = new WebView(this);
            w.getSettings().setJavaScriptEnabled(true);
            String box = "style='width:95%;height:200px;font-size:18px;border:1px solid'";
            String page = kind.equals("web-text") ? "<textarea id=f " + box + ">" + start + "</textarea>" : "<div id=f contenteditable " + box + ">" + start + "</div>";
            w.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView v, String u) {
                    v.requestFocus();
                    v.evaluateJavascript("var f=document.getElementById('f');f.focus();if(f.value!==undefined){f.selectionStart=f.value.length}else{var s=getSelection();s.selectAllChildren(f);s.collapseToEnd()}", r -> keyboard(v));
                }
            });
            field = w; setContentView(w);
            w.loadDataWithBaseURL("https://example.com/", "<!doctype html><meta name=viewport content='width=device-width'><body>" + page, "text/html", "utf-8", null);
        } else {
            EditText e = new EditText(this);
            e.setGravity(Gravity.TOP);
            e.setInputType(kind.equals("password") ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setPadding(40, 160, 40, 40);
            e.setText(start); e.setSelection(start.length());
            field = e; setContentView(e); e.requestFocus();
            e.postDelayed(() -> keyboard(e), 200);
        }
    }

    private void keyboard(View v) { getSystemService(InputMethodManager.class).showSoftInput(v, 0); }
}
