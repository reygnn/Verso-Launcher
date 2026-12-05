# Bugs

Known faulty behaviour, in Verso or upstream (Android, One UI). An entry leaves this file with
its fix. Deliberate choices that only look like bugs are in `CAVEATS.md`.

## Verso

### Favorites without room vanish silently

Home does not scroll. Where the favorites do not all fit (large `home` sizes, a large display
size, a tablet on its side), the lowest ones get no height: they cannot be tapped, TalkBack does
not reach them, and nothing says so. `~verify` reads the file, not the screen. With `home align`
top those are the last favorites, with bottom the first ones (the last ones again with
`home favorites follow align = false`). Seen on a Galaxy A17 with eight
favorites at Kolibri's former spacing of 0.6 (December 2026). Workaround: fewer favorites,
smaller sizes or less `spacing`.

### A dead key loses its accent on home

Typing on a hardware keyboard on the front page opens the drawer with the typed character in the
command line. A dead key that starts the typing (an accent waiting for its letter) loses its
accent there.

### Keys go nowhere in `?`

In the recent apps (`?`) the command line has no focus: a hardware keyboard types nothing until
the line is tapped.

## Upstream

### One UI reports no wallpaper colours

One UI shows even a still image through its own live wallpaper service, which reports no
colours (One UI 8 and 8.5, October 2026). Without `WallpaperColors`' dark-text hint the text
stays white with its dark outline: on a Samsung phone it is never black. Readable on a light
wallpaper, so Verso keeps it.

### Samsung's clock opens its alarms only for an app with `SET_ALARM`

Without the permission the double-tap on the clock says no app is there. Workaround in Verso:
it declares "set an alarm" and never uses it; the system grants it at install, with no prompt.

### Samsung's TalkBack ignores the pane title after a page turn

It speaks the element that gets focus, not the page's title. Workaround in Verso: the search
field says "Search all apps" (its visible ">" would be read as "greater than") and the list
names itself ("Recent apps", "All apps").
