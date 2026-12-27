package co.slashtype.android

import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val light = lightColorScheme(
    primary = Color(0xFFC22F17), onPrimary = Color.White, primaryContainer = Color(0xFFFBEBE8), onPrimaryContainer = Color(0xFF7A1D0E),
    secondaryContainer = Color(0xFFF4F4F5), onSecondaryContainer = Color(0xFF18181B),
    background = Color.White, onBackground = Color(0xFF18181B), surface = Color.White, onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF4F4F5), onSurfaceVariant = Color(0xFF52525B), outline = Color(0xFFA1A1AA), outlineVariant = Color(0xFFE4E4E7),
    surfaceContainer = Color(0xFFF8F8F9), surfaceContainerLow = Color.White, surfaceContainerHigh = Color(0xFFF4F4F5), surfaceContainerHighest = Color(0xFFF4F4F5),
)
private val dark = darkColorScheme(
    primary = Color(0xFFFF8A73), onPrimary = Color(0xFF4A1006), primaryContainer = Color(0xFF3A1D18), onPrimaryContainer = Color(0xFFFFD9D1),
    secondaryContainer = Color(0xFF27272A), onSecondaryContainer = Color(0xFFF4F4F5),
    background = Color(0xFF131315), onBackground = Color(0xFFF4F4F5), surface = Color(0xFF131315), onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF232326), onSurfaceVariant = Color(0xFFB4B4BC), outline = Color(0xFF71717A), outlineVariant = Color(0xFF34343A),
    surfaceContainer = Color(0xFF1B1B1E), surfaceContainerLow = Color(0xFF1B1B1E), surfaceContainerHigh = Color(0xFF232326), surfaceContainerHighest = Color(0xFF2A2A2E),
)

@Composable
fun SlashtypeTheme(content: @Composable () -> Unit) = MaterialTheme(if (isSystemInDarkTheme()) dark else light, content = content)

private const val HOME = "home"; private const val SETUP = "setup"; private const val TRY = "try"
private const val EDIT = "edit"; private const val SETTINGS = "settings"; private const val PAY = "pay"
private const val ANSWERS = "answers"; private const val WISHES = "wishes"

