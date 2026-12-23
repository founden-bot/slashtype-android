package co.slashtype.android

import android.app.UiAutomation
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Not a check but a person's first minutes, at a person's pace, filmed and photographed by the workflow: the film shows
 * Google Play how the app asks for and uses Accessibility, the pictures are for the store page. Invented snippets only.
 */
@RunWith(AndroidJUnit4::class)
class Walk {
    private val tests = InstrumentationRegistry.getInstrumentation()
    private val app: Context = tests.targetContext
    private val library = Library.of(app)
    private val phone: UiDevice
    private val automation get() = tests.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)

    init {
        Configurator.getInstance().uiAutomationFlags = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        phone = UiDevice.getInstance(tests)
    }

    private fun shell(c: String) = ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(c)).use { it.readBytes().decodeToString() }
    private fun find(s: BySelector, ms: Long = 8000): UiObject2 = phone.wait(Until.findObject(s), ms).also { assertNotNull("$s", it) }
    private fun shot(name: String) { Thread.sleep(500); shell("screencap -p /sdcard/Download/$name.png") }
    private fun pause(ms: Long = 1600) = Thread.sleep(ms)

    /** Types on whatever keyboard is on the screen: its own keys where it shows them to us, else as key presses. */
    private fun type(text: String) = text.forEach { c ->
        val key = if (c == ' ') "Space" else c.toString()
        val on = phone.findObject(By.pkg("com.google.android.inputmethod.latin").desc(key))
        if (on != null) on.click() else shell("input text ${if (c == ' ') "%s" else "'$c'"}")
        Thread.sleep(110)
    }

    private fun home() { app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); find(By.res("new")) }

    @Test fun film() {
        library.change {
            Library.Shelf(listOf(
                Snippet("/addr", "12 Harbour Street\nFlat 3\nBristol BS1 4QA", "Home address"),
                Snippet("/late", "Running about 10 minutes late, sorry! See you soon.", "Running late"),
                Snippet("/thanks", "Thank you so much, I really appreciate it!", "Thank you"),
                Snippet("/meet", "Pick any time that suits you: calendar.example.com/anna", "Book a call"),
                Snippet("/sig", "Kind regards,\nAnna Miller\nHarbour Bikes", "Sign-off"),
                Snippet("/pay", "You can pay by transfer to Harbour Bikes. Please add your order number.", "Payment details"),
            ))
        }
        home(); pause(2500); shot("1-first")
        // Not now: the app goes on without the permission, and asks again only when the person taps the card.
        find(By.res("turn_on")).click(); pause(4500); shot("2-ask")
        phone.swipe(540, 1900, 540, 1100, 40); pause()
        find(By.res("not_now")).click(); pause(2500)
        // Asked again: this time the person agrees, and Android's own settings follow.
        find(By.res("turn_on")).click(); pause(3500)
        find(By.res("agree")).click(); pause(3000); shot("3-settings")
        val line = phone.findObject(By.text("Slashtype")) ?: run { phone.swipe(540, 1900, 540, 700, 30); find(By.text("Slashtype")) }
        line.click(); pause(2500); shot("4-service")
        val switch = phone.findObject(By.textContains("Use Slashtype")) ?: phone.findObject(By.clazz("android.widget.Switch"))
        switch?.click(); pause(2500); shot("5-android-asks")
        (phone.findObject(By.text("Allow")) ?: phone.findObject(By.textContains("Allow")))?.click(); pause(2500)
        phone.wait(Until.findObject(By.textContains("Not now")), 500)
        shell("input keyevent BACK"); pause(1200)
        if (phone.findObject(By.res("field")) == null) { shell("input keyevent BACK"); pause(1200) }
        val field = find(By.res("field")); field.click(); pause(1500)
        type("Hi! /late"); pause(2500); shot("6-typed")
        type(" /"); pause(1500); shot("7-bar")
        find(By.descContains("Home address")).click(); pause(3000); shot("8-address")
    }

    /** The same in another app: the phone's own contact form, a note field any phone has. */
    @Test fun inContacts() {
        app.startActivity(Intent(Intent.ACTION_INSERT).setType("vnd.android.cursor.dir/contact").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); pause(4000); shot("9-contacts")
    }

    @Test fun pictures() {
        shell("settings put secure enabled_accessibility_services ${app.packageName}/co.slashtype.android.TypeService"); shell("settings put secure accessibility_enabled 1")
        library.change { it.copy(agreed = true) }
        home(); pause(); shot("p1-home")
        find(By.text("Home address")).click(); pause(); shot("p2-editor"); phone.pressBack(); pause(500); if (phone.findObject(By.res("new")) == null) phone.pressBack()
        find(By.res("settings")).click(); pause(); shot("p3-settings")
        phone.findObject(By.res("connect"))?.click(); pause(4000); shot("p4-code"); phone.pressBack(); pause(500)
        app.startActivity(Intent(app, PickActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); pause(2000); shot("p5-tile"); phone.pressBack()
        shell("cmd uimode night yes"); home(); pause(2000); shot("p6-dark"); shell("cmd uimode night no")
    }
}
