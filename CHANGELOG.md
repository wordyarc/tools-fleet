# Changelog

The topmost section is published as the plugin's change notes.

## 1.*.*

- Search results form a single list ordered by how well each tool window matches, so the best match is selected first.
- Recent lists hidden tool windows by when they were last used, and the history survives IDE restarts.
- Tool window icons are sharp on HiDPI screens.
- The selected row uses the theme's list selection colours, so its text stays readable in every theme.
- The popup is centred in the IDE window it opens from and sized to fit it. It can be resized, and a size set by hand is remembered.
- The keyboard keeps working after clicking inside the popup or pressing <kbd>Tab</kbd>.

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
