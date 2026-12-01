<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/logo_dark.svg">
    <img src="docs/images/logo.svg" width="112" height="112" alt="Tool Finder logo">
  </picture>
</p>

<h1 align="center">Tool Finder</h1>

<p align="center">
  Find and open IDE tool windows from a keyboard-driven popup.
</p>

---

Tool Finder is an IntelliJ Platform plugin for finding tool windows without navigating the IDE menus.

Press <kbd>Alt</kbd>+<kbd>S</kbd> (<kbd>Ctrl</kbd>+<kbd>Opt</kbd>+<kbd>T</kbd> on macOS). The tool window you
used before the current one is already selected, so <kbd>Enter</kbd> switches back to it. Type to filter
tool windows by name or ID and to find tabs inside them, such as terminal sessions, run configurations and Git tabs.
Pinned tool windows come first, followed by visible, previously used and unused ones, and each row shows the tool
window's own IDE shortcut when it has one.

## Screenshots

![The Tool Finder popup listing active, recent and new tool windows](docs/images/popup.png)

![Filtering the list by typing, with the matched characters highlighted](docs/images/search.png)

## Shortcuts

| Key                                                   | Action                                                                     |
|-------------------------------------------------------|----------------------------------------------------------------------------|
| <kbd>Alt</kbd>+<kbd>S</kbd>                           | Open or close Tool Finder                                                  |
| Type                                                  | Filter tool windows by name or ID, and find their tabs                     |
| <kbd>Up</kbd> / <kbd>Down</kbd>                       | Move the selection                                                         |
| <kbd>Page Up</kbd> / <kbd>Page Down</kbd>             | Move the selection by a page                                               |
| <kbd>Home</kbd> / <kbd>End</kbd>                      | Select the first or the last row                                           |
| <kbd>Enter</kbd>                                      | Activate the selected tool window or tab, or hide the focused tool window  |
| <kbd>Shift</kbd>+<kbd>Enter</kbd>                     | Show the selected tool window without focusing it                          |
| <kbd>Alt</kbd>+<kbd>Enter</kbd> or right-click        | Pin, hide, move, resize or maximize the selected tool window               |
| <kbd>Delete</kbd> / <kbd>Backspace</kbd>              | Hide the selected active tool window when search is empty                  |
| <kbd>Esc</kbd>                                        | Clear the search, then close the popup                                     |

Hold <kbd>Alt</kbd> and press <kbd>S</kbd> again to move through the list, like the Switcher.
Releasing the modifiers opens the selected tool window, and adding <kbd>Shift</kbd> moves back.

The footer hides all tool windows, restores the default layout or opens **Layouts** to switch to a saved one.

On macOS, the default shortcut is <kbd>Ctrl</kbd>+<kbd>Opt</kbd>+<kbd>T</kbd>, and the modifiers to hold are
<kbd>Ctrl</kbd>+<kbd>Opt</kbd>.

## Configuration

Open **Settings | Tools | Tool Finder** to include unavailable tool windows in the list. They are shown dimmed and
cannot be activated in the current context.

The same page toggles the tool window shortcuts shown next to each name. They are enabled by default.

The shortcut can be changed under **Settings | Keymap** by searching for **Tool Finder**. The action is also available
from **Tools | Tool Finder**.

## Requirements

- IntelliJ Platform IDE version 2026.2 or later.

## License

[Apache License 2.0](LICENSE)
