package dev.protsenko.securityLinter.utils

object AbsolutePathResolver {
    private val SIMPLE_ENV_VAR_PATH = Regex("""^\$[A-Za-z_][A-Za-z0-9_]*([/\\.\-$].*)?$""")
    private val BRACED_ENV_VAR_PATH = Regex("""^\$\{[A-Za-z_][A-Za-z0-9_]*(:?[-+?]([^{}]|\{[^{}]*\})*)?}.*$""")

    fun isAbsolutePath(path: String): Boolean {
        val unwrapped = unwrapQuotes(path) ?: return false
        if (unwrapped.isBlank()) return false

        return isUnixAbsolutePath(unwrapped) ||
            isWindowsAbsolutePath(unwrapped) ||
            isEnvVarPath(unwrapped)
    }

    private fun unwrapQuotes(path: String): String? {
        if (path.isBlank()) return null

        val first = path.first()
        val last = path.last()
        val startsWithQuote = first == '"' || first == '\''
        val endsWithQuote = last == '"' || last == '\''

        if (startsWithQuote || endsWithQuote) {
            if (path.length < 2 || first != last) return null
            return path.substring(1, path.length - 1)
        }

        return path
    }

    private fun isUnixAbsolutePath(path: String): Boolean = path.startsWith('/')

    private fun isWindowsAbsolutePath(path: String): Boolean =
        path.length >= 3 &&
            path[0].isAsciiLetter() &&
            path[1] == ':' &&
            (path[2] == '\\' || path[2] == '/')

    private fun isEnvVarPath(path: String): Boolean =
        SIMPLE_ENV_VAR_PATH.matches(path) || BRACED_ENV_VAR_PATH.matches(path)

    private fun Char.isAsciiLetter(): Boolean = this in 'A'..'Z' || this in 'a'..'z'
}
