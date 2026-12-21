package dev.protsenko.securityLinter.utils

import junit.framework.TestCase

class AbsolutePathResolverTest : TestCase() {

    fun testValidUnixPaths() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("/"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/usr/app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/path/to/workdir"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"/path/to/workdir\""))
    }

    fun testValidWindowsPaths() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:\\app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:\\path\\to\\workdir"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("D:\\folder\\subfolder"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"C:\\app\""))
    }

    fun testValidEnvironmentVariablePaths() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$HOME/app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${HOME}/app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$VARIABLE"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$VARIABLE/path"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${VARIABLE}/path"))
    }

    fun testInvalidPaths() {
        assertFalse(AbsolutePathResolver.isAbsolutePath("app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("../app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("./app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\"app\""))
        assertFalse(AbsolutePathResolver.isAbsolutePath("relative/path"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("~/path"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("C/path"))
    }

    fun testIssue8FolderWithPeriod() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("/src/MyServer"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/src/My.Server"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("src/MyServer"))
    }

    fun testUnixPathsWithPeriodsAndHiddenDirs() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/v1.2.3/dist"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/etc/nginx/conf.d"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/var/www/example.com"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/home/user/.config"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/.venv"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/.hidden.dir/sub.folder"))
    }

    fun testUnixPathsWithTrailingSlash() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/src/My.Server/"))
    }

    fun testUnixPathsWithSpecialCharactersAndSpaces() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"/path/with spaces/app\""))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"/src/My.Server\""))
        assertTrue(AbsolutePathResolver.isAbsolutePath("'/src/My.Server'"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/@scope/pkg"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/foo~bar"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/key=value"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/v1:2"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/(test)/[v1]"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/café"))
    }

    fun testUnixPathsWithEmbeddedEnvVariables() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/\$SERVICE_NAME"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/app/\${SERVICE_NAME}/bin"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("/opt/\${APP_NAME:-default}/src"))
    }

    fun testWindowsAbsolutePathsCornerCases() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:\\"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:/"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:/app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("c:\\app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("c:/app"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:\\src\\My.Server"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("C:/src/My.Server"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"C:\\Program Files\\My.App\""))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"C:/Program Files/My.App\""))
        assertTrue(AbsolutePathResolver.isAbsolutePath("D:/folder/subfolder/"))
    }

    fun testEnvVariablePathsCornerCases() {
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$APP_DIR\\sub"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${APP_DIR}\\sub"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${HOME}/My.Server"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${WORKDIR:-/app}"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${WORKDIR:+/app}"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${APP_DIR:?APP_DIR required}"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${WORKDIR:-\${DEFAULT_DIR}}"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${APP_ROOT}\${APP_SUBDIR}"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\${BASE}-v2"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$HOME.d"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$HOME-v2"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\$HOME\$SUB"))
        assertTrue(AbsolutePathResolver.isAbsolutePath("\"\$HOME/app\""))
        assertTrue(AbsolutePathResolver.isAbsolutePath("'\${HOME}/app'"))
    }

    fun testInvalidEmptyAndWhitespacePaths() {
        assertFalse(AbsolutePathResolver.isAbsolutePath(""))
        assertFalse(AbsolutePathResolver.isAbsolutePath("   "))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\"\""))
        assertFalse(AbsolutePathResolver.isAbsolutePath("''"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\"   \""))
        assertFalse(AbsolutePathResolver.isAbsolutePath(" /app"))
    }

    fun testInvalidRelativePathsWithDots() {
        assertFalse(AbsolutePathResolver.isAbsolutePath("."))
        assertFalse(AbsolutePathResolver.isAbsolutePath(".."))
        assertFalse(AbsolutePathResolver.isAbsolutePath("src/My.Server"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("./My.Server"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("../My.Server"))
        assertFalse(AbsolutePathResolver.isAbsolutePath(".config/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("~"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("~/My.Server"))
    }

    fun testInvalidWindowsDrivePaths() {
        assertFalse(AbsolutePathResolver.isAbsolutePath("C:app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("C:src/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("1:\\app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("1:/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("-:\\app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("_:\\app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("+:\\app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath(":\\app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath(":/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("CC:\\app"))
    }

    fun testInvalidMalformedVariables() {
        assertFalse(AbsolutePathResolver.isAbsolutePath("\$"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\${}"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\${HOME/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\${WORKDIR:-\${DEFAULT_DIR}"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\$HOME}/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\$123/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\$-/app"))
    }

    fun testInvalidMismatchedQuotes() {
        assertFalse(AbsolutePathResolver.isAbsolutePath("\""))
        assertFalse(AbsolutePathResolver.isAbsolutePath("'"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\"/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("/app\""))
        assertFalse(AbsolutePathResolver.isAbsolutePath("'/app"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("/app'"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("\"/app'"))
        assertFalse(AbsolutePathResolver.isAbsolutePath("'/app\""))
    }
}