@Composable
fun App(activity: MainActivity) {
    val library = remember { Library.of(activity) }
    val cloud = remember { Cloud.of(activity) }
    val shop = remember { Shop.of(activity) }
    val pack = remember { ReadyAnswers.load(activity) }
    val occasion = remember { Occasion.load(activity) }
    val scope = rememberCoroutineScope()
    var trail by rememberSaveable { mutableStateOf(listOf(HOME)) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    fun go(to: String) { trail = trail + to }
    fun back() { trail = if (trail.size > 1) trail.dropLast(1) else listOf(HOME) }
    val shelf = library.shelf
    fun edit(s: Snippet?, text: String = "") { if (s == null && shelf.full) go(PAY) else { editing = s?.id; draft = text; go(EDIT) } }
    fun saveCopied() {
        val clip = activity.getSystemService(ClipboardManager::class.java)
        val copied = runCatching { clip.primaryClip?.getItemAt(0)?.coerceToText(activity)?.toString() }.getOrNull()?.trim().orEmpty()
        if (copied.isEmpty()) Toast.makeText(activity, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
        else edit(null, copied)
    }

    LaunchedEffect(Unit) { if (!Shop.ON_SITE) cloud.read(); activity.askToRate() }
    LaunchedEffect(activity.shared) { activity.shared?.let { activity.shared = null; trail = listOf(HOME); edit(null, it) } }
    val on = activity.typingOn && shelf.agreed
    // Back from Android's settings with the switch on: straight to trying it.
    LaunchedEffect(on) { if (on && trail.last() == SETUP) trail = trail.dropLast(1) + TRY }
    TypeService.practice = trail.last() == TRY
    BackHandler(trail.size > 1) { back() }

    Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }, color = MaterialTheme.colorScheme.background) {
        when (trail.last()) {
            HOME -> Home(library, activity.typingOn, pack, occasion?.takeIf { it.key != shelf.wishesAdded }?.pack, onWishes = { go(WISHES) }, onSetup = { go(SETUP) }, onTry = { go(TRY) }, onEdit = { edit(it) }, onSaveCopied = ::saveCopied, onAnswers = { go(ANSWERS) }, onSettings = { go(SETTINGS) }, onPay = { go(PAY) }, board = { BoardPanel(activity) { go(TRY) } })
            SETUP -> Setup(shelf.agreed, onAgree = { library.change { it.copy(agreed = true) }; activity.openAccessibilitySettings() }, onPrivacy = { activity.web("${Cloud.SITE}/legal/privacy") }, onBack = ::back)
            TRY -> TryIt(shelf, ::back)
            EDIT -> Editor(library, shelf.snippets.firstOrNull { it.id == editing }, draft, onBack = ::back, onSave = { s, isNew ->
                library.put(s); back()
                if (isNew && cloud.connected) scope.launch { cloud.add(s) }
            }, onDelete = { library.delete(it); back() })
            ANSWERS -> if (pack != null) AnswersScreen(pack, shelf, onBack = ::back, onPay = { go(PAY) }, onAdd = { chosen ->
                library.addAnswers(chosen); back()
                if (cloud.connected) scope.launch { chosen.forEach { cloud.add(it) } }
            }) else back()
            WISHES -> if (occasion != null) AnswersScreen(occasion.pack, shelf, onBack = ::back, onPay = { go(PAY) }, onAdd = { chosen ->
                library.addAnswers(chosen, occasion.key); back()
                if (cloud.connected) scope.launch { chosen.forEach { cloud.add(it) } }
            }) else back()
            SETTINGS -> SettingsScreen(activity, library, cloud, shop, onSetup = { go(SETUP) }, onTry = { go(TRY) }, onPay = { go(PAY) }, onBack = ::back)
            PAY -> Paywall(activity, cloud, shelf, shop, onBuy = { shop.buy(activity) }, onTerms = { activity.web("${Cloud.SITE}/legal/terms") }, onBack = ::back)
        }
    }
}

/* Parts every screen shares */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, fab: @Composable () -> Unit = {}, content: @Composable (PaddingValues) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { if (onBack != null) IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) } },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, scrolledContainerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = fab, containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets.safeDrawing, content = content,
    )
}

@Composable
private fun Content(p: PaddingValues, space: Int = 16, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(p).padding(horizontal = 20.dp, vertical = 8.dp).widthIn(max = 640.dp), Arrangement.spacedBy(space.dp), content = content)

@Composable
private fun Panel(modifier: Modifier = Modifier, strong: Boolean = false, content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier.fillMaxWidth(), RoundedCornerShape(20.dp),
    color = if (strong) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
    border = if (strong) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
) { Column(Modifier.padding(18.dp), Arrangement.spacedBy(10.dp), content = content) }

@Composable
private fun Big(text: String, onClick: () -> Unit, tag: String = "", enabled: Boolean = true) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag), enabled, RoundedCornerShape(16.dp)) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }

@Composable
private fun Key(text: String) = Text(
    text, Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 8.dp, vertical = 3.dp),
    color = MaterialTheme.colorScheme.onPrimaryContainer, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = asTyped(),
)

/** A keyword reads the way it is typed, also between Arabic or Hebrew words: "/addr", never "addr/". */
@Composable
private fun asTyped() = LocalTextStyle.current.copy(textDirection = TextDirection.Content)

@Composable
private fun Soft(text: String) = Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Head(text: String) = Text(text, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)

