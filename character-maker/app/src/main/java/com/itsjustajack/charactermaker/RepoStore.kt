package com.itsjustajack.charactermaker

import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.storage.file.WindowCacheConfig
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One repo the person added. */
data class AddedRepo(val id: String, val name: String, val url: String, val textFiles: Int)

/** A public GitHub repo link, checked and tidied. Only github.com/owner/repo is accepted. */
object GitHubLink {
    private val re = Regex("^(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9-]{1,39})/([A-Za-z0-9._-]{1,100}?)(?:\\.git)?/?$")

    /** Returns (owner, repo) or null. */
    fun parse(link: String): Pair<String, String>? {
        val m = re.find(link.trim()) ?: return null
        val repo = m.groupValues[2]
        if (repo == "." || repo == "..") return null
        return m.groupValues[1] to repo
    }

    fun cloneUrl(owner: String, repo: String) = "https://github.com/$owner/$repo.git"
}

/**
 * Keeps the person's added repos in the app's private storage, in the order they were added.
 * Clones only the exact link given (JGit, no login), then keeps the text and drops the .git folder.
 * Never runs anything from a repo.
 */
class RepoStore(private val root: File) {
    private val dir = File(root, "repos").apply { mkdirs() }
    private val index = File(root, "repos.json")

    init { quietGitConfig() }

    @Synchronized
    fun list(): List<AddedRepo> {
        if (!index.exists()) return emptyList()
        return runCatching {
            val a = JSONArray(index.readText())
            (0 until a.length()).map { i -> a.getJSONObject(i).let { AddedRepo(it.getString("id"), it.getString("name"), it.getString("url"), it.optInt("files")) } }
                .filter { File(dir, it.id).isDirectory }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    private fun save(list: List<AddedRepo>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("url", it.url).put("files", it.textFiles)) }
        val tmp = File(root, "repos.json.tmp"); tmp.writeText(a.toString()); tmp.renameTo(index)
    }

    /** Clones the repo. Throws on a bad link or a failed clone. Adding the same repo again refreshes it. */
    fun add(link: String): AddedRepo {
        val (owner, repo) = GitHubLink.parse(link) ?: throw IllegalArgumentException("bad link")
        val id = "${owner}__${repo}".lowercase()
        val tmp = File(dir, "$id.cloning").apply { deleteRecursively() }
        try {
            Git.cloneRepository()
                .setURI(GitHubLink.cloneUrl(owner, repo))
                .setDirectory(tmp)
                .setCloneAllBranches(false)
                .setCloneSubmodules(false)
                .call().close()
            File(tmp, ".git").deleteRecursively() // we only ever read the files
            val target = File(dir, id)
            target.deleteRecursively()
            if (!tmp.renameTo(target)) throw IllegalStateException("could not store the repo")
            val added = AddedRepo(id, repo, "https://github.com/$owner/$repo", Knowledge.countTextFiles(target))
            save(list().filter { it.id != id } + added)
            return added
        } catch (e: Throwable) {
            tmp.deleteRecursively()
            throw e
        }
    }

    fun remove(id: String) {
        File(dir, id).deleteRecursively()
        save(list().filter { it.id != id })
    }

    /** Reads every added repo, first added first. */
    fun readAll(): List<RepoText> = list().map { Knowledge.readRepo(it.name, File(dir, it.id)) }

    private companion object {
        @Volatile var quiet = false

        /** JGit looks for git config files outside the app on a phone; give it empty ones instead. */
        fun quietGitConfig() {
            if (quiet) return
            quiet = true
            // Phones have no JMX; don't let JGit try to register its cache stats there.
            runCatching { WindowCacheConfig().apply { setExposeStatsViaJmx(false) }.install() }
            val base = SystemReader.getInstance()
            SystemReader.setInstance(object : SystemReader() {
                override fun getHostname(): String = "localhost"
                override fun getenv(variable: String?): String? = null
                override fun getProperty(key: String?): String? = base.getProperty(key)
                override fun openUserConfig(parent: Config?, fs: FS?): FileBasedConfig = empty(parent, fs)
                override fun openSystemConfig(parent: Config?, fs: FS?): FileBasedConfig = empty(parent, fs)
                override fun openJGitConfig(parent: Config?, fs: FS?): FileBasedConfig = empty(parent, fs)
                override fun getCurrentTime(): Long = System.currentTimeMillis()
                override fun getTimezone(`when`: Long): Int = base.getTimezone(`when`)
            })
        }

        fun empty(parent: Config?, fs: FS?) = object : FileBasedConfig(parent, null, fs) {
            override fun load() {}
            override fun isOutdated() = false
            override fun save() {}
        }
    }
}
