# Changelog

The topmost section is published as the plugin's change notes.

## 1.*.*

## 1.1.0

- The default shortcut is <kbd>Alt+S</kbd> (<kbd>Ctrl+Opt+T</kbd> on macOS) instead of <kbd>Ctrl+Alt+F2</kbd>, which switches virtual consoles on Linux and needs <kbd>Fn</kbd> on Mac laptops. A shortcut changed in the keymap is kept.
- Search results form a single list ordered by how well each tool window matches, so the best match is selected first.
- Recent lists hidden tool windows by when they were last used, and the history survives IDE restarts.
- Tool window icons are sharp on HiDPI screens.
- The selected row uses the theme's list selection colours, so its text stays readable in every theme.
- The popup is centred in the IDE window it opens from and sized to fit it. It can be resized, and a size set by hand is remembered.
- The keyboard keeps working after clicking inside the popup or pressing <kbd>Tab</kbd>.
- The tool window used before the current one is selected first, so the shortcut followed by <kbd>Enter</kbd> switches back to it.
- Pressing the shortcut again while holding its modifiers moves through the list, and releasing them opens the selected tool window, like the Switcher. Adding <kbd>Shift</kbd> moves back.
- Search finds tabs inside tool windows, such as terminal sessions, run configurations and Git tabs, and opens the tab directly.
- <kbd>Shift+Enter</kbd> shows the selected tool window without moving the focus to it.
- <kbd>Alt+Enter</kbd> or a right-click opens the tool window's actions: pin it, hide it, change its view mode or side, resize or maximize it, or remove it from the sidebar.
- Pinned tool windows are listed first, in the order they were pinned.
- The footer hides all tool windows, restores the default layout or switches to a saved layout.
- The title and the ID of a tool window are matched separately, so a query no longer matches across the two.
- Typos are tolerated only when nothing matches exactly.
- <kbd>Home</kbd>, <kbd>End</kbd>, <kbd>Page Up</kbd> and <kbd>Page Down</kbd> move the selection.
- Screen readers announce whether a row is selected and whether its tool window is visible.

## 1.0.1

- The popup responds to the keyboard and the mouse again on 2026.2.3, where typing, <kbd>Up</kbd>, <kbd>Down</kbd> and <kbd>Enter</kbd> had stopped working.

## 1.0.0

- Initial release.
- <kbd>Ctrl+Alt+F2</kbd> (<kbd>Cmd+Opt+F2</kbd> on macOS) opens a popup with active, recent and new tool windows.
- Type to filter tool windows by name or ID, with typo tolerance.
- <kbd>Up</kbd>, <kbd>Down</kbd> and <kbd>Enter</kbd> select and activate a tool window.
- <kbd>Enter</kbd> hides the tool window that currently has the focus, matching the behaviour of its own IDE shortcut.
- Each row shows the tool window's own IDE shortcut when one is assigned, and can be turned off in the settings.
- <kbd>Delete</kbd> and <kbd>Backspace</kbd> hide the selected active tool window while the search field is empty.
- Unavailable tool windows can be included under <b>Settings | Tools | Tool Finder</b>.
