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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** The screens behind the store's pictures, in one language: `-e lang de`. Invented snippets only. */
@RunWith(AndroidJUnit4::class)
class Pictures {
    private val tests = InstrumentationRegistry.getInstrumentation()
    private val app: Context = tests.targetContext
    private val lang = InstrumentationRegistry.getArguments().getString("lang") ?: "en"
    private val library = Library.of(app)
    private val phone: UiDevice

    init {
        Configurator.getInstance().uiAutomationFlags = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        phone = UiDevice.getInstance(tests)
    }

    private fun shell(c: String) = ParcelFileDescriptor.AutoCloseInputStream(tests.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES).executeShellCommand(c)).use { it.readBytes().decodeToString() }
    private fun find(s: BySelector): UiObject2 = phone.wait(Until.findObject(s), 15000).also { assertNotNull("$s", it) }
    private fun shot(name: String) { Thread.sleep(1200); shell("screencap -p /sdcard/Download/$name.png") }
    private fun home() { app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); find(By.res("new")) }

    private val words = mapOf(
        "en" to listOf("Home address", "12 Harbour Street\nFlat 3\nBristol BS1 4QA", "Running late", "Running about 10 minutes late, sorry! See you soon.", "Order ready", "Hi {cursor},\nyour order of {date} is ready to pick up.", "Book a call", "Pick any time that suits you: calendar.example.com/anna", "Sign-off", "Kind regards,\nAnna Miller\nHarbour Bikes", "Payment details", "You can pay by transfer to Harbour Bikes. Please add your order number."),
        "de" to listOf("Adresse", "Hafenstraße 12\n3. Stock\n20359 Hamburg", "Bin spät dran", "Ich komme etwa 10 Minuten später, sorry! Bis gleich.", "Abholbereit", "Hallo {cursor},\ndeine Bestellung vom {date} ist abholbereit.", "Termin buchen", "Such dir hier einen Termin aus: calendar.example.com/anna", "Grußformel", "Viele Grüße\nAnna Müller\nHafenrad", "Zahlungsdaten", "Du kannst per Überweisung an Hafenrad zahlen. Bitte gib die Bestellnummer an."),
        "fr" to listOf("Adresse", "12 rue du Port\n3e étage\n44000 Nantes", "En retard", "J'aurai environ 10 minutes de retard, désolée ! À tout de suite.", "Commande prête", "Bonjour {cursor},\nvotre commande du {date} est prête.", "Prendre rendez-vous", "Choisissez l'heure qui vous convient : calendar.example.com/anna", "Formule de fin", "Cordialement,\nAnna Moreau\nVélos du Port", "Paiement", "Vous pouvez payer par virement à Vélos du Port. Indiquez votre numéro de commande."),
        "es" to listOf("Dirección", "Calle del Puerto 12\n3.º B\n46011 Valencia", "Llego tarde", "Llego unos 10 minutos tarde, ¡perdón! Nos vemos enseguida.", "Pedido listo", "Hola {cursor},\ntu pedido del {date} está listo para recoger.", "Reservar una llamada", "Elige la hora que te venga bien: calendar.example.com/ana", "Despedida", "Un saludo,\nAna Molina\nBicis del Puerto", "Datos de pago", "Puedes pagar por transferencia a Bicis del Puerto. Indica tu número de pedido."),
        "pt-BR" to listOf("Endereço", "Rua do Porto, 12\nApto 31\nSantos, SP", "Atrasada", "Vou chegar uns 10 minutos atrasada, desculpe! Até já.", "Pedido pronto", "Olá {cursor},\nseu pedido de {date} está pronto para retirar.", "Agendar uma conversa", "Escolha o melhor horário: calendar.example.com/ana", "Despedida", "Atenciosamente,\nAna Moreira\nBicicletas do Porto", "Pagamento", "Você pode pagar por Pix para Bicicletas do Porto. Informe o número do pedido."),
        "it" to listOf("Indirizzo", "Via del Porto 12\n3º piano\n16126 Genova", "In ritardo", "Arrivo con circa 10 minuti di ritardo, scusa! A tra poco.", "Ordine pronto", "Ciao {cursor},\nil tuo ordine del {date} è pronto per il ritiro.", "Prenota una chiamata", "Scegli l'orario che preferisci: calendar.example.com/anna", "Saluti", "Cordiali saluti,\nAnna Marino\nBici del Porto", "Pagamento", "Puoi pagare con bonifico a Bici del Porto. Indica il numero d'ordine."),
        "nl" to listOf("Adres", "Havenstraat 12\n3 hoog\n3024 EA Rotterdam", "Iets later", "Ik ben ongeveer 10 minuten later, sorry! Tot zo.", "Bestelling klaar", "Hoi {cursor},\nje bestelling van {date} ligt klaar.", "Afspraak maken", "Kies hier een tijd die je past: calendar.example.com/anna", "Afsluiting", "Groetjes,\nAnna Mulder\nHavenfietsen", "Betaalgegevens", "Je kunt betalen per overschrijving aan Havenfietsen. Zet je bestelnummer erbij."),
    )

    /** Keywords in the letters of the language's own keyboard, as the app's own words have them (tools/words). */
    private val keywords = (mapOf(
        "ru" to "/адрес /опоздаю /заказ /звонок /подпись /оплата",
        "uk" to "/адреса /запізнюсь /замовлення /дзвінок /підпис /оплата",
        "el" to "/διευ /αργω /ετοιμο /ραντ /υπογ /πληρ",
        "he" to "/כתובת /איחור /הזמנה /שיחה /חתימה /תשלום",
        "ar" to "/عنوان /تأخير /طلب /موعد /توقيع /دفع",
        "th" to "/ที่อยู่ /สาย /พร้อม /นัด /ลงชื่อ /จ่าย",
        "ko" to "/주소 /지각 /주문 /예약 /서명 /결제",
        "vi" to "/diachi /tre /donhang /henlich /kyten /thanhtoan",
        "ja" to "/住所 /遅れ /準備 /予約 /署名 /支払い",
        "zh-CN" to "/地址 /迟到 /取货 /预约 /签名 /付款",
        "zh-TW" to "/地址 /遲到 /取貨 /預約 /簽名 /付款",
    )[lang] ?: "/addr /late /ready /meet /sig /pay").split(' ')

    /** The language and its six snippets. The other languages' samples: app/src/androidTest/assets/samples.json, written by store/listing.py. */
    private fun shelve(): List<String> {
        shell("cmd locale set-app-locales ${app.packageName} --user 0 --locales $lang")
        val w = words[lang] ?: org.json.JSONObject(tests.context.assets.open("samples.json").use { it.readBytes().decodeToString() }).getJSONArray(lang).let { a -> List(a.length()) { a.getString(it) } }
        library.change { Library.Shelf(keywords.mapIndexed { i, k -> Snippet(k, w[2 * i + 1], w[2 * i]) }) }
        return w
    }

    /** The snippet keyboard, its first key just tapped. `Pictures#board` takes this one alone. */
    @Test fun board() {
        val w = shelve(); val mine = android.content.ComponentName(app, SnippetKeyboard::class.java).flattenToShortString()
        shell("ime enable $mine"); shell("ime set $mine")
        home(); find(By.res("board")).click(); find(By.res("field")).click(); Thread.sleep(2500)
        find(By.res(app.packageName, "snippet_keys")).children[0].click(); shot("board")
        assertEquals(w[1], find(By.res("field")).text)
        shell("ime disable $mine")
    }

    @Test fun take() {
        val w = shelve()
        home(); Thread.sleep(1500)
        find(By.res("turn_on")).click(); find(By.res("agree")); shot("ask"); phone.pressBack()
        shell("settings put secure enabled_accessibility_services ${app.packageName}/co.slashtype.android.TypeService"); shell("settings put secure accessibility_enabled 1")
        library.change { it.copy(agreed = true) }; Thread.sleep(3000)
        home(); find(By.res("try")); shot("home")
        find(By.text(w[4])).click(); find(By.res("keyword")); shot("editor")
        home(); app.startActivity(Intent(app, PickActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); find(By.clazz("android.widget.EditText")); Thread.sleep(1500); shot("pick"); phone.pressBack()
        val keyboard = GoogleKeyboard(phone)
        // A slow phone can miss a touch: what was typed is read back, and typed again when it is not the address. Where the
        // keyboard has other letters than its usual ones, the snippet comes from the bar the "/" brings.
        for (attempt in 1..4) {
            home(); find(By.res("try")).click(); find(By.res("field")).click(); Thread.sleep(3000)
            if (keyboard.has(lang)) keyboard.type(keywords[0], lang) else {
                if (lang == "ja") keyboard.slashOnTwelveKeys() else keyboard.type("/"); phone.wait(Until.findObject(By.descContains(w[0])), 5000)?.click()
            }
            Thread.sleep(1500)
            if (find(By.res("field")).text == w[1]) break
            android.util.Log.i("TYPED", "again, it was " + find(By.res("field")).text)
        }
        shot("typed")
        if (lang == "ja") keyboard.slashOnTwelveKeys(true) else keyboard.type("\n/"); shot("bar")
        assertEquals(w[1] + "\n/", find(By.res("field")).text)
        android.util.Log.i("TYPED", "Gboard, $lang -> " + find(By.res("field")).text.replace("\n", "\\n"))
    }
}