@Composable
private fun SnippetRow(s: Snippet, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(5.dp),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Key(s.keyword)
        Text(s.title, Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    Text(s.preview, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

/** The keyboard whose keys are the snippets: switched on in Android's list, then chosen, then tried. */
@Composable
private fun BoardPanel(activity: MainActivity, onTry: () -> Unit) = Panel {
    Head(stringResource(R.string.board_title))
    Soft(stringResource(if (activity.boardOn && !activity.boardChosen) R.string.board_ready else R.string.board_text))
    OutlinedButton(
        { if (!activity.boardOn) activity.openKeyboardSettings() else { onTry(); if (!activity.boardChosen) activity.chooseKeyboard() } },
        Modifier.fillMaxWidth().testTag("board"), shape = RoundedCornerShape(14.dp),
    ) { Text(stringResource(if (!activity.boardOn) R.string.board_on else if (!activity.boardChosen) R.string.board_choose else R.string.try_it)) }
}

/* Screens */

@Composable
private fun FolderRow(folders: List<String>, active: String, onSelect: (String) -> Unit) {
    if (folders.isEmpty()) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        FilterChip(active.isEmpty(), { onSelect("") }, { Text(stringResource(R.string.folder_all)) })
        folders.forEach { f -> FilterChip(active == f, { onSelect(if (active == f) "" else f) }, { Text(f) }) }
    }
}

@Composable
private fun Home(
    library: Library,
    serviceOn: Boolean,
    pack: ReadyPack?,
    wishes: ReadyPack?,
    onWishes: () -> Unit,
    onSetup: () -> Unit,
    onTry: () -> Unit,
    onEdit: (Snippet?) -> Unit,
    onSaveCopied: () -> Unit,
    onAnswers: () -> Unit,
    onSettings: () -> Unit,
    onPay: () -> Unit,
    board: @Composable () -> Unit,
) {
    val shelf = library.shelf
    var query by rememberSaveable { mutableStateOf("") }
    var folder by rememberSaveable { mutableStateOf("") }
    val activeFolder = if (folder in shelf.folders) folder else ""
    fun keep(s: Snippet) = s.matches(query) && (activeFolder.isEmpty() || s.folder == activeFolder)
    val mine = shelf.snippets.filter(::keep)
    val synced = shelf.synced.filter { s -> keep(s) && shelf.snippets.none { it.keyword == s.keyword } }
    Page(stringResource(R.string.app_name), null, actions = {
        IconButton(onSettings, Modifier.testTag("settings")) { Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings)) }
    }, fab = {
        ExtendedFloatingActionButton({ onEdit(null) }, Modifier.testTag("new"), containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) { Text(stringResource(R.string.new_snippet), fontWeight = FontWeight.SemiBold) }
    }) { p ->
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), contentPadding = PaddingValues(top = p.calculateTopPadding(), bottom = p.calculateBottomPadding() + 96.dp)) {
            item(key = "status") {
                Column(Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                    if (!shelf.agreed || !serviceOn) Panel(strong = true) {
                        Head(stringResource(if (shelf.agreed) R.string.off_title else R.string.turn_on_title))
                        Text(stringResource(if (shelf.agreed) R.string.off_text else R.string.turn_on_text), style = MaterialTheme.typography.bodyMedium)
                        Big(stringResource(R.string.turn_on), onSetup, "turn_on")
                    } else Panel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Head(stringResource(R.string.on_title)); Soft(stringResource(R.string.on_text)) }
                            TextButton(onTry, Modifier.testTag("try")) { Text(stringResource(R.string.try_it)) }
                        }
                    }
                    // Someone who keeps the typing service off has this way; who has it on finds the keyboard in the settings.
                    if (!shelf.agreed || !serviceOn) board()
                    if (library.saveFailed) Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                    if (shelf.all.size > 6) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("search"), placeholder = { Text(stringResource(R.string.search)) }, singleLine = true, shape = RoundedCornerShape(16.dp))
                    FolderRow(shelf.folders, activeFolder) { folder = it }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Head(stringResource(R.string.your_snippets))
                        if (!shelf.unlimited) Text(
                            stringResource(R.string.count_free, shelf.snippets.size, Library.FREE),
                            Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onPay).padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    OutlinedButton(onSaveCopied, Modifier.fillMaxWidth().testTag("save_copied"), shape = RoundedCornerShape(14.dp)) {
                        Text(stringResource(R.string.save_copied))
                    }
                }
            }
            // At its time of year, above the list: the day itself will not wait.
            if (wishes != null && query.isBlank() && activeFolder.isEmpty()) item(key = "wishes") {
                Panel(Modifier.padding(horizontal = 8.dp).padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onWishes).testTag("wishes")) {
                    Head(wishes.title)
                    Soft(wishes.row)
                }
            }
            items(mine, key = { it.id }) { s -> SnippetRow(s) { onEdit(s) }; HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant) }
            if (mine.isEmpty() && synced.isEmpty()) item(key = "none") { Centered { Soft(stringResource(if (query.isBlank()) R.string.none_yet else R.string.none_found)) } }
            if (!shelf.answersAdded && pack != null && query.isBlank() && activeFolder.isEmpty()) {
                item(key = "ready_answers") {
                    Panel(Modifier.padding(horizontal = 8.dp, vertical = 12.dp).clip(RoundedCornerShape(20.dp)).clickable(onClick = onAnswers).testTag("ready_answers")) {
                        Head(pack.title)
                        Soft(pack.row)
                    }
                }
            }
            if (synced.isNotEmpty()) {
                item(key = "library") { Column(Modifier.padding(horizontal = 8.dp, vertical = 14.dp)) { Head(stringResource(R.string.from_library)); Soft(stringResource(R.string.from_library_text)) } }
                items(synced, key = { "s" + it.id }) { s -> SnippetRow(s) { }; HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant) }
            }
        }
    }
}

