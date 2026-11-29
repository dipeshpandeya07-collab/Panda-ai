package ai.panda.automation

/** Routes recognized speech without executing arbitrary shell commands. */
sealed interface Command {
    data object Home : Command
    data object Back : Command
    data class OpenApp(val label: String) : Command
    data class Search(val query: String) : Command
}

object CommandRouter {
    fun parse(raw: String): Command? {
        val text = raw.trim()
        val lower = text.lowercase(java.util.Locale.ROOT)
        return when {
            lower == "home" -> Command.Home
            lower == "back" -> Command.Back
            lower.startsWith("open ") ->
                text.drop(5).trim().takeIf { it.isNotEmpty() }?.let(Command::OpenApp)
            lower.startsWith("search ") ->
                text.drop(7).trim().takeIf { it.isNotEmpty() }?.let(Command::Search)
            else -> null
        }
    }
}
