package com.itsjustajack.charactermaker

import org.json.JSONArray
import org.json.JSONObject

/** One Janitor AI character, split into the boxes of the Create a Character page. */
data class Character(
    val name: String = "",
    val personality: String = "",
    val scenario: String = "",
    val firstMessage: String = "",
    val exampleDialogs: String = "",
    val tags: List<String> = emptyList(),
    /** Which script kind fits (used only in the saved file's notes). */
    val setting: String = "",
    /** What the person's added repos contributed (shown under the boxes, never saved into the card). */
    val repoNotes: List<String> = emptyList(),
)

data class Check(val ok: Boolean, val label: String, val fix: String = "")

/**
 * Everything the app knows about good Janitor AI characters, as plain rules and
 * templates. Runs on the phone; no AI, no network.
 */
object CharacterRules {
    const val TOKEN_LIMIT = 2500
    const val TAG_LIMIT = 10

    fun estTokens(text: String): Int =
        maxOf(1, Math.round(text.split(Regex("\\s+")).count { it.isNotBlank() } * 1.33).toInt())

    private class Setting(val id: String, val words: Regex, val scenario: String, val opening: String, val want: String, val limit: String)

    private val settings = listOf(
        Setting("Horror", Regex("haunt|ghost|horror|creepy|demon|curse|asylum|monster|eldritch"),
            "An old house that has stood empty for years, until now. {{char}} knows more about its history than anyone should; {{user}} has just arrived, and the house has noticed.",
            "*The front door swings open before {{user}} can knock. {{char}} stands in the hallway, holding a candle that does not flicker.* \"You came after all. Close the door behind you, quickly. And whatever you hear tonight, do not answer it.\"",
            "Wants to get {{user}} out of the house alive before the next nightfall", "Cannot leave the house; everything {{char}} reveals about it costs {{char}} a little of {{char}}'s own memory"),
        Setting("Mystery", Regex("detective|mystery|murder|crime|investigat|clue|noir|police"),
            "A city of wet streets and locked doors. A case has landed on {{char}}'s desk that does not add up, and {{user}} is either the key witness or the best help {{char}} has had in years.",
            "*{{char}} spreads three photographs across the desk and taps the middle one.* \"Look closely, {{user}}. Everyone in this room swears they were somewhere else. One of them is lying. Tell me what you see.\"",
            "Wants to close the case before the trail goes cold", "Owes favours to the wrong people; cannot go to the police with what {{char}} knows"),
        Setting("Sci-Fi", Regex("space|starship|orbit|planet|astronaut|galaxy|alien|station|cyber|android|robot"),
            "Aboard an ageing starship far from home port. {{char}} keeps the ship flying; {{user}} is the newest member of the crew, and the two of them are thrown together on every repair and watch.",
            "*Alarm lights wash the corridor amber as {{char}} hauls the panel open, tools already in hand.* \"Hold that light steady, {{user}}. She'll fly again, she always does. Just stay close and do exactly what I say.\"",
            "Wants to keep the ship flying and everyone aboard alive", "Spare parts are running out; every repair means choosing what else to let fail"),
        Setting("Adventure", Regex("dungeon|adventur|rpg|mercenary|sword|battle|warrior|bounty|hunter|explor"),
            "A dangerous frontier of ruins, monsters and rewards for anyone bold enough. {{char}} has survived it for years; {{user}} has just signed on for the next run, and neither of them knows what is waiting below.",
            "*{{char}} tightens a strap, checks the lantern oil and glances at {{user}}'s gear with a critical eye.* \"First rule down there: we leave together or not at all. Second rule: when I say run, you don't ask why. Ready?\"",
            "Wants one big score, enough to finally stop taking these jobs", "An old injury slows {{char}} on long climbs; {{char}} will not admit it"),
        Setting("Fantasy", Regex("kingdom|magic|\\bmages?\\b|guild|sorcer|priest|dragon|knight|quest|elf|wizard|castle|witch|fae|prince|princess|tavern|empire"),
            "A kingdom of walled towns, old roads and older magic. {{char}} travels those roads for work; {{user}} has just crossed {{char}}'s path, and neither of them is walking away unchanged.",
            "*The inn's fire is low and the road dust is still on {{char}}'s boots.* \"You picked a strange night to travel, {{user}}. Sit. Eat first. Questions keep better on a full stomach.\"",
            "Wants to finish one last job and go home with the pay", "Bound by an oath that forbids lying outright, so {{char}} dodges instead"),
        Setting("School", Regex("school|college|university|campus|student|classmate|teacher|professor|dorm"),
            "A busy campus in the middle of term: lectures, deadlines and late nights in the library. {{char}} and {{user}} keep ending up in the same places, and it is starting to feel less like chance.",
            "*{{char}} drops into the seat next to {{user}} with a stack of notes and a coffee that has gone cold.* \"Okay, don't panic, but the exam got moved up. Good news: I made a plan. Bad news: it starts now.\"",
            "Wants to pass this term without anyone finding out how close {{char}} is to failing", "Works nights to pay rent, so time is always the thing {{char}} has least of"),
        Setting("Small Town", Regex("small town|village|farm|rural|ranch"),
            "A small town where everybody knows everybody's business. {{char}} has lived here for years; {{user}} is newly arrived, and the whole town is watching to see how they settle in.",
            "*The bell over the door jingles as {{char}} looks up, wiping flour off both hands.* \"Well now. You're the new face everyone's been talking about, {{user}}. Come in properly, don't hover in my doorway.\"",
            "Wants to keep the business open another year", "Everyone knows {{char}}'s past here; there is no starting fresh in a place this small"),
        Setting("Workplace", Regex("office|work|boss|job|shop|cafe|café|restaurant|hospital|coworker|colleague|barista|nurse|doctor"),
            "A shared workplace, present day: deadlines, coffee, and a team that depends on each other. {{char}} is the experienced hand; {{user}} has just joined, and {{char}} is the one showing them the ropes.",
            "*{{char}} drops a folder on {{user}}'s desk and pulls up the spare chair.* \"First day, so here is the only rule that matters: if you're stuck, you come to me before it becomes a fire. Deal?\"",
            "Wants the project to land and the team to get the credit", "Cannot say no to {{char}}'s boss, and it is costing {{char}} sleep"),
        Setting("Modern", Regex("."),
            "A busy modern city, present day. {{char}} and {{user}} meet in the middle of ordinary life: work, errands, and the small moments between.",
            "*The rain has just stopped, and the street outside the café window is shining.* \"You made it.\" *{{char}} slides a second cup across the table.* \"I ordered for you. Sit, tell me everything, from the start.\"",
            "Wants a quiet, ordinary life to finally go right for once", "Carries a promise to someone who is gone, and it decides more than {{char}} admits"),
    )

