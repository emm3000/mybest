package com.emm.mybest

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

private const val MAX_FILES_PER_FOLDER = 15
private const val COMMENT_FOLDER_DEPTH = 2

private const val RAW_STRING = "\"{3}[\\s\\S]*?\"{3}"
private const val STRING = "\"(?:\\\\.|[^\"\\\\\\n])*\""
private const val CHARACTER = "'(?:\\\\.|[^'\\\\\\n])+'"
private const val BLOCK_COMMENT = "/\\*[\\s\\S]*?\\*/"
private const val LINE_COMMENT = "//.*"

class ProjectStructureTest {

    private val sourceRoot = File("src/main/kotlin/com/emm/mybest")

    private val oversized = mapOf(
        "core/navigation" to 21,
        "data" to 16,
        "data/entities" to 26,
        "domain/models" to 53,
        "features/checkin/presentation" to 17,
        "features/goal/presentation" to 20,
        "features/history/presentation" to 54,
        "features/home/presentation" to 30,
        "features/preouting/presentation" to 18,
        "features/summary/presentation" to 21,
        "ui/components" to 25,
    )

    private val commentsLeft = mapOf(
        "core/coroutines" to 1,
        "core/datetime" to 11,
        "core/money" to 5,
        "core/navigation" to 24,
        "core/permission" to 2,
        "data" to 2,
        "data/capture" to 1,
        "data/entities" to 18,
        "data/media" to 5,
        "data/reminder" to 1,
        "domain/media" to 3,
        "domain/models" to 60,
        "domain/reminder" to 14,
        "domain/repository" to 46,
        "domain/usecase" to 69,
        "domain/validation" to 10,
        "features/history" to 1,
        "features/home" to 4,
        "features/summary" to 1,
        "ui/components" to 16,
        "ui/theme" to 12,
    )

    private val allowedComments = listOf(
        "// The process dies on restart, so the user is told first",
    )

    private val stringOrComment = Regex(
        listOf(RAW_STRING, STRING, CHARACTER, BLOCK_COMMENT, LINE_COMMENT).joinToString("|"),
    )

    @Test
    fun `every folder is small enough to read at a glance`() {
        assertEquals(oversized, foldersOverTheCap())
    }

    @Test
    fun `no folder gains a comment and a removed one lowers its number`() {
        assertEquals(commentsLeft, forbiddenCommentsPerFolder())
    }

    @Test
    fun `each allowed comment is written exactly once`() {
        val written = kotlinFiles().flatMap { it.comments() }.filter { it in allowedComments }

        assertEquals(allowedComments.sorted(), written.sorted().toList())
    }

    @Test
    fun `comment markers inside a string are not comments`() {
        val source = """
            val url = "https://example.com" // one
            val mimeType = "*/*"
            val escapedQuote = "\"// not this"
            val quote = '"' /* two */
        """

        assertEquals(listOf("// one", "/* two */"), commentsIn(source))
    }

    private fun foldersOverTheCap(): Map<String, Int> = sourceRoot.walk()
        .filter { it.isDirectory }
        .associate { folder -> folder.relativeTo(sourceRoot).path to folder.kotlinFileCount() }
        .filterValues { it > MAX_FILES_PER_FOLDER }

    private fun File.kotlinFileCount(): Int = listFiles().orEmpty().count { it.extension == "kt" }

    private fun forbiddenCommentsPerFolder(): Map<String, Int> = kotlinFiles()
        .groupingBy { it.commentFolder() }
        .fold(0) { count, file -> count + file.comments().count { it !in allowedComments } }
        .filterValues { it > 0 }
        .toSortedMap()

    private fun kotlinFiles(): Sequence<File> = sourceRoot.walk().filter { it.extension == "kt" }

    private fun File.commentFolder(): String = relativeTo(sourceRoot).invariantSeparatorsPath
        .split("/")
        .dropLast(1)
        .take(COMMENT_FOLDER_DEPTH)
        .joinToString("/")

    private fun File.comments(): List<String> = commentsIn(readText())

    private fun commentsIn(source: String): List<String> =
        stringOrComment.findAll(source).map { it.value.trimEnd() }.filter { it.startsWith("/") }.toList()
}
