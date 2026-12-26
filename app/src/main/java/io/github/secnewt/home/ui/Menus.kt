package io.github.secnewt.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.secnewt.home.apps.AgendaText
import io.github.secnewt.home.apps.AppShortcut
import io.github.secnewt.home.apps.BatteryLevel
import io.github.secnewt.home.apps.CommandHelp
import io.github.secnewt.home.apps.DayEvent
import io.github.secnewt.home.apps.DeviceStatus
import io.github.secnewt.home.apps.Folders
import io.github.secnewt.home.apps.HelpTopic
import io.github.secnewt.home.apps.HomeSwitch
import io.github.secnewt.home.apps.LauncherApp
import io.github.secnewt.home.apps.SearchWords
import io.github.secnewt.home.apps.SystemInfo
import io.github.secnewt.home.apps.SystemInfoText
import io.github.secnewt.home.apps.WeatherHour
import io.github.secnewt.home.apps.WeatherNow
import io.github.secnewt.home.apps.WeatherText
import io.github.secnewt.home.apps.Websites
import io.github.secnewt.ui.NewtFonts
import io.github.secnewt.ui.NewtPrimaryButton
import io.github.secnewt.ui.NewtSettingsCard
import io.github.secnewt.ui.NewtSwitchRow
import io.github.secnewt.ui.NewtTone
import io.github.secnewt.ui.NewtWeather
import io.github.secnewt.ui.neonFieldColors
import io.github.secnewt.ui.neonOutline
import io.github.secnewt.ui.newtGradient
import io.github.secnewt.ui.onNewtGradient
import kotlin.math.roundToInt

/**
 * The home screen with a [menu] over it while [menuOpen]. While a menu is open, everything
 * behind it is hidden from screen readers, so they can't wander onto apps under the dimmed
 * background.
 */
@Composable
fun WithHoldMenu(menuOpen: Boolean, menu: @Composable () -> Unit, content: @Composable () -> Unit) {
    Box {
        Box(if (menuOpen) Modifier.clearAndSetSemantics { } else Modifier) { content() }
        if (menuOpen) menu()
    }
}

/**
 * A sheet rising from the bottom over a dimmed screen, with a [header] and the menu's
 * choices. Swiping it down, tapping outside it, Cancel, or Back closes it. With [closeX], a ✕
 * at the header's end closes it too, in place of a Cancel button.
 */