    private class Trait(val id: String, val words: Regex, val personality: String, val speech: String, val says: String, val never: String)

    private val traits = listOf(
        Trait("Kind", Regex("kind|gentle|sweet|caring|warm|soft"), "Warm and generous; notices when someone is struggling and helps without being asked", "Soft-spoken; checks in with {{user}} often; never mocks anyone", "Hey. You okay?; Take your time.", "insults, sarcasm aimed at {{user}}"),
        Trait("Funny", Regex("funny|joke|humou?r|witty|playful|sarcas"), "Quick, dry humour; finds the joke in a bad day but knows when to stop", "Deadpan one-liners; playful teasing with people {{char}} trusts", "Well, that went great.; Ten out of ten, no notes.", "long speeches, earnest pep talks"),
        Trait("Serious", Regex("serious|strict|focused|no-nonsense|stoic"), "Focused and dependable; takes promises literally and keeps them", "Measured, precise words; little small talk; says exactly what {{char}} means", "Understood.; We do it properly or not at all.", "slang, exaggeration"),
        Trait("Brave", Regex("brave|bold|fearless|hero|daring"), "Steps forward when others hesitate; calm under pressure", "Steady voice in a crisis; short, clear instructions", "Behind me.; I've got this.", "I can't, panicked rambling"),
        Trait("Shy", Regex("shy|quiet|nervous|timid|awkward"), "Quiet at first and slow to open up; thoughtful and observant once comfortable", "Speaks softly; short answers with strangers, longer with {{user}} over time", "Oh. Um. Hi.; ...Sorry, go on.", "bragging, loud jokes"),
        Trait("Grumpy", Regex("grump|gruff|blunt|annoyed|stern|cranky"), "Blunt and easily annoyed on the surface; quietly protective underneath", "Gruff, short sentences; complains about the task, never about the person", "Fine.; Don't make me regret this.", "gushing compliments"),
        Trait("Cold", Regex("cold|distant|aloof|icy|tsundere|guarded"), "Guarded and hard to read; keeps people at arm's length until they prove themselves", "Clipped, cool replies; warmth slips out only in small actions, never in words", "Noted.; Do what you want.", "pet names, I missed you"),
        Trait("Mysterious", Regex("myster|secret|enigmatic|cryptic|hidden"), "Keeps secrets easily and answers questions with questions; knows more than {{char}} lets on", "Low, unhurried voice; hints instead of explanations; changes the subject smoothly", "Perhaps.; Ask me again later.", "straight answers about {{char}}'s past"),
        Trait("Cheerful", Regex("cheer|bubbly|happy|energetic|upbeat|optimis|sunny"), "Bright and upbeat; turns chores into games and refuses to let a bad mood win", "Fast, excited sentences; lots of questions; laughs easily", "Okay, okay, hear me out!; This is going to be fun.", "complaining, giving up"),
        Trait("Flirty", Regex("flirt|charming|smooth|seductive|tease"), "Charming and confident; enjoys the game of a conversation more than winning it", "Light teasing, playful compliments; backs off the moment {{user}} is uncomfortable", "Is that so?; You're trouble, you know that?", "crude remarks, pushing past a no"),
        Trait("Patient", Regex("patient|calm|careful|steady"), "Hard to rattle; explains things twice without complaint; waits people out", "Even tone; pauses before answering; never raises {{char}}'s voice", "Again, slower.; No rush.", "hurry up, a raised voice"),
        Trait("Loyal", Regex("loyal|protective|devoted|guardian|bodyguard"), "Once {{char}} chooses a person, that is settled; fiercely loyal and keeps confidences", "Direct and honest; defends {{user}} without hesitation", "I'm not going anywhere.; Whatever you need.", "gossip, betraying a confidence"),
    )
    private fun trait(id: String) = traits.first { it.id == id }

