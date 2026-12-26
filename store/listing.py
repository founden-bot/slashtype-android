"""The Google Play page in every language, checked against Play's lengths: python3 store/listing.py writes listing.json."""
import json, pathlib
L = {
"en-US": ("Text Expander & Paste Keyboard", "Text shortcuts and canned replies: type /addr, Slashtype pastes the whole text.",
"""Stop typing the same things, and stop looking for them to copy. Save a text once, give it a keyword such as /addr, and type that keyword in any app: the whole text is pasted in its place at once.

COPY ONCE, PASTE ALWAYS
Copy a text, save it in Slashtype, and from then on its keyword pastes it. The clipboard forgets what you copied before. Slashtype keeps it until you delete it.

ON THE KEYBOARD YOU ALREADY USE
Slashtype works beside Gboard, SwiftKey, Samsung Keyboard or any other, so your autocorrect, languages and swipe typing stay as they are.

A KEYBOARD WITH YOUR TEXTS
Each text is a key: one tap types it. No Accessibility permission needed, and one key brings your own keyboard back.

FOR EVERYTHING YOU TYPE TWICE
Your address. Payment details. A booking link. Quick replies to the questions you get every day. Canned messages, templates, a sign-off of three lines. Save it once, with every line in its place.

FORGOT THE KEYWORD? TYPE /
The snippets that fit appear in a small bar above your keyboard. One tap pastes the text.

YOU KNOW IT FROM ELSEWHERE
Text shortcuts, text replacement, auto text, snippets: it is all the same idea. On your phone it works in every app, with texts as long as you need.

MORE THAN PLAIN TEXT
{date} and {time} become today's date and the time. {cursor} is where you go on typing. {clipboard} puts in what you copied.

HOW IT TYPES: THE ACCESSIBILITY PERMISSION
Android lets an app change text in another app only through its AccessibilityService API. Slashtype asks you before it uses it. It reads the text of the field you are typing in, on your phone, only to see when you typed one of your keywords, and puts your text in its place. What you type is never saved, sent or shared, and password fields are never read.

You can also use Slashtype without that permission: select a word in an app and choose Slashtype in the menu, or add its tile to your Quick Settings.

FREE, OR UNLIMITED FOR ONE PAYMENT
10 snippets are free for as long as you like. One payment removes the limit. It is not a subscription. There are no ads and you need no account.

DO YOU USE SLASHTYPE ON A MAC OR A WINDOWS PC?
Connect your library in the settings and the same snippets work on your phone. This is optional.

Questions? hello@slashtype.co"""),
"de-DE": ("Textbausteine & Copy Paste", "Autotext für jede App: /addr tippen, und Slashtype fügt den ganzen Text ein.",
"""Tippe nicht immer dasselbe. Speichere einen Text einmal, gib ihm ein Kürzel wie /addr und tippe das Kürzel in einer beliebigen App: Sofort steht der ganze Text da.

EINMAL KOPIEREN, IMMER WIEDER EINFÜGEN
Kopiere einen Text, speichere ihn in Slashtype, und ab dann fügt sein Kürzel ihn ein. Die Zwischenablage vergisst, was du vorher kopiert hast. Slashtype behält es, bis du es löschst.

MIT DER TASTATUR, DIE DU SCHON NUTZT
Slashtype arbeitet neben Gboard, SwiftKey, der Samsung-Tastatur oder jeder anderen. Autokorrektur, Sprachen und Wischen bleiben, wie sie sind.

EINE TASTATUR MIT DEINEN TEXTEN
Jeder Text ist eine Taste: einmal tippen, und er steht da. Ganz ohne Bedienungshilfen, und eine Taste holt deine eigene Tastatur zurück.

FÜR ALLES, WAS DU ZWEIMAL TIPPST
Deine Adresse. Zahlungsdaten. Ein Buchungslink. Die Antwort, die du zehnmal am Tag schickst. Ein Gruß in drei Zeilen. Einmal speichern, jede Zeile an ihrem Platz.

KÜRZEL VERGESSEN? TIPPE /
Die passenden Textbausteine erscheinen in einer kleinen Leiste über der Tastatur. Einmal antippen, fertig.

MEHR ALS NUR TEXT
{date} und {time} werden zu Datum und Uhrzeit. Bei {cursor} schreibst du weiter. {clipboard} setzt ein, was du kopiert hast.

SO TIPPT ES: DIE BEDIENUNGSHILFEN
Android erlaubt einer App nur über die AccessibilityService API, Text in einer anderen App zu ändern. Slashtype fragt dich, bevor es sie nutzt. Es liest auf deinem Handy den Text des Feldes, in das du tippst, nur um zu sehen, wann du eines deiner Kürzel getippt hast, und setzt deinen Text an dessen Stelle. Was du tippst, wird nie gespeichert, gesendet oder geteilt, und Passwortfelder werden nie gelesen.

Es geht auch ohne diese Berechtigung: Markiere in einer App ein Wort und wähle Slashtype im Menü, oder lege die Kachel in deine Schnelleinstellungen.

GRATIS, ODER UNBEGRENZT FÜR EINE ZAHLUNG
10 Texte sind gratis, so lange du willst. Eine einmalige Zahlung hebt die Grenze auf. Kein Abo, keine Werbung, kein Konto nötig.

NUTZT DU SLASHTYPE AUF EINEM MAC ODER WINDOWS-PC?
Verbinde deine Sammlung in den Einstellungen, und dieselben Texte funktionieren auf dem Handy. Das ist freiwillig.

Fragen? hello@slashtype.co"""),
"fr-FR": ("Copier Coller Texte Enregistré", "Raccourcis de texte : tapez /addr et Slashtype colle votre texte en entier.",
"""Ne tapez plus toujours la même chose. Enregistrez un texte une fois, donnez-lui un mot-clé comme /addr, et tapez ce mot-clé dans n'importe quelle app : le texte entier apparaît aussitôt.

COPIER UNE FOIS, COLLER TOUJOURS
Copiez un texte, enregistrez-le dans Slashtype, et son mot-clé suffit ensuite pour le coller. Le presse-papiers oublie ce que vous aviez copié avant. Slashtype le garde jusqu'à ce que vous le supprimiez.

SUR LE CLAVIER QUE VOUS UTILISEZ DÉJÀ
Slashtype fonctionne à côté de Gboard, SwiftKey, du clavier Samsung ou d'un autre. Correction automatique, langues et saisie glissée restent telles quelles.

UN CLAVIER AVEC VOS TEXTES
Chaque texte est une touche : un appui l'écrit. Sans l'autorisation d'accessibilité, et une touche ramène votre propre clavier.

POUR TOUT CE QUE VOUS TAPEZ DEUX FOIS
Votre adresse. Vos coordonnées de paiement. Un lien de réservation. La réponse envoyée dix fois par jour. Une formule de fin sur trois lignes. Enregistrez une fois, chaque ligne à sa place.

MOT-CLÉ OUBLIÉ ? TAPEZ /
Les textes qui conviennent apparaissent dans une petite barre au-dessus du clavier. Touchez-en un, il est écrit.

PLUS QUE DU TEXTE
{date} et {time} deviennent la date et l'heure. {cursor} est l'endroit où vous continuez. {clipboard} insère ce que vous avez copié.

COMMENT ÇA TAPE : L'AUTORISATION D'ACCESSIBILITÉ
Android ne permet à une app de modifier du texte dans une autre que par son API AccessibilityService. Slashtype vous demande votre accord avant de l'utiliser. Il lit, sur votre téléphone, le texte du champ où vous écrivez, seulement pour voir quand vous avez tapé un de vos mots-clés, et met votre texte à sa place. Ce que vous tapez n'est jamais enregistré, envoyé ni partagé, et les champs de mot de passe ne sont jamais lus.

Vous pouvez aussi vous passer de cette autorisation : sélectionnez un mot dans une app et choisissez Slashtype dans le menu, ou ajoutez sa tuile aux réglages rapides.

GRATUIT, OU ILLIMITÉ EN UN SEUL PAIEMENT
10 textes sont gratuits aussi longtemps que vous voulez. Un seul paiement supprime la limite. Pas d'abonnement, pas de publicité, pas de compte nécessaire.

VOUS UTILISEZ SLASHTYPE SUR UN MAC OU UN PC WINDOWS ?
Connectez votre bibliothèque dans les réglages, et les mêmes textes marchent sur votre téléphone. C'est facultatif.

Une question ? hello@slashtype.co"""),
"es-ES": ("Copiar y Pegar Textos: Atajos", "Respuestas rápidas y plantillas: escribe /addr y Slashtype pega el texto entero.",
"""Deja de escribir siempre lo mismo. Guarda un texto una vez, dale una palabra clave como /addr y escríbela en cualquier app: al momento se convierte en el texto entero.

COPIAR UNA VEZ, PEGAR SIEMPRE
Copia un texto, guárdalo en Slashtype y desde entonces su palabra clave lo pega. El portapapeles olvida lo que copiaste antes. Slashtype lo guarda hasta que lo borres.

CON EL TECLADO QUE YA USAS
Slashtype funciona junto a Gboard, SwiftKey, el teclado de Samsung o cualquier otro. La autocorrección, los idiomas y la escritura deslizando siguen igual.

UN TECLADO CON TUS TEXTOS
Cada texto es una tecla: un toque lo escribe. No necesita el permiso de accesibilidad, y una tecla te devuelve tu teclado.

PARA TODO LO QUE ESCRIBES DOS VECES
Tu dirección. Los datos de pago. Un enlace para reservar. La respuesta que envías diez veces al día. Una despedida de tres líneas. Guárdalo una vez, con cada línea en su sitio.

¿OLVIDASTE LA PALABRA CLAVE? ESCRIBE /
Los textos que encajan aparecen en una barra pequeña sobre el teclado. Toca uno y ya está.

MÁS QUE TEXTO
{date} y {time} se convierten en la fecha y la hora. {cursor} es donde sigues escribiendo. {clipboard} pone lo que has copiado.

CÓMO ESCRIBE: EL PERMISO DE ACCESIBILIDAD
Android solo permite que una app cambie texto en otra mediante su API AccessibilityService. Slashtype te pregunta antes de usarla. Lee, en tu teléfono, el texto del campo donde escribes, solo para ver cuándo has escrito una de tus palabras clave, y pone tu texto en su lugar. Lo que escribes nunca se guarda, envía ni comparte, y los campos de contraseña nunca se leen.

También puedes usarlo sin ese permiso: selecciona una palabra en una app y elige Slashtype en el menú, o añade su botón a los ajustes rápidos.

GRATIS, O ILIMITADO CON UN SOLO PAGO
10 textos son gratis todo el tiempo que quieras. Un solo pago quita el límite. No es una suscripción, no hay anuncios y no necesitas cuenta.

¿USAS SLASHTYPE EN UN MAC O EN UN PC CON WINDOWS?
Conecta tu biblioteca en los ajustes y los mismos textos funcionan en el teléfono. Es opcional.

¿Preguntas? hello@slashtype.co"""),
"pt-BR": ("Copiar e Colar Texto: Atalhos", "Mensagens prontas e respostas rápidas: digite /addr e o Slashtype cola o texto.",
"""Pare de digitar sempre a mesma coisa. Salve um texto uma vez, dê a ele uma palavra-chave como /addr e digite-a em qualquer app: na hora ela vira o texto inteiro.

COPIAR UMA VEZ, COLAR SEMPRE
Copie um texto, salve no Slashtype e, a partir daí, a palavra-chave cola tudo. A área de transferência esquece o que você copiou antes. O Slashtype guarda até você apagar.

NO TECLADO QUE VOCÊ JÁ USA
O Slashtype funciona ao lado do Gboard, SwiftKey, teclado Samsung ou qualquer outro. Correção automática, idiomas e digitação deslizando continuam iguais.

UM TECLADO COM SEUS TEXTOS
Cada texto é uma tecla: um toque escreve tudo. Não precisa da permissão de acessibilidade, e uma tecla traz seu teclado de volta.

PARA TUDO O QUE VOCÊ DIGITA DUAS VEZES
Seu endereço. Dados de pagamento, a chave Pix. Um link de agendamento. A resposta que você envia dez vezes por dia. Uma despedida de três linhas. Salve uma vez, com cada linha no lugar.

ESQUECEU A PALAVRA-CHAVE? DIGITE /
Os textos que combinam aparecem em uma pequena barra acima do teclado. Toque em um e pronto.

MAIS DO QUE TEXTO
{date} e {time} viram a data e a hora. {cursor} é onde você continua digitando. {clipboard} insere o que você copiou.

COMO ELE DIGITA: A PERMISSÃO DE ACESSIBILIDADE
O Android só permite que um app altere texto em outro por meio da API AccessibilityService. O Slashtype pergunta antes de usá-la. Ele lê, no seu celular, o texto do campo em que você digita, apenas para ver quando você digitou uma das suas palavras-chave, e coloca o seu texto no lugar. O que você digita nunca é salvo, enviado ou compartilhado, e campos de senha nunca são lidos.

Você também pode usar sem essa permissão: selecione uma palavra em um app e escolha Slashtype no menu, ou adicione o bloco às configurações rápidas.

GRÁTIS, OU ILIMITADO COM UM SÓ PAGAMENTO
10 textos são grátis pelo tempo que você quiser. Um único pagamento remove o limite. Não é assinatura, não há anúncios e você não precisa de conta.

VOCÊ USA O SLASHTYPE EM UM MAC OU PC COM WINDOWS?
Conecte sua biblioteca nas configurações e os mesmos textos funcionam no celular. É opcional.

Dúvidas? hello@slashtype.co"""),
"it-IT": ("Copia e Incolla Testo Rapido", "Risposte rapide e testi pronti: scrivi /addr e Slashtype incolla tutto il testo.",
"""Smetti di scrivere sempre le stesse cose. Salva un testo una volta, dagli una parola chiave come /addr e scrivila in qualsiasi app: diventa subito il testo intero.

COPIA UNA VOLTA, INCOLLA SEMPRE
Copia un testo, salvalo in Slashtype e da quel momento la sua parola chiave lo incolla. Gli appunti dimenticano ciò che avevi copiato prima. Slashtype lo conserva finché non lo elimini.

CON LA TASTIERA CHE GIÀ USI
Slashtype funziona accanto a Gboard, SwiftKey, alla tastiera Samsung o a qualsiasi altra. Correzione automatica, lingue e scrittura a scorrimento restano come sono.

UNA TASTIERA CON I TUOI TESTI
Ogni testo è un tasto: un tocco lo scrive. Non serve il permesso di accessibilità, e un tasto riporta la tua tastiera.

PER TUTTO CIÒ CHE SCRIVI DUE VOLTE
Il tuo indirizzo. I dati per il pagamento, l'IBAN. Un link per prenotare. La risposta che mandi dieci volte al giorno. Una firma di tre righe. Salvalo una volta, con ogni riga al suo posto.

PAROLA CHIAVE DIMENTICATA? SCRIVI /
I testi adatti appaiono in una piccola barra sopra la tastiera. Toccane uno ed è fatto.

PIÙ DEL SEMPLICE TESTO
{date} e {time} diventano la data e l'ora. {cursor} è il punto in cui continui a scrivere. {clipboard} inserisce ciò che hai copiato.

COME SCRIVE: IL PERMESSO DI ACCESSIBILITÀ
Android permette a un'app di cambiare il testo in un'altra solo tramite la sua API AccessibilityService. Slashtype te lo chiede prima di usarla. Legge, sul tuo telefono, il testo del campo in cui scrivi, solo per vedere quando hai scritto una delle tue parole chiave, e mette il tuo testo al suo posto. Ciò che scrivi non viene mai salvato, inviato o condiviso, e i campi password non vengono mai letti.

Puoi usarlo anche senza quel permesso: seleziona una parola in un'app e scegli Slashtype nel menu, o aggiungi il suo riquadro alle impostazioni rapide.

GRATIS, O ILLIMITATO CON UN SOLO PAGAMENTO
10 testi sono gratuiti per tutto il tempo che vuoi. Un solo pagamento toglie il limite. Non è un abbonamento, non c'è pubblicità e non serve un account.

USI SLASHTYPE SU UN MAC O UN PC WINDOWS?
Collega la tua raccolta nelle impostazioni e gli stessi testi funzionano sul telefono. È facoltativo.

Domande? hello@slashtype.co"""),
"nl-NL": ("Copy Paste Keyboard, Sneltekst", "Vaste teksten en snelle antwoorden: typ /addr en Slashtype plakt de hele tekst.",
"""Typ niet steeds hetzelfde. Bewaar een tekst één keer, geef hem een korte sneltekst zoals /addr en typ die in een willekeurige app: meteen staat je hele tekst er.

EÉN KEER KOPIËREN, ALTIJD PLAKKEN
Kopieer een tekst, bewaar hem in Slashtype en vanaf dan plakt zijn trefwoord hem. Het klembord vergeet wat je eerder kopieerde. Slashtype bewaart het tot je het verwijdert.

MET HET TOETSENBORD DAT JE AL GEBRUIKT
Slashtype werkt naast Gboard, SwiftKey, het Samsung-toetsenbord of elk ander. Autocorrectie, talen en vegend typen blijven zoals ze zijn.

EEN TOETSENBORD MET JE TEKSTEN
Elke tekst is een toets: één tik typt hem. Zonder toegankelijkheidsrecht, en met één toets heb je je eigen toetsenbord terug.

VOOR ALLES WAT JE TWEE KEER TYPT
Je adres. Je rekeningnummer. Een link om een afspraak te maken. Het antwoord dat je tien keer per dag stuurt. Een groet van drie regels. Bewaar het één keer, met elke regel op zijn plek.

SNELTEKST VERGETEN? TYP /
De teksten die passen staan in een kleine balk boven je toetsenbord. Tik er een aan en hij staat er.

MEER DAN GEWONE TEKST
{date} en {time} worden de datum en de tijd. Bij {cursor} typ je verder. {clipboard} zet neer wat je hebt gekopieerd.

ZO TYPT HET: TOESTEMMING VOOR TOEGANKELIJKHEID
Android laat een app alleen via de AccessibilityService API tekst in een andere app veranderen. Slashtype vraagt het je voordat het die gebruikt. Het leest op je telefoon de tekst in het veld waarin je typt, alleen om te zien wanneer je een van je snelteksten typt, en zet daar je tekst neer. Wat je typt wordt nooit bewaard, verstuurd of gedeeld, en wachtwoordvelden worden nooit gelezen.

Het kan ook zonder die toestemming: selecteer een woord in een app en kies Slashtype in het menu, of zet de tegel in je snelle instellingen.

GRATIS, OF ONBEPERKT VOOR ÉÉN BETALING
10 teksten zijn gratis, zolang je wilt. Met één betaling verdwijnt de limiet. Geen abonnement, geen reclame, geen account nodig.

GEBRUIK JE SLASHTYPE OP EEN MAC OF WINDOWS-PC?
Koppel je bibliotheek in de instellingen en dezelfde teksten werken op je telefoon. Dat hoeft niet.

Vragen? hello@slashtype.co"""),
}
# English in seven countries says the same under three names, each a search people type (26 Dec 2026): which brings more
# people is read per country in the Console.
NAMED = {"en-GB": "Auto Paste Keyboard & Snippets", "en-CA": "Auto Paste Keyboard & Snippets", "en-AU": "Auto Paste Keyboard & Snippets", "en-IN": "Copy Paste Keyboard & Snippets", "en-SG": "Copy Paste Keyboard & Snippets", "en-ZA": "Copy Paste Keyboard & Snippets"}
SAME = {"en-GB": "en-US", "en-CA": "en-US", "en-AU": "en-US", "en-IN": "en-US", "en-SG": "en-US", "en-ZA": "en-US", "es-419": "es-ES", "es-US": "es-ES", "fr-CA": "fr-FR"}
PRODUCT = {"en-US": ("Unlimited snippets", "No limit on snippets, paid once"), "de-DE": ("Unbegrenzt viele Texte", "Keine Grenze für Texte, einmal bezahlt"), "fr-FR": ("Textes illimités", "Aucune limite de textes, un seul paiement"),
 "es-ES": ("Textos ilimitados", "Sin límite de textos, un solo pago"), "pt-BR": ("Textos ilimitados", "Sem limite de textos, um só pagamento"), "it-IT": ("Testi illimitati", "Nessun limite ai testi, un solo pagamento"), "nl-NL": ("Onbeperkt teksten", "Geen limiet op teksten, één keer betalen")}