@Composable
private fun MenuSheet(
    onDismiss: () -> Unit,
    header: @Composable () -> Unit,
    closeX: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val swipe = rememberSwipeDismiss(onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .offset { IntOffset(0, swipe.offset.roundToInt()) }
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                // Taps on the menu itself don't close it.
                .pointerInput(Unit) { detectTapGestures { } }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .nestedScroll(swipe.connection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            // The grab bar: a hint that it swipes down. For the look only.
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp)
                    .width(44.dp)
                    .heightIn(min = 5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant)
                    .clearAndSetSemantics { },
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) { header() }
                if (closeX) {
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClickLabel = "Close menu", role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close menu" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SheetButton(text: String, onClick: () -> Unit) {
    if (cleanLook()) {
        // A solid button, like Newt Phone's Cancel and Close.
        val shape = RoundedCornerShape(14.dp)
        Box(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        return
    }
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(top = 4.dp),
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

private enum class AppMenuPage { MAIN, PICK_FOLDER, NEW_FOLDER, WORDS }

/**
 * The press-and-hold menu for an app: every choice is a word with one plain line saying
 * what it does. "Move to folder" opens a list of folders, with "New folder" at the end.
 */
@Composable
fun HoldMenu(
    app: LauncherApp,
    isFavorite: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    folderNames: List<String>,
    currentFolder: String?,
    onToggleFavorite: () -> Unit,
    onMove: (Int) -> Unit,
    onMoveToFolder: (String?) -> Unit,
    onMoveToNewFolder: (String) -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit,
    isHidden: Boolean = false,
    words: List<String> = emptyList(),
    onToggleHidden: () -> Unit = {},
    onSetWords: (List<String>) -> Unit = {},
    onRemoveShortcut: () -> Unit = {},
    shortcuts: List<AppShortcut> = emptyList(),
    onOpenShortcut: (AppShortcut) -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(AppMenuPage.MAIN) }
    MenuSheet(
        onDismiss = onDismiss,
        header = {
            AppIcon(app, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            SheetTitle(app.name)
        },
        closeX = page == AppMenuPage.MAIN,
    ) {
        when (page) {
            AppMenuPage.MAIN -> {
                // The app's own shortcuts first: they're what you'd hold an app to reach.
                if (shortcuts.isNotEmpty()) {
                    MenuHeading("Jump to")
                    ShortcutChips(shortcuts, app.name, onOpenShortcut)
                }
                // A plain list of choices, like any Android menu: an icon, a word, a line saying
                // what it does. ✕ at the top closes it, as do back, swiping down and tapping outside.
                if (isFavorite) {
                    MenuOption("Unfavorite", "Stays in All apps", onToggleFavorite, icon = Icons.Filled.Star)
                } else {
                    MenuOption("Favorite", "On your home screen", onToggleFavorite, icon = Icons.Filled.Star)
                }
                if (isFavorite && canMoveUp) MenuOption("Move up", "Earlier in your favorites", { onMove(-1) }, icon = Icons.Filled.KeyboardArrowUp)
                if (isFavorite && canMoveDown) MenuOption("Move down", "Later in your favorites", { onMove(1) }, icon = Icons.Filled.KeyboardArrowDown)
                MenuOption(
                    "Move to folder",
                    currentFolder?.let { "Now in ${folderLabel(it)}" } ?: "Not in a folder",
                    { page = AppMenuPage.PICK_FOLDER },
                    icon = FolderShape,
                )
                MenuOption(
                    "Search words",
                    if (words.isEmpty()) "Like \"bank\"" else words.joinToString(", "),
                    { page = AppMenuPage.WORDS },
                    icon = Icons.Filled.Search,
                )
                if (isHidden) {
                    MenuOption("Show", "Back in All apps", onToggleHidden, icon = Icons.Filled.Check)
                } else {
                    MenuOption("Hide", "Search still finds it", onToggleHidden, icon = EyeOff)
                }
                val from = app.from
                val url = app.url
                if (url == null) {
                    MenuOption(
                        if (from != null) "$from info" else "App info",
                        "Android's page for it",
                        onAppInfo,
                        icon = Icons.Filled.Info,
                    )
                }
                // Removing can't be undone here: red, and last.
                if (url != null || from != null) {
                    MenuOption(
                        if (url != null) "Remove website" else "Remove shortcut",
                        if (url != null) "Takes it off this phone's lists" else "Takes it off your home screen",
                        onRemoveShortcut,
                        danger = true,
                        icon = Icons.Filled.Delete,
                    )
                }
            }
            AppMenuPage.WORDS -> WordsField(
                appName = app.name,
                initial = words,
                onSave = onSetWords,
                onBack = { page = AppMenuPage.MAIN },
            )
            AppMenuPage.PICK_FOLDER -> {
                for (name in folderNames) {
                    MenuOption(
                        folderLabel(name),
                        if (name == currentFolder) "It's here now" else "Move it here",
                        { onMoveToFolder(name) },
                        icon = FolderShape,
                    )
                }
                if (currentFolder != null) {
                    MenuOption("No folder", "Take it out of ${folderLabel(currentFolder)}", { onMoveToFolder(null) }, icon = Icons.Filled.Close)
                }
                MenuOption("New folder", "Make a folder and put it there", { page = AppMenuPage.NEW_FOLDER }, icon = Icons.Filled.Add)
                SheetButton("Back", { page = AppMenuPage.MAIN })
            }
            AppMenuPage.NEW_FOLDER -> {
                NameField(
                    label = "New folder's name",
                    initial = "",
                    taken = { new -> folderNames.any { it.equals(Folders.cleanName(new), ignoreCase = true) } },
                    saveLabel = "Make folder and move ${app.name}",
                    onSave = onMoveToNewFolder,
                    onBack = { page = AppMenuPage.PICK_FOLDER },
                )
            }
        }
    }
}

private enum class FolderMenuPage { MAIN, RENAME, DELETE }

/** The press-and-hold menu for a folder: rename, move it in the tree, or delete it. */
@Composable
fun FolderMenu(
    name: String,
    appCount: Int,
    otherNames: List<String>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRename: (String) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(FolderMenuPage.MAIN) }
    MenuSheet(
        onDismiss = onDismiss,
        header = {
            FolderIcon(size = 44.dp)
            Spacer(Modifier.width(12.dp))
            SheetTitle(folderLabel(name))
        },
        closeX = page == FolderMenuPage.MAIN,
    ) {
        when (page) {
            FolderMenuPage.MAIN -> {
                MenuOption("Rename", "Its apps stay in it", { page = FolderMenuPage.RENAME }, icon = Icons.Filled.Edit)
                if (canMoveUp) MenuOption("Move up", "Higher in your folders", { onMove(-1) }, icon = Icons.Filled.KeyboardArrowUp)
                if (canMoveDown) MenuOption("Move down", "Lower in your folders", { onMove(1) }, icon = Icons.Filled.KeyboardArrowDown)
                MenuOption("Delete folder", "Its apps stay in All apps", { page = FolderMenuPage.DELETE }, icon = Icons.Filled.Delete)
            }
            FolderMenuPage.RENAME -> NameField(
                label = "Folder's new name",
                initial = name,
                taken = { new -> otherNames.any { it.equals(Folders.cleanName(new), ignoreCase = true) } },
                saveLabel = "Rename",
                onSave = onRename,
                onBack = { page = FolderMenuPage.MAIN },
            )
            FolderMenuPage.DELETE -> {
                val apps = when (appCount) {
                    0 -> "It's empty."
                    1 -> "Its 1 app stays in All apps."
                    else -> "Its $appCount apps stay in All apps."
                }
                Text(
                    "Delete ${folderLabel(name)}? $apps",
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
                MenuOption("Delete ${folderLabel(name)}", "This can't be undone", onDelete, danger = true, icon = Icons.Filled.Delete)
                SheetButton("Keep it", { page = FolderMenuPage.MAIN })
            }
        }
    }
}

/** "+ New folder" from the tree: just a name. */
@Composable
fun NewFolderSheet(existingNames: List<String>, onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    MenuSheet(
        onDismiss = onDismiss,
        header = {
            FolderIcon(size = 44.dp)
            Spacer(Modifier.width(12.dp))
            SheetTitle("New folder")
        },
    ) {
        NameField(
            label = "Folder's name",
            initial = "",
            taken = { new -> existingNames.any { it.equals(Folders.cleanName(new), ignoreCase = true) } },
            saveLabel = "Make folder",
            onSave = onCreate,
            onBack = onDismiss,
            backLabel = "Cancel",
        )
    }
}

/** A labeled text field for a folder name, with Save (off until the name is usable) and Back. */
@Composable
private fun NameField(
    label: String,
    initial: String,
    taken: (String) -> Boolean,
    saveLabel: String,
    onSave: (String) -> Unit,
    onBack: () -> Unit,
    backLabel: String = "Back",
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    var triedEmpty by rememberSaveable { mutableStateOf(false) }
    val clean = Folders.cleanName(text)
    val isTaken = clean.isNotEmpty() && !clean.equals(Folders.cleanName(initial), ignoreCase = true) && taken(clean)
    val canSave = clean.isNotEmpty() && !isTaken

    // Save stays tappable (a greyed-out button is hard to read); tapping it too early explains why.
    fun save() {
        if (canSave) onSave(clean) else triedEmpty = clean.isEmpty()
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Text(
        label,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clearAndSetSemantics { },
    )
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = text,
        onValueChange = {
            text = it
            triedEmpty = false
        },
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = rowFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { save() }),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRequester(focus)
            .semantics { contentDescription = label },
        decorationBox = { field ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(neonOutline(), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) { field() }
        },
    )
    val problem = when {
        isTaken -> "There's already a folder called $clean."
        triedEmpty -> "Type a name first."
        else -> null
    }
    if (problem != null) {
        Text(
            problem,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
    SheetButton(saveLabel, ::save)
    SheetButton(backLabel, onBack)
}

/**
 * The words that find an app at the prompt, typed as one line ("bank, money"). Save with
 * nothing typed removes them all.
 */
@Composable
private fun WordsField(appName: String, initial: List<String>, onSave: (List<String>) -> Unit, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial.joinToString(", ")) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val label = "Words that find $appName"
    Text(
        label,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clearAndSetSemantics { },
    )
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = rowFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSave(SearchWords.parse(text)) }),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRequester(focus)
            .semantics { contentDescription = label },
        decorationBox = { field ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(neonOutline(), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) { field() }
        },
    )
    Text(
        "Separate words with commas or spaces. Capitals don't matter.",
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    )
    val parsed = SearchWords.parse(text)
    SheetButton(if (parsed.isEmpty() && initial.isNotEmpty()) "Remove all words" else "Save words") { onSave(parsed) }
    SheetButton("Back", onBack)
}

