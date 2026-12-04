package com.itsjustajack.charactermaker

import java.io.File

/** One text file read from an added repo. */
data class RepoFile(val path: String, val text: String)

/** One added repo's text, in the order the person added it. */
data class RepoText(val name: String, val files: List<RepoFile>)

/** A short world fact from a lorebook template: shown only when the prompt mentions one of its keywords. */
data class LoreFact(val keywords: List<String>, val text: String, val repo: String)

/** A script template from a Janitor scripts repo, with the words it is about. */
data class ScriptTemplate(val file: String, val words: Set<String>, val repo: String)

/**
 * What the app learned from the person's repos. Built by reading text only:
 * no code from a repo is ever run, and no file is copied whole.
 */
data class Knowledge(
    val repos: List<String> = emptyList(),
    val names: List<String> = emptyList(),
    val avoid: List<String> = emptyList(),
    val styleRules: List<String> = emptyList(),
    val lore: List<LoreFact> = emptyList(),
    val scripts: List<ScriptTemplate> = emptyList(),
    val tags: List<String> = emptyList(),
) {
    val isEmpty get() = repos.isEmpty()

    companion object {
        val EMPTY = Knowledge()
        const val MAX_FILE_BYTES = 1L shl 20
        private val TEXT_EXT = setOf("md", "txt", "json", "js", "yaml", "yml")
        private val SKIP_DIRS = setOf(".git", "node_modules")

        /** Text files only (.md .txt .json .js .yaml .yml), no .git or node_modules, nothing over 1 MB. */
        fun readRepo(name: String, dir: File): RepoText {
            val out = ArrayList<RepoFile>()
            fun walk(d: File, rel: String) {
                val kids = d.listFiles() ?: return
                kids.sortBy { it.name }
                for (f in kids) {
                    val r = if (rel.isEmpty()) f.name else "$rel/${f.name}"
                    if (f.isDirectory) { if (f.name !in SKIP_DIRS) walk(f, r); continue }
                    if (f.extension.lowercase() !in TEXT_EXT || f.length() > MAX_FILE_BYTES) continue
                    val bytes = runCatching { f.readBytes() }.getOrNull() ?: continue
                    if (bytes.any { it == 0.toByte() }) continue // binary pretending to be text
                    out += RepoFile(r, String(bytes, Charsets.UTF_8))
                }
            }
            walk(dir, "")
            return RepoText(name, out)
        }

        fun countTextFiles(dir: File) = readRepo("", dir).files.size

        private val writingWords = Regex("\\b(char|character|\\{\\{char\\}\\}|\\{\\{user\\}\\}|dialogue|dialog|reply|replies|response|writing|prose|tone|voice|scene|story|narrat|sentence|words?|describe|show)\\b", RegexOption.IGNORE_CASE)
        private val ruleWords = Regex("\\b(never|always|must|avoid|don't|do not|keep|prefer|use)\\b", RegexOption.IGNORE_CASE)
        private val codeish = Regex("[`{}=<>\\[\\]|#@$]|\\*\\*|\\(\\)|https?://|\\b[A-Z_]{4,}\\b|\\d{2,}")
        private val techWords = Regex("\\.js\\b|\\bline\\b|script|regex|flag|\\bhex\\b|token|context\\.|function", RegexOption.IGNORE_CASE)
        private val avoidHeading = Regex("^#{1,6}\\s.*\\b(avoid|banned|never|clich|slop|phrases?|don'?t|remove|forbidden)\\b", RegexOption.IGNORE_CASE)
        private val quoted = Regex("[\"“]([^\"”]{4,60})[\"”]")
        private val nameLine = Regex("^\\s*(?:[-*]\\s*)?(?:\\*\\*)?(?:[Nn]ame|[Cc]haracter [Nn]ame|[Ff]ull [Nn]ame)(?:\\*\\*)?\\s*:\\s*(?:\\*\\*)?([A-Z][\\p{L}'\\-]+(?:\\s[A-Z][\\p{L}'\\-]+)?)\\s*$")
        private val keywordsRe = Regex("keywords\\s*:\\s*\\[([^\\]]{1,300})\\]")
        private val factRe = Regex("scenario\\s*:\\s*(['\"])((?:\\\\.|(?!\\1).){20,220})\\1")
        private val stop = setOf("template", "readme", "the", "and", "lorebook", "script", "md", "js", "plan", "combined", "exploration", "property")

        private fun clean(s: String) = s.trim().trimStart('-', '*', '+', ' ').trim().replace(Regex("\\s+"), " ")

        /** Learn from the repos, first-added first. The first repo's items come first, so they win. */
        fun learn(repos: List<RepoText>): Knowledge {
            val names = LinkedHashSet<String>(); val avoid = LinkedHashSet<String>(); val rules = LinkedHashSet<String>()
            val lore = ArrayList<LoreFact>(); val scripts = ArrayList<ScriptTemplate>(); val tags = LinkedHashSet<String>()
            for (repo in repos) {
                // A Janitor scripts repo's bullet rules are about scripts, not about how a character writes.
                val scriptsRepo = repo.files.any { it.path.endsWith(".js") && (it.text.contains("context.character") || it.text.contains("context.chat")) }
                for (f in repo.files) {
                    val ext = f.path.substringAfterLast('.', "").lowercase()
                    if (ext == "js") {
                        // Lorebook templates: { keywords: [...], ..., scenario: '...' }  -> short world facts.
                        for (k in keywordsRe.findAll(f.text)) {
                            val words = Regex("['\"]([^'\"]{2,40})['\"]").findAll(k.groupValues[1]).map { it.groupValues[1].lowercase().trim() }.filter { it.isNotEmpty() }.toList()
                            if (words.isEmpty()) continue
                            val after = f.text.substring(k.range.last, minOf(f.text.length, k.range.last + 1500))
                            val fact = factRe.find(after)?.groupValues?.get(2)?.replace("\\'", "'")?.replace("\\\"", "\"")?.trim() ?: continue
                            if (fact.endsWith("'") || fact.length < 20) continue
                            lore += LoreFact(words, fact.trimEnd(), repo.name)
                        }
                        val base = f.path.substringAfterLast('/').substringBeforeLast('.')
                        val words = base.split('_', '-', ' ').map { it.lowercase() }.filter { it.length > 2 && it !in stop }.toSet()
                        if (words.isNotEmpty() && (f.text.contains("context.character") || f.text.contains("context.chat"))) scripts += ScriptTemplate(f.path, words, repo.name)
                        continue
                    }
                    var underAvoid = false
                    for (line in f.text.lines()) {
                        val t = line.trim()
                        if (t.startsWith("#")) { underAvoid = avoidHeading.containsMatchIn(t); continue }
                        nameLine.find(line)?.let { names += it.groupValues[1] }
                        val bullet = t.startsWith("- ") || t.startsWith("* ") || t.startsWith("+ ")
                        if (bullet && underAvoid) {
                            quoted.findAll(t).forEach { m -> m.groupValues[1].lowercase().trim().trimEnd('.', ',', ':', '!', '?').let { if (it.length in 4..60 && !it.contains("[")) avoid += it } }
                        }
                        if (bullet) {
                            val c = clean(t)
                            if (c.length in 20..140 && ruleWords.containsMatchIn(c) && writingWords.containsMatchIn(c) && !codeish.containsMatchIn(c) && !techWords.containsMatchIn(c) && !scriptsRepo) rules += c.trimEnd('.') + "."
                        }
                        if (t.lowercase().startsWith("tags:")) t.substringAfter(':').split(',').map { it.trim() }.filter { it.length in 2..24 }.forEach { tags += it }
                    }
                }
            }
            return Knowledge(repos.map { it.name }, names.toList(), avoid.toList(), rules.toList(), lore, scripts, tags.toList())
        }
    }

    /** Facts whose keywords the text mentions, first repo first, at most [max]. */
    fun loreFor(text: String, max: Int = 3): List<LoreFact> {
        val t = text.lowercase()
        return lore.filter { f -> f.keywords.any { k -> Regex("\\b" + Regex.escape(k) + "\\b").containsMatchIn(t) } }.distinctBy { it.keywords.first() }.take(max)
    }

    private val synonyms = mapOf(
        "dice" to "dice roll rolls d20 chance luck", "faction" to "faction guild kingdom politics alliance war",
        "memory" to "remember memory memories forget recall", "persistent" to "remember memory secret", "hidden" to "secret hidden",
        "investigation" to "mystery detective investigation clue clues crime", "omniscience" to "mystery detective secret",
        "multiple" to "group several cast party friends", "character" to "group several cast party",
        "timedelay" to "time delay later clue clues", "delay" to "time later", "time" to "time day night",
        "complex" to "world lore kingdom city", "adaptive" to "world lore", "progressive" to "world lore",
        "context" to "group cast awareness", "awareness" to "group cast",
    )

    /** The script template that best fits the prompt, or null. */
    fun scriptFor(prompt: String): ScriptTemplate? {
        val words = prompt.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length > 2 }.toSet()
        return scripts.map { s ->
            s to s.words.sumOf { w -> (if (w in words) 2 else 0) + (synonyms[w]?.split(' ')?.count { it in words } ?: 0) }
        }.filter { it.second > 0 }.maxByOrNull { it.second }?.first
    }
}
