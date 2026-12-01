package dev.ashenarx.tools.fleet.ui

internal sealed interface PopupCommand {
    data class Open(val entry: ToolWindowEntry, val focus: Boolean) : PopupCommand

    data class ShowActions(val entry: ToolWindowEntry) : PopupCommand

    data class RunAction(val actionId: String) : PopupCommand
}

internal data class FooterLink(val text: String, val actionId: String, val isEnabled: Boolean = true)
