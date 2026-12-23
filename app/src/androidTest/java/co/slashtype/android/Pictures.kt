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
    private fun find(s: BySelector): UiObject2 = phone.wait(Until.findObject(s), 8000).also { assertNotNull("$s", it) }
    private fun shot(name: String) { Thread.sleep(1200); shell("screencap -p /sdcard/Download/$name.png") }
    private fun home() { app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); find(By.res("new")) }

    private val words = mapOf(
        "en" to listOf("Home address", "12 Harbour Street\nFlat 3\nBristol BS1 4QA", "Running late", "Running about 10 minutes late, sorry! See you soon.", "Thank you", "Thank you so much, I really appreciate it!", "Book a call", "Pick any time that suits you: calendar.example.com/anna", "Sign-off", "Kind regards,\nAnna Miller\nHarbour Bikes", "Payment details", "You can pay by transfer to Harbour Bikes. Please add your order number."),
        "de" to listOf("Adresse", "Hafenstraße 12\n3. Stock\n20359 Hamburg", "Bin spät dran", "Ich komme etwa 10 Minuten später, sorry! Bis gleich.", "Danke", "Vielen Dank, das hilft mir sehr!", "Termin buchen", "Such dir hier einen Termin aus: calendar.example.com/anna", "Grußformel", "Viele Grüße\nAnna Müller\nHafenrad", "Zahlungsdaten", "Du kannst per Überweisung an Hafenrad zahlen. Bitte gib die Bestellnummer an."),
        "fr" to listOf("Adresse", "12 rue du Port\n3e étage\n44000 Nantes", "En retard", "J'aurai environ 10 minutes de retard, désolée ! À tout de suite.", "Merci", "Merci beaucoup, ça m'aide vraiment !", "Prendre rendez-vous", "Choisissez l'heure qui vous convient : calendar.example.com/anna", "Formule de fin", "Cordialement,\nAnna Moreau\nVélos du Port", "Paiement", "Vous pouvez payer par virement à Vélos du Port. Indiquez votre numéro de commande."),
        "es" to listOf("Dirección", "Calle del Puerto 12\n3.º B\n46011 Valencia", "Llego tarde", "Llego unos 10 minutos tarde, ¡perdón! Nos vemos enseguida.", "Gracias", "¡Muchas gracias, de verdad te lo agradezco!", "Reservar una llamada", "Elige la hora que te venga bien: calendar.example.com/ana", "Despedida", "Un saludo,\nAna Molina\nBicis del Puerto", "Datos de pago", "Puedes pagar por transferencia a Bicis del Puerto. Indica tu número de pedido."),
        "pt-BR" to listOf("Endereço", "Rua do Porto, 12\nApto 31\nSantos, SP", "Atrasada", "Vou chegar uns 10 minutos atrasada, desculpe! Até já.", "Obrigada", "Muito obrigada, agradeço de verdade!", "Agendar uma conversa", "Escolha o melhor horário: calendar.example.com/ana", "Despedida", "Atenciosamente,\nAna Moreira\nBicicletas do Porto", "Pagamento", "Você pode pagar por Pix para Bicicletas do Porto. Informe o número do pedido."),
        "it" to listOf("Indirizzo", "Via del Porto 12\n3º piano\n16126 Genova", "In ritardo", "Arrivo con circa 10 minuti di ritardo, scusa! A tra poco.", "Grazie", "Grazie mille, lo apprezzo davvero!", "Prenota una chiamata", "Scegli l'orario che preferisci: calendar.example.com/anna", "Saluti", "Cordiali saluti,\nAnna Marino\nBici del Porto", "Pagamento", "Puoi pagare con bonifico a Bici del Porto. Indica il numero d'ordine."),
        "nl" to listOf("Adres", "Havenstraat 12\n3 hoog\n3024 EA Rotterdam", "Iets later", "Ik ben ongeveer 10 minuten later, sorry! Tot zo.", "Bedankt", "Heel erg bedankt, dat waardeer ik echt!", "Afspraak maken", "Kies hier een tijd die je past: calendar.example.com/anna", "Afsluiting", "Groetjes,\nAnna Mulder\nHavenfietsen", "Betaalgegevens", "Je kunt betalen per overschrijving aan Havenfietsen. Zet je bestelnummer erbij."),
    )

    @Test fun take() {
        shell("cmd locale set-app-locales ${app.packageName} --user 0 --locales $lang")
        val w = words.getValue(lang)
        library.change { Library.Shelf(listOf("/addr", "/late", "/thanks", "/meet", "/sig", "/pay").mapIndexed { i, k -> Snippet(k, w[2 * i + 1], w[2 * i]) }) }
        home(); Thread.sleep(1500)
        find(By.res("turn_on")).click(); shot("ask"); phone.pressBack()
        shell("settings put secure enabled_accessibility_services ${app.packageName}/co.slashtype.android.TypeService"); shell("settings put secure accessibility_enabled 1")
        library.change { it.copy(agreed = true) }; Thread.sleep(1500)
        home(); shot("home")
        find(By.text(w[8])).click(); find(By.res("keyword")); shot("editor")
        app.startActivity(Intent(app, PickActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)); shot("pick"); phone.pressBack()
        home(); find(By.res("try")).click(); find(By.res("field")).click(); Thread.sleep(2500)
        GoogleKeyboard(phone).type("/addr"); shot("typed")
        GoogleKeyboard(phone).type("\n/"); shot("bar")
        android.util.Log.i("TYPED", "Gboard, $lang -> " + find(By.res("field")).text.replace("\n", "\\n"))
    }
}

/** Google's own keyboard, typed on by touching its keys, on a screen of 1080 by 2400 (English, its usual layout). */
class GoogleKeyboard(private val phone: UiDevice) {
    private fun touch(x: Int, y: Int) { phone.click(x, y); Thread.sleep(130) }
    fun type(text: String) = text.forEach { c ->
        val row = listOf(Triple("qwertyuiop", 59, 1712), Triple("asdfghjkl", 111, 1866), Triple("zxcvbnm", 219, 2022)).firstOrNull { c.lowercaseChar() in it.first }
        when {
            row != null -> touch(row.second + row.first.indexOf(c.lowercaseChar()) * 107, row.third)
            c == ' ' -> touch(591, 2179)
            c == '\n' -> touch(994, 2179)
            c == '/' -> { touch(84, 2179); touch(1021, 1866); touch(84, 2179) }
        }
    }
}