@Composable
private fun AnswersScreen(
    pack: ReadyPack,
    shelf: Library.Shelf,
    onBack: () -> Unit,
    onPay: () -> Unit,
    onAdd: (List<Snippet>) -> Unit,
) {
    val existing = remember(shelf.snippets) { shelf.snippets.mapTo(HashSet()) { it.keyword } }
    val available = remember(pack, existing) { pack.answers.filter { it.keyword !in existing } }
    val limit = ReadyAnswers.maxSelectable(shelf.unlimited, shelf.snippets.size, available.size)
    var selected by rememberSaveable(pack.title, shelf.unlimited, shelf.snippets.size) {
        mutableStateOf(available.take(limit).map { it.keyword }.toSet())
    }
    fun toggle(keyword: String) {
        if (keyword in selected) selected = selected - keyword
        else if (shelf.unlimited || selected.size < limit) selected = selected + keyword
        else onPay()
    }
    Page(pack.title, onBack) { p ->
        Column(Modifier.fillMaxSize().padding(p)) {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "lead") { Soft(pack.lead) }
                items(available, key = { it.keyword }) { item ->
                    val checked = item.keyword in selected
                    Surface(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { toggle(item.keyword) },
                        RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(Modifier.padding(14.dp), Arrangement.spacedBy(12.dp), Alignment.Top) {
                            Checkbox(checked, { toggle(item.keyword) })
                            Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Key(item.keyword)
                                }
                                Soft(ReadyAnswers.cleanPreview(item.text))
                            }
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Big(pack.add, {
                    val chosen = available.filter { it.keyword in selected }.map { Snippet(it.keyword, it.text, it.name, folder = pack.folder) }
                    if (chosen.isNotEmpty()) onAdd(chosen)
                }, tag = "add_answers", enabled = selected.isNotEmpty())
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() }

/** What the typing service reads and does with it, said before Android's switch, with a clear yes or no. */
@Composable
private fun Setup(agreed: Boolean, onAgree: () -> Unit, onPrivacy: () -> Unit, onBack: () -> Unit) = Page(stringResource(R.string.turn_on), onBack) { p ->
    Content(p) {
        Text(stringResource(R.string.ask_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(stringResource(R.string.ask_text))
        Panel {
            listOf(R.string.ask_reads_title to R.string.ask_reads, R.string.ask_does_title to R.string.ask_does, R.string.ask_keeps_title to R.string.ask_keeps).forEach { (a, b) -> Head(stringResource(a)); Soft(stringResource(b)) }
        }
        if (agreed) Panel { Head(stringResource(R.string.steps_title)); Soft(stringResource(R.string.steps)) }
        Big(stringResource(if (agreed) R.string.open_settings else R.string.agree), onAgree, "agree")
        TextButton(onBack, Modifier.fillMaxWidth().testTag("not_now")) { Text(stringResource(R.string.not_now)) }
        Soft(stringResource(R.string.ask_without))
        TextButton(onPrivacy) { Text(stringResource(R.string.privacy)) }
    }
}

@Composable
private fun TryIt(shelf: Library.Shelf, onBack: () -> Unit) = Page(stringResource(R.string.try_it), onBack) { p ->
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Content(p) {
        val address = setOf("/addr", stringResource(R.string.keyword_addr)); val late = setOf("/late", stringResource(R.string.keyword_late))
        val s = shelf.all.firstOrNull { it.keyword in address } ?: shelf.all.firstOrNull { it.keyword in late } ?: shelf.all.firstOrNull()
        Text(stringResource(if (s?.keyword in address) R.string.try_address else R.string.try_message), Modifier.clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp))
        if (s != null) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Soft(stringResource(R.string.try_type)); Key(s.keyword) }
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp).focusRequester(focus).testTag("field"), textStyle = asTyped(), shape = RoundedCornerShape(20.dp), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
        Soft(stringResource(R.string.try_more))
    }
}

@Composable
private fun Editor(library: Library, old: Snippet?, draft: String, onBack: () -> Unit, onSave: (Snippet, Boolean) -> Unit, onDelete: (Snippet) -> Unit) {
    var keyword by rememberSaveable { mutableStateOf(old?.keyword ?: "/") }
    var name by rememberSaveable { mutableStateOf(old?.name ?: "") }
    var folder by rememberSaveable { mutableStateOf(old?.folder ?: "") }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(old?.text ?: draft)) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val problem = Snippet.problem(keyword.trim(), text.text, library.shelf.snippets.filter { it.id != old?.id })
    fun save() { tried = true; if (problem == null) onSave(Snippet(keyword.trim(), text.text, name.trim(), old?.id ?: java.util.UUID.randomUUID().toString(), folder.trim()), old == null) }
    Page(stringResource(if (old == null) R.string.new_snippet else R.string.snippet), onBack, actions = {
        TextButton(::save, Modifier.testTag("save")) { Text(stringResource(R.string.save), fontWeight = FontWeight.SemiBold) }
    }) { p ->
        Content(p, 14) {
            val wrong = problem.takeIf { tried || keyword.length > 2 && it != Snippet.Problem.NO_TEXT }
            OutlinedTextField(
                keyword, { keyword = it }, Modifier.fillMaxWidth().testTag("keyword"), textStyle = asTyped(), label = { Text(stringResource(R.string.keyword)) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                isError = wrong != null && wrong != Snippet.Problem.NO_TEXT, keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false),
                supportingText = { Text(stringResource(when (wrong) {
                    Snippet.Problem.SPACE -> R.string.bad_space; Snippet.Problem.LONG -> R.string.bad_long; Snippet.Problem.TAKEN -> R.string.bad_taken
                    Snippet.Problem.NO_KEYWORD, Snippet.Problem.SHORT -> R.string.bad_short; else -> R.string.keyword_help
                })) },
            )
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 160.dp).testTag("text"), label = { Text(stringResource(R.string.text)) }, shape = RoundedCornerShape(16.dp),
                isError = wrong == Snippet.Problem.NO_TEXT, supportingText = if (wrong == Snippet.Problem.NO_TEXT) ({ Text(stringResource(R.string.bad_text)) }) else null, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                listOf(R.string.add_date to "{date}", R.string.add_time to "{time}", R.string.add_cursor to "{cursor}", R.string.add_clipboard to "{clipboard}").forEach { (label, token) ->
                    AssistChip({ val a = text.selection.min; text = TextFieldValue(text.text.replaceRange(a, text.selection.max, token), TextRange(a + token.length)) }, { Text(stringResource(label)) })
                }
            }
            OutlinedTextField(name, { name = it.take(200) }, Modifier.fillMaxWidth().testTag("name"), label = { Text(stringResource(R.string.name)) }, singleLine = true, shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
            OutlinedTextField(folder, { folder = it.take(60) }, Modifier.fillMaxWidth().testTag("folder"), label = { Text(stringResource(R.string.folder)) }, singleLine = true, shape = RoundedCornerShape(16.dp), keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences))
            if (library.shelf.folders.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                library.shelf.folders.forEach { f -> AssistChip({ folder = f }, { Text(f) }) }
            }
            Big(stringResource(R.string.save), ::save)
            if (old != null) TextButton({ onDelete(old) }, Modifier.fillMaxWidth().testTag("delete")) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun Line(title: String, text: String? = null, onClick: (() -> Unit)? = null, end: @Composable () -> Unit = {}) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).heightIn(min = 48.dp).padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) { Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Medium); if (text != null) Soft(text) }; end() }

