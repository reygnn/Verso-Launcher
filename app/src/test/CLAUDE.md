# CLAUDE.md (test source set)

What tests exist, what is left out on purpose, and where a new one goes. The patterns themselves
are in `java/com/github/reygnn/verso_launcher/TESTING_CONVENTIONS.kt` — read it before touching
any test. A test's backtick name says what it checks; this file only maps the classes.

The baseline (JVM first, pure logic outside Android classes) comes from `~/.claude/CLAUDE.md`;
this project leaves out its stack on purpose: no coroutines, no MockK, no Turbine.

---

## What exists

JVM tests: `./gradlew testDebugUnitTest`; only the source scans: `./gradlew sourceScanTest`.
Robolectric classes are marked (R).

```
Pure logic
  LauncherLogicTest        the mode a prompt opens, the hint of an empty list
  LabelsTest               foldLabel (Turkish, İ, NFC, final sigma), what of a name or a tag is
                           stored: look-alike characters, lone surrogates, the cuts
  SearchTest               search (accents, đ ł ø ß, other scripts' marks), the ranking, the star
                           prefix, tags and their package fallback
  AppListsTest             custom names, Collator sort, favorites, default favorites, recents,
                           the tags in use
  CommandsTest             the "~" commands and their abbreviations
  PromptInputTest          the character a key types, a pasted run
  LauncherRowsTest         rowsFor per mode; drawerView: the anchor, the empty hint, Enter and
                           a tap on one view
  LauncherActionsTest      Enter and tap decisions
  SwipeGestureTest         the page drag and Kolibri's flick thresholds
  PageStateTest            the page turn's state: where an opening drawer starts from, what a
                           drag comes to, every turn letting go of the page, the side after a
                           mode change
  HomeStyleTest            sizes, luminance, outline thresholds, battery, AppStatus
  VersoConfigTest          equality as file content
  ConfigTextTest           the config file the user writes: its lines, the apps they name
                           (key, package, folded label), readCapped (the file's
                           bounded read)
  HomeLookTest             the "home" lines: Kolibri with none, the Punkt block, each key, every
                           line that sets nothing a bad line
  ConfigFuzzTest           the file and the app labels at random, 500 seeds in eleven locales,
                           through what runs on main without a catch: no throw from the
                           parse to the rows, every line an entry or reported, every tag
                           drills in, every app found by its name, the home cache whole
  AppEntryTest             the config key: keyOf and parseKey
  EnumerationTest          the enumeration with faked profiles: missing, incomplete, status
  AppsTest (R)             the default favorites' candidates against Robolectric's package
                           manager: launcher keys, the default SMS app first, a slot that throws;
                           the badge's cache across a language change
  TapGuardTest, GuardTest  the stale-click guard; hard rule 2's backstop
  StrictModeLogTest (R)    the daily-driver build's StrictMode log: the calendar's day left
                           out, every other violation kept
  CachedFavoritesTest      home-cache.txt as the process keeps it: one read, handed to the live
                           window; a write only when home differs from the file, also when the
                           first list is faster than the read; a read that throws
  AppChangesTest           when a package or profile change becomes a refresh: in front (the
                           settle timer), behind another app, across a pause, an incomplete load

State and threads (manual queues)
  LauncherStateTest        the concurrency rules: refreshes and taps interleaved; the
                           config resolved against each list; the default favorites;
                           recents.txt and usage.txt carried by a refresh, the "%" order
  LaunchHistoryTest        the launches on their own: what is read, what a merge brings, when
                           a file is written
  WallpaperPaletteTest     the palette's question against the colour listener
  WallpaperSystemTest (R)  the system side, a fake WallpaperManager: the dark-text hint, no colours
                           as dark, a lock-screen change ignored, the unwatch

Files (real temp files)
  ConfigFileTest           the user's config file at its fixed place: none, empty, bad lines,
                           past the cap — never a throw
  DrawerOrderTest, HomeCacheTest, UsageLogTest, RecentsLogTest   the app's disposable files
  DisposableFileTest       the read and the write they share: absent, past the cap, a parse
                           that throws, the rename

The window (R)
  MainActivityFlowsTest    the real Activity: the config file from the first frame and read
                           again by ~restart only, "%", ~restart and recreation
  MainActivityAppsTest     the real Activity with apps listed: home and its cache from the first
                           list and across a recreation, package changes and a profile broadcast
                           heard by the process and collected in front, behind and across a
                           pause
  PageTurnTest, SwipeFrameTest   the page turn on real views and real MotionEvents
  AppLauncherTest          a launch or "App info" refused, gone or paused: a word, never a crash
  AppDrawerTest            the back page, its list and its prompt together: rows, empty hints,
                           TalkBack, the tap guard, Enter and keys, the clear button, insets
  VerifyRowsTest           the words of each "~verify" row, and a wrapped row recycled as one line
  HomePageAccessibilityTest, HomePageStartGuardTest, HomePageLocaleTest
                           the home page: TalkBack, guarded intents, ar-EG digits
  HomePageLookTest         the home page built from a HomeLook: the lines in order, sizes and
                           weights, the favorites' alignment and spacing
  OutlinedViewsTest        the outlines drawn into a bitmap (native graphics): stroke under
                           the fill, colours given back, no redraw loop, the icon's layers

Source scans
  SourceGuardTest          only what neither a type nor a test reaches (hard rules 5, 7, 16,
                           configChanges, SET_ALARM the one permission, R8 keeping names),
                           and the conventions: a reason
                           above every @Suppress, a log in every catch, no thread outside
                           VersoApp, no Error caught, the baselines' counts, English
                           comments. Each convention is a detector with a test of its own
                           on fixtures; this file is left out of the scans that would see
                           its fixtures
  ReadmeStylesTest         every "home" line of README.md's styles parses
  CommentLinkTest          links in comments, KDoc or not, and code names in the Markdown
                           files that name code which is gone, or a test from code that ships
```

