package com.itsjustajack.charactermaker

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CharacterRulesTest {
    private val prompts = listOf(
        "A grumpy but loyal starship mechanic named Vex who slowly learns to trust the new crew member.",
        "Ruth is a shy librarian in a haunted library",
        "a flirty barista, slow burn romance",
        "A cheerful dungeon guide with a big sword",
        "A cold detective working a murder case",
        "a kind teacher at a small village school",
        "Someone who is hard to describe really",
    )

    @Test fun shortPromptIsRefused() = assertNull(CharacterRules.make("short"))

    @Test fun everyMadeCharacterPassesEveryCheck() {
        for (p in prompts) for (v in 0..3) {
            val c = CharacterRules.make(p, v)!!
            val bad = CharacterRules.check(c).filter { !it.ok }
            assertTrue("$p v$v: $bad", bad.isEmpty())
            assertEquals(c, CharacterRules.fix(c))
        }
    }

    @Test fun namesComeFromThePrompt() {
        assertEquals("Vex", CharacterRules.make(prompts[0])!!.name)
        assertEquals("Ruth", CharacterRules.make(prompts[1])!!.name)
        assertTrue(CharacterRules.make(prompts[2])!!.tags.contains("Romance"))
        assertTrue(CharacterRules.make(prompts[3], 0)!!.name != CharacterRules.make(prompts[3], 1)!!.name)
    }

    @Test fun cardV3RoundTrips() {
        val c = CharacterRules.make(prompts[0])!!
        val json = CharacterRules.toCardV3(c)
        assertEquals("chara_card_v3", JSONObject(json).getString("spec"))
        val back = CharacterRules.parse(json)
        assertEquals(c.copy(setting = ""), back)
    }

    @Test fun fixesTheEasyMistakesInLabelledText() {
        val pasted = """
            Name: Bo
            Personality: CHAR is a tall knight who guards the gate. {{User}} is a traveller. <user> is welcome. {char} never sleeps and talks to USER about the old wars, the weather and the price of bread at length.
            First message: *{{ char }} looks up.* "Halt."
            Example dialogs: {{user}}: Hi
            {{char}}: Hello.
            Tags: Male, Fantasy
        """.trimIndent()
        val c = CharacterRules.parse(pasted)
        assertEquals("Bo", c.name)
        assertFalse(CharacterRules.check(c).all { it.ok })
        val f = CharacterRules.fix(c)
        assertTrue(f.personality, f.personality.startsWith("{{char}} is a tall knight"))
        assertFalse(Regex("CHAR|USER|\\{\\{User|<user>|\\{char\\}(?!\\})").containsMatchIn(f.personality.replace("{{char}}", "").replace("{{user}}", "")))
        assertEquals("*{{char}} looks up.* \"Halt.\"", f.firstMessage)
        assertTrue(f.exampleDialogs.startsWith("<START>\n"))
        assertEquals(listOf("Limited", "Male", "Fantasy"), f.tags)
        assertTrue(CharacterRules.check(f).filter { !it.ok }.map { it.label }.toString(), CharacterRules.check(f).all { it.ok })
    }

    @Test fun reportsWhatItCannotFix() {
        val f = CharacterRules.fix(CharacterRules.parse("{{char}} is a quiet knight. ".repeat(10)))
        val failed = CharacterRules.check(f).filter { !it.ok }.map { it.label }
        assertTrue(failed.toString(), failed.contains("Name is filled in"))
        assertTrue(failed.contains("Has a first message"))
    }

    @Test fun readsOldJanitorAndV2Cards() {
        val old = CharacterRules.parse("""{"char_name":"Old","char_persona":"x","char_greeting":"hey","tags":"A, B"}""")
        assertEquals("Old", old.name); assertEquals("hey", old.firstMessage); assertEquals(listOf("A", "B"), old.tags)
        val v2 = CharacterRules.parse("""{"spec":"chara_card_v2","data":{"name":"Two","description":"d","personality":"p","first_mes":"f","tags":[{"name":"T"}]}}""")
        assertEquals("d\n\np", v2.personality); assertEquals(listOf("T"), v2.tags)
    }

    @Test fun capsTagsAndSpotsActingForUser() {
        val c = Character("A", "x".repeat(300) + " {{char}} {{user}}", "", "{{user}} nods slowly.", "<START>", (1..14).map { "t$it" })
        val f = CharacterRules.fix(c)
        assertEquals(10, f.tags.size); assertEquals("Limited", f.tags[0])
        assertFalse(CharacterRules.check(f).first { it.label.startsWith("First message does not") }.ok)
    }

    @Test fun oneLinePasteSplitsInlineLabels() {
        val f = CharacterRules.fix(CharacterRules.parse("CHAR is a tall knight. USER is welcome. Tags: Fantasy"))
        assertEquals("{{char}} is a tall knight. {{user}} is welcome.", f.personality)
        assertEquals(listOf("Limited", "Fantasy"), f.tags)
    }

    @Test fun madeCharactersHaveWantsLimitsAndVoice() {
        val c = CharacterRules.make(prompts[0])!!
        for (f in listOf("[Wants(", "[Needs(", "[Limit(", "[Arc(", "[Says(", "[Never says(")) assertTrue(f, c.personality.contains(f))
        assertTrue(CharacterRules.estTokens(c.personality) < 800)
    }

    @Test fun flagsSlopAndTagContradictions() {
        val c = Character("A", "{{char}} speaks barely above a whisper. ".repeat(8) + "{{user}}", "", "Hi.", "<START>", listOf("Limited", "Limitless"))
        val failed = CharacterRules.check(c).filter { !it.ok }.map { it.label }
        assertTrue(failed.toString(), failed.any { it.startsWith("Worn-out phrases: barely above a whisper") })
        assertTrue(failed.contains("Tags do not say both Limited and Limitless"))
    }

    @Test fun fileNameIsSafe() = assertEquals("vex-ohara-card.json", CharacterRules.fileName(Character(name = "Vex O'Hara!")))

    @Test fun noTemplateLeaksARealNameForPlaceholders() {
        val c = CharacterRules.make(prompts[0])!!
        assertNotNull(c)
        assertFalse(c.firstMessage.contains("Vex"))
    }
}
