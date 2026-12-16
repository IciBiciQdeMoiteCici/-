package com.example.data.directory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** The directory uses its own named database and can never reach "(default)" or another collection. */
class DirectoryDatabaseTest {

    @Test
    fun `only the exact AI Studio database is accepted`() {
        assertEquals("ai-studio-android-04d6b6ff-2aa4-415d-a84c-0f8aecbd6f02", DirectoryDatabase.ID)
        assertEquals(DirectoryDatabase.ID, DirectoryDatabase.requireDirectoryId(DirectoryDatabase.ID))
        // The last one is the ID from the request, with two letters swapped: no such database exists.
        listOf("(default)", "default", "", " ", "ai-studio-android-04d6b6ff-2aa4-415d-a84c-0f8aecdb6f02").forEach { id ->
            assertThrows(id, IllegalArgumentException::class.java) { DirectoryDatabase.requireDirectoryId(id) }
        }
    }

    private val sources: List<File> by lazy {
        val root = listOf(File("src/main/java/com/example"), File("app/src/main/java/com/example")).firstOrNull { it.isDirectory }
        assumeTrue("source folder not found", root != null)
        root!!.walk().filter { it.extension == "kt" }.toList()
    }

    private fun code(file: File) = file.readLines()
        .filterNot { it.trim().startsWith("*") || it.trim().startsWith("//") || it.trim().startsWith("/*") }.joinToString("\n")

    @Test
    fun `no code opens the default database`() {
        sources.forEach { file ->
            val text = code(file)
            assertTrue(file.name, !text.contains("FirebaseFirestore.getInstance()") && !text.contains("Firebase.firestore"))
            assertTrue(file.name, !text.contains("(default)"))
        }
    }

    @Test
    fun `directory code opens one database and only directory collections, other code none of them`() {
        val directory = sources.filter { it.parentFile?.name == "directory" }
        assertTrue(directory.isNotEmpty())
        assertEquals(listOf("DirectoryDatabase.kt"), directory.filter { code(it).contains("getInstance") && code(it).contains("FirebaseFirestore") && it.name != "FirestoreDirectoryRepository.kt" }.map { it.name })
        directory.forEach { file ->
            Regex("""collection\(([^)]*)\)""").findAll(code(file)).forEach { call ->
                assertTrue("${file.name}: ${call.value}", call.groupValues[1].startsWith("DirectoryCollections."))
            }
        }
        (sources - directory.toSet()).forEach { file ->
            DirectoryCollections.all.forEach { name -> assertTrue("${file.name} uses $name", !code(file).contains("\"$name\"")) }
        }
        assertTrue(DirectoryCollections.all.all { it.startsWith("directory_") })
    }
}