When the scans run, and why, is described at `sourceScanTest` in `app/build.gradle.kts`. A new
scan goes into `sourceScans` there, and a file it reads into the inputs of `sourceScanTest`.

Helpers: `TestLauncherState.kt`, `TestConfigs.kt`, `TestApps.kt`, `ViewTrees.kt`,
`DefaultLocaleRule.kt`, `TestLauncherActivities.kt`. The unreadable-file cases of `UsageLogTest`,
`RecentsLogTest`, `HomeCacheTest`, `DrawerOrderTest` and `ConfigFileTest` use `chmod`; run as root,
which reads the file anyway, they are skipped.

No instrumented tests: everything runs on the JVM.

---

## Deliberately not

- **No mocks.** Android-bound collaborators are functions (`LauncherState`'s `io`/`main`/…);
  tests pass lambdas and fakes.
  If a real need appears: MockK, never Mockito.
- **No coroutines**, so no `MainDispatcherRule`, `runTest` or Turbine: two manual FIFO queues
  make every interleaving deterministic.
- **Few Activity tests.** `MainActivity` is glue; its decisions live in `LauncherLogic` and
  `LauncherState`; the config file's format is `ConfigText`'s, pure.
- **No MediaStore model.** The config file is a plain file at a fixed place; nothing of Verso
  uses MediaStore.

---

## Where a new test goes

- Start from a template: pure logic `SearchTest`; threads and state `LauncherStateTest`
  (its queue harness, `testLauncherState`); files `ConfigFileTest`; a widget `AppDrawerTest`.
- A new `~` command: `CommandsTest`; a new sigil: `LauncherLogicTest`; either one also
  `LauncherActionsTest` and `LauncherRowsTest`.
- Search or fold: `SearchTest` or `LabelsTest`, with a Turkish case; sort: `AppListsTest`, with a
  German and a Swedish one.
- The config file's format: `ConfigTextTest`, and the files users already have must still read.
  A character that broke a fold, a cut or a key goes into the pieces of `ConfigFuzzTest` too.
- When the config file is read: `ConfigFileTest` for the read itself, `MainActivityFlowsTest` for
  when (the first state, `~restart`).

---

## Paid for already

- **A test that pins the bug:** "İ" asserted to fold to "i" + a combining dot — the bug that made
  "iş" miss "İşCep". When a fix breaks a test, ask first whether the test encoded the defect.
- **A test that passes for any threshold:** greys at 0.09 and 0.60 held for every threshold in
  between. Pin a boundary from both sides.
- **A fixture that mirrors production:** a re-implemented sort cannot show the sort's bug.
- **Mutation-check every fix:** revert it, watch the new test fail, restore.