/** Google's own keyboard, typed on by touching its keys, on a screen of 1080 by 2400 (its usual layout). */
class GoogleKeyboard(private val phone: UiDevice) {
    private val rows = listOf(Triple("qwertyuiop", 59, 1712), Triple("asdfghjkl", 111, 1866), Triple("zxcvbnm", 219, 2022))
    private fun touch(x: Int, y: Int) { phone.click(x, y); Thread.sleep(260) }
    // The keys of keyboards that have their letters where the usual one has them: Greek, and the parts of a Korean syllable.
    private val greek = "ςερτυθιοπασδφγηξκλζχψωβνμ".zip("wertyuiopasdfghjklzxcvbnm").toMap()
    private val korean = mapOf('주' to "wn", '소' to "th")
    /** Each time the board goes one on: from kana to ABC, to numbers and back; the bar shows once ABC was there. */
    fun slashOnTwelveKeys(below: Boolean = false) {
        if (below) touch(951, 2179) else touch(111, 2179)
        repeat(4) { touch(360, 1724) }
    }
    fun has(lang: String) = lang !in listOf("ru", "uk", "he", "ar", "th", "ja", "zh-CN", "zh-TW")
    fun type(text: String, lang: String = "en") = text.flatMap { c ->
        (if (lang == "el") greek[c]?.toString() else if (lang == "ko") korean[c] else null)?.toList() ?: listOf(c)
    }.forEach { c ->
        val row = rows.firstOrNull { c.lowercaseChar() in it.first }
        when {
            row != null -> touch(row.second + row.first.indexOf(c.lowercaseChar()) * 107, row.third)
            c == ' ' -> touch(591, 2179)
            c == '\n' -> touch(994, 2179)
            c == '/' -> { touch(84, 2179); touch(1021, 1866); touch(84, 2179) }
        }
    }
}