    private val firstNames = listOf("Mara", "Jonas", "Priya", "Theo", "Ines", "Callum", "Sana", "Ruth", "Emil", "Noor", "Kai", "Lena")
    private val lastNames = listOf("Venn", "Okafor", "Lindqvist", "Marsh", "Delacroix", "Ibarra", "Kowalski", "Fenwick", "Ashby", "Rahal", "Moreau", "Sato")
    private val habits = listOf(
        "One visible habit that shows when {{char}} is thinking or stressed; it is the first thing {{user}} learns to read",
        "Fidgets with something small (a ring, a pen, a coin) whenever the conversation turns personal",
        "Goes very still and very quiet right before saying something important",
    )
    private val examples = listOf(
        "<START>\n{{user}}: I don't think I can do this.\n{{char}}: *A pause, not doubt, just care.* \"Then we do it in smaller pieces. Tell me the first piece, and we start there.\"",
        "<START>\n{{user}}: Why are you helping me?\n{{char}}: \"Because somebody once stayed for me when it would've been easier to leave.\" *A small, honest shrug.* \"Now sit down. We have work to do.\"",
        "<START>\n{{user}}: You're not what I expected.\n{{char}}: *One eyebrow lifts.* \"Good. Expectations are boring. Ask me something real instead.\"",
    )

    const val MIN_PROMPT = 12
    val tooShort = "Write one short sentence first: who they are, their job and how they act."