@Composable
private fun SettingsScreen(activity: MainActivity, library: Library, cloud: Cloud, shop: Shop, onSetup: () -> Unit, onTry: () -> Unit, onPay: () -> Unit, onBack: () -> Unit) {
    val shelf = library.shelf
    val scope = rememberCoroutineScope()
    Page(stringResource(R.string.settings), onBack) { p ->
        Content(p) {
            Panel {
                val on = activity.typingOn && shelf.agreed
                Line(stringResource(R.string.typing), stringResource(if (on) R.string.typing_on else R.string.typing_off), onSetup.takeIf { !on }) {
                    // Off withdraws the agreement: the service then does nothing, whatever Android's own switch says.
                    Switch(on, { if (it) onSetup() else library.change { l -> l.copy(agreed = false) } })
                }
                Line(stringResource(R.string.bar), stringResource(R.string.bar_text)) { Switch(shelf.bar, { b -> library.change { it.copy(bar = b) } }) }
            }
            BoardPanel(activity) { onTry() }
            Panel {
                if (shelf.unlimited) Line(stringResource(R.string.unlimited), stringResource(R.string.yours))
                else { Line(stringResource(R.string.unlimited), stringResource(R.string.pay_once), onPay) { shop.price?.let { Text(it, fontWeight = FontWeight.SemiBold) } }; if (!Shop.ON_SITE) TextButton({ shop.owned(ask = true) }) { Text(stringResource(R.string.restore)) } }
            }
            Panel {
                Head(stringResource(R.string.computer_title))
                when {
                    cloud.connected -> {
                        Soft(stringResource(R.string.computer_connected))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton({ scope.launch { cloud.read() } }, enabled = !cloud.reading) { Text(stringResource(R.string.read_again)) }
                            TextButton({ cloud.disconnect() }) { Text(stringResource(R.string.disconnect)) }
                        }
                        Line(stringResource(R.string.account), onClick = { activity.web("${Cloud.SITE}/app/settings") })
                    }
                    else -> Connect(activity, cloud) { begin ->
                        Soft(stringResource(R.string.computer_text))
                        OutlinedButton(begin, Modifier.fillMaxWidth().testTag("connect"), shape = RoundedCornerShape(16.dp)) { Text(stringResource(R.string.connect)) }
                    }
                }
            }
            Panel {
                Line(stringResource(R.string.stops_title), stringResource(R.string.stops_text))
                Line(stringResource(R.string.privacy), onClick = { activity.web("${Cloud.SITE}/legal/privacy") })
                Line(stringResource(R.string.terms), onClick = { activity.web("${Cloud.SITE}/legal/terms") })
                Line(stringResource(R.string.ask_us), onClick = { activity.web("mailto:hello@slashtype.co?subject=Slashtype%20for%20Android%20${BuildConfig.VERSION_NAME}") })
            }
            Soft("Slashtype ${BuildConfig.VERSION_NAME}")
        }
    }
    News(shop)
}