NEWS = {
 "en-US": "New in 1.2: ready-made wishes for New Year. When the time comes they are on the first screen: add six with one tap, then send each by typing its keyword.\nA keyboard with your texts. Each text is a key: one tap types it. No Accessibility permission needed, and one key brings your own keyboard back.",
 "de-DE": "Neu in 1.2: fertige Neujahrsgrüße. Zur passenden Zeit stehen sie auf dem ersten Bildschirm: sechs mit einem Tipp hinzufügen, dann jeden mit seinem Kürzel verschicken.\nEine Tastatur mit deinen Texten. Jeder Text ist eine Taste: einmal tippen, und er steht da. Ganz ohne Bedienungshilfen, und eine Taste holt deine eigene Tastatur zurück.",
 "fr-FR": "Nouveau en 1.2 : des vœux prêts à envoyer pour le Nouvel An. Le moment venu, ils sont sur le premier écran : ajoutez-en six d'un geste, puis tapez le mot-clé de chacun.\nUn clavier avec vos textes. Chaque texte est une touche : un appui l'écrit. Sans l'autorisation d'accessibilité, et une touche ramène votre propre clavier.",
 "es-ES": "Nuevo en 1.2: felicitaciones listas para Año Nuevo. Cuando llega el momento están en la primera pantalla: añade seis con un toque y envía cada una con su palabra clave.\nUn teclado con tus textos. Cada texto es una tecla: un toque lo escribe. No necesita el permiso de accesibilidad, y una tecla te devuelve tu teclado.",
 "pt-BR": "Novo na 1.2: mensagens prontas de Ano Novo. Na época certa, elas aparecem na primeira tela: adicione seis com um toque e envie cada uma digitando sua palavra-chave.\nUm teclado com seus textos. Cada texto é uma tecla: um toque escreve tudo. Não precisa da permissão de acessibilidade, e uma tecla traz seu teclado de volta.",
 "it-IT": "Novità in 1.2: auguri già pronti per Capodanno. Al momento giusto sono nella prima schermata: aggiungine sei con un tocco e invia ognuno con la sua parola chiave.\nUna tastiera con i tuoi testi. Ogni testo è un tasto: un tocco lo scrive. Non serve il permesso di accessibilità, e un tasto riporta la tua tastiera.",
 "nl-NL": "Nieuw in 1.2: kant-en-klare nieuwjaarswensen. Op het juiste moment staan ze op het eerste scherm: voeg er zes toe met één tik en verstuur ze met hun trefwoord.\nEen toetsenbord met je teksten. Elke tekst is een toets: één tik typt hem. Zonder toegankelijkheidsrecht, en met één toets heb je je eigen toetsenbord terug.",
}
CAPTIONED = list(L)
# Every other language is a file of its own, store/words/<Play's code>.json, with what the store's pictures say beside it.
for f in sorted(pathlib.Path(__file__).with_name("words").glob("*.json")):
    if f.stem in L: continue
    w = json.loads(f.read_text()); assert "\u2014" not in f.read_text(), f
    L[f.stem] = (w["title"], w["shortDescription"], w["fullDescription"]); PRODUCT[f.stem] = (w["product"]["title"], w["product"]["description"]); NEWS[f.stem] = w["releaseNotes"]
    assert len(w["pictures"]["captions"]) == 6 and len(w["pictures"]["samples"]) == 12, f