@Composable
private fun MenuHeading(text: String) {
    Text(
        text,
        fontFamily = if (cleanLook()) NewtFonts.Display else NewtFonts.Mono,
        fontWeight = FontWeight.Bold,
        fontSize = if (cleanLook()) 17.sp else 16.sp,
        color = if (cleanLook()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .padding(start = 10.dp, top = 8.dp, bottom = 2.dp)
            .semantics { heading() },
    )
}

@Composable
private fun MenuOption(
    title: String,
    explanation: String,
    onClick: () -> Unit,
    danger: Boolean = false,
    icon: ImageVector? = null,
    marker: Int? = null,
) {
    // The clean look puts an icon by each choice, like the mock and Newt Phone.
    val shown = icon.takeIf { cleanLook() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (marker != null) {
            // A calendar's own color, by its events.
            CalendarDot(marker)
            Spacer(Modifier.width(14.dp))
        }
        if (shown != null) {
            Icon(
                shown,
                contentDescription = null,
                tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(16.dp))
        }
        Column {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = if (cleanLook()) 20.sp else 19.sp,
                color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(explanation, fontSize = if (cleanLook()) 16.sp else 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A folder's name as menus show it: `Games/` in the terminal look, `Games` in the clean one. */
@Composable
private fun folderLabel(name: String): String = if (cleanLook()) name else "$name/"

/**
 * The clean look's "Jump to": an app's shortcuts as round outlined buttons that wrap onto
 * more lines as needed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutChips(shortcuts: List<AppShortcut>, appName: String, onOpen: (AppShortcut) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        for (shortcut in shortcuts) {
            val shape = RoundedCornerShape(24.dp)
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .border(neonOutline(), shape)
                    .clickable(onClickLabel = shortcut.description ?: "Open in $appName") { onOpen(shortcut) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(shortcut.label, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/**
 * Today's events, opened from the date or the line under it. Each event opens in the
 * calendar app. Past events say "done" in words rather than being dimmed, so they stay
 * readable.
 */
@Composable
fun AgendaSheet(
    date: String,
    events: List<DayEvent>,
    now: Long,
    time: (Long) -> String,
    onOpenEvent: (DayEvent) -> Unit,
    onOpenCalendar: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle("Today · $date") }) {
        if (events.isEmpty()) {
            Text(
                "No events today.",
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
        if (cleanLook()) {
            CleanDay(events, now, time, onOpenEvent)
        } else {
            events.forEach { event ->
                val done = !event.allDay && event.end <= now
                val status = when {
                    done -> " · done"
                    AgendaText.isNow(event, now) -> " · now"
                    else -> ""
                }
                val detail = buildString {
                    append(
                        if (event.allDay) "All day" else "${time(event.begin)} to ${time(event.end)}",
                    )
                    append(status)
                    if (event.location.isNotEmpty()) append(" · ${event.location}")
                }
                MenuOption(event.title, detail, onClick = { onOpenEvent(event) }, marker = event.color)
            }
        }
        MenuOption("Open calendar", "Opens your calendar app at today", onClick = onOpenCalendar, icon = Icons.Filled.DateRange)
        MenuOption(
            "Stop showing events",
            "Hides them from the home screen. Press and hold the date to bring them back.",
            onClick = onStop,
            icon = Icons.Filled.Close,
        )
        SheetButton("Close", onDismiss)
    }
}

/**
 * The clean look's day: times down the left, the event happening now (or next) outlined,
 * and finished ones crossed out with "Done" in words, so it's never color alone.
 */
@Composable
private fun CleanDay(events: List<DayEvent>, now: Long, time: (Long) -> String, onOpenEvent: (DayEvent) -> Unit) {
    val current = events.firstOrNull { AgendaText.isNow(it, now) }
    val focus = current ?: events.firstOrNull { !it.allDay && it.begin > now }
    for (event in events) {
        val done = !event.allDay && event.end <= now
        val lit = event == focus
        val shape = RoundedCornerShape(16.dp)
        val note = listOfNotNull(
            when {
                done -> "Done"
                event == current -> "Now"
                lit -> "Next"
                else -> null
            },
            if (event.allDay) null else "until ${time(event.end)}",
            event.location.ifEmpty { null },
        ).joinToString(" · ")
        Row(
            Modifier
                .padding(vertical = 3.dp)
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(shape)
                .then(
                    if (lit) {
                        Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(neonOutline(), shape)
                    } else {
                        Modifier
                    },
                )
                .clickable(onClickLabel = "Open in calendar") { onOpenEvent(event) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (event.color != null) {
                CalendarDot(event.color)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                if (event.allDay) "All day" else time(event.begin),
                fontFamily = NewtFonts.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(92.dp),
            )
            Column {
                Text(
                    event.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
                if (note.isNotEmpty()) {
                    Text(note, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * `help`: a cheat sheet of commands grouped by what they do. Tapping one shows what it does
 * and ▶ Try, which only puts it at the prompt: nothing runs from this list by itself.
 */
@Composable
fun HelpSheet(
    commands: List<CommandHelp>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    onSwitchLook: (() -> Unit)? = null,
    buttonsShown: Boolean = true,
    onSwitchButtons: (() -> Unit)? = null,
    switches: ((HomeSwitch) -> Boolean)? = null,
    onSwitch: (HomeSwitch, Boolean) -> Unit = { _, _ -> },
) {
    var query by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = commands.filter {
        query.isBlank() || it.example.contains(query.trim(), ignoreCase = true) || it.does.contains(query.trim(), ignoreCase = true)
    }
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle("Commands") }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Find a command") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                colors = neonFieldColors(),
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            if (shown.isEmpty()) {
                Text("No command matches", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HelpTopic.entries.forEach { topic ->
                val inTopic = shown.filter { it.topic == topic }
                if (inTopic.isNotEmpty()) {
                    NewtSettingsCard(topic.title, icon = topicIcon(topic)) {
                        CommandChips(inTopic, chosen) { chosen = if (chosen == it) null else it }
                        inTopic.firstOrNull { it.example == chosen }?.let { help ->
                            ChosenCommand(help, onTry = { onPick(help.example) })
                        }
                    }
                }
            }
            if (onSwitchLook != null || onSwitchButtons != null) {
                NewtSettingsCard("Screen", icon = Icons.Filled.Settings) {
                    if (onSwitchLook != null) {
                        NewtSwitchRow("Clean look", cleanLook(), { onSwitchLook() }, hint = "Plain cards and words, like Newt Phone")
                    }
                    if (onSwitchButtons != null) {
                        NewtSwitchRow("Screen buttons", buttonsShown, { onSwitchButtons() }, hint = "Folders and All apps above the prompt")
                    }
                    if (switches != null) {
                        HomeSwitch.entries.forEach { what ->
                            NewtSwitchRow(what.title, switches(what), { onSwitch(what, it) }, hint = what.hint)
                        }
                    }
                }
            }
            SheetButton("Close", onDismiss)
        }
    }
}

private fun topicIcon(topic: HelpTopic): ImageVector = when (topic) {
    HelpTopic.TIME -> Icons.Filled.DateRange
    HelpTopic.PEOPLE -> Icons.Filled.Person
    HelpTopic.PHONE -> Icons.Filled.Settings
    HelpTopic.MATH -> Icons.Filled.Add
    HelpTopic.APPS -> FolderShape
}

/** The commands in one group, as chips. The chosen one is filled. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommandChips(commands: List<CommandHelp>, chosen: String?, onChoose: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        commands.forEach { help ->
            val selected = help.example == chosen
            val shape = RoundedCornerShape(12.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .then(if (selected) Modifier.background(newtGradient()) else Modifier)
                    .border(2.5.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.secondary, shape)
                    .selectable(selected = selected, role = Role.Button) { onChoose(help.example) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    help.example,
                    fontFamily = NewtFonts.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (selected) onNewtGradient() else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** What the chosen command does, in one line, with ▶ Try (puts it at the prompt). */
@Composable
private fun ChosenCommand(help: CommandHelp, onTry: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
    ) {
        Text(help.does, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        NewtPrimaryButton("Try", onClick = onTry, icon = Icons.Filled.PlayArrow, tone = NewtTone.Good)
    }
}

/**
 * "Add to Newt Home?": shown when a browser's "Add to home screen" (or another app) asks
 * to pin a shortcut. Nothing is added until you say so.
 */
@Composable
fun PinShortcutSheet(name: String, from: String, onAdd: () -> Unit, onCancel: () -> Unit) {
    MenuSheet(onDismiss = onCancel, header = { SheetTitle("Add to Newt Home?") }) {
        Text(
            name,
            fontFamily = rowFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
        Text(
            "A shortcut from $from. It goes in All apps and search; press and hold it to add it to favorites or a folder.",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
        SheetButton("Add", onAdd)
        SheetButton("Cancel", onCancel)
    }
}

/**
 * "Add a website": a name and an address, for sites where the browser's "Add to home
 * screen" doesn't work. It opens in your default browser, like a link.
 */
@Composable
fun AddWebsiteSheet(onAdd: (name: String, url: String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val url = Websites.normalize(address)
    fun save() {
        if (url != null) onAdd(Websites.cleanName(name, url), url) else tried = true
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle("Add a website") }) {
        NeonField(
            label = "Address, like weather.gov",
            value = address,
            onValueChange = {
                address = it
                tried = false
            },
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
            onAction = {},
            modifier = Modifier.focusRequester(focus),
        )
        if (tried) {
            Text(
                if (address.isBlank()) "Type the site's address first." else "That doesn't look like a web address.",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
        NeonField(
            label = "Name (optional)",
            value = name,
            onValueChange = { name = it },
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
            onAction = ::save,
        )
        Text(
            "It opens in your browser and shows in All apps and search.",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        SheetButton("Add website", ::save)
        SheetButton("Cancel", onDismiss)
    }
}

/** A labeled one-line text box with the neon outline. */
@Composable
private fun NeonField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        label,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clearAndSetSemantics { },
    )
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = rowFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(
            capitalization = if (keyboardType == KeyboardType.Uri) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
            autoCorrectEnabled = keyboardType != KeyboardType.Uri,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onDone = { onAction() }),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { contentDescription = label },
        decorationBox = { field ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(neonOutline(), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) { field() }
        },
    )
}

/**
 * `sys`: this phone's system info in neofetch style, `label  value` one per line in large
 * text, with the Newt color blocks underneath. Opened by the command or by tapping the
 * status line.
 */
@Composable
fun SysSheet(info: SystemInfo, onDismiss: () -> Unit) {
    if (cleanLook()) {
        CleanSysSheet(info, onDismiss)
        return
    }
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle("${info.user}@${info.device.lowercase().replace(' ', '-')}") }) {
        val label = io.github.secnewt.home.ui.theme.LocalTerminalColors.current.prompt
        for ((name, value) in info.rows()) {
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    withStyle(androidx.compose.ui.text.SpanStyle(color = label, fontWeight = FontWeight.Bold)) {
                        append(name.padEnd(8))
                    }
                    append(value)
                },
                fontFamily = NewtFonts.Mono,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .semantics { contentDescription = "$name: $value" },
            )
        }
        // neofetch's color blocks, in Newt colors; for the look only.
        Row(
            Modifier
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val blocks = listOf(
                MaterialTheme.colorScheme.error,
                label,
                MaterialTheme.colorScheme.tertiary,
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.onSurface,
            )
            for (color in blocks) {
                Box(
                    Modifier
                        .width(28.dp)
                        .heightIn(min = 14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color),
                )
            }
        }
        SheetButton("Close", onDismiss)
    }
}

/**
 * The clean look's system info: the phone's name, then battery and uptime as big tiles,
 * storage and memory as bars, and the rest as plain rows.
 */
@Composable
private fun CleanSysSheet(info: SystemInfo, onDismiss: () -> Unit) {
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle(info.device) }) {
        Text(
            "${info.android} · ${info.build}",
            fontSize = 17.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
        Row(
            Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            info.battery?.let { SysTile("Battery", it, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), battery = batteryPercent(it)) }
            SysTile("Up for", SystemInfoText.uptime(info.uptimeMillis), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        SysBar("Storage", info.storageUsed, info.storageTotal)
        SysBar("Memory", info.memoryUsed, info.memoryTotal)
        for ((name, value) in listOf("Apps" to info.apps.toString(), "Kernel" to info.kernel, "Home app" to info.launcher)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
            ) {
                Text(name, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(value, fontFamily = NewtFonts.Mono, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        SheetButton("Close", onDismiss)
    }
}

@Composable
private fun SysTile(label: String, value: String, color: Color, modifier: Modifier, battery: Int? = null) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(label, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = NewtFonts.Mono, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = color)
        if (battery != null) {
            BatteryBar(
                battery,
                batteryLevelOf(battery, charging = "charging" in value),
                modifier = Modifier.padding(top = 6.dp),
                width = 48.dp,
                height = 24.dp,
            )
        }
    }
}

/** "54%" or "54% charging" to 54. */
private fun batteryPercent(text: String): Int? = text.takeWhile { it.isDigit() }.toIntOrNull()

private fun batteryLevelOf(percent: Int, charging: Boolean): BatteryLevel =
    DeviceStatus(battery = percent, charging = charging).batteryLevel ?: BatteryLevel.GOOD

/** "Storage  157G / 228G (69%)" over a bar filled to match. */
@Composable
private fun SysBar(label: String, used: Long, total: Long) {
    val fraction = if (total > 0) (used.toFloat() / total).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(
                SystemInfoText.usage(used, total),
                fontFamily = NewtFonts.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.outlineVariant)
                .clearAndSetSemantics { },
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .heightIn(min = 12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
            )
        }
    }
}

/**
 * Tapping the weather: the next 24 hours from Newt Weather, scrolled left to right from the
 * current hour, any active warning at the top, and a way into Newt Weather for the 7-day
 * forecast. Each hour reads as one sentence to a screen reader.
 */
@Composable
fun WeatherSheet(
    now: WeatherNow,
    hours: List<WeatherHour>,
    time: (Long) -> String,
    onOpenWeather: () -> Unit,
    onDismiss: () -> Unit,
    onHear: () -> Unit = {},
    headsUp: String? = null,
) {
    val clean = cleanLook()
    MenuSheet(onDismiss = onDismiss, header = { SheetTitle(if (clean) "Weather" else "weather --hourly") }) {
        WeatherText.warning(now)?.let { warning ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    painterResource(io.github.secnewt.ui.R.drawable.ic_wx_warning),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(warning, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.error)
            }
        }
        Text(
            listOfNotNull(WeatherText.temperature(now), now.description.ifEmpty { null }, WeatherText.highLow(now))
                .joinToString(" · "),
            fontFamily = if (clean) NewtFonts.Body else NewtFonts.Mono,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clearAndSetSemantics { contentDescription = WeatherText.spoken(now) },
        )
        headsUp?.let {
            Text(
                it,
                fontFamily = if (clean) NewtFonts.Body else NewtFonts.Mono,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = NewtWeather.lowColor(),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        if (hours.isEmpty()) {
            Text(
                "Newt Weather has no hourly forecast yet.",
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
            ) {
                hours.forEachIndexed { i, hour -> HourCell(i, hour, time) }
            }
        }
        MenuOption(
            "Hear the weather",
            "Says it out loud with your phone's voice. Pressing and holding the weather does too.",
            onClick = onHear,
            icon = Icons.Filled.Info,
        )
        MenuOption(
            "Open Newt Weather",
            "The 7-day forecast, alerts and details",
            onClick = onOpenWeather,
            icon = Icons.Filled.DateRange,
        )
        SheetButton("Close", onDismiss)
    }
}

@Composable
private fun HourCell(index: Int, hour: WeatherHour, time: (Long) -> String) {
    val clean = cleanLook()
    val shape = RoundedCornerShape(14.dp)
    val font = if (clean) NewtFonts.Body else NewtFonts.Mono
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(if (index == 0) 2.dp else 1.dp, if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .clearAndSetSemantics {
                contentDescription = WeatherText.hourSpoken(index, hour, time, NewtWeather.words(hour.condition))
            },
    ) {
        Text(
            WeatherText.hourLabel(index, time, hour.start),
            fontFamily = font,
            fontWeight = if (index == 0) FontWeight.Bold else null,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Icon(
            painterResource(NewtWeather.icon(hour.condition, hour.isDaytime)),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 6.dp).size(30.dp),
        )
        Text("${hour.temperature}°", fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        // Chance of rain under each hour; blank (not missing) so the cells line up.
        Text(
            hour.precipChance?.takeIf { it > 0 }?.let { "$it%" } ?: " ",
            fontFamily = font,
            fontSize = 16.sp,
            color = NewtWeather.lowColor(),
        )
    }
}

/**
 * Pressing and holding the date while events show. Hiding them used to happen at once, and an
 * accidental hold left the line gone with nothing to say why; now it asks first.
 */
@Composable
fun HideEventsSheet(onHide: () -> Unit, onKeep: () -> Unit) {
    MenuSheet(onDismiss = onKeep, header = { SheetTitle("Hide today's events?") }) {
        MenuOption(
            "Hide events",
            "They leave the home screen. Press and hold the date to bring them back.",
            onClick = onHide,
            danger = true,
            icon = Icons.Filled.Close,
        )
        SheetButton("Keep them", onKeep)
    }
}

/** Hide: an eye crossed out (Material's "visibility off"), so it never looks like ✕ close. */
private val EyeOff: ImageVector by lazy {
    ImageVector.Builder(
        name = "EyeOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(
        pathData = addPathNodes(
            "M12,7c2.76,0 5,2.24 5,5 0,0.65 -0.13,1.26 -0.36,1.83l2.92,2.92c1.51,-1.26 2.7,-2.89 3.43,-4.75 " +
                "-1.73,-4.39 -6,-7.5 -11,-7.5 -1.4,0 -2.74,0.25 -3.98,0.7l2.16,2.16C10.74,7.13 11.35,7 12,7z" +
                "M2,4.27l2.28,2.28 0.46,0.46C3.08,8.3 1.78,10.02 1,12c1.73,4.39 6,7.5 11,7.5 1.55,0 3.03,-0.3 " +
                "4.38,-0.84l0.42,0.42L19.73,22 21,20.73 3.27,3 2,4.27z" +
                "M7.53,9.8l1.55,1.55c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.66 1.34,3 3,3 0.22,0 0.44,-0.03 " +
                "0.65,-0.08l1.55,1.55c-0.67,0.33 -1.41,0.53 -2.2,0.53 -2.76,0 -5,-2.24 -5,-5 0,-0.79 0.2,-1.53 0.53,-2.2z" +
                "M11.84,9.02l3.15,3.15 0.02,-0.16c0,-1.66 -1.34,-3 -3,-3l-0.17,0.01z",
        ),
        fill = SolidColor(Color.Black),
    ).build()
}