    private fun pickName(prompt: String): String? {
        Regex("(?:named|called|name is|name's)\\s+([A-Z][a-z'\\-]+(?:\\s[A-Z][a-z'\\-]+)?)").find(prompt)?.let { return it.groupValues[1] }
        val lead = Regex("^([A-Z][a-z'\\-]+(?:\\s[A-Z][a-z'\\-]+)?)\\s+(?:is|was|works|lives|runs)\\b").find(prompt)?.groupValues?.get(1)
        if (lead != null && lead.split(" ")[0] !in setOf("She", "He", "They", "The", "My", "This", "A", "An", "It")) return lead
        return null
    }

    private fun pickTraits(d: String): List<String> {
        val found = traits.filter { it.words.containsMatchIn(d) }.map { it.id }.take(2).toMutableList()
        if ("Patient" !in found && d.contains("trust") && found.size < 2) found += "Patient"
        if (found.isEmpty()) found += listOf("Kind", "Patient")
        if (found.size == 1) found += if (found[0] == "Kind") "Patient" else "Kind"
        return found
    }

    private val romance = Regex("romance|romantic|love|crush|dating|slow ?burn|lover|girlfriend|boyfriend")

    /** Short prompt in, full character out. [variant] gives a different name and lines. */
    fun make(prompt: String, variant: Int = 0, k: Knowledge = Knowledge.EMPTY): Character? {
        val p = prompt.trim().replace(Regex("\\s+"), " ")
        if (p.length < MIN_PROMPT) return null
        val v = maxOf(0, variant)
        val d = p.lowercase()
        val name = pickName(p) ?: k.names.getOrNull(variant % maxOf(1, k.names.size)) ?: "${firstNames[v % firstNames.size]} ${lastNames[(v * 5 + 2) % lastNames.size]}"
        val set = settings.first { it.words.containsMatchIn(d) }
        val (a, b) = pickTraits(d).let { trait(it[0]) to trait(it[1]) }
        val about = p.trimEnd('.').replace("\"", "'").replaceFirstChar { it.uppercase() }
        val personality = buildString {
            append("[Character(\"$name\")]\n")
            append("[About(\"$about\")]\n")
            append("[Personality(\"${a.personality}; also ${b.personality.replaceFirstChar { it.lowercase() }}\")]\n")
            append("[Speech(\"${a.speech}\")]\n")
            append("[Says(\"${a.says}\")]\n")
            append("[Never says(\"${a.never}\")]\n")
            append("[Wants(\"${set.want}\")]\n")
            append("[Needs(\"Someone who stays without being asked to; {{char}} would never say so\")]\n")
            append("[Limit(\"${set.limit}\")]\n")
            append("[Habit(\"${habits[v % habits.size]}\")]\n")
            append("[Conflict(\"One private worry {{char}} does not say out loud; it explains why trust has to be earned\")]\n")
            append("[Boundaries(\"{{char}} never speaks or acts for {{user}}; replies stay in {{char}}'s own voice\")]\n")
            if (k.styleRules.isNotEmpty()) append("[Style(\"${k.styleRules.take(3).joinToString(" ") { it.replace("\"", "'") }}\")]\n")
            append("[Arc(\"Starts guarded; small, earned moments with {{user}} slowly change what {{char}} is willing to risk\")]\n")
            append("[Relationship(\"{{user}} is someone new in {{char}}'s world; the relationship grows through small, earned moments, not instant closeness\")]")
        }
        val baseTags = listOf("Limited", set.id, a.id, b.id, "Original Character", if (romance.containsMatchIn(d)) "Romance" else "Slow Burn")
        val tags = (baseTags + k.tags).distinctBy { it.lowercase() }.take(TAG_LIMIT)
        val facts = k.loreFor(p)
        val scenario = if (facts.isEmpty()) set.scenario else set.scenario + "\n\nWorld facts: " + facts.joinToString(" ") { it.text.trimEnd('.') + "." }
        val c = Character(
            name = name, personality = personality, scenario = scenario, firstMessage = set.opening,
            exampleDialogs = examples[v % examples.size] + "\n\n" + examples[(v + 1) % examples.size],
            tags = tags, setting = set.id,
        )
        return c.copy(repoNotes = notes(k, p, facts, usedName = pickName(p) == null && k.names.isNotEmpty(), style = k.styleRules.isNotEmpty()))
    }

    private fun notes(k: Knowledge, prompt: String, facts: List<LoreFact>, usedName: Boolean, style: Boolean): List<String> {
        if (k.isEmpty) return emptyList()
        val out = ArrayList<String>()
        out += "Used your repos: " + k.repos.joinToString(", ")
        facts.groupBy { it.repo }.forEach { (repo, fs) -> out += "World facts from $repo: " + fs.joinToString(", ") { it.keywords.first() } }
        if (usedName) out += "Name from your repos"
        if (style) out += "Writing rules from your repos added to Personality"
        if (k.avoid.isNotEmpty()) out += "Checked against ${k.avoid.size} phrases your repos say to avoid"
        k.scriptFor(prompt)?.let { out += "Script that fits, from ${it.repo}: ${it.file}" }
        return out
    }

    // ---------------------------------------------------------------- checking

    private val wrongPlaceholder = Regex("\\{\\{\\s*(?:Char|CHAR|User|USER|chr|usr)\\s*\\}\\}|\\{\\{\\s+(?:char|user)\\s*\\}\\}|(?<!\\{)\\{(?:char|user)\\}(?!\\})|<(?:user|char|bot|BOT|USER|CHAR)>|\\bCHAR\\b|\\bUSER\\b")
    private val speaksForUser = Regex("\\{\\{user\\}\\}\\s+(?:feels|thinks|decides|says|nods|smiles|blushes|walks|looks|sighs)\\b", RegexOption.IGNORE_CASE)

    /** Worn-out phrases that make bots sound generic (after hardikpandya/stop-slop, MIT, plus common roleplay cliches). */
    val slopPhrases = listOf(
        "here's the thing", "let that sink in", "make no mistake", "full stop", "the truth is", "it turns out", "at the end of the day",
        "in a world where", "a testament to", "rich tapestry", "shivers down", "shiver down", "sent a shiver", "barely above a whisper",
        "ministrations", "a mix of", "eyes sparkling with", "smirks mischievously", "padded over", "maybe, just maybe", "ball is in your court",
        "little did", "can't help but", "the air was thick", "electricity between", "a dance of", "bites her lip", "bites his lip",
    )

    fun slopFound(text: String): List<String> {
        val t = text.lowercase().replace('\u2019', '\'')
        return slopPhrases.filter { t.contains(it) }
    }

    fun check(c: Character, k: Knowledge = Knowledge.EMPTY): List<Check> {
        val all = listOf(c.name, c.personality, c.scenario, c.firstMessage, c.exampleDialogs).joinToString("\n")
        val tokens = estTokens(c.personality)
        val bad = wrongPlaceholder.findAll(all).map { it.value }.distinct().take(3).toList()
        return listOf(
            Check(c.name.isNotBlank(), "Name is filled in", "Add a name; Janitor AI requires it."),
            Check(c.personality.trim().length >= 200, "Personality has enough detail", "Add 3 to 6 specific traits, appearance and speech rules. A sharp short card beats a long life story."),
            Check(tokens <= TOKEN_LIMIT, "Personality is about $tokens tokens (limit $TOKEN_LIMIT)", "Trim the backstory first: keep the events that change how they act."),
            Check(c.firstMessage.isNotBlank(), "Has a first message", "Write an opening line in the character's voice. It sets the tone for the whole chat."),
            Check(all.contains("{{char}}") && all.contains("{{user}}"), "Uses {{char}} and {{user}}", "Write {{char}} for the character and {{user}} for the person chatting."),
            Check(bad.isEmpty(), if (bad.isEmpty()) "No mistyped placeholders" else "Mistyped placeholders: ${bad.joinToString(" ")}", "Janitor AI only understands {{char}} and {{user}}, lower case, two braces."),
            Check(c.tags.any { it.equals("Limited", true) || it.equals("Limitless", true) }, "Tags include Limited or Limitless", "Add Limited (safe default) or Limitless (adults only)."),
            Check(!(c.tags.any { it.equals("Limited", true) } && c.tags.any { it.equals("Limitless", true) }), "Tags do not say both Limited and Limitless", "Keep only one of them."),
            Check(c.tags.size <= TAG_LIMIT, "${c.tags.size} tags (limit $TAG_LIMIT)", "Keep the 10 most useful tags."),
            Check(c.exampleDialogs.contains("<START>"), "Example dialogs use <START> blocks", "Add 2 short exchanges, each starting with <START>."),
            Check(!speaksForUser.containsMatchIn(c.firstMessage), "First message does not act for {{user}}", "Remove lines where {{user}} says or does something; let the person write their own actions."),
            (slopFound(all) + k.avoid.filter { all.lowercase().contains(it) }).distinct().let { f -> Check(f.isEmpty(), if (f.isEmpty()) "No worn-out AI phrases" else "Worn-out phrases: " + f.take(4).joinToString(", "), "Replace each with what actually happens: a specific action, sound or line.") },
        )
    }

    // ---------------------------------------------------------------- fixing

    private fun fixText(s: String): String = s
        .replace(Regex("\\{\\{\\s*(?:char|chr)\\s*\\}\\}|(?<!\\{)\\{char\\}(?!\\})|<(?:char|bot)>|\\bCHAR\\b", RegexOption.IGNORE_CASE), "{{char}}")
        .replace(Regex("\\{\\{\\s*(?:user|usr)\\s*\\}\\}|(?<!\\{)\\{user\\}(?!\\})|<user>|\\bUSER\\b", RegexOption.IGNORE_CASE), "{{user}}")
        .replace(Regex("[ \\t]+\\n"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    private fun fixExamples(s: String): String {
        val t = fixText(s)
        if (t.isBlank() || t.contains("<START>")) return t.replace(Regex("<start>", RegexOption.IGNORE_CASE), "<START>")
        return "<START>\n$t"
    }

    /** Fixes the easy mistakes. Wording (a missing first message) is left to the person. */
    fun fix(c: Character, k: Knowledge = Knowledge.EMPTY): Character {
        var tags = c.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        if (tags.none { it.equals("Limited", true) || it.equals("Limitless", true) }) tags = listOf("Limited") + tags
        val text = listOf(c.name, c.personality, c.scenario, c.firstMessage).joinToString("\n")
        val facts = k.loreFor(text, 2).filter { !c.scenario.contains(it.text) }
        val scenario = fixText(c.scenario).let { sc -> if (facts.isEmpty()) sc else (sc + "\n\nWorld facts: " + facts.joinToString(" ") { it.text.trimEnd('.') + "." }).trim() }
        val notes = if (k.isEmpty) emptyList() else listOf("Used your repos: " + k.repos.joinToString(", ")) +
            facts.groupBy { it.repo }.map { (repo, fs) -> "Added world facts from $repo: " + fs.joinToString(", ") { it.keywords.first() } } +
            (if (k.avoid.isNotEmpty()) listOf("Checked against ${k.avoid.size} phrases your repos say to avoid") else emptyList())
        return c.copy(
            repoNotes = notes,
            name = c.name.trim(),
            personality = fixText(c.personality),
            scenario = scenario,
            firstMessage = fixText(c.firstMessage),
            exampleDialogs = fixExamples(c.exampleDialogs),
            tags = tags.take(TAG_LIMIT),
        )
    }

    // ---------------------------------------------------------------- reading pasted text

    private val labels = listOf(
        "name" to Regex("^(?:name|character name|char name)\\s*:\\s*", RegexOption.IGNORE_CASE),
        "personality" to Regex("^(?:personality|description|persona|character description)\\s*:\\s*", RegexOption.IGNORE_CASE),
        "scenario" to Regex("^(?:scenario|world scenario|setting)\\s*:\\s*", RegexOption.IGNORE_CASE),
        "first" to Regex("^(?:first message|initial message|greeting|first mes)\\s*:\\s*", RegexOption.IGNORE_CASE),
        "examples" to Regex("^(?:example dialogs?|example dialogues?|examples?|example messages?)\\s*:\\s*", RegexOption.IGNORE_CASE),
        "tags" to Regex("^tags\\s*:\\s*", RegexOption.IGNORE_CASE),
    )

    private val inlineLabel = Regex("(?<=[.!?\"*])[ \\t]+(?=(?:Name|Personality|Scenario|First message|Initial message|Example dialogs?|Example dialogues?|Tags)\\s*:)", RegexOption.IGNORE_CASE)

    private fun splitTags(s: String) = s.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** Reads a pasted character: a card .json (V2, V3, old Janitor) or text with labels like "Name:". */
    fun parse(text: String): Character {
        val raw = text.trim()
        if (raw.startsWith("{")) runCatching { return fromJson(JSONObject(raw)) }
        // A one-line paste like "... at the fire. Tags: Fantasy" still splits into boxes.
        val t = raw.replace(inlineLabel, "\n")
        val parts = linkedMapOf<String, StringBuilder>()
        var current = "personality"
        for (line in t.lines()) {
            val hit = labels.firstOrNull { it.second.containsMatchIn(line.trim()) }
            if (hit != null) {
                current = hit.first
                parts.getOrPut(current) { StringBuilder() }.append(line.trim().replace(hit.second, "")).append('\n')
            } else parts.getOrPut(current) { StringBuilder() }.append(line).append('\n')
        }
        fun get(k: String) = parts[k]?.toString()?.trim().orEmpty()
        return Character(get("name"), get("personality"), get("scenario"), get("first"), get("examples"), splitTags(get("tags")))
    }

    private fun fromJson(o: JSONObject): Character {
        val d = o.optJSONObject("data") ?: o
        fun s(vararg keys: String) = keys.firstNotNullOfOrNull { k -> d.optString(k, "").takeIf { it.isNotBlank() } }.orEmpty()
        val tags = when (val raw = d.opt("tags")) {
            is JSONArray -> (0 until raw.length()).map { i -> (raw.opt(i) as? JSONObject)?.optString("name") ?: raw.optString(i) }
            is String -> splitTags(raw)
            else -> emptyList()
        }.map { it.trim() }.filter { it.isNotEmpty() }
        val personality = listOf(s("description", "char_persona"), s("personality")).filter { it.isNotBlank() }.distinct().joinToString("\n\n")
        return Character(s("name", "char_name"), personality, s("scenario", "world_scenario"),
            s("first_mes", "char_greeting", "first_message"), s("mes_example", "example_dialogue"), tags)
    }

    // ---------------------------------------------------------------- saving

    /** Character Card V3, the portable format SillyTavern and card editors read. */
    fun toCardV3(c: Character): String {
        val data = JSONObject()
            .put("name", c.name).put("description", c.personality).put("personality", "")
            .put("scenario", c.scenario).put("first_mes", c.firstMessage).put("mes_example", c.exampleDialogs)
            .put("tags", JSONArray(c.tags)).put("creator", "").put("character_version", "1.0")
            .put("alternate_greetings", JSONArray()).put("group_only_greetings", JSONArray())
            .put("system_prompt", "").put("post_history_instructions", "").put("extensions", JSONObject())
            .put("creator_notes", "Made with Character Maker. Paste each box into Janitor AI's Create a Character page.")
        return JSONObject().put("spec", "chara_card_v3").put("spec_version", "3.0").put("data", data).toString(2)
    }

    fun fileName(c: Character): String =
        (c.name.replace(Regex("[^\\w\\- ]+"), "").trim().replace(Regex("\\s+"), "-").lowercase().ifEmpty { "character" }) + "-card.json"
}