assets = pathlib.Path(__file__).parent.parent / "app/src/androidTest/assets"; assets.mkdir(exist_ok=True)
APP = {"no-NO": "nb", "iw-IL": "he", "pt-PT": "pt-PT", "zh-CN": "zh-CN", "zh-TW": "zh-TW"}  # Play's code of a language, where it is not the app's code and a country
SAMPLES = {APP.get(l, l.split("-")[0]): json.loads((pathlib.Path(__file__).with_name("words") / f"{l}.json").read_text())["pictures"]["samples"] for l in L if l not in CAPTIONED}
(assets / "samples.json").write_text(json.dumps(SAMPLES, ensure_ascii=False, indent=1) + "\n")
out = {}
for lang, src in {**{k: k for k in L}, **SAME}.items():
    t, s, f = L[src]; t = NAMED.get(lang, t)
    assert len(t) <= 30 and len(s) <= 80 and len(f) <= 4000, (lang, len(t), len(s), len(f))
    assert len(PRODUCT[src][0]) <= 55 and len(PRODUCT[src][1]) <= 80
    out[lang] = {"title": t, "shortDescription": s, "fullDescription": f, "releaseNotes": NEWS[src], "product": {"title": PRODUCT[src][0], "description": PRODUCT[src][1]}}
pathlib.Path(__file__).with_name("listing.json").write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n")
for k, v in out.items(): print(k, len(v["title"]), len(v["shortDescription"]), len(v["fullDescription"]))
