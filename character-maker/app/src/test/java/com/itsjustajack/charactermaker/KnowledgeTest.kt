package com.itsjustajack.charactermaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class KnowledgeTest {
    private fun repo(vararg files: Pair<String, Any>): File {
        val d = Files.createTempDirectory("repo").toFile()
        for ((path, body) in files) {
            val f = File(d, path); f.parentFile.mkdirs()
            if (body is ByteArray) f.writeBytes(body) else f.writeText(body.toString())
        }
        return d
    }

    private val scriptsRepo = repo(
        "Complex_Lorebook_Template.js" to """
            // uses context.character
            var entries = [
              { keywords: ['mages guild', 'magic users'], priority: 5, personality: ', knows of the Mages Guild', scenario: ' The Mages Guild regulates all legal magic use and runs the academies.' },
              { keywords: ['capital', 'main city'], scenario: ' Capital city: Noble Quarter, Merchant Quarter, Lower District.' }
            ];
            if (context.chat) {}
        """.trimIndent(),
        "Dice_Controller.js" to "// context.chat.last_message\nvar d = 1;",
        "README.md" to "# Templates\n- Keep each entry about one thing, in plain words for the character.\n- Every response must end with: **FLAGS:** XX",
        ".git/config" to "keywords: ['secret', 'x'], scenario: 'This must never be read from the git folder at all.'",
        "node_modules/x/readme.md" to "# Avoid\n- \"never read me\"",
        "pic.png" to byteArrayOf(0, 1, 2),
        "big.txt" to "x".repeat((Knowledge.MAX_FILE_BYTES + 1).toInt()),
    )
    private val writingRepo = repo(
        "style.md" to "# Phrases to avoid\n- \"a single tear\"\n- \"orbs\"\n\n# Voice\n- Always show the character's feelings through small actions, never name them.\n",
        "characters/hero.md" to "Name: Corin Vale\nTags: Grimdark, Low Magic\n",
        "notes.bin.txt" to byteArrayOf(65, 0, 66),
    )

    @Test fun readsOnlyTextFilesOutsideGitAndNodeModules() {
        val r = Knowledge.readRepo("JanitorAI_Scripts", scriptsRepo)
        assertEquals(listOf("Complex_Lorebook_Template.js", "Dice_Controller.js", "README.md"), r.files.map { it.path })
        assertEquals(2, Knowledge.countTextFiles(writingRepo))
    }

    @Test fun learnsLoreRulesNamesAndAvoidList() {
        val k = Knowledge.learn(listOf(Knowledge.readRepo("JanitorAI_Scripts", scriptsRepo), Knowledge.readRepo("style-guide", writingRepo)))
        assertEquals(listOf("JanitorAI_Scripts", "style-guide"), k.repos)
        assertEquals(2, k.lore.size)
        assertTrue(k.lore[0].text.startsWith("The Mages Guild regulates"))
        assertTrue(k.avoid.containsAll(listOf("a single tear", "orbs")))
        assertFalse(k.avoid.contains("never read me"))
        assertEquals(listOf("Corin Vale"), k.names)
        assertEquals(listOf("Grimdark", "Low Magic"), k.tags)
        assertTrue(k.styleRules.toString(), k.styleRules.any { it.startsWith("Always show the character's feelings") })
        assertFalse(k.styleRules.any { it.contains("FLAGS") })
        assertEquals("Dice_Controller.js", k.scriptFor("a mage who rolls dice")?.file)
    }

    @Test fun makeAndFixUseTheRepos() {
        val k = Knowledge.learn(listOf(Knowledge.readRepo("JanitorAI_Scripts", scriptsRepo), Knowledge.readRepo("style-guide", writingRepo)))
        val c = CharacterRules.make("A grumpy mage in the capital who works for the Mages Guild and rolls dice", 0, k)!!
        assertEquals("Corin Vale", c.name)
        assertTrue(c.scenario, c.scenario.contains("The Mages Guild regulates all legal magic use"))
        assertTrue(c.scenario.contains("Capital city: Noble Quarter"))
        assertTrue(c.personality, c.personality.contains("[Style(\"Always show the character") && !c.personality.contains("Keep each entry"))
        assertEquals("Fantasy", c.setting)
        assertTrue(c.tags.containsAll(listOf("Grimdark", "Low Magic")))
        assertTrue(c.repoNotes.toString(), c.repoNotes.first() == "Used your repos: JanitorAI_Scripts, style-guide")
        assertTrue(c.repoNotes.any { it == "Script that fits, from JanitorAI_Scripts: Dice_Controller.js" })
        assertTrue(CharacterRules.check(c, k).filter { !it.ok }.toString(), CharacterRules.check(c, k).all { it.ok })

        val pasted = CharacterRules.parse("Name: Bo\nPersonality: CHAR serves the Mages Guild. A single tear falls.\nFirst message: Hi.")
        val f = CharacterRules.fix(pasted, k)
        assertTrue(f.scenario.contains("The Mages Guild regulates"))
        assertTrue(f.repoNotes.any { it.startsWith("Added world facts from JanitorAI_Scripts") })
        assertNotNull(CharacterRules.check(f, k).firstOrNull { !it.ok && it.label.contains("a single tear") })
    }

    @Test fun firstAddedRepoWins() {
        val a = repo("a.md" to "Name: Alda Fenn\n")
        val b = repo("b.md" to "Name: Brin Holt\n")
        assertEquals("Alda Fenn", CharacterRules.make("a quiet baker in a small town", 0, Knowledge.learn(listOf(Knowledge.readRepo("a", a), Knowledge.readRepo("b", b))))!!.name)
        assertEquals("Brin Holt", CharacterRules.make("a quiet baker in a small town", 0, Knowledge.learn(listOf(Knowledge.readRepo("b", b), Knowledge.readRepo("a", a))))!!.name)
    }

    @Test fun noReposMeansNoNotes() = assertTrue(CharacterRules.make("a quiet baker in a small town")!!.repoNotes.isEmpty())
}
