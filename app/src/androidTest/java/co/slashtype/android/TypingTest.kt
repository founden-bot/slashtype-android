package co.slashtype.android

import android.app.Activity
import android.app.UiAutomation
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private var first = true

/** The service as Android runs it, a keyboard that types like a real one, and the fields of another app. */
@RunWith(AndroidJUnit4::class)
class TypingTest {
    private val tests = InstrumentationRegistry.getInstrumentation()
    private val app: Context = tests.targetContext
    private val phone: UiDevice
    private val library = Library.of(app)
    private val address = "12 Harbour Street\nFlat 3\nBristol BS1 4QA"

    init {
        Configurator.getInstance().uiAutomationFlags = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        phone = UiDevice.getInstance(tests)
    }

    private fun shell(c: String) = ParcelFileDescriptor.AutoCloseInputStream(tests.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES).executeShellCommand(c)).use { it.readBytes().decodeToString() }

    @Before fun ready() {
        library.change {
            Library.Shelf(listOf(
                Snippet("/addr", address, "Home address"), Snippet("/late", "Running about 10 minutes late, sorry!", "Running late"),
                Snippet("/mo", "Monday to Friday", "Opening hours"), Snippet("/monitor", "The screen on the left", "Monitor"),
                Snippet("/dear", "Dear {cursor},\nThank you for your order.", "Dear"), Snippet("/quote", "You wrote: {clipboard} (end)", "Quote"),
                Snippet("/住所", "東京都港区1-2-3", "住所"), Snippet("/地址", "海棠路12號", "地址"), Snippet("/адрес", "ул. Садовая, 12", "Адрес"), Snippet("/عنوان", "شارع الياسمين 12", "عنوان"),
                Snippet("/emoji", "Great 🎉 \"news\" & <b>more</b>", "News"),
            ), agreed = true, unlimited = true)
        }
        if (TypeService.running == null) {
            shell("settings put secure enabled_accessibility_services ${app.packageName}/co.slashtype.android.TypeService")
            shell("settings put secure accessibility_enabled 1")
        }
        val board = "${tests.context.packageName}/co.slashtype.android.TestKeyboard"
        if (shell("settings get secure default_input_method").trim() != board) {
            shell("ime enable $board"); shell("ime set $board")
        }
        wait("the service") { TypeService.running != null }
        assertTrue(TypeService.isOn(app))
    }

    private fun wait(what: String, ms: Long = 10_000, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (!ok()) { assertTrue("waited for $what", System.currentTimeMillis() < end); Thread.sleep(50) }
    }

    private fun field(kind: String, start: String = "") {
        app.startActivity(Intent().setClassName(tests.context.packageName, "co.slashtype.android.TestFields").putExtra("kind", kind).putExtra("start", start).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        // The window can appear while a fresh WebView is still attaching. A visible
        // keyboard alone doesn't mean Android has an accessible editor yet.
        Thread.sleep(if (first) 3000 else 500); first = false
        val editor = By.clazz("android.widget.EditText").pkg(tests.context.packageName).focused(true)
        assertTrue("Android exposes the focused $kind editor", phone.wait(Until.hasObject(editor), 12000))
        Thread.sleep(800)
    }

    private fun send(text: String, gap: Long, paste: Boolean = false, editor: String = tests.context.packageName, candidate: String? = null) {
        var tries = 0
        wait("the keyboard to connect to the test field", 20_000) {
            if (++tries % 25 == 0 && editor == tests.context.packageName) {
                app.sendBroadcast(Intent("co.slashtype.test.SHOW_KEYBOARD").setPackage(editor))
            }
            val done = CountDownLatch(1)
            var attached = false
            app.sendOrderedBroadcast(Intent("co.slashtype.test.TYPE").setPackage(tests.context.packageName).putExtra("ready", true).putExtra("editor", editor), null, object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) { attached = resultData == "ready"; done.countDown() }
            }, null, Activity.RESULT_OK, null, null)
            done.await(2, TimeUnit.SECONDS) && attached
        }
        app.sendBroadcast(Intent("co.slashtype.test.TYPE").setPackage(tests.context.packageName).putExtra("text", text).putExtra("gap", gap).putExtra("paste", paste).putExtra("candidate", candidate))
        Thread.sleep(gap * text.length + 900 + if (candidate != null) 850 else 0)
    }

    private fun read(): String {
        val done = CountDownLatch(1); var out = ""
        app.sendOrderedBroadcast(Intent("co.slashtype.test.READ").setPackage(tests.context.packageName), null, object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { out = resultData ?: "(nothing)"; done.countDown() }
        }, null, Activity.RESULT_OK, null, null)
        assertTrue(done.await(40, TimeUnit.SECONDS))
        return out
    }

    private fun types(kind: String, typed: String, becomes: String, gap: Long = PACE, start: String = "") {
        field(kind, start); send(typed, gap)
        // A slow phone can still be on its way: it gets some more time.
        var got = read()
        for (more in 1..10) { if (got == becomes) break; Thread.sleep(300); got = read() }
        Log.i("TYPED", "$kind, $gap ms a key: ${typed.replace("\n", "\\n")} -> ${got.replace("\n", "\\n")}")
        assertEquals("$kind at $gap ms", becomes, got)
    }

    @Test fun plainField() = types("plain", "Come to /addr please", "Come to $address please")
    @Test fun plainFieldFast() = types("plain", "Come to /addr please", "Come to $address please", FAST)
    @Test fun plainTwice() = types("plain", "/late /late ok", "Running about 10 minutes late, sorry! Running about 10 minutes late, sorry! ok")
    @Test fun oneThatStartsALonger() = types("plain", "/mo /monitor.", "Monday to Friday The screen on the left.")
    @Test fun cursor() = types("plain", "/dearAnna", "Dear Anna,\nThank you for your order.")
    @Test fun signs() = types("plain", "x /emoji y", "x Great 🎉 \"news\" & <b>more</b> y")
    @Test fun insideText() = types("plain", "/late", "Hi there, Running about 10 minutes late, sorry!", start = "Hi there, ")
    @Test fun ownLetters() = types("plain", "Вот /адрес спасибо", "Вот ул. Садовая, 12 спасибо")
    @Test fun ownLettersRightToLeft() = types("plain", "هذا /عنوان شكرا", "هذا شارع الياسمين 12 شكرا")
    /** A Chinese keyboard writes the characters chosen at once, a Japanese one puts them in the place of the kana typed. */
    @Test fun chosenCharacters() = chosen("好 /", "地址", "好 海棠路12號")
    @Test fun convertedKana() = chosen("はい /じゅうしょ", "住所", "はい 東京都港区1-2-3")
    @Test fun wideSlash() = chosen("はい ／じゅうしょ", "住所", "はい 東京都港区1-2-3")
    private fun chosen(typed: String, choice: String, becomes: String) {
        field("plain"); send(typed, PACE, candidate = choice)
        var got = read()
        for (more in 1..10) { if (got == becomes) break; Thread.sleep(300); got = read() }
        assertEquals(becomes, got)
    }
    @Test fun notInAPath() = types("plain", "see src/late ok", "see src/late ok")
    @Test fun notAPassword() = types("password", "/late", "/late")
    @Test fun webTextBox() = types("web-text", "Come to /addr please", "Come to $address please")
    @Test fun webTextBoxFast() = types("web-text", "ok /late thanks", "ok Running about 10 minutes late, sorry! thanks", FAST)

    @Test fun webFormattedTextKeepsItsFormat() = formatted(2 * PACE)
    @Test fun webFormattedTextFast() = formatted(FAST)
    @Test fun webFormattedTextNoSuffix() = formatted(PACE, "<i>One</i> <b>two</b> three,", "")
    private fun formatted(pace: Long, greeting: String = "<b>Hello</b> Anna,", suffix: String = " bye") {
        // A newly attached WebView needs a new input connection. Do not reuse the previous editor.
        field("web-rich", "$greeting&nbsp;"); send("/late$suffix", pace)
        val becomes = "$greeting Running about 10 minutes late, sorry!$suffix"
        var got = read().replace("&nbsp;", " ")
        for (more in 1..10) { if (got == becomes) break; Thread.sleep(300); got = read().replace("&nbsp;", " ") }
        Log.i("TYPED", "web-rich -> $got")
        assertEquals(becomes, got)
    }

    @Test fun privateClipboardPreview() {
        val clip = snippetClip("Private reply")
        assertTrue(clip.description.extras!!.getBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE))
        assertEquals("Private reply", clip.getItemAt(0).text)
    }

    @Test fun clipboard() {
        tests.runOnMainSync { app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("x", "see you at 5")) }
        types("plain", "/quote", "You wrote: see you at 5 (end)")
    }

    @Test fun aPastedKeywordStays() { field("plain"); send("Type /late", 0, paste = true); assertEquals("Type /late", read()) }

    @Test fun withoutTheAgreementNothingHappens() {
        library.change { it.copy(agreed = false) }
        types("plain", "a /late b", "a /late b")
    }

    @Test fun theBarAboveTheKeyboard() {
        field("plain"); send("Hi /", PACE)
        val chip = phone.wait(Until.findObject(By.descContains("Home address")), 4000)
        assertNotNull("the bar shows the snippets", chip)
        chip.click(); Thread.sleep(900)
        assertEquals("Hi $address", read())
        send(" ok", PACE)
        assertEquals("Hi $address ok", read())
        assertTrue("the bar is gone", phone.findObject(By.descContains("Running late")) == null)
    }

    /** The keyboard whose keys are the snippets, with the typing service not allowed to do anything: its texts, its other keys, the way back. */
    @Test fun theSnippetKeyboard() {
        val mine = android.content.ComponentName(app, SnippetKeyboard::class.java).flattenToShortString()
        library.change { l -> l.copy(agreed = false, snippets = l.snippets.map { if (it.keyword == "/late") it.copy(folder = "Work") else it }) }
        tests.runOnMainSync { app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("x", "see you at 5")) }
        // Change the keyboard away from the editor, then focus a new input.
        // On Android 11 changing it during a window transition leaves it invisible.
        phone.pressHome()
        phone.waitForIdle()
        shell("ime enable $mine"); shell("ime set $mine")
        wait("the snippet keyboard to be selected") { shell("settings get secure default_input_method").trim() == mine }
        // The Android 13 copy preview can cover the bottom row.
        phone.wait(Until.gone(By.res("com.android.systemui", "clipboard_overlay")), 7000)
        try {
            field("plain", "Hi, ")
            fun tap(s: androidx.test.uiautomator.BySelector) { val key = phone.wait(Until.findObject(s), 6000); assertNotNull("$s", key); key.click(); Thread.sleep(700) }
            fun id(n: String) = By.res(app.packageName, n)
            tap(By.desc("Insert Home address")); assertEquals("Hi, $address", read())
            tap(By.text("Space")); tap(id("key_erase")); tap(id("key_erase")); assertEquals("Hi, ${address.dropLast(1)}", read())
            tap(By.text("Work")); assertTrue("only this folder", phone.findObject(By.desc("Insert Home address")) == null)
            tap(By.desc("Insert Running late")); assertEquals("Hi, ${address.dropLast(1)}Running about 10 minutes late, sorry!", read())
            field("plain", "x "); tap(By.text("All")); tap(By.desc("Insert Dear")); tap(By.text("Space"))
            assertEquals("the cursor stands where the snippet says", "x Dear  ,\nThank you for your order.", read())
            field("web-text", "x "); tap(By.desc("Insert Dear")); tap(By.text("Space")); assertEquals("x Dear  ,\nThank you for your order.", read())
            field("plain", ""); tap(By.desc("Insert Quote")); tap(id("key_return")); assertEquals("You wrote: see you at 5 (end)\n", read())
            field("web-text"); tap(By.desc("Insert Home address")); assertEquals(address, read())
            tap(id("key_own")); Thread.sleep(1500)
            val now = shell("settings get secure default_input_method").trim(); val picker = phone.findObject(By.textContains("TestKeyboard")) != null || phone.findObject(By.pkg("android")) != null
            Log.i("TYPED", "own keyboard -> $now, picker $picker")
            assertTrue("back at another keyboard, or asked which", now != mine || picker)
        } finally { shell("input keyevent BACK"); shell("ime disable $mine") }
    }

    @Test fun ourOwnTryField() {
        app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        phone.wait(Until.findObject(By.res("try")), 8000)!!.click()
        assertNotNull(phone.wait(Until.findObject(By.res("field")), 4000)); Thread.sleep(1200)
        send("ok /late bye", PACE, editor = app.packageName)
        // The emulator's first screens can stand still for ten seconds; what was typed meanwhile then comes in one go.
        val becomes = "ok Running about 10 minutes late, sorry! bye"
        for (more in 1..20) { if (phone.findObject(By.res("field"))?.text == becomes) break; Thread.sleep(300) }
        assertEquals(becomes, phone.findObject(By.res("field")).text)
    }

    @Test fun aNewSnippetWorksAtOnce() {
        app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        phone.wait(Until.findObject(By.res("new")), 8000)!!.click()
        phone.wait(Until.findObject(By.res("keyword")), 4000)!!.text = "/wifi"
        phone.findObject(By.res("text")).text = "Network: Harbour, password on the fridge"
        phone.findObject(By.res("save")).click(); Thread.sleep(800)
        types("plain", "/wifi!", "Network: Harbour, password on the fridge!")
    }
}

/**
 * Milliseconds a key. On a phone people type about 36 words a minute on average (330 ms a key), fast ones 80 (150 ms). A
 * runner's Android is several times slower than a phone, so what comes out right here has room to spare there.
 */
private const val PACE = 150L
private const val FAST = 100L