/** Connects this phone to a library: `start` draws what begins it, then the code stands here until it was typed on slashtype.co. */
@Composable
private fun Connect(activity: MainActivity, cloud: Cloud, start: @Composable (begin: () -> Unit) -> Unit) {
    val scope = rememberCoroutineScope()
    var pairing by remember { mutableStateOf<Cloud.Pairing?>(null) }
    var offline by remember { mutableStateOf(false) }
    val open = pairing
    if (open != null) {
        LaunchedEffect(open) { cloud.finish(open); pairing = null }
        Soft(stringResource(R.string.code_text))
        Text(open.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        Big(stringResource(R.string.go_on), { activity.web(open.url) })
        TextButton({ pairing = null }) { Text(stringResource(R.string.cancel)) }
    } else {
        start { offline = false; scope.launch { try { pairing = cloud.startPairing() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; offline = true } } }
        if (offline) Text(stringResource(R.string.offline), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Paywall(activity: MainActivity, cloud: Cloud, shelf: Library.Shelf, shop: Shop, onBuy: () -> Unit, onTerms: () -> Unit, onBack: () -> Unit) {
    Page(stringResource(R.string.unlimited), onBack) { p ->
        Content(p) {
            Text(stringResource(if (shelf.full) R.string.pay_full else R.string.pay_more, Library.FREE), style = MaterialTheme.typography.titleMedium)
            Panel { listOfNotNull(R.string.pay_1, R.string.pay_once, R.string.pay_3.takeIf { !Shop.ON_SITE }, R.string.pay_4).forEach { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(22.dp), MaterialTheme.colorScheme.primary); Text(stringResource(it)) } } }
            if (shelf.unlimited) Head(stringResource(R.string.yours))
            else if (Shop.ON_SITE) {
                Soft(stringResource(R.string.pay_site))
                if (cloud.connected) Big(stringResource(R.string.unlock), onBuy, "unlock")
                else Connect(activity, cloud) { begin -> Big(stringResource(R.string.unlock), begin, "unlock") }
            } else {
                val price = shop.price
                Big(if (price != null) stringResource(R.string.unlock_for, price) else stringResource(R.string.unlock), onBuy, "unlock")
                TextButton({ shop.owned(ask = true) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.restore)) }
            }
            TextButton(onTerms) { Text(stringResource(R.string.terms)) }
        }
    }
    News(shop)
}

@Composable
private fun News(shop: Shop) {
    val news = shop.news ?: return
    AlertDialog(
        { shop.news = null }, { TextButton({ shop.news = null }) { Text(stringResource(R.string.ok)) } },
        text = { Text(stringResource(when (news) { Shop.News.BOUGHT -> R.string.yours; Shop.News.PENDING -> R.string.news_pending; Shop.News.FAILED -> R.string.news_failed; Shop.News.NOTHING_FOUND -> R.string.news_nothing })) },
    )
}

/** The snippets over another app: PickActivity's one screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickSheet(snippets: List<Snippet>, start: String, replaces: Boolean, onPick: (Snippet) -> Unit, onClose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf(start) }
    var folder by rememberSaveable { mutableStateOf("") }
    val folders = remember(snippets) { snippets.map { it.folder.trim() }.filter { it.isNotEmpty() }.distinct().sorted() }
    val activeFolder = if (folder in folders) folder else ""
    ModalBottomSheet(onClose, containerColor = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp)) {
            Column(Modifier.padding(horizontal = 8.dp), Arrangement.spacedBy(10.dp)) {
                Head(stringResource(if (replaces) R.string.pick_insert else R.string.pick_copy))
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().testTag("search"), placeholder = { Text(stringResource(R.string.search)) }, singleLine = true, shape = RoundedCornerShape(16.dp))
                FolderRow(folders, activeFolder) { folder = it }
            }
            val found = snippets.filter { it.matches(query) && (activeFolder.isEmpty() || it.folder == activeFolder) }
            if (found.isEmpty()) Centered { Soft(stringResource(R.string.none_found)) }
            LazyColumn(Modifier.heightIn(max = 460.dp), contentPadding = PaddingValues(bottom = 24.dp)) { items(found, key = { it.id }) { s -> SnippetRow(s) { onPick(s) } } }
        }
    }
}
