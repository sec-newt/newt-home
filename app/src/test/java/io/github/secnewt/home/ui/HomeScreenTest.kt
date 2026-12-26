package io.github.secnewt.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult
import com.google.android.apps.common.testing.accessibility.framework.checks.TextContrastCheck
import io.github.secnewt.home.apps.Agenda
import io.github.secnewt.home.apps.AppSearch
import io.github.secnewt.home.apps.AppShortcut
import io.github.secnewt.home.apps.Commands
import io.github.secnewt.home.apps.Connection
import io.github.secnewt.home.apps.DayEvent
import io.github.secnewt.home.apps.DeviceStatus
import io.github.secnewt.home.apps.HomeSwitch
import io.github.secnewt.home.apps.LauncherApp
import io.github.secnewt.home.apps.NewtMood
import io.github.secnewt.home.apps.People
import io.github.secnewt.home.apps.Person
import io.github.secnewt.home.apps.PersonAction
import io.github.secnewt.home.apps.PhoneNumber
import io.github.secnewt.home.apps.ProfileKind
import io.github.secnewt.home.apps.ProfileView
import io.github.secnewt.home.apps.SkyTone
import io.github.secnewt.home.apps.SystemInfo
import io.github.secnewt.home.apps.WeatherHour
import io.github.secnewt.home.apps.WeatherNow
import io.github.secnewt.home.ui.theme.HomeTheme
import io.github.secnewt.test.assertTextAtLeast
import org.hamcrest.Description
import org.hamcrest.TypeSafeMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshots (light, dark, 200% text) and accessibility checks for the home screen and its menus. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
@OptIn(ExperimentalRoborazziApi::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val apps = listOf(
        "Phone", "Messages", "Signal", "Camera", "Vanadium", "Settings", "Sudoku", "Magnifier", "Proton Mail",
    ).map { LauncherApp(key = it, name = it) } + LauncherApp(key = "shortcut:vanadium/weather", name = "Weather.gov", from = "Vanadium") +
        LauncherApp(key = "web:1", name = "Bank", url = "https://www.bank.example/login")
    private val favorites = apps.take(5)
    private fun app(name: String) = apps.first { it.name == name }

    private val folders = listOf(
        FolderView("AI", emptyList()),
        FolderView("Blind tools", listOf(app("Magnifier"))),
        FolderView("Games", listOf(app("Sudoku"))),
        FolderView("Productivity", listOf(app("Proton Mail"), app("Settings"))),
    )

    private fun render(
        name: String,
        dark: Boolean,
        fontScale: Float = 1f,
        before: () -> Unit = {},
        ice: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                HomeTheme(darkTheme = dark, blackIce = ice) { content() }
            }
        }
        before()
        composeRule.onRoot().captureRoboImage("build/screenshots/$name.png")
        composeRule.onRoot().checkRoboAccessibility(
            RoborazziATFAccessibilityCheckOptions(
                checker = RoborazziATFAccessibilityChecker(suppressions = clippedAtScrollEdge),
                failureLevel = RoborazziATFAccessibilityChecker.CheckLevel.Warning,
            ),
        )
        // The UI refresh's floor: no text under 16sp at the phone's normal font size.
        if (fontScale == 1f) composeRule.assertTextAtLeast(16f)
    }

    /**
     * A row cut off by the bottom of a scrolling list shows only a sliver of its text, and the
     * contrast check measures that sliver. ATF marks these itself ("may be only partially
     * visible within a scrollable container"); every fully shown row is still checked.
     */
    private val clippedAtScrollEdge = object : TypeSafeMatcher<AccessibilityViewCheckResult>() {
        override fun matchesSafely(result: AccessibilityViewCheckResult): Boolean =
            result.sourceCheckClass == TextContrastCheck::class.java &&
                result.message.toString().contains("partially visible within a scrollable container")

        override fun describeTo(description: Description) {
            description.appendText("text contrast measured on a row clipped at a scroll edge")
        }
    }

    private fun scrollAllAppsTo(text: String) {
        composeRule.onNodeWithTag(ALL_APPS_LIST).performScrollToNode(hasText(text))
    }

    @Composable
    private fun Home(
        view: HomeView = HomeView.Favorites,
        query: String = "",
        opening: LauncherApp? = null,
        favs: List<LauncherApp> = favorites,
        openFolder: String? = "Productivity",
        onOpen: (LauncherApp) -> Unit = {},
        screen: Screen = Screen.HOME,
        onScreen: (Screen) -> Unit = {},
        onToggleFolder: (String) -> Unit = {},
        agenda: Agenda = Agenda.Off,
        onAgendaChoice: (Boolean) -> Unit = {},
        onSubmit: () -> Unit = {},
        hidden: List<LauncherApp> = emptyList(),
        profiles: List<ProfileView> = emptyList(),
        onToggleProfileLock: (ProfileKind) -> Unit = {},
        onStatusTap: () -> Unit = {},
        onVoice: () -> Unit = {},
        status: DeviceStatus = DeviceStatus(battery = 54, connection = Connection.WIFI),
        weather: WeatherNow? = null,
        headsUp: String? = null,
        showButtons: Boolean = true,
        folderTip: Boolean = false,
        onFolderTipDone: () -> Unit = {},
        onHoldFolder: (String) -> Unit = {},
        newtMood: NewtMood? = null,
        bigTiles: Boolean = false,
        scene: SkyTone? = null,
        twoAcross: Boolean = true,
        onPerson: (PersonAction) -> Unit = {},
        timeInBar: Boolean = true,
    ) = HomeScreen(
        clock = "13:22",
        date = "Fri, Oct 9",
        view = view,
        favorites = favs,
        folders = folders,
        openFolder = openFolder,
        allApps = apps.filter { it !in hidden }.sortedBy { it.name },
        query = query,
        opening = opening,
        onQueryChange = {},
        onSubmit = onSubmit,
        hiddenApps = hidden,
        profiles = profiles,
        onToggleProfileLock = onToggleProfileLock,
        onStatusTap = onStatusTap,
        onVoice = onVoice,
        isHidden = { it in hidden },
        onOpen = onOpen,
        onHold = {},
        onToggleFolder = onToggleFolder,
        onHoldFolder = onHoldFolder,
        onNewFolder = {},
        onClock = {},
        onDate = {},
        screen = screen,
        onScreen = onScreen,
        folderOf = { a -> folders.firstOrNull { a in it.apps }?.name },
        status = status,
        agenda = agenda,
        now = 12 * hour,
        time = time,
        onAgendaChoice = onAgendaChoice,
        weather = weather,
        headsUp = headsUp,
        showButtons = showButtons,
        folderTip = folderTip,
        onFolderTipDone = onFolderTipDone,
        newtMood = newtMood,
        bigTiles = bigTiles,
        scene = scene,
        twoAcross = twoAcross,
        onPerson = onPerson,
        timeInBar = timeInBar,
    )

    /** The screen squeezed into what an open keyboard leaves (about the top 60%). */
    @Composable
    private fun WithKeyboard(content: @Composable () -> Unit) = Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) { content() }
        Box(Modifier.fillMaxWidth().height(360.dp).background(Color(0xFF26262B)))
    }

    private val hour = 60L * 60 * 1000

    // The weather from Newt Weather: midday with today's high, and the evening with tonight's low.
    private val sunny = WeatherNow(
        temperature = 82, highLow = 90, isHigh = true, condition = "PARTLY_CLOUDY", isDaytime = true,
        description = "Mostly Sunny", warnings = 0, warningEvent = null, updatedAt = 0L,
    )
    private val evening = sunny.copy(temperature = 77, highLow = 75, isHigh = false, condition = "CLEAR", isDaytime = false, description = "Clear")
    private val stormWarning = sunny.copy(
        temperature = 74,
        condition = "THUNDERSTORM",
        description = "Thunderstorms",
        warnings = 1,
        warningEvent = "Severe Thunderstorm Warning",
    )
    private val hours = listOf(83, 86, 88, 87, 85, 81, 78, 76, 75, 74).mapIndexed { i, t ->
        WeatherHour(
            start = (13 + i) * hour,
            temperature = t,
            condition = when (i) {
                0, 1 -> "PARTLY_CLOUDY";
                2, 3 -> "THUNDERSTORM";
                4 -> "RAIN";
                else -> "CLEAR"
            },
            isDaytime = i < 5,
            precipChance = when (i) {
                2 -> 60;
                3 -> 70;
                4 -> 40;
                else -> 0
            },
        )
    }

    @Composable
    private fun HourlySheet(now: WeatherNow = sunny) = WeatherSheet(
        now = now,
        hours = hours,
        time = { "${(it / hour - 1) % 12 + 1} ${if (it / hour < 12) "AM" else "PM"}" },
        onOpenWeather = {},
        onDismiss = {},
        headsUp = "Storms likely around 3 PM",
    )
    private val time: (Long) -> String = { "${it / hour}:00" }
    private val events = listOf(
        DayEvent(1, "Trash day", 0, 24 * hour, allDay = true, color = 0xFF33B679.toInt()),
        DayEvent(2, "Standup", 9 * hour, 10 * hour, color = 0xFF039BE5.toInt()),
        DayEvent(3, "Dentist", 15 * hour, 16 * hour, location = "Main St clinic", color = 0xFFE67C73.toInt()),
        DayEvent(4, "Dinner with Sam", 18 * hour, 19 * hour, color = 0xFF8E24AA.toInt()),
    )

    @Composable
    private fun DaySheet() = AgendaSheet(
        date = "Fri, Oct 9",
        events = events,
        now = 12 * hour,
        time = time,
        onOpenEvent = {},
        onOpenCalendar = {},
        onStop = {},
        onDismiss = {},
    )

    private fun results(query: String, people: List<Person> = emptyList()) = HomeView.Results(
        query,
        AppSearch.search(apps, query, name = { it.name }, folder = { a -> folders.firstOrNull { a in it.apps }?.name }),
        people = People.search(people, query),
    )

    // Made-up people with 555 numbers.
    private val sarah = Person(1, "k1", "Sarah Lee", listOf(PhoneNumber("555-0100", "mobile"), PhoneNumber("555-0101", "home")))
    private val sam = Person(2, "k2", "Sam Ortiz", listOf(PhoneNumber("555-0102", "mobile")))
    private val contacts = listOf(sarah, sam)

    @Composable
    private fun AppMenu(app: LauncherApp, isFavorite: Boolean, folder: String?) = HoldMenu(
        app = app,
        isFavorite = isFavorite,
        canMoveUp = isFavorite,
        canMoveDown = isFavorite,
        folderNames = folders.map { it.name },
        currentFolder = folder,
        onToggleFavorite = {},
        onMove = {},
        onMoveToFolder = {},
        onMoveToNewFolder = {},
        onAppInfo = {},
        onDismiss = {},
    )

    @Test
    fun homeDark() = render("home_dark", dark = true) { Home() }

    @Test
    fun homeLight() = render("home_light", dark = false) { Home() }

    @Test
    fun homeLargeText() = render("home_200_percent", dark = true, fontScale = 2f) { Home() }

    @Test
    fun foldersDark() = render("folders_dark", dark = true) { Home(screen = Screen.FOLDERS) }

    @Test
    fun foldersLargeText() = render("folders_200_percent", dark = false, fontScale = 2f) { Home(screen = Screen.FOLDERS) }

    @Test
    fun foldersEmptyFolderOpen() = render("folders_empty_folder_open", dark = false) {
        Home(screen = Screen.FOLDERS, openFolder = "AI")
    }

    @Test
    fun homeNoFavoritesYet() = render("home_no_favorites", dark = true) { Home(favs = emptyList(), openFolder = null) }

    @Test
    fun searchOpeningTheOnlyMatch() = render("search_only_match", dark = true) {
        Home(view = results("sign"), query = "sign", opening = app("Signal"))
    }

    @Test
    fun searchSeveralMatches() = render("search_several", dark = false) { Home(view = results("s"), query = "s") }

    @Test
    fun searchByFolderName() = render("search_by_folder", dark = true) { Home(view = results("blind"), query = "blind") }

    @Test
    fun searchWithPeople() = render("search_people", dark = true) {
        Home(view = results("sa", contacts), query = "sa")
    }.also { composeRule.onNodeWithText("People").assertIsDisplayed() }

    @Test
    fun personOpened() = render("search_person_open", dark = false, before = { composeRule.onNodeWithText("Sam Ortiz").performClick() }) {
        Home(view = results("sam", contacts), query = "sam")
    }.also {
        composeRule.onNodeWithContentDescription("Call Sam Ortiz").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Text Sam Ortiz").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open Sam Ortiz").assertIsDisplayed()
    }

    @Test
    fun personOpenedLargeText() = render(
        "search_person_open_200_percent",
        dark = true,
        fontScale = 2f,
        before = { composeRule.onNodeWithText("Sam Ortiz").performClick() },
    ) { Home(view = results("sam", contacts), query = "sam") }

    @Test
    fun personNumberPicker() {
        var asked: PersonAction? = null
        render("search_person_numbers", dark = true, before = {
            composeRule.onNodeWithText("Sarah Lee").performClick()
            composeRule.onNodeWithContentDescription("Call Sarah Lee").performClick()
        }) { Home(view = results("sarah", contacts), query = "sarah", onPerson = { asked = it }) }
        composeRule.onNodeWithContentDescription("Call Sarah Lee, home, 555-0101").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Call Sarah Lee, mobile, 555-0100").performClick()
        assertEquals(PersonAction.Call("555-0100"), asked)
    }

    @Test
    fun tappingCallWithOneNumberDials() {
        var asked: PersonAction? = null
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(view = results("sam", contacts), query = "sam", onPerson = { asked = it }) } }
        composeRule.onNodeWithText("Sam Ortiz").performClick()
        composeRule.onNodeWithContentDescription("Call Sam Ortiz").performClick()
        assertEquals(PersonAction.Call("555-0102"), asked)
        composeRule.onNodeWithContentDescription("Text Sam Ortiz").performClick()
        assertEquals(PersonAction.Text("555-0102"), asked)
        composeRule.onNodeWithContentDescription("Open Sam Ortiz").performClick()
        assertEquals(PersonAction.Open(sam), asked)
    }

    @Test
    fun twoPeopleWithTheSameNameReadDifferently() {
        val otherSam = Person(3, "k3", "Sam Ortiz", listOf(PhoneNumber("555-0199", "work")))
        render("search_people_same_name", dark = true) { Home(view = results("sam", contacts + otherSam), query = "sam") }
        composeRule.onNodeWithContentDescription("Sam Ortiz, mobile 555-0102, contact").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Sam Ortiz, work 555-0199, contact").performClick()
        composeRule.onNodeWithContentDescription("Call Sam Ortiz, work 555-0199").assertIsDisplayed()
    }

    @Test
    fun searchNoMatch() = render("search_no_match", dark = true) { Home(view = results("zz"), query = "zz") }

    @Test
    fun searchWithTheKeyboardOpen() = render("search_keyboard_open", dark = true) {
        WithKeyboard { Home(view = results("s"), query = "s", weather = sunny, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanSearchWithTheKeyboardOpen() = render("clean_search_keyboard_open", dark = false) {
        Clean { WithKeyboard { Home(view = results("s"), query = "s", weather = sunny, agenda = Agenda.Today(events)) } }
    }

    @Test
    fun typingMakesRoomForResults() {
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                WithKeyboard { Home(view = results("s"), query = "s", weather = sunny, agenda = Agenda.Today(events)) }
            }
        }
        // The clock, events and buttons step aside; the first results are on screen.
        composeRule.onNodeWithText("13:22").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("All apps").assertDoesNotExist()
        composeRule.onNodeWithText("Signal").assertIsDisplayed()
    }

    @Test
    fun foldersSearch() = render("folders_search", dark = true) {
        WithKeyboard { Home(screen = Screen.FOLDERS, view = results("s"), query = "s") }
    }

    @Test
    fun foldersHaveThePrompt() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.FOLDERS) } }
        composeRule.onNodeWithContentDescription("Type an app name").assertIsDisplayed()
    }

    @Test
    fun homeWithoutButtons() = render("home_no_buttons", dark = true) { Home(showButtons = false) }

    @Test
    fun cleanFoldersWithoutButtons() = render("clean_folders_no_buttons", dark = false) {
        Clean { Home(screen = Screen.FOLDERS, showButtons = false) }
    }

    @Test
    fun buttonsOffHidesThem() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(showButtons = false) } }
        composeRule.onNodeWithContentDescription("Folders").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("All apps").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Type an app name").assertIsDisplayed()
    }

    @Test
    fun allApps() = render("all_apps", dark = true) { Home(screen = Screen.APPS) }

    @Test
    fun allAppsLargeText() = render("all_apps_200_percent", dark = false, fontScale = 2f) { Home(screen = Screen.APPS) }

    @Test
    fun holdMenuOnAFavorite() = render("hold_menu_favorite", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Signal"), isFavorite = true, folder = null) }) { Home() }
    }

    @Test
    fun holdMenuLargeText() = render("hold_menu_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Proton Mail"), isFavorite = false, folder = "Productivity") }) { Home() }
    }

    @Test
    fun holdMenuPickingAFolder() = render(
        "hold_menu_move_to_folder",
        dark = true,
        before = { composeRule.onNodeWithText("Move to folder").performClick() },
    ) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Magnifier"), isFavorite = false, folder = "Blind tools") }) { Home() }
    }

    @Test
    fun folderMenu() = render("folder_menu", dark = true) {
        WithHoldMenu(
            menuOpen = true,
            menu = {
                FolderMenu(
                    name = "Games",
                    appCount = 1,
                    otherNames = listOf("AI", "Blind tools", "Productivity"),
                    canMoveUp = true,
                    canMoveDown = true,
                    onRename = {},
                    onMove = {},
                    onDelete = {},
                    onDismiss = {},
                )
            },
        ) { Home() }
    }

    @Test
    fun folderMenuDeleting() = render(
        "folder_menu_delete",
        dark = false,
        before = { composeRule.onNodeWithText("Delete folder").performClick() },
    ) {
        WithHoldMenu(
            menuOpen = true,
            menu = {
                FolderMenu(
                    name = "Productivity",
                    appCount = 2,
                    otherNames = listOf("AI", "Blind tools", "Games"),
                    canMoveUp = true,
                    canMoveDown = false,
                    onRename = {},
                    onMove = {},
                    onDelete = {},
                    onDismiss = {},
                )
            },
        ) { Home() }
    }

    @Test
    fun newFolderSheet() = render("new_folder", dark = true) {
        WithHoldMenu(
            menuOpen = true,
            menu = { NewFolderSheet(existingNames = folders.map { it.name }, onCreate = {}, onDismiss = {}) },
        ) { Home() }
    }

    @Test
    fun weatherDark() {
        render("weather_dark", dark = true) { Home(weather = sunny, agenda = Agenda.Today(events)) }
        composeRule.onNodeWithContentDescription("82 degrees, mostly sunny. High 90.").assertIsDisplayed()
    }

    @Test
    fun weatherEveningLight() = render("weather_evening_light", dark = false) { Home(weather = evening) }

    @Test
    fun weatherLargeText() = render("weather_200_percent", dark = true, fontScale = 2f) { Home(weather = sunny, agenda = Agenda.Today(events)) }

    @Test
    fun weatherWarning() {
        render("weather_warning_dark", dark = true) { Home(weather = stormWarning) }
        composeRule.onNodeWithText("Severe Thunderstorm Warning").assertIsDisplayed()
    }

    @Test
    fun weatherRainHeadsUp() {
        render("weather_heads_up_dark", dark = true) { Home(weather = sunny, headsUp = "Storms likely around 3 PM") }
        composeRule.onNodeWithText("storms likely around 3 pm").assertIsDisplayed()
    }

    @Test
    fun cleanWeatherRainHeadsUpLight() = render("clean_weather_heads_up_light", dark = false) {
        Clean { Home(weather = sunny, headsUp = "Storms likely around 3 PM", agenda = Agenda.Today(events)) }
    }

    @Test
    fun weatherHourlySheet() = render("weather_hourly_dark", dark = true) { WithSheet { HourlySheet() } }

    @Test
    fun weatherHourlySheetWarningLight() = render("weather_hourly_warning_light", dark = false) { WithSheet { HourlySheet(stormWarning) } }

    @Test
    fun weatherHourlySheetLargeText() = render("weather_hourly_200_percent", dark = true, fontScale = 2f) { WithSheet { HourlySheet() } }

    @Test
    fun cleanWeatherDark() = render("clean_weather_dark", dark = true) {
        Clean { Home(weather = sunny, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanWeatherLargeText() = render("clean_weather_200_percent", dark = false, fontScale = 2f) {
        Clean { Home(weather = stormWarning, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanWeatherHourlySheet() = render("clean_weather_hourly_light", dark = false) { Clean { WithSheet { HourlySheet() } } }

    @Composable
    private fun WithSheet(sheet: @Composable () -> Unit) = WithHoldMenu(menuOpen = true, menu = sheet) { Home(weather = sunny) }

    @Test
    fun hideEventsAsksFirst() {
        render("hide_events_ask_dark", dark = true) {
            WithHoldMenu(menuOpen = true, menu = { HideEventsSheet({}, {}) }) { Home(agenda = Agenda.Today(events)) }
        }
        composeRule.onNodeWithText("Keep them").assertIsDisplayed()
    }

    @Test
    fun hideEventsAsksFirstClean() = render("clean_hide_events_ask_200_percent", dark = false, fontScale = 2f) {
        Clean { WithHoldMenu(menuOpen = true, menu = { HideEventsSheet({}, {}) }) { Home(agenda = Agenda.Today(events)) } }
    }

    @Test
    fun eventsNextLine() = render("events_next_dark", dark = true) { Home(agenda = Agenda.Today(events)) }

    @Test
    fun eventsNextLineLargeText() = render("events_next_200_percent", dark = false, fontScale = 2f) {
        Home(agenda = Agenda.Today(events))
    }

    @Test
    fun eventsOffer() = render("events_offer_light", dark = false) { Home(agenda = Agenda.Offer) }

    @Test
    fun eventsOfferLargeText() = render("events_offer_200_percent", dark = true, fontScale = 2f) { Home(agenda = Agenda.Offer) }

    @Test
    fun eventsNeedPermission() = render("events_need_permission", dark = true) { Home(agenda = Agenda.NeedsPermission) }

    @Test
    fun eventsDaySheet() = render("events_day_list_dark", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { DaySheet() }) { Home(agenda = Agenda.Today(events)) }
    }

    @Test
    fun eventsDaySheetLargeText() = render("events_day_list_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { DaySheet() }) { Home(agenda = Agenda.Today(events)) }
    }

    @Test
    fun eventsOfferAnswers() {
        var choice: Boolean? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Home(agenda = Agenda.Offer, onAgendaChoice = { choice = it }) }
        }
        composeRule.onNodeWithContentDescription("Yes, show today's events").performClick()
        assertEquals(true, choice)
        composeRule.onNodeWithContentDescription("No thanks").performClick()
        assertEquals(false, choice)
    }

    @Test
    fun eventsLineShowsTheNextEvent() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(agenda = Agenda.Today(events)) } }
        composeRule.onNodeWithText("next: 15:00 Dentist · in 3 h · 2 more today").assertIsDisplayed()
    }

    private fun commandResults(query: String, text: String, ready: Boolean) =
        HomeView.Results(query, results(query).results, CommandView(text, ready))

    @Test
    fun commandReady() = render("command_ready_dark", dark = true) {
        Home(view = commandResults("timer 10", "start a 10 min timer", ready = true), query = "timer 10")
    }

    @Test
    fun commandReadyLargeText() = render("command_ready_200_percent", dark = false, fontScale = 2f) {
        Home(view = commandResults("alarm 7:30", "set an alarm for 7:30 AM", ready = true), query = "alarm 7:30")
    }

    @Test
    fun commandIncomplete() = render("command_incomplete_light", dark = false) {
        Home(view = commandResults("timer", "how long? like timer 10, timer 90s or timer 1h 30m", ready = false), query = "timer")
    }

    private fun answerResults(query: String, shown: String) =
        HomeView.Results(query, results(query).results, CommandView("= $shown", ready = true, copies = true))

    @Test
    fun calculatorAnswer() = render("calculator_answer_dark", dark = true) {
        Home(view = answerResults("5 km to mi", "3.107 miles"), query = "5 km to mi")
    }

    @Test
    fun calculatorAnswerClean() = render("calculator_answer_clean_light", dark = false) {
        Clean { Home(view = answerResults("350 f", "176.7 °C"), query = "350 f") }
    }

    @Test
    fun calculatorAnswerLargeText() = render("calculator_answer_200_percent", dark = false, fontScale = 2f) {
        Home(view = answerResults("78.86 ml to cups", "0.3333 cups, about 1/3"), query = "78.86 ml to cups")
    }

    @Test
    fun tappingAnAnswerCopiesIt() {
        var copied = 0
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                Home(view = answerResults("15% of 80", "12"), query = "15% of 80", onSubmit = { copied++ })
            }
        }
        composeRule.onNodeWithText("= 12 · Enter copies it").performClick()
        assertEquals(1, copied)
    }

    @Test
    fun helpSheet() = render("help_dark", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = {}, onDismiss = {}) }) { Home() }
    }

    @Test
    fun helpSheetLargeText() = render("help_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = {}, onDismiss = {}) }) { Home() }
    }

    @Test
    fun tappingAReadyCommandRunsIt() {
        var ran = 0
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                Home(
                    view = commandResults("flashlight", "switch the flashlight on or off", ready = true),
                    query = "flashlight",
                    onSubmit = { ran++ },
                )
            }
        }
        composeRule.onNodeWithText("switch the flashlight on or off · Enter runs it").performClick()
        assertEquals(1, ran)
    }

    @Test
    fun holdMenuWithWordsAndHidden() = render("hold_menu_words_hidden", dark = true) {
        WithHoldMenu(
            menuOpen = true,
            menu = {
                HoldMenu(
                    app = app("Proton Mail"),
                    isFavorite = false,
                    canMoveUp = false,
                    canMoveDown = false,
                    folderNames = folders.map { it.name },
                    currentFolder = "Productivity",
                    onToggleFavorite = {},
                    onMove = {},
                    onMoveToFolder = {},
                    onMoveToNewFolder = {},
                    onAppInfo = {},
                    onDismiss = {},
                    isHidden = true,
                    words = listOf("email", "work"),
                )
            },
        ) { Home() }
    }

    @Test
    fun searchWordsPage() = render(
        "search_words_200_percent",
        dark = false,
        fontScale = 2f,
        before = { composeRule.onNodeWithText("Search words").performClick() },
    ) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Signal"), isFavorite = true, folder = null) }) { Home() }
    }

    @Test
    fun searchByYourWord() = render("search_your_word", dark = true) {
        val view = HomeView.Results(
            "chat",
            AppSearch.search(apps, "chat", name = { it.name }, words = { if (it.name == "Signal") listOf("chat") else emptyList() }),
        )
        Home(view = view, query = "chat")
    }

    @Test
    fun allAppsWithHiddenApps() = render(
        "all_apps_hidden_open",
        dark = true,
        before = {
            scrollAllAppsTo("▸ 2 hidden apps")
            composeRule.onNodeWithText("▸ 2 hidden apps").performClick()
        },
    ) {
        Home(screen = Screen.APPS, hidden = listOf(app("Sudoku"), app("Settings")))
    }

    @Test
    fun letterGrid() = render(
        "letter_grid_dark",
        dark = true,
        before = { composeRule.onNodeWithContentDescription("Letter grid").performClick() },
    ) { Home(screen = Screen.APPS) }

    @Test
    fun letterGridLargeText() = render(
        "letter_grid_200_percent",
        dark = false,
        fontScale = 2f,
        before = { composeRule.onNodeWithContentDescription("Letter grid").performClick() },
    ) { Home(screen = Screen.APPS) }

    @Test
    fun oneLetterFromTheGrid() = render(
        "letter_grid_picked_m",
        dark = true,
        before = {
            composeRule.onNodeWithContentDescription("Letter grid").performClick()
            composeRule.onNodeWithContentDescription("M, 2 apps").performClick()
        },
    ) { Home(screen = Screen.APPS) }

    @Test
    fun pickingALetterListsOnlyItsApps() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.APPS) } }
        composeRule.onNodeWithContentDescription("Letter grid").performClick()
        composeRule.onNodeWithContentDescription("S, 3 apps").performClick()
        composeRule.onNodeWithText("Signal").assertIsDisplayed()
        composeRule.onNodeWithText("Sudoku").assertIsDisplayed()
        composeRule.onNodeWithText("Camera").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Show all apps").performClick()
        composeRule.onNodeWithText("Camera").assertIsDisplayed()
    }

    @Test
    fun pinShortcutSheet() = render("pin_shortcut_dark", dark = true) {
        WithHoldMenu(
            menuOpen = true,
            menu = { PinShortcutSheet(name = "Weather.gov", from = "Vanadium", onAdd = {}, onCancel = {}) },
        ) { Home() }
    }

    @Test
    fun pinShortcutSheetLargeText() = render("pin_shortcut_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(
            menuOpen = true,
            menu = { PinShortcutSheet(name = "Weather.gov", from = "Vanadium", onAdd = {}, onCancel = {}) },
        ) { Home() }
    }

    @Test
    fun holdMenuOnAShortcut() = render("hold_menu_shortcut", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Weather.gov"), isFavorite = false, folder = null) }) { Home() }
    }

    @Test
    fun shortcutsSayWhereTheyCameFrom() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.APPS) } }
        scrollAllAppsTo("Vanadium shortcut")
        composeRule.onNodeWithText("Vanadium shortcut").assertIsDisplayed()
    }

    @Test
    fun addWebsiteSheet() = render("add_website_dark", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { AddWebsiteSheet(onAdd = { _, _ -> }, onDismiss = {}) }) { Home(screen = Screen.APPS) }
    }

    @Test
    fun addWebsiteSheetLargeText() = render("add_website_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { AddWebsiteSheet(onAdd = { _, _ -> }, onDismiss = {}) }) { Home(screen = Screen.APPS) }
    }

    @Test
    fun holdMenuOnAWebsite() = render("hold_menu_website", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { AppMenu(app("Bank"), isFavorite = false, folder = null) }) { Home() }
    }

    @Test
    fun addingAWebsiteChecksTheAddress() {
        var added: Pair<String, String>? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { AddWebsiteSheet(onAdd = { n, u -> added = n to u }, onDismiss = {}) }
        }
        composeRule.onNodeWithText("Add website").performClick()
        composeRule.onNodeWithText("Type the site's address first.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Address, like weather.gov").performTextInput("not a site")
        composeRule.onNodeWithText("Add website").performClick()
        composeRule.onNodeWithText("That doesn't look like a web address.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Address, like weather.gov").performTextClearance()
        composeRule.onNodeWithContentDescription("Address, like weather.gov").performTextInput("www.weather.gov")
        composeRule.onNodeWithText("Add website").performClick()
        assertEquals("weather.gov" to "https://www.weather.gov", added)
    }

    @Test
    fun websitesShowTheirAddress() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.APPS) } }
        composeRule.onNodeWithText("website · bank.example").assertIsDisplayed()
    }

    private val signalShortcuts = listOf(
        AppShortcut("org.signal", "new", "New message", null),
        AppShortcut("org.signal", "chat-sam", "Sam", "Open your chat with Sam"),
    )

    @Composable
    private fun SignalMenu(onOpenShortcut: (AppShortcut) -> Unit = {}) = HoldMenu(
        app = app("Signal"),
        isFavorite = true,
        canMoveUp = true,
        canMoveDown = true,
        folderNames = folders.map { it.name },
        currentFolder = null,
        onToggleFavorite = {},
        onMove = {},
        onMoveToFolder = {},
        onMoveToNewFolder = {},
        onAppInfo = {},
        onDismiss = {},
        shortcuts = signalShortcuts,
        onOpenShortcut = onOpenShortcut,
    )

    @Test
    fun holdMenuWithAppShortcuts() = render("hold_menu_app_shortcuts", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { SignalMenu() }) { Home() }
    }

    @Test
    fun holdMenuWithAppShortcutsLargeText() = render("hold_menu_app_shortcuts_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { SignalMenu() }) { Home() }
    }

    @Test
    fun tappingAnAppShortcutOpensIt() {
        var opened: AppShortcut? = null
        composeRule.setContent { HomeTheme(darkTheme = true) { SignalMenu { opened = it } } }
        composeRule.onNodeWithText("Sam").performClick()
        assertEquals("chat-sam", opened?.id)
    }

    @Test
    fun missedCallsUnderPhone() = render("missed_calls_dark", dark = true) {
        Home(favs = favorites.map { if (it.name == "Phone") it.copy(alert = "2 missed") else it })
    }

    @Test
    fun missedCallsUnderPhoneLargeText() = render("missed_calls_200_percent", dark = false, fontScale = 2f) {
        Home(favs = favorites.map { if (it.name == "Phone") it.copy(alert = "2 missed") else it })
    }

    private val workAndPrivate = listOf(
        ProfileView(
            ProfileKind.WORK,
            locked = false,
            apps = listOf(LauncherApp("org.signal/.Main#10", "Signal", profile = ProfileKind.WORK)),
        ),
        ProfileView(ProfileKind.PRIVATE, locked = true, apps = emptyList()),
    )

    @Test
    fun allAppsWithProfiles() = render(
        "all_apps_profiles",
        dark = true,
        before = { scrollAllAppsTo("Unlock") },
    ) { Home(screen = Screen.APPS, profiles = workAndPrivate) }

    @Test
    fun unlockingAPrivateSpaceAsks() {
        var toggled: ProfileKind? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Home(screen = Screen.APPS, profiles = workAndPrivate, onToggleProfileLock = { toggled = it }) }
        }
        scrollAllAppsTo("Unlock")
        composeRule.onNodeWithText("Unlock").performClick()
        assertEquals(ProfileKind.PRIVATE, toggled)
    }

    private val sysInfo = SystemInfo(
        user = "newt",
        device = "Pixel 9",
        android = "Android 16",
        build = "BP2A.250805.005",
        kernel = "6.1.124",
        uptimeMillis = ((20 * 24 + 11) * 60) * 60_000L,
        apps = 142,
        storageUsed = 157_000_000_000,
        storageTotal = 228_000_000_000,
        memoryUsed = 9_000_000_000,
        memoryTotal = 12_000_000_000,
        battery = "54%",
        launcher = "Newt Home 0.1.42",
    )

    @Test
    fun sysSheet() = render("sys_dark", dark = true) {
        WithHoldMenu(menuOpen = true, menu = { SysSheet(sysInfo, onDismiss = {}) }) { Home() }
    }

    @Test
    fun sysSheetLargeText() = render("sys_200_percent", dark = false, fontScale = 2f) {
        WithHoldMenu(menuOpen = true, menu = { SysSheet(sysInfo, onDismiss = {}) }) { Home() }
    }

    @Test
    fun tappingTheStatusLineOpensSystemInfo() {
        var tapped = false
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(onStatusTap = { tapped = true }) } }
        composeRule.onNodeWithContentDescription("Battery 54 percent, on Wi-Fi").performClick()
        assertEquals(true, tapped)
    }

    @Test
    fun theMicAsksForVoiceInput() {
        var asked = false
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(onVoice = { asked = true }) } }
        composeRule.onNodeWithContentDescription("Speak instead of typing").performClick()
        assertEquals(true, asked)
    }

    // The clean look: the same screens in plain cards and words, like Newt Phone.
    @Composable
    private fun Clean(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalHomeLook provides HomeLook.CLEAN, content = content)

    private val phoneMissed = favorites.map { if (it.name == "Phone") it.copy(alert = "2 missed") else it }

    @Test
    fun cleanHomeDark() = render("clean_home_dark", dark = true) {
        Clean { Home(favs = phoneMissed, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanHomeLight() = render("clean_home_light", dark = false) {
        Clean { Home(favs = phoneMissed, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanHomeLargeText() = render("clean_home_200_percent", dark = true, fontScale = 2f) {
        Clean { Home(favs = phoneMissed, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanHomeLargeTextOneToARow() = render("clean_home_200_percent_columns_1", dark = true, fontScale = 2f) {
        Clean { Home(favs = phoneMissed, twoAcross = false) }
    }

    // The sky picture, in every sky, with the words on solid cards in front of it.
    @Test
    fun sceneNight() = render("scene_night", dark = true) { Clean { Home(weather = sunny, scene = SkyTone.NIGHT, agenda = Agenda.Today(events)) } }

    @Test
    fun sceneDawn() = render("scene_dawn", dark = true) { Clean { Home(weather = sunny, scene = SkyTone.DAWN) } }

    @Test
    fun sceneDay() = render("scene_day", dark = true) { Clean { Home(weather = sunny, scene = SkyTone.DAY) } }

    @Test
    fun sceneDusk() = render("scene_dusk", dark = true) { Clean { Home(weather = sunny, scene = SkyTone.DUSK) } }

    @Test
    fun sceneOvercast() = render("scene_overcast", dark = true) { Clean { Home(scene = SkyTone.OVERCAST) } }

    @Test
    fun sceneRain() = render("scene_rain", dark = true) { Clean { Home(scene = SkyTone.RAIN, headsUp = "Rain likely around 3 PM", weather = sunny) } }

    @Test
    fun sceneSnow() = render("scene_snow", dark = true) { Clean { Home(scene = SkyTone.SNOW) } }

    @Test
    fun sceneStorm() = render("scene_storm", dark = true) { Clean { Home(weather = stormWarning, scene = SkyTone.STORM) } }

    @Test
    fun sceneLargeText() = render("scene_night_200_percent", dark = true, fontScale = 2f) {
        Clean { Home(favs = phoneMissed, weather = sunny, scene = SkyTone.NIGHT) }
    }

    @Test
    fun sceneNoFavoritesYet() = render("scene_no_favorites", dark = true) { Clean { Home(favs = emptyList(), scene = SkyTone.NIGHT) } }

    // Light mode and the terminal look keep their plain ground.
    @Test
    fun sceneIsDarkOnly() = render("scene_light_is_plain", dark = false) { Clean { Home(scene = SkyTone.NIGHT) } }

    @Test
    fun cleanCommand() = render("clean_command_dark", dark = true) {
        Clean { Home(view = commandResults("timer 10", "start a 10 min timer", ready = true), query = "timer 10") }
    }

    @Test
    fun cleanCommandIncompleteLight() = render("clean_command_incomplete_light", dark = false) {
        Clean { Home(view = commandResults("timer", "how long? like timer 10, timer 90s or timer 1h 30m", ready = false), query = "timer") }
    }

    @Test
    fun cleanFolders() = render("clean_folders_dark", dark = true) { Clean { Home(screen = Screen.FOLDERS) } }

    @Test
    fun cleanFoldersLargeText() = render("clean_folders_200_percent", dark = false, fontScale = 2f) {
        Clean { Home(screen = Screen.FOLDERS) }
    }

    @Test
    fun cleanAllApps() = render("clean_all_apps_dark", dark = true) {
        Clean { Home(screen = Screen.APPS, profiles = workAndPrivate) }
    }

    @Test
    fun cleanAllAppsLight() = render("clean_all_apps_light", dark = false) { Clean { Home(screen = Screen.APPS) } }

    @Test
    fun cleanHelpSheet() = render("clean_help_dark", dark = true) {
        Clean {
            WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = {}, onDismiss = {}, onSwitchLook = {}, onSwitchButtons = {}) }) { Home() }
        }
    }

    @Test
    fun cleanHoldMenu() = render("clean_hold_menu_dark", dark = true) {
        Clean { WithHoldMenu(menuOpen = true, menu = { SignalMenu() }) { Home() } }
    }

    @Test
    fun cleanHoldMenuLargeText() = render("clean_hold_menu_200_percent", dark = false, fontScale = 2f) {
        Clean { WithHoldMenu(menuOpen = true, menu = { SignalMenu() }) { Home() } }
    }

    @Test
    fun cleanFolderMenu() = render("clean_folder_menu_light", dark = false) {
        Clean {
            WithHoldMenu(
                menuOpen = true,
                menu = {
                    FolderMenu(
                        name = "Games",
                        appCount = 1,
                        otherNames = listOf("AI", "Blind tools", "Productivity"),
                        canMoveUp = true,
                        canMoveDown = true,
                        onRename = {},
                        onMove = {},
                        onDelete = {},
                        onDismiss = {},
                    )
                },
            ) { Home() }
        }
    }

    @Test
    fun cleanDaySheet() = render("clean_day_dark", dark = true) {
        Clean { WithHoldMenu(menuOpen = true, menu = { DaySheet() }) { Home(agenda = Agenda.Today(events)) } }
    }

    @Test
    fun cleanDaySheetLight() = render("clean_day_light", dark = false) {
        Clean { WithHoldMenu(menuOpen = true, menu = { DaySheet() }) { Home(agenda = Agenda.Today(events)) } }
    }

    @Test
    fun cleanSysSheet() = render("clean_sys_dark", dark = true) {
        Clean { WithHoldMenu(menuOpen = true, menu = { SysSheet(sysInfo, onDismiss = {}) }) { Home() } }
    }

    @Test
    fun cleanSysSheetLargeText() = render("clean_sys_200_percent", dark = false, fontScale = 2f) {
        Clean { WithHoldMenu(menuOpen = true, menu = { SysSheet(sysInfo, onDismiss = {}) }) { Home() } }
    }

    @Test
    fun cleanShortcutButtonsOpenShortcuts() {
        var opened: AppShortcut? = null
        composeRule.setContent { HomeTheme(darkTheme = true) { Clean { SignalMenu { opened = it } } } }
        composeRule.onNodeWithText("Sam").performClick()
        assertEquals(signalShortcuts.first { it.label == "Sam" }, opened)
    }

    @Test
    fun cleanBatteryGettingLow() = render("clean_battery_getting_low_dark", dark = true) {
        Clean { Home(status = DeviceStatus(battery = 24, connection = Connection.MOBILE)) }
    }

    @Test
    fun cleanBatteryLowLight() = render("clean_battery_low_light", dark = false) {
        Clean { Home(status = DeviceStatus(battery = 9, connection = Connection.WIFI, flashlight = true)) }
    }

    @Test
    fun cleanBatteryCharging() = render("clean_battery_charging_dark", dark = true) {
        Clean { Home(status = DeviceStatus(battery = 71, charging = true, connection = Connection.WIFI)) }
    }

    @Test
    fun terminalBatteryGettingLow() = render("battery_getting_low_light", dark = false) {
        Home(status = DeviceStatus(battery = 24, connection = Connection.WIFI))
    }

    @Test
    fun theBarHasTheTimeOnlyWhenTheBigClockIsHidden() {
        var screen by mutableStateOf(Screen.HOME)
        var typing by mutableStateOf(false)
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                Home(screen = screen, view = if (typing) results("s") else HomeView.Favorites, query = if (typing) "s" else "")
            }
        }
        // Home, at rest: the big clock has the time, so the bar doesn't say it twice.
        composeRule.onNodeWithContentDescription("Battery 54 percent, on Wi-Fi").assertExists()
        typing = true
        composeRule.onNodeWithContentDescription("13:22, Battery 54 percent, on Wi-Fi").assertExists()
        typing = false
        screen = Screen.APPS
        composeRule.onNodeWithContentDescription("13:22, Battery 54 percent, on Wi-Fi").assertExists()
    }

    @Test
    fun timeOffKeepsTheTimeOutOfTheBar() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.APPS, timeInBar = false) } }
        composeRule.onNodeWithContentDescription("Battery 54 percent, on Wi-Fi").assertExists()
    }

    @Test
    fun barWithTimeAndVpn() = render("bar_time_vpn_dark", dark = true) {
        Home(screen = Screen.FOLDERS, status = DeviceStatus(battery = 54, connection = Connection.WIFI, vpn = true))
    }

    @Test
    fun barWithTimeAndVpnLargeText() = render("bar_time_vpn_200_percent", dark = false, fontScale = 2f) {
        Home(screen = Screen.FOLDERS, status = DeviceStatus(battery = 54, connection = Connection.WIFI, vpn = true))
    }

    @Test
    fun cleanBarWithTimeAndVpn() = render("clean_bar_time_vpn_dark", dark = true) {
        Clean { Home(screen = Screen.FOLDERS, status = DeviceStatus(battery = 54, connection = Connection.WIFI, vpn = true)) }
    }

    @Test
    fun cleanBarWithTimeAndVpnLargeText() = render("clean_bar_time_vpn_200_percent", dark = false, fontScale = 2f) {
        Clean { Home(screen = Screen.FOLDERS, status = DeviceStatus(battery = 54, charging = true, connection = Connection.MOBILE, vpn = true)) }
    }

    @Test
    fun cleanLookUsesWords() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Clean { Home() } } }
        // No `~$ ls favs` line, and no title on screen either (it's the only list on home), but
        // TalkBack still finds a Favorites heading. And the search field's own wording.
        composeRule.onNodeWithText("Favorites").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Favorites").assert(isHeading())
        composeRule.onNodeWithText("Search, or type help", useUnmergedTree = true).assertExists()
    }

    @Test
    fun theCommandsSheetSwitchesTheLook() {
        var switched = false
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = {}, onDismiss = {}, onSwitchLook = { switched = true }) }) { Home() }
            }
        }
        composeRule.onNodeWithText("Clean look").performScrollTo().assertIsOff().performClick()
        assertEquals(true, switched)
    }

    @Test
    fun swipingDownClosesAllApps() {
        var went: Screen? = null
        composeRule.setContent { HomeTheme(darkTheme = true) { Home(screen = Screen.APPS, onScreen = { went = it }) } }
        composeRule.onNodeWithTag(ALL_APPS_LIST).performTouchInput { swipeDown() }
        assertEquals(Screen.HOME, went)
    }

    @Test
    fun swipingDownClosesASheet() {
        var closed = false
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = {}, onDismiss = { closed = true }) }) { Home() }
            }
        }
        // A real-sized drag: the title alone is too short to count as one.
        composeRule.onNodeWithText("Commands").performTouchInput { swipeDown(startY = centerY, endY = centerY + 1200f, durationMillis = 400) }
        assertEquals(true, closed)
    }

    @Test
    fun tappingAnAppOpensIt() {
        var opened: LauncherApp? = null
        var went: Screen? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Home(onOpen = { opened = it }, onScreen = { went = it }) }
        }
        composeRule.onNodeWithText("Signal").assertIsDisplayed().performClick()
        assertEquals("Signal", opened?.name)
        composeRule.onNodeWithContentDescription("All apps").performClick()
        assertEquals(Screen.APPS, went)
        composeRule.onNodeWithContentDescription("Folders").performClick()
        assertEquals(Screen.FOLDERS, went)
    }

    @Test
    fun foldersOpenAndCloseInPlace() {
        var opened: LauncherApp? = null
        var toggled: String? = null
        var went: Screen? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                Home(
                    screen = Screen.FOLDERS,
                    onOpen = { opened = it },
                    onToggleFolder = { toggled = it },
                    onScreen = { went = it },
                )
            }
        }
        composeRule.onNodeWithText("Proton Mail").performClick()
        assertEquals("Proton Mail", opened?.name)
        composeRule.onNodeWithText("Games/").performClick()
        assertEquals("Games", toggled)
        composeRule.onNodeWithContentDescription("Home").performClick()
        assertEquals(Screen.HOME, went)
    }

    @Test
    fun allAppsListsEveryApp() {
        var went: Screen? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Home(screen = Screen.APPS, onScreen = { went = it }) }
        }
        composeRule.onNodeWithText("Camera").assertIsDisplayed()
        composeRule.onNodeWithText("Magnifier").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Home").performClick()
        assertEquals(Screen.HOME, went)
    }

    @Test
    fun bootTypeOutEndsWithTheClockShowing() {
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                HomeScreen(
                    clock = "13:22",
                    date = "Fri, Oct 9",
                    view = HomeView.Favorites,
                    favorites = favorites,
                    folders = folders,
                    openFolder = null,
                    allApps = apps,
                    query = "",
                    opening = null,
                    onQueryChange = {},
                    onSubmit = {},
                    onOpen = {},
                    onHold = {},
                    onToggleFolder = {},
                    onHoldFolder = {},
                    onNewFolder = {},
                    onClock = {},
                    onDate = {},
                    bootKey = 1,
                    animateBoot = true,
                )
            }
        }
        // The test clock runs the type-out to the end before checking.
        composeRule.onNodeWithText("13:22").assertIsDisplayed()
        composeRule.onNodeWithText("Signal").assertIsDisplayed()
    }

    @Test
    fun newFolderNeedsAName() {
        var made: String? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                NewFolderSheet(existingNames = listOf("Games"), onCreate = { made = it }, onDismiss = {})
            }
        }
        composeRule.onNodeWithText("Make folder").performClick()
        composeRule.onNodeWithText("Type a name first.").assertIsDisplayed()
        assertEquals(null, made)
        composeRule.onNodeWithContentDescription("Folder's name").performTextInput("  games ")
        composeRule.onNodeWithText("There's already a folder called games.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Folder's name").performTextClearance()
        composeRule.onNodeWithContentDescription("Folder's name").performTextInput("  Music  and podcasts ")
        composeRule.onNodeWithText("Make folder").performClick()
        assertEquals("Music and podcasts", made)
    }

    private fun showHelp(onPick: (String) -> Unit = {}) = composeRule.setContent {
        HomeTheme(darkTheme = true) {
            WithHoldMenu(menuOpen = true, menu = { HelpSheet(Commands.HELP, onPick = onPick, onDismiss = {}, onSwitchLook = {}) }) { Home() }
        }
    }

    @Test
    fun helpGroupsCommandsByTopic() {
        showHelp()
        composeRule.onNodeWithText("Time").assertExists()
        composeRule.onNodeWithText("People").performScrollTo().assertExists()
        composeRule.onNodeWithText("Apps & look").performScrollTo().assertExists()
    }

    @Test
    fun tappingACommandShowsItsLineAndTryOnlyFillsThePrompt() {
        val picked = mutableListOf<String>()
        showHelp(onPick = { picked += it })
        composeRule.onNodeWithText("Try").assertDoesNotExist()
        composeRule.onNodeWithText("timer 10").performClick()
        composeRule.onNodeWithText("A 10 minute timer. Also timer 90s, timer 1h 30m").assertExists()
        assertEquals(emptyList<String>(), picked)
        composeRule.onNodeWithText("Try").performClick()
        assertEquals(listOf("timer 10"), picked)
    }

    @Test
    fun findACommandFilters() {
        showHelp()
        composeRule.onNode(hasSetTextAction() and hasText("Find a command")).performTextInput("wif")
        composeRule.onNodeWithText("wifi").assertExists()
        composeRule.onNodeWithText("timer 10").assertDoesNotExist()
    }

    @Test
    fun findACommandWithNoMatchSaysSo() {
        showHelp()
        composeRule.onNode(hasSetTextAction() and hasText("Find a command")).performTextInput("zz")
        composeRule.onNodeWithText("No command matches").assertExists()
        composeRule.onNodeWithText("Clean look").performScrollTo().assertExists()
    }

    @Test
    fun holdMenuRowsAreButtonsAndOpenTheirPage() {
        composeRule.setContent { HomeTheme(darkTheme = true) { AppMenu(app("Signal"), isFavorite = true, folder = null) } }
        composeRule.onNodeWithText("Unfavorite").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        composeRule.onNodeWithText("Move to folder").performClick()
        composeRule.onNodeWithText("New folder").assertExists()
    }

    @Test
    fun removingAWebsiteComesLast() {
        composeRule.setContent { HomeTheme(darkTheme = true) { AppMenu(app("Bank"), isFavorite = false, folder = null) } }
        val hide = composeRule.onNodeWithText("Hide").fetchSemanticsNode().boundsInRoot
        val remove = composeRule.onNodeWithText("Remove website").fetchSemanticsNode().boundsInRoot
        assertTrue("Remove comes last", remove.top >= hide.bottom)
    }

    @Test
    fun holdMenuCloseXCloses() {
        var closed = false
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                HoldMenu(
                    app = app("Signal"), isFavorite = false, canMoveUp = false, canMoveDown = false, folderNames = emptyList(),
                    currentFolder = null, onToggleFavorite = {}, onMove = {}, onMoveToFolder = {}, onMoveToNewFolder = {},
                    onAppInfo = {}, onDismiss = { closed = true },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Close menu").performClick()
        assertTrue(closed)
        // No Cancel box any more: ✕, back, swiping down and tapping outside close it.
        composeRule.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test
    fun cleanNextEventIsACardWithACountdown() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Clean { Home(agenda = Agenda.Today(events)) } } }
        composeRule.onNodeWithText("NEXT · IN 3 H", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("15:00 Dentist", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("+2 more today", useUnmergedTree = true).assertExists()
    }

    @Test
    fun cleanFavoritesAreTwoColumnTilesWithAMissedPill() {
        val withMissed = favorites.mapIndexed { i, a -> if (i == 0) a.copy(alert = "2 missed") else a }
        composeRule.setContent { HomeTheme(darkTheme = true) { Clean { Home(favs = withMissed) } } }
        composeRule.onNodeWithText("2 missed", useUnmergedTree = true).assertExists()
        val first = composeRule.onNodeWithText(withMissed[0].name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val second = composeRule.onNodeWithText(withMissed[1].name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val width = composeRule.onRoot().fetchSemanticsNode().size.width
        // Same row: a name with "2 missed" under it sits a little higher than one without.
        assertTrue("side by side", second.left >= width / 2f && second.top < first.bottom && second.bottom > first.top)
    }

    private val oneMissed get() = favorites.mapIndexed { i, a -> if (i == 0) a.copy(alert = "2 missed") else a }

    @Test
    fun iceHome() = render("ice_home_dark", dark = true, ice = true) {
        Home(favs = oneMissed, weather = sunny, agenda = Agenda.Today(events))
    }

    @Test
    fun iceHomeLargeText() = render("ice_home_200_percent", dark = true, fontScale = 2f, ice = true) {
        Home(favs = oneMissed, weather = sunny, agenda = Agenda.Today(events))
    }

    @Test
    fun iceCleanHome() = render("ice_clean_home_dark", dark = true, ice = true) {
        Clean { Home(favs = oneMissed, weather = sunny, agenda = Agenda.Today(events)) }
    }

    @Test
    fun iceCleanHomeLargeText() = render("ice_clean_home_200_percent", dark = true, fontScale = 2f, ice = true) {
        Clean { Home(favs = oneMissed, weather = sunny, agenda = Agenda.Today(events)) }
    }

    @Test
    fun iceCleanScene() = render("ice_clean_scene_night", dark = true, ice = true) {
        Clean { Home(favs = oneMissed, weather = sunny, scene = SkyTone.NIGHT, agenda = Agenda.Today(events)) }
    }

    // Black ICE's own backgrounds: every sky over the city, and the terminal look's floor grid.
    @Test
    fun iceSceneDawn() = render("ice_scene_dawn", dark = true, ice = true) { Clean { Home(weather = sunny, scene = SkyTone.DAWN) } }

    @Test
    fun iceSceneDay() = render("ice_scene_day", dark = true, ice = true) { Clean { Home(weather = sunny, scene = SkyTone.DAY) } }

    @Test
    fun iceSceneDusk() = render("ice_scene_dusk", dark = true, ice = true) { Clean { Home(weather = sunny, scene = SkyTone.DUSK) } }

    @Test
    fun iceSceneOvercast() = render("ice_scene_overcast", dark = true, ice = true) { Clean { Home(scene = SkyTone.OVERCAST) } }

    @Test
    fun iceSceneRain() = render("ice_scene_rain", dark = true, ice = true) {
        Clean { Home(scene = SkyTone.RAIN, headsUp = "Rain likely around 3 PM", weather = sunny) }
    }

    @Test
    fun iceSceneSnow() = render("ice_scene_snow", dark = true, ice = true) { Clean { Home(scene = SkyTone.SNOW) } }

    @Test
    fun iceSceneStorm() = render("ice_scene_storm", dark = true, ice = true) { Clean { Home(weather = stormWarning, scene = SkyTone.STORM) } }

    @Test
    fun iceGrid() = render("ice_grid_dark", dark = true, ice = true) {
        Home(favs = oneMissed, weather = sunny, scene = SkyTone.NIGHT, agenda = Agenda.Today(events))
    }

    /** At big text the list fills the screen, so the grid steps aside: no line behind a word. */
    @Test
    fun iceGridLargeText() = render("ice_grid_200_percent", dark = true, fontScale = 2f, ice = true) {
        Home(favs = oneMissed, weather = sunny, scene = SkyTone.NIGHT, agenda = Agenda.Today(events))
    }

    /** The grid is Black ICE's: Tokyo Night's terminal look stays as it was. */
    @Test
    fun gridIsIceOnly() = render("grid_tokyo_is_plain", dark = true) { Home(favs = oneMissed, scene = SkyTone.NIGHT) }

    @Test
    fun iceFolders() = render("ice_folders_dark", dark = true, ice = true) { Clean { Home(screen = Screen.FOLDERS) } }

    @Test
    fun iceAllApps() = render("ice_all_apps_dark", dark = true, ice = true) { Home(screen = Screen.APPS) }

    @Test
    fun iceSearch() = render("ice_search_dark", dark = true, ice = true) { Home(view = results("s"), query = "s") }

    @Test
    fun iceCommand() = render("ice_command_dark", dark = true, ice = true) {
        Home(view = commandResults("timer 10", "start a 10 min timer", ready = true), query = "timer 10")
    }

    @Test
    fun iceHelpSheet() = render("ice_help_dark", dark = true, ice = true) {
        WithHoldMenu(
            menuOpen = true,
            menu = {
                HelpSheet(Commands.HELP, onPick = {}, onDismiss = {}, onSwitchLook = {}, onSwitchButtons = {}, switches = { it.defaultOn || it == HomeSwitch.ICE }, onSwitch = { _, _ -> })
            },
        ) { Home() }
    }

    /** Light mode has no Black ICE: it stays Tokyo Night Day. */
    @Test
    fun iceLeavesLightModeAlone() = render("ice_light_is_tokyo_day", dark = false, ice = true) { Home() }

    @Test
    fun cleanHomeTilesDark() = render("clean_home_tiles_dark", dark = true) {
        Clean { Home(favs = favorites.mapIndexed { i, a -> if (i == 0) a.copy(alert = "2 missed") else a }, weather = sunny, agenda = Agenda.Today(events)) }
    }

    @Test
    fun cleanHomeTilesLargeText() = render("clean_home_tiles_200_percent", dark = false, fontScale = 2f) {
        Clean { Home(favs = favorites.mapIndexed { i, a -> if (i == 0) a.copy(alert = "2 missed") else a }, weather = sunny, agenda = Agenda.Today(events)) }
    }

    private fun favoriteBoundsAtLargeText(twoAcross: Boolean): Pair<androidx.compose.ui.geometry.Rect, androidx.compose.ui.geometry.Rect> {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                HomeTheme(darkTheme = true) { Clean { Home(twoAcross = twoAcross) } }
            }
        }
        val first = composeRule.onNodeWithText(favorites[0].name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val second = composeRule.onNodeWithText(favorites[1].name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        return first to second
    }

    @Test
    fun cleanFavoritesStayTwoToARowAtLargeText() {
        val (first, second) = favoriteBoundsAtLargeText(twoAcross = true)
        val width = composeRule.onRoot().fetchSemanticsNode().size.width
        assertTrue("side by side", second.left >= width / 2f && second.top < first.bottom)
    }

    @Test
    fun columnsOneStacksFavoritesOneToARowAtLargeText() {
        val (first, second) = favoriteBoundsAtLargeText(twoAcross = false)
        assertTrue("one to a row", second.top > first.bottom)
    }

    // The redesigned top of the clean home screen: sky colors, the newt, and small tiles.
    private val eight = apps.take(8).map { if (it.name == "Phone") it.copy(alert = "2 missed") else it }

    @Test
    fun cleanHomeBigTilesDark() = render("clean_home_big_tiles_dark", dark = true) {
        Clean { Home(favs = phoneMissed, weather = sunny, agenda = Agenda.Today(events), bigTiles = true) }
    }

    @Test
    fun cleanHomeNewtSunnyDay() = render("clean_home_newt_day_dark", dark = true) {
        SkyTheme(SkyTone.DAY) { Clean { Home(favs = eight, weather = sunny, agenda = Agenda.Today(events), newtMood = NewtMood.SUNNY) } }
    }

    @Test
    fun cleanHomeNewtRainSoonDusk() = render("clean_home_newt_rain_dark", dark = true) {
        SkyTheme(SkyTone.RAIN) {
            Clean { Home(favs = eight, weather = sunny.copy(condition = "RAIN"), headsUp = "Rain likely around 4 PM", agenda = Agenda.Today(events), newtMood = NewtMood.RAIN_SOON) }
        }
    }

    @Test
    fun cleanHomeNewtDuskLight() = render("clean_home_newt_dusk_light", dark = false) {
        SkyTheme(SkyTone.DUSK) { Clean { Home(favs = eight, weather = sunny, agenda = Agenda.Today(events), newtMood = NewtMood.LORDS_DAY) } }
    }

    @Test
    fun cleanHomeNewtSleeping() = render("clean_home_newt_night_dark", dark = true) {
        Clean { Home(favs = eight, newtMood = NewtMood.SLEEPING) }
    }

    @Test
    fun cleanHomeNewtStormLowBattery() = render("clean_home_newt_storm_dark", dark = true) {
        SkyTheme(SkyTone.STORM) {
            Clean { Home(favs = eight, weather = stormWarning, status = DeviceStatus(battery = 9, connection = Connection.WIFI), newtMood = NewtMood.LOW_BATTERY) }
        }
    }

    @Test
    fun cleanHomeNewtLargeText() = render("clean_home_newt_200_percent", dark = true, fontScale = 2f) {
        SkyTheme(SkyTone.DUSK) { Clean { Home(favs = eight, weather = sunny, agenda = Agenda.Today(events), newtMood = NewtMood.CHARGING) } }
    }

    @Test
    fun eightSmallFavoritesFitWithoutScrolling() {
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(favs = eight, weather = sunny, agenda = Agenda.Today(events), newtMood = NewtMood.SUNNY) } }
        }
        composeRule.onNodeWithText(eight.last().name, useUnmergedTree = true).assertIsDisplayed()
        val last = composeRule.onNodeWithText(eight.last().name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val buttons = composeRule.onNodeWithContentDescription("All apps").fetchSemanticsNode().boundsInRoot
        assertTrue("the last favorite is above the buttons", last.bottom <= buttons.top)
    }

    @Test
    fun tappingTheNewtShowsThePhoneStatus() {
        var tapped = false
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(newtMood = NewtMood.RAIN_SOON, onStatusTap = { tapped = true }) } }
        }
        composeRule.onNodeWithContentDescription("Newt: rain soon").performClick()
        assertTrue(tapped)
    }

    @Test
    fun theNewtSaysRainSoonOnce() {
        composeRule.setContent {
            HomeTheme(darkTheme = true) {
                Clean { Home(weather = sunny, headsUp = "Rain likely around 4 PM", newtMood = NewtMood.RAIN_SOON) }
            }
        }
        // The heads-up line already says it in words: no word under the newt, but TalkBack still hears it.
        composeRule.onNodeWithText("rain soon", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Newt: rain soon").assertExists()
    }

    @Test
    fun theNewtKeepsWordsTheWeatherIconDoesntSay() {
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(weather = sunny, newtMood = NewtMood.SUNNY) } }
        }
        // The weather line is only an icon and numbers, so "sunny" stays in words.
        composeRule.onNodeWithText("sunny", useUnmergedTree = true).assertExists()
    }

    @Test
    fun cleanAllAppsHasATopBar() {
        var went: Screen? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(screen = Screen.APPS, onScreen = { went = it }) } }
        }
        composeRule.onNodeWithText("All apps").assert(isHeading())
        composeRule.onNodeWithContentDescription("Letter grid").performClick()
        composeRule.onNodeWithContentDescription("Back to all apps").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to home").performClick()
        assertEquals(Screen.HOME, went)
    }

    @Test
    fun cleanAllAppsTopBarLargeText() = render("clean_all_apps_200_percent", dark = true, fontScale = 2f) {
        Clean { Home(screen = Screen.APPS) }
    }

    @Test
    fun theOpenFolderHasAnOptionsButton() {
        var held: String? = null
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(screen = Screen.FOLDERS, onHoldFolder = { held = it }) } }
        }
        // Only the open folder (Productivity) gets ⋮, so holding is never the only way in.
        composeRule.onNodeWithContentDescription("Options for Games").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Options for Productivity").performClick()
        assertEquals("Productivity", held)
    }

    @Test
    fun theFolderTipShowsOnceAndCloses() {
        var done = false
        composeRule.setContent {
            HomeTheme(darkTheme = true) { Clean { Home(screen = Screen.FOLDERS, folderTip = true, onFolderTipDone = { done = true }) } }
        }
        composeRule.onNodeWithText("Press and hold a folder to rename, move or delete it").assertExists()
        composeRule.onNodeWithContentDescription("Close tip").performClick()
        assertTrue(done)
    }

    @Test
    fun theFolderTipIsGoneOnceDone() {
        composeRule.setContent { HomeTheme(darkTheme = true) { Clean { Home(screen = Screen.FOLDERS) } } }
        composeRule.onNodeWithText("Press and hold a folder to rename, move or delete it").assertDoesNotExist()
    }

    @Test
    fun cleanFoldersWithTip() = render("clean_folders_tip_dark", dark = true) {
        Clean { Home(screen = Screen.FOLDERS, folderTip = true) }
    }
}
