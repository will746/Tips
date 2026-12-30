package com.tips.app.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import com.mikepenz.markdown.model.ReferenceLinkHandlerImpl
import com.mikepenz.markdown.model.State as MarkdownAstState
import com.mikepenz.markdown.model.parseMarkdownFlow
import com.tips.app.model.GitHistoryResult
import kotlinx.coroutines.flow.first
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.MarkdownParser
import com.tips.app.model.GitSyncStatus
import com.tips.app.model.IndexedNote
import com.tips.app.model.NoteSearchResult
import com.tips.app.model.OutlineItem
import com.tips.app.model.VaultNode
import com.tips.app.platform.PlatformBridge
import com.tips.app.service.AdbSyncService
import com.tips.app.service.JGitService
import com.tips.app.service.LanSyncService
import com.tips.app.service.MarkdownParserHelper
import com.tips.app.service.SearchService
import com.tips.app.service.VaultService
import com.tips.app.theme.AppThemeStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class NoteViewMode { PREVIEW, SPLIT, EDIT }

enum class SidebarTab { FILES, SEARCH, TAGS }

enum class RightSidebarTab { OUTLINE, BACKLINKS, HISTORY }

enum class VaultSortMode { NAME_ASC, MODIFIED_DESC }

enum class ExternalLaunchAction { NEW_NOTE, OPEN_DRAWER }

data class OutlineJumpRequest(
    val outlineIndex: Int,
    val item: OutlineItem,
    val nonce: Long,
)

/** Central reactive state holder for the Compose Multiplatform Tips app. */
class TipsStateHolder(
    private val vaultService: VaultService = VaultService(),
    private val searchService: SearchService = SearchService(),
    val gitService: JGitService = JGitService(),
    val adbSyncService: AdbSyncService = AdbSyncService(),
    val lanSyncService: LanSyncService = LanSyncService(),
    mainDispatcher: CoroutineDispatcher = Dispatchers.Main,
) {
    private val scope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val stateMutex = Mutex()
    private val cacheLock = Any()
    private val noteContentCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 32
    }
    private val markdownAstCache = object : LinkedHashMap<String, Pair<String, MarkdownAstState>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<String, MarkdownAstState>>?): Boolean =
            size > 32
    }
    private var autoSaveJob: Job? = null
    private var parseJob: Job? = null
    private var indexJob: Job? = null
    private var prewarmJob: Job? = null
    private var lastFilePrefJob: Job? = null
    private val gfmFlavour = GFMFlavourDescriptor()
    private var initialized = false

    var isLoading by mutableStateOf(false)
        private set

    var vaultPath by mutableStateOf<String?>(null)
        private set

    var recentVaults by mutableStateOf<List<String>>(emptyList())
        private set

    val vaultName: String
        get() = vaultPath?.let { File(it).name } ?: "Tips"

    var tree by mutableStateOf<List<VaultNode>>(emptyList())
        private set

    var allFiles by mutableStateOf<List<VaultNode>>(emptyList())
        private set

    var pinnedPaths by mutableStateOf<Set<String>>(emptySet())
        private set

    private var customOrderByParent: Map<String, List<String>> = emptyMap()

    val openTabs = mutableStateListOf<VaultNode>()

    private val backStack = mutableListOf<String>()
    private val forwardStack = mutableListOf<String>()

    var canGoBack by mutableStateOf(false)
        private set

    var canGoForward by mutableStateOf(false)
        private set

    var activeNote by mutableStateOf<VaultNode?>(null)
        private set

    var editorValue by mutableStateOf(TextFieldValue(""))
        private set

    private var lastSavedContent: String = ""

    var isDirty by mutableStateOf(false)
        private set

    var viewMode by mutableStateOf(NoteViewMode.PREVIEW)
        private set

    var sidebarTab by mutableStateOf(SidebarTab.FILES)
        private set

    var rightSidebarTab by mutableStateOf(RightSidebarTab.OUTLINE)
        private set

    var sidebarVisible by mutableStateOf(true)
        private set

    var rightSidebarVisible by mutableStateOf(false)
        private set

    var showFormattingBar by mutableStateOf(PlatformBridge.isAndroid)
        private set

    var sortMode by mutableStateOf(VaultSortMode.NAME_ASC)
        private set

    var isDarkTheme by mutableStateOf(true)
        private set

    var themeStyle by mutableStateOf(AppThemeStyle.NEUTRAL)
        private set

    var activeWordCount by mutableStateOf(0)
        private set

    var activeMarkdownState by mutableStateOf<MarkdownAstState?>(null)
        private set

    private var activeMarkdownSource: String = ""

    var isFullWidthPreview by mutableStateOf(false)
        private set

    var isLandscapePreview by mutableStateOf(false)
        private set

    var outline by mutableStateOf<List<OutlineItem>>(emptyList())
        private set

    var backlinks by mutableStateOf<List<IndexedNote>>(emptyList())
        private set

    var searchQuery by mutableStateOf("")
        private set

    var selectedTag by mutableStateOf<String?>(null)
        private set

    var searchResults by mutableStateOf<List<NoteSearchResult>>(emptyList())
        private set

    var allTags by mutableStateOf<List<Pair<String, Int>>>(emptyList())
        private set

    var adbRemotePath by mutableStateOf("/sdcard/Documents/TipsVault")
        private set

    var lanHost by mutableStateOf("")
        private set

    var lanPort by mutableStateOf(8765)
        private set

    var lanPin by mutableStateOf("")

    var cachedGitSyncStatus by mutableStateOf<GitSyncStatus?>(null)
        private set

    var lastSyncSummary by mutableStateOf<String?>(null)
        private set

    var gitHistoryRevision by mutableStateOf(0)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    var showQuickSwitcher by mutableStateOf(false)
    var showSyncDialog by mutableStateOf(false)
    var showInNoteFind by mutableStateOf(false)

    var pendingExternalAction by mutableStateOf<ExternalLaunchAction?>(null)
        private set

    var outlineJumpRequest by mutableStateOf<OutlineJumpRequest?>(null)
        private set
    private var outlineJumpNonce = 0L

    fun dispatchExternalAction(action: ExternalLaunchAction) {
        pendingExternalAction = action
    }

    fun consumeExternalAction(): ExternalLaunchAction? {
        val action = pendingExternalAction
        pendingExternalAction = null
        return action
    }

    fun jumpToOutline(index: Int, item: OutlineItem) {
        outlineJumpNonce++
        outlineJumpRequest = OutlineJumpRequest(index, item, outlineJumpNonce)
    }

    val activeCharCount: Int
        get() = editorValue.text.replace("\r", "").replace("\n", "").length

    init {
        loadSavedPrefsSync()
    }

    private fun loadSavedPrefsSync() {
        isDarkTheme = PlatformBridge.loadPref("theme_dark", "true") == "true"
        themeStyle = runCatching {
            AppThemeStyle.valueOf(PlatformBridge.loadPref("theme_style", AppThemeStyle.NEUTRAL.name))
        }.getOrDefault(AppThemeStyle.NEUTRAL)
        viewMode = runCatching {
            NoteViewMode.valueOf(PlatformBridge.loadPref("view_mode", NoteViewMode.PREVIEW.name))
        }.getOrDefault(NoteViewMode.PREVIEW)
        isFullWidthPreview = PlatformBridge.loadPref("full_width", "false") == "true"
        adbRemotePath = PlatformBridge.loadPref("adb_remote_path", "/sdcard/Documents/TipsVault")
        lanHost = PlatformBridge.loadPref("lan_host", "")
        lanPort = PlatformBridge.loadPref("lan_port", "8765").toIntOrNull() ?: 8765
        recentVaults = PlatformBridge.loadPref("recent_vaults", "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && File(it).isDirectory }
            .distinct()
        pinnedPaths = PlatformBridge.loadPref("pinned_paths", "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        customOrderByParent = loadCustomOrderPref()
        val savedVault = PlatformBridge.loadPref("vault_path", "")
        if (savedVault.isNotEmpty() && File(savedVault).isDirectory) {
            vaultPath = savedVault
        }
    }

    fun initialize() {
        if (initialized) return
        initialized = true
        if (vaultPath == null) {
            loadSavedPrefsSync()
        }
        val savedVault = vaultPath ?: return
        val savedFile = PlatformBridge.loadPref("last_file", "")
        openVault(savedVault, preferredNotePath = savedFile.ifEmpty { null })
    }

    fun openVault(path: String, preferredNotePath: String? = null) {
        scope.launch {
            var backgroundFiles: List<VaultNode>? = null
            stateMutex.withLock {
                saveCurrentNoteUnlocked()
                indexJob?.cancel()
                prewarmJob?.cancel()
                isLoading = true
                statusMessage = null
                try {
                    // Phase 1: Parallel fast first frame — scan metadata & preload preferred note concurrently
                    val (scanned, files, preloaded) = withContext(Dispatchers.IO) {
                        coroutineScope {
                            val scanDeferred = async {
                                val raw = vaultService.scanVault(path)
                                val sorted = sortTree(raw, path)
                                val flat = vaultService.flattenFiles(sorted)
                                sorted to flat
                            }
                            val preloadDeferred = if (preferredNotePath != null && File(preferredNotePath).isFile) {
                                async {
                                    runCatching {
                                        val text = vaultService.readNote(preferredNotePath)
                                        val words = countWords(text)
                                        val o = MarkdownParserHelper.extractOutline(text)
                                        val ast = if (text.isBlank()) null else parseMarkdownAst(text)
                                        NoteLoadPayload(text, words, o, emptyList(), ast)
                                    }.getOrNull()
                                }
                            } else {
                                null
                            }
                            val (s, f) = scanDeferred.await()
                            Triple(s, f, preloadDeferred?.await())
                        }
                    }
                    vaultPath = path
                    PlatformBridge.savePref("vault_path", path)
                    recordRecentVault(path)
                    clearCaches()
                    tree = scanned
                    allFiles = files
                    openTabs.clear()
                    backStack.clear()
                    forwardStack.clear()
                    updateHistoryFlags()

                    val target = preferredNotePath?.let { p -> files.firstOrNull { it.path == p } }
                        ?: files.firstOrNull()
                    if (target != null) {
                        if (target.path == preferredNotePath && preloaded != null) {
                            synchronized(cacheLock) {
                                noteContentCache[target.path] = preloaded.content
                                preloaded.markdownState?.let {
                                    markdownAstCache[target.path] = preloaded.content to it
                                }
                            }
                        }
                        loadNoteIntoEditor(target, pushHistory = false)
                    } else {
                        clearActiveNote()
                    }
                    backgroundFiles = files
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "打开仓库失败：${e.message}"
                } finally {
                    isLoading = false
                }
            }

            // Phase 2: Non-blocking background Git check + full-text index build + AST pre-warm
            val filesForIndex = backgroundFiles ?: return@launch
            indexJob = scope.launch {
                try {
                    val warmedGit = withContext(Dispatchers.IO) {
                        if (!hasGitAncestor(path)) {
                            runCatching { gitService.ensureGitInitialized(path) }
                        }
                        searchService.buildIndex(path, filesForIndex)
                        runCatching { gitService.getSyncStatus(path) }.getOrNull()
                    }
                    if (vaultPath == path) {
                        cachedGitSyncStatus = warmedGit
                        gitHistoryRevision++
                        refreshTagsAndSearch()
                        activeNote?.let { backlinks = searchService.findBacklinks(it) }
                        schedulePrewarmAst(path, filesForIndex)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Non-fatal background indexing error
                }
            }
        }
    }

    private fun hasGitAncestor(startPath: String): Boolean {
        var current: File? = File(startPath).absoluteFile
        while (current != null) {
            if (File(current, ".git").exists()) return true
            current = current.parentFile
        }
        return false
    }

    fun createNewVault(parentDir: String, name: String) {
        scope.launch {
            isLoading = true
            statusMessage = null
            try {
                val createdPath = withContext(Dispatchers.IO) {
                    vaultService.createFolder(parentDir, name)
                }
                openVault(createdPath)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusMessage = "新建仓库失败：${e.message}"
                isLoading = false
            }
        }
    }

    private fun recordRecentVault(path: String) {
        val updated = (listOf(path) + recentVaults)
            .map { it.trim() }
            .filter { it.isNotEmpty() && File(it).isDirectory }
            .distinct()
            .take(10)
        recentVaults = updated
        PlatformBridge.savePref("recent_vaults", updated.joinToString("\n"))
    }

    fun removeVault(path: String, removeGit: Boolean = true) {
        scope.launch {
            var nextToOpen: String? = null
            stateMutex.withLock {
                try {
                    val removingActive = path == vaultPath
                    if (removingActive) {
                        saveCurrentNoteUnlocked()
                    }
                    val updated = recentVaults.filter { it != path }
                    recentVaults = updated
                    PlatformBridge.savePref("recent_vaults", updated.joinToString("\n"))

                    val vaultPrefix = "$path/"
                    val cleanedPins = pinnedPaths.filterNot { it == path || it.startsWith(vaultPrefix) }.toSet()
                    if (cleanedPins != pinnedPaths) {
                        savePinnedPaths(cleanedPins)
                    }
                    val cleanedOrder = customOrderByParent.filterKeys { it != path && !it.startsWith(vaultPrefix) }
                    if (cleanedOrder != customOrderByParent) {
                        saveCustomOrder(cleanedOrder)
                    }

                    if (removeGit) {
                        withContext(Dispatchers.IO) {
                            gitService.removeGitRepo(path)
                        }
                    }

                    if (removingActive) {
                        indexJob?.cancel()
                        val nextVault = updated.firstOrNull { File(it).isDirectory }
                        if (nextVault == null) {
                            vaultPath = null
                            cachedGitSyncStatus = null
                            PlatformBridge.savePref("vault_path", "")
                            PlatformBridge.savePref("last_file", "")
                            tree = emptyList()
                            allFiles = emptyList()
                            clearCaches()
                            openTabs.clear()
                            backStack.clear()
                            forwardStack.clear()
                            updateHistoryFlags()
                            clearActiveNote()
                        } else {
                            nextToOpen = nextVault
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "移除仓库失败：${e.message}"
                }
            }
            nextToOpen?.let { openVault(it) }
        }
    }

    fun refreshVault() {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                try {
                    saveCurrentNoteUnlocked()
                    val currentPath = activeNote?.path
                    val (sorted, flat) = withContext(Dispatchers.IO) {
                        val raw = sortTree(vaultService.scanVault(root), root)
                        val fl = vaultService.flattenFiles(raw)
                        searchService.buildIndex(root, fl)
                        raw to fl
                    }
                    tree = sorted
                    allFiles = flat
                    clearCaches()
                    gitHistoryRevision++
                    refreshTagsAndSearch()

                    val updatedTabs = openTabs.mapNotNull { tab -> flat.firstOrNull { it.path == tab.path } }
                    openTabs.clear()
                    openTabs.addAll(updatedTabs)

                    val matched = currentPath?.let { p -> flat.firstOrNull { it.path == p } }
                        ?: flat.firstOrNull()
                    if (matched != null) {
                        loadNoteIntoEditor(matched, pushHistory = false)
                    } else {
                        clearActiveNote()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "刷新仓库失败：${e.message}"
                }
            }
        }
    }

    fun openNote(note: VaultNode, pushHistory: Boolean = true, clearForward: Boolean = true) {
        if (note.isDirectory || activeNote?.path == note.path) return
        scope.launch {
            stateMutex.withLock {
                if (activeNote?.path == note.path) return@withLock
                saveCurrentNoteUnlocked()
                try {
                    loadNoteIntoEditor(note, pushHistory, clearForward)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "读取文件失败：${e.message}"
                }
            }
        }
    }

    fun openNoteByPath(filePath: String) {
        allFiles.firstOrNull { it.path == filePath }?.let { openNote(it) }
    }

    fun closeTab(tab: VaultNode) {
        scope.launch {
            stateMutex.withLock {
                val idx = openTabs.indexOfFirst { it.path == tab.path }
                if (idx < 0) return@withLock
                val wasActive = activeNote?.path == tab.path
                if (wasActive) saveCurrentNoteUnlocked()
                openTabs.removeAt(idx)
                if (wasActive) {
                    if (openTabs.isEmpty()) {
                        clearActiveNote()
                    } else {
                        val nextIdx = if (idx < openTabs.size) idx else openTabs.lastIndex
                        loadNoteIntoEditor(openTabs[nextIdx], pushHistory = false, clearForward = false)
                    }
                }
            }
        }
    }

    fun goBack() {
        if (backStack.isEmpty()) return
        val prevPath = backStack.removeAt(backStack.lastIndex)
        val target = allFiles.firstOrNull { it.path == prevPath }
        if (target == null) {
            updateHistoryFlags()
            return
        }
        activeNote?.path?.let { forwardStack.add(it) }
        updateHistoryFlags()
        openNote(target, pushHistory = false, clearForward = false)
    }

    fun goForward() {
        if (forwardStack.isEmpty()) return
        val nextPath = forwardStack.removeAt(forwardStack.lastIndex)
        val target = allFiles.firstOrNull { it.path == nextPath }
        if (target == null) {
            updateHistoryFlags()
            return
        }
        activeNote?.path?.let { backStack.add(it) }
        updateHistoryFlags()
        openNote(target, pushHistory = false, clearForward = false)
    }

    fun onEditorValueChange(newValue: TextFieldValue) {
        val textChanged = newValue.text != editorValue.text
        editorValue = newValue
        if (!textChanged || activeNote == null) return

        activeWordCount = countWords(newValue.text)
        isDirty = newValue.text != lastSavedContent
        parseJob?.cancel()
        val currentNotePath = activeNote?.path
        parseJob = scope.launch {
            delay(200)
            val text = editorValue.text
            val (parsedOutline, parsedAst) = withContext(Dispatchers.Default) {
                val o = MarkdownParserHelper.extractOutline(text)
                val ast = if (text.isBlank()) null else parseMarkdownAst(text)
                o to ast
            }
            if (editorValue.text == text && activeNote?.path == currentNotePath) {
                outline = parsedOutline
                activeMarkdownState = parsedAst
                activeMarkdownSource = text
                if (currentNotePath != null && parsedAst != null) {
                    synchronized(cacheLock) {
                        markdownAstCache[currentNotePath] = text to parsedAst
                    }
                }
            }
        }
        if (isDirty) {
            autoSaveJob?.cancel()
            autoSaveJob = scope.launch {
                delay(800)
                saveCurrentNoteImmediate()
            }
        }
    }

    fun saveCurrentNote() {
        scope.launch { saveCurrentNoteImmediate() }
    }

    suspend fun saveCurrentNoteImmediate() {
        stateMutex.withLock { saveCurrentNoteUnlocked() }
    }

    private suspend fun saveCurrentNoteUnlocked() {
        val currentJob = currentCoroutineContext()[Job]
        if (autoSaveJob !== currentJob) {
            autoSaveJob?.cancel()
        }
        val note = activeNote ?: return
        val root = vaultPath ?: return
        val text = editorValue.text
        if (text == lastSavedContent && !isDirty) return
        try {
            withContext(Dispatchers.IO + NonCancellable) {
                vaultService.writeNote(note.path, text)
            }
            lastSavedContent = text
            isDirty = false
            synchronized(cacheLock) {
                noteContentCache[note.path] = text
            }
            gitHistoryRevision++
            if (statusMessage?.startsWith("保存失败") == true) {
                statusMessage = null
            }
            searchService.upsertNote(root, note.path, text)
            outline = MarkdownParserHelper.extractOutline(text)
            backlinks = searchService.findBacklinks(note)
            refreshTagsAndSearch()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            statusMessage = "保存失败：${e.message}"
        }
    }

    fun replaceActiveNoteContent(content: String) {
        val notePath = activeNote?.path ?: return
        editorValue = TextFieldValue(content)
        activeWordCount = countWords(content)
        isDirty = content != lastSavedContent
        parseJob?.cancel()
        parseJob = scope.launch {
            val (parsedOutline, parsedAst) = withContext(Dispatchers.Default) {
                val o = MarkdownParserHelper.extractOutline(content)
                val ast = if (content.isBlank()) null else parseMarkdownAst(content)
                o to ast
            }
            if (activeNote?.path == notePath && editorValue.text == content) {
                outline = parsedOutline
                activeMarkdownState = parsedAst
                activeMarkdownSource = content
                if (parsedAst != null) {
                    synchronized(cacheLock) {
                        markdownAstCache[notePath] = content to parsedAst
                    }
                }
            }
        }
        saveCurrentNote()
    }

    private fun defaultTargetParentDir(root: String): String {
        val active = activeNote ?: return root
        val parent = File(active.path).parentFile ?: return root
        val rootAbs = File(root).absolutePath
        val parentAbs = parent.absolutePath
        return if (parent.isDirectory && (parentAbs == rootAbs || parentAbs.startsWith("$rootAbs/"))) {
            parentAbs
        } else {
            root
        }
    }

    fun createUntitledNote(parentDir: String? = null, onCreated: (String) -> Unit = {}) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                saveCurrentNoteUnlocked()
                try {
                    val dir = parentDir ?: defaultTargetParentDir(root)
                    val createdPath = withContext(Dispatchers.IO) {
                        var base = "未命名"
                        var index = 2
                        while (File(dir, "$base.md").exists() || File(dir, base).exists()) {
                            base = "未命名 $index"
                            index++
                        }
                        vaultService.createNote(dir, "$base.md", "")
                    }
                    val sorted = sortTree(withContext(Dispatchers.IO) { vaultService.scanVault(root) })
                    val flat = vaultService.flattenFiles(sorted)
                    tree = sorted
                    allFiles = flat
                    searchService.upsertNote(root, createdPath, "")
                    refreshTagsAndSearch()

                    flat.firstOrNull { it.path == createdPath }?.let {
                        if (viewMode == NoteViewMode.PREVIEW) {
                            viewMode = NoteViewMode.EDIT
                            PlatformBridge.savePref("view_mode", NoteViewMode.EDIT.name)
                            if (isLandscapePreview) {
                                isLandscapePreview = false
                                PlatformBridge.setLandscapePreview(false)
                            }
                        }
                        loadNoteIntoEditor(it)
                    }
                    onCreated(createdPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "创建笔记失败：${e.message}"
                }
            }
        }
    }

    fun createNote(name: String, parentDir: String? = null, initialContent: String = "") {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                saveCurrentNoteUnlocked()
                try {
                    val dir = parentDir ?: root
                    val createdPath = withContext(Dispatchers.IO) {
                        vaultService.createNote(dir, name, initialContent)
                    }
                    val sorted = sortTree(withContext(Dispatchers.IO) { vaultService.scanVault(root) })
                    val flat = vaultService.flattenFiles(sorted)
                    tree = sorted
                    allFiles = flat
                    searchService.upsertNote(root, createdPath, initialContent)
                    refreshTagsAndSearch()

                    flat.firstOrNull { it.path == createdPath }?.let {
                        if (viewMode == NoteViewMode.PREVIEW) {
                            viewMode = NoteViewMode.EDIT
                            PlatformBridge.savePref("view_mode", NoteViewMode.EDIT.name)
                            if (isLandscapePreview) {
                                isLandscapePreview = false
                                PlatformBridge.setLandscapePreview(false)
                            }
                        }
                        loadNoteIntoEditor(it)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "创建笔记失败：${e.message}"
                }
            }
        }
    }

    fun createUntitledFolder(parentDir: String? = null, onCreated: (String) -> Unit = {}) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                try {
                    val createdPath = withContext(Dispatchers.IO) {
                        val dir = parentDir ?: defaultTargetParentDir(root)
                        var candidateName = "未命名文件夹"
                        var index = 2
                        while (File(dir, candidateName).exists() || File(dir, "$candidateName.md").exists()) {
                            candidateName = "未命名文件夹 $index"
                            index++
                        }
                        vaultService.createFolder(dir, candidateName)
                    }
                    val sorted = sortTree(withContext(Dispatchers.IO) { vaultService.scanVault(root) })
                    tree = sorted
                    allFiles = vaultService.flattenFiles(sorted)
                    onCreated(createdPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "创建文件夹失败：${e.message}"
                }
            }
        }
    }

    fun createFolder(name: String, parentDir: String? = null) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                try {
                    withContext(Dispatchers.IO) {
                        vaultService.createFolder(parentDir ?: root, name)
                    }
                    val sorted = sortTree(withContext(Dispatchers.IO) { vaultService.scanVault(root) })
                    tree = sorted
                    allFiles = vaultService.flattenFiles(sorted)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "创建文件夹失败：${e.message}"
                }
            }
        }
    }

    fun togglePin(node: VaultNode) {
        val updated = pinnedPaths.toMutableSet()
        if (!updated.add(node.path)) {
            updated.remove(node.path)
        }
        savePinnedPaths(updated)
        tree = sortTree(tree)
        allFiles = vaultService.flattenFiles(tree)
    }

    private fun savePinnedPaths(updated: Set<String>) {
        pinnedPaths = updated
        PlatformBridge.savePref("pinned_paths", updated.joinToString("\n"))
    }

    private fun saveCustomOrder(updated: Map<String, List<String>>) {
        customOrderByParent = updated
        val encoded = updated.entries
            .filter { it.value.isNotEmpty() }
            .joinToString("\n") { (parentAbs, names) ->
                val encParent = URLEncoder.encode(parentAbs, StandardCharsets.UTF_8.name())
                val encNames = names.joinToString("|") { URLEncoder.encode(it, StandardCharsets.UTF_8.name()) }
                "$encParent\t$encNames"
            }
        PlatformBridge.savePref("custom_tree_order", encoded)
    }

    private fun loadCustomOrderPref(): Map<String, List<String>> {
        val raw = PlatformBridge.loadPref("custom_tree_order", "")
        if (raw.isBlank()) return emptyMap()
        val result = linkedMapOf<String, List<String>>()
        for (line in raw.lines()) {
            if (line.isBlank()) continue
            val tabIdx = line.indexOf('\t')
            if (tabIdx <= 0) continue
            runCatching {
                val parent = URLDecoder.decode(line.substring(0, tabIdx), StandardCharsets.UTF_8.name())
                val names = line.substring(tabIdx + 1)
                    .split('|')
                    .filter { it.isNotEmpty() }
                    .map { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
                if (parent.isNotEmpty() && names.isNotEmpty()) {
                    result[parent] = names
                }
            }
        }
        return result
    }

    private fun findSiblingsForParent(
        nodes: List<VaultNode>,
        rootPath: String,
        targetParentAbs: String,
    ): List<VaultNode>? {
        if (File(rootPath).absolutePath == targetParentAbs) return nodes
        for (node in nodes) {
            if (node.isDirectory) {
                if (File(node.path).absolutePath == targetParentAbs) return node.children
                findSiblingsForParent(node.children, rootPath, targetParentAbs)?.let { return it }
            }
        }
        return null
    }

    fun renameNode(
        node: VaultNode,
        newName: String,
        onRenamed: (String, String) -> Unit = { _, _ -> },
    ) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                saveCurrentNoteUnlocked()
                try {
                    val oldPath = node.path
                    val oldPrefix = "$oldPath/"
                    val newPath = withContext(Dispatchers.IO) { vaultService.renameEntry(oldPath, newName) }
                    evictCachePath(oldPath, node.isDirectory)

                    fun remapPath(path: String): String = when {
                        path == oldPath -> newPath
                        node.isDirectory && path.startsWith(oldPrefix) -> "$newPath/${path.removePrefix(oldPrefix)}"
                        else -> path
                    }

                    val remappedPins = pinnedPaths.map(::remapPath).toSet()
                    if (remappedPins != pinnedPaths) {
                        savePinnedPaths(remappedPins)
                    }

                    val oldParentAbs = File(oldPath).parentFile?.absolutePath
                    val oldEntryName = File(oldPath).name
                    val newEntryName = File(newPath).name
                    val updatedOrder = linkedMapOf<String, List<String>>()
                    for ((dirKey, names) in customOrderByParent) {
                        val newDirKey = remapPath(dirKey)
                        val newNames = if (dirKey == oldParentAbs) {
                            names.map { if (it == oldEntryName) newEntryName else it }
                        } else {
                            names
                        }
                        updatedOrder[newDirKey] = newNames
                    }
                    if (updatedOrder != customOrderByParent) {
                        saveCustomOrder(updatedOrder)
                    }

                    val remappedActivePath = activeNote?.path?.let(::remapPath)

                    val (sorted, flat) = withContext(Dispatchers.IO) {
                        val s = sortTree(vaultService.scanVault(root), root)
                        val f = vaultService.flattenFiles(s)
                        if (!node.isDirectory) {
                            searchService.removeNote(oldPath)
                            runCatching { vaultService.readNote(newPath) }.getOrNull()?.let { content ->
                                searchService.upsertNote(root, newPath, content)
                            }
                        }
                        s to f
                    }
                    tree = sorted
                    allFiles = flat
                    clearCaches()
                    gitHistoryRevision++
                    refreshTagsAndSearch()

                    if (node.isDirectory) {
                        scheduleBackgroundIndex(root, flat)
                    }

                    for (i in openTabs.indices) {
                        val targetPath = remapPath(openTabs[i].path)
                        flat.firstOrNull { it.path == targetPath }?.let { openTabs[i] = it }
                    }
                    for (i in backStack.indices) backStack[i] = remapPath(backStack[i])
                    for (i in forwardStack.indices) forwardStack[i] = remapPath(forwardStack[i])

                    if (remappedActivePath != null) {
                        flat.firstOrNull { it.path == remappedActivePath }?.let { updated ->
                            if (activeNote?.path != updated.path) {
                                loadNoteIntoEditor(updated, pushHistory = false)
                            } else {
                                activeNote = updated
                            }
                        }
                    }
                    onRenamed(oldPath, newPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "重命名失败：${e.message}"
                }
            }
        }
    }

    fun moveNode(
        node: VaultNode,
        targetDirPath: String,
        onMoved: (String, String) -> Unit = { _, _ -> },
    ) {
        reorderOrMoveNode(node, targetDirPath, insertIndex = null, onMoved = onMoved)
    }

    fun reorderOrMoveNode(
        node: VaultNode,
        targetParentPath: String,
        insertIndex: Int?,
        onMoved: (String, String) -> Unit = { _, _ -> },
    ) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                val targetParentAbs = File(targetParentPath).absolutePath
                val currentParentAbs = File(node.path).parentFile?.absolutePath

                // Same-directory vertical reorder (instant, no filesystem move)
                if (targetParentAbs == currentParentAbs) {
                    if (insertIndex == null) return@withLock
                    val siblings = findSiblingsForParent(tree, root, targetParentAbs) ?: return@withLock
                    val names = siblings.map { it.name }.toMutableList()
                    val fromIdx = names.indexOf(node.name)
                    if (fromIdx < 0) return@withLock
                    val clamped = insertIndex.coerceIn(0, names.size)
                    val destIdx = if (fromIdx < clamped) clamped - 1 else clamped
                    if (destIdx == fromIdx) return@withLock

                    names.removeAt(fromIdx)
                    names.add(destIdx.coerceIn(0, names.size), node.name)
                    saveCustomOrder(customOrderByParent + (targetParentAbs to names))
                    val resorted = sortTree(tree, root)
                    tree = resorted
                    allFiles = vaultService.flattenFiles(resorted)
                    return@withLock
                }

                // Cross-directory move (optionally inserting at insertIndex in target folder)
                saveCurrentNoteUnlocked()
                try {
                    val oldPath = node.path
                    val oldPrefix = "$oldPath/"
                    val targetSiblingsSnapshot = if (insertIndex != null) {
                        findSiblingsForParent(tree, root, targetParentAbs)?.map { it.name }
                    } else {
                        null
                    }
                    val newPath = withContext(Dispatchers.IO) {
                        vaultService.moveEntry(oldPath, targetParentAbs)
                    }
                    if (newPath == oldPath) return@withLock

                    evictCachePath(oldPath, node.isDirectory)

                    fun remapPath(path: String): String = when {
                        path == oldPath -> newPath
                        node.isDirectory && path.startsWith(oldPrefix) -> "$newPath/${path.removePrefix(oldPrefix)}"
                        else -> path
                    }

                    val remappedPins = pinnedPaths.map(::remapPath).toSet()
                    if (remappedPins != pinnedPaths) {
                        savePinnedPaths(remappedPins)
                    }

                    val oldEntryName = File(oldPath).name
                    val newEntryName = File(newPath).name
                    val updatedOrder = linkedMapOf<String, List<String>>()
                    for ((dirKey, names) in customOrderByParent) {
                        val newDirKey = remapPath(dirKey)
                        val filtered = if (dirKey == currentParentAbs) {
                            names.filter { it != oldEntryName }
                        } else {
                            names
                        }
                        if (filtered.isNotEmpty()) {
                            updatedOrder[newDirKey] = filtered
                        }
                    }
                    if (insertIndex != null && targetSiblingsSnapshot != null) {
                        val nextNames = targetSiblingsSnapshot.filter { it != newEntryName }.toMutableList()
                        nextNames.add(insertIndex.coerceIn(0, nextNames.size), newEntryName)
                        updatedOrder[targetParentAbs] = nextNames
                    } else if (targetParentAbs in updatedOrder) {
                        val existing = updatedOrder[targetParentAbs]!!.filter { it != newEntryName }.toMutableList()
                        existing.add(newEntryName)
                        updatedOrder[targetParentAbs] = existing
                    }
                    if (updatedOrder != customOrderByParent) {
                        saveCustomOrder(updatedOrder)
                    }

                    val remappedActivePath = activeNote?.path?.let(::remapPath)
                    val activeMoved = activeNote?.path != null && remappedActivePath != activeNote?.path

                    val (sorted, flat) = withContext(Dispatchers.IO) {
                        val s = sortTree(vaultService.scanVault(root), root)
                        val f = vaultService.flattenFiles(s)
                        if (!node.isDirectory) {
                            searchService.removeNote(oldPath)
                            runCatching { vaultService.readNote(newPath) }.getOrNull()?.let { content ->
                                searchService.upsertNote(root, newPath, content)
                            }
                        }
                        s to f
                    }
                    tree = sorted
                    allFiles = flat
                    gitHistoryRevision++
                    refreshTagsAndSearch()

                    if (node.isDirectory) {
                        scheduleBackgroundIndex(root, flat)
                    }

                    for (i in openTabs.indices) {
                        val targetPath = remapPath(openTabs[i].path)
                        flat.firstOrNull { it.path == targetPath }?.let { openTabs[i] = it }
                    }
                    for (i in backStack.indices) backStack[i] = remapPath(backStack[i])
                    for (i in forwardStack.indices) forwardStack[i] = remapPath(forwardStack[i])

                    if (remappedActivePath != null) {
                        flat.firstOrNull { it.path == remappedActivePath }?.let { updated ->
                            activeNote = updated
                            if (activeMoved) {
                                PlatformBridge.savePref("last_file", updated.path)
                            }
                        }
                    }
                    onMoved(oldPath, newPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "移动失败：${e.message}"
                }
            }
        }
    }

    fun deleteNode(node: VaultNode) {
        val root = vaultPath ?: return
        scope.launch {
            stateMutex.withLock {
                try {
                    val activePath = activeNote?.path
                    val deletedActive = activePath != null &&
                        (activePath == node.path || (node.isDirectory && activePath.startsWith("${node.path}/")))

                    if (deletedActive) {
                        autoSaveJob?.cancel()
                        parseJob?.cancel()
                        isDirty = false
                    }

                    withContext(Dispatchers.IO) { vaultService.deleteEntry(node.path) }
                    evictCachePath(node.path, node.isDirectory)
                    if (!node.isDirectory) searchService.removeNote(node.path)

                    val cleanedPins = pinnedPaths.filterNot {
                        it == node.path || (node.isDirectory && it.startsWith("${node.path}/"))
                    }.toSet()
                    if (cleanedPins != pinnedPaths) {
                        savePinnedPaths(cleanedPins)
                    }

                    val deletedParentAbs = File(node.path).parentFile?.absolutePath
                    val deletedName = File(node.path).name
                    val cleanedOrder = linkedMapOf<String, List<String>>()
                    for ((dirKey, names) in customOrderByParent) {
                        if (node.isDirectory && (dirKey == node.path || dirKey.startsWith("${node.path}/"))) {
                            continue
                        }
                        val nextNames = if (dirKey == deletedParentAbs) names.filter { it != deletedName } else names
                        if (nextNames.isNotEmpty()) {
                            cleanedOrder[dirKey] = nextNames
                        }
                    }
                    if (cleanedOrder != customOrderByParent) {
                        saveCustomOrder(cleanedOrder)
                    }

                    openTabs.removeAll { it.path == node.path || (node.isDirectory && it.path.startsWith("${node.path}/")) }
                    backStack.removeAll { it == node.path || (node.isDirectory && it.startsWith("${node.path}/")) }
                    forwardStack.removeAll { it == node.path || (node.isDirectory && it.startsWith("${node.path}/")) }
                    updateHistoryFlags()

                    val sorted = sortTree(withContext(Dispatchers.IO) { vaultService.scanVault(root) }, root)
                    val flat = vaultService.flattenFiles(sorted)
                    tree = sorted
                    allFiles = flat
                    clearCaches()
                    gitHistoryRevision++
                    refreshTagsAndSearch()

                    if (node.isDirectory) {
                        scheduleBackgroundIndex(root, flat)
                    }

                    if (deletedActive) {
                        val next = openTabs.lastOrNull() ?: flat.firstOrNull()
                        if (next != null) loadNoteIntoEditor(next, pushHistory = false) else clearActiveNote()
                    } else {
                        activeNote?.let { backlinks = searchService.findBacklinks(it) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    statusMessage = "删除失败：${e.message}"
                }
            }
        }
    }

    private fun scheduleBackgroundIndex(root: String, files: List<VaultNode>) {
        indexJob?.cancel()
        indexJob = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    searchService.buildIndex(root, files)
                }
                if (vaultPath == root) {
                    refreshTagsAndSearch()
                    activeNote?.let { backlinks = searchService.findBacklinks(it) }
                    schedulePrewarmAst(root, files)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal background indexing error
            }
        }
    }

    private fun schedulePrewarmAst(root: String, files: List<VaultNode>) {
        prewarmJob?.cancel()
        prewarmJob = scope.launch(Dispatchers.Default) {
            val activePath = activeNote?.path
            val candidates = files
                .asSequence()
                .filter { !it.isDirectory && it.path != activePath }
                .take(12)
                .toList()
            for (node in candidates) {
                if (vaultPath != root) break
                val text = synchronized(cacheLock) { noteContentCache[node.path] }
                    ?: searchService.getCachedContent(node.path)
                    ?: continue
                if (text.isBlank() || text.length > 120_000) continue
                val alreadyParsed = synchronized(cacheLock) {
                    val cached = markdownAstCache[node.path]
                    cached != null && cached.first == text
                }
                if (alreadyParsed) continue
                val ast = runCatching { parseMarkdownAst(text) }.getOrNull() ?: continue
                synchronized(cacheLock) {
                    noteContentCache.putIfAbsent(node.path, text)
                    markdownAstCache[node.path] = text to ast
                }
                yield()
            }
        }
    }

    fun openWikilink(target: String): Boolean {
        val match = MarkdownParserHelper.resolveWikilinkTarget(target, allFiles) ?: return false
        openNote(match)
        return true
    }

    fun updateViewMode(mode: NoteViewMode) {
        viewMode = mode
        PlatformBridge.savePref("view_mode", mode.name)
        if (mode != NoteViewMode.PREVIEW && isLandscapePreview) {
            isLandscapePreview = false
            PlatformBridge.setLandscapePreview(false)
        }
        if (mode != NoteViewMode.EDIT && activeNote != null && activeMarkdownSource != editorValue.text) {
            val targetPath = activeNote?.path ?: return
            val targetText = editorValue.text
            parseJob?.cancel()
            parseJob = scope.launch {
                val parsedAst = withContext(Dispatchers.Default) {
                    if (targetText.isBlank()) null else parseMarkdownAst(targetText)
                }
                if (activeNote?.path == targetPath && editorValue.text == targetText) {
                    activeMarkdownState = parsedAst
                    activeMarkdownSource = targetText
                    if (parsedAst != null) {
                        synchronized(cacheLock) {
                            markdownAstCache[targetPath] = targetText to parsedAst
                        }
                    }
                }
            }
        }
    }

    fun cycleViewMode(isWide: Boolean) {
        if (isWide) {
            val next = when (viewMode) {
                NoteViewMode.PREVIEW -> NoteViewMode.SPLIT
                NoteViewMode.SPLIT -> NoteViewMode.EDIT
                NoteViewMode.EDIT -> NoteViewMode.PREVIEW
            }
            updateViewMode(next)
        } else {
            updateViewMode(if (viewMode == NoteViewMode.EDIT) NoteViewMode.PREVIEW else NoteViewMode.EDIT)
        }
    }

    fun toggleFullWidthPreview() {
        isFullWidthPreview = !isFullWidthPreview
        PlatformBridge.savePref("full_width", isFullWidthPreview.toString())
    }

    fun toggleLandscapePreview() {
        isLandscapePreview = !isLandscapePreview
        PlatformBridge.setLandscapePreview(isLandscapePreview)
    }

    fun toggleSortMode() {
        sortMode = if (sortMode == VaultSortMode.NAME_ASC) VaultSortMode.MODIFIED_DESC else VaultSortMode.NAME_ASC
        tree = sortTree(tree)
        allFiles = vaultService.flattenFiles(tree)
    }

    fun toggleTheme() {
        isDarkTheme = !isDarkTheme
        PlatformBridge.savePref("theme_dark", isDarkTheme.toString())
    }

    fun updateThemeStyle(style: AppThemeStyle) {
        themeStyle = style
        PlatformBridge.savePref("theme_style", style.name)
    }

    fun updateSidebarTab(tab: SidebarTab) {
        sidebarTab = tab
    }

    fun updateRightSidebarTab(tab: RightSidebarTab) {
        rightSidebarTab = tab
    }

    fun toggleSidebar() {
        sidebarVisible = !sidebarVisible
    }

    fun toggleRightSidebar() {
        rightSidebarVisible = !rightSidebarVisible
    }

    fun toggleFormattingBar() {
        showFormattingBar = !showFormattingBar
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
        searchResults = searchService.search(query, tagFilter = selectedTag)
    }

    fun toggleTagFilter(tag: String) {
        selectedTag = if (selectedTag == tag) null else tag
        searchResults = searchService.search(searchQuery, tagFilter = selectedTag)
    }

    fun openTagInSearch(tag: String) {
        selectedTag = tag
        sidebarTab = SidebarTab.SEARCH
        searchResults = searchService.search(searchQuery, tagFilter = selectedTag)
    }

    fun clearSearchFilters() {
        searchQuery = ""
        selectedTag = null
        searchResults = searchService.search("")
    }

    fun quickSearch(query: String): List<NoteSearchResult> {
        if (searchService.indexedCount > 0) {
            return searchService.search(query, maxMatchesPerNote = 2)
        }
        // Instant filename fallback during the first few milliseconds before background indexing completes.
        val trimmed = query.trim().lowercase()
        return allFiles
            .filter { trimmed.isEmpty() || it.nameWithoutExtension.lowercase().contains(trimmed) || it.relativePath.lowercase().contains(trimmed) }
            .take(40)
            .map { node ->
                NoteSearchResult(
                    notePath = node.path,
                    relativePath = node.relativePath,
                    title = node.nameWithoutExtension,
                    filenameMatched = trimmed.isNotEmpty(),
                    matches = emptyList(),
                    tags = emptyList(),
                )
            }
    }

    fun saveAdbRemotePath(path: String) {
        adbRemotePath = path.trim()
        PlatformBridge.savePref("adb_remote_path", adbRemotePath)
    }

    fun saveLanEndpoint(host: String, port: Int) {
        lanHost = host.trim()
        lanPort = port
        PlatformBridge.savePref("lan_host", lanHost)
        PlatformBridge.savePref("lan_port", port.toString())
    }

    fun recordSyncSummary(summary: String) {
        lastSyncSummary = summary
    }

    suspend fun loadGitHistoryForActiveNote(): GitHistoryResult {
        val note = activeNote ?: return GitHistoryResult(
            status = com.tips.app.model.GitHistoryStatus.ERROR,
            message = "未打开任何笔记。",
        )
        return withContext(Dispatchers.IO) { gitService.getFileHistory(note.path) }
    }

    suspend fun loadCommitContent(commitHash: String): String? {
        val note = activeNote ?: return null
        return withContext(Dispatchers.IO) { gitService.getFileAtCommit(note.path, commitHash) }
    }

    suspend fun loadCommitDiff(commitHash: String): String? {
        val note = activeNote ?: return null
        return withContext(Dispatchers.IO) { gitService.getCommitDiff(note.path, commitHash) }
    }

    suspend fun getGitSyncStatus(): GitSyncStatus {
        val root = vaultPath ?: return GitSyncStatus(isRepo = false, message = "尚未打开仓库。")
        val status = withContext(Dispatchers.IO) { gitService.getSyncStatus(root) }
        if (vaultPath == root) {
            cachedGitSyncStatus = status
        }
        return status
    }

    suspend fun syncVaultWithGit(commitMessage: String): String {
        val root = vaultPath ?: throw IllegalStateException("尚未打开仓库。")
        saveCurrentNoteImmediate()
        val summary = withContext(Dispatchers.IO) { gitService.commitAndSync(root, commitMessage) }
        cachedGitSyncStatus = null
        gitHistoryRevision++
        refreshVault()
        recordSyncSummary("Git: $summary")
        return summary
    }

    suspend fun commitActiveNoteSnapshot(commitMessage: String = ""): String {
        val note = activeNote ?: throw IllegalStateException("未打开任何笔记。")
        saveCurrentNoteImmediate()
        val result = withContext(Dispatchers.IO) { gitService.commitFileSnapshot(note.path, commitMessage) }
        gitHistoryRevision++
        return result
    }

    private suspend fun loadNoteIntoEditor(
        note: VaultNode,
        pushHistory: Boolean = true,
        clearForward: Boolean = true,
    ) {
        val previous = activeNote
        if (pushHistory && previous != null && previous.path != note.path) {
            backStack.add(previous.path)
            if (clearForward) forwardStack.clear()
            if (backStack.size > 50) backStack.removeAt(0)
            updateHistoryFlags()
        }

        // Zero-I/O fast path when note text & matching AST are already cached or pre-warmed.
        val memText = synchronized(cacheLock) { noteContentCache[note.path] }
            ?: searchService.getCachedContent(note.path)?.also { indexed ->
                synchronized(cacheLock) { noteContentCache[note.path] = indexed }
            }
        val memAst = if (memText != null) {
            if (memText.isBlank()) {
                null
            } else {
                synchronized(cacheLock) {
                    val cached = markdownAstCache[note.path]
                    if (cached != null && cached.first == memText) cached.second else null
                }
            }
        } else {
            null
        }
        val payload = if (memText != null && (memText.isBlank() || memAst != null)) {
            NoteLoadPayload(
                content = memText,
                wordCount = countWords(memText),
                outline = MarkdownParserHelper.extractOutline(memText),
                backlinks = searchService.findBacklinks(note),
                markdownState = memAst,
            )
        } else {
            withContext(Dispatchers.IO) {
                val text = memText ?: vaultService.readNote(note.path).also { loaded ->
                    synchronized(cacheLock) { noteContentCache[note.path] = loaded }
                }
                val w = countWords(text)
                val o = MarkdownParserHelper.extractOutline(text)
                val bl = searchService.findBacklinks(note)
                val ast = if (text.isBlank()) {
                    null
                } else {
                    val cached = synchronized(cacheLock) { markdownAstCache[note.path] }
                    if (cached != null && cached.first == text) {
                        cached.second
                    } else {
                        parseMarkdownAst(text).also { parsed ->
                            synchronized(cacheLock) { markdownAstCache[note.path] = text to parsed }
                        }
                    }
                }
                NoteLoadPayload(text, w, o, bl, ast)
            }
        }
        val (content, words, parsedOutline, parsedBacklinks, parsedAst) = payload

        lastFilePrefJob?.cancel()
        val pathToPersist = note.path
        lastFilePrefJob = scope.launch(Dispatchers.IO) {
            delay(150)
            PlatformBridge.savePref("last_file", pathToPersist)
        }
        val currentJob = currentCoroutineContext()[Job]
        if (autoSaveJob !== currentJob) {
            autoSaveJob?.cancel()
        }
        parseJob?.cancel()

        val existingIdx = openTabs.indexOfFirst { it.path == note.path }
        if (existingIdx >= 0) openTabs[existingIdx] = note else openTabs.add(note)

        val switchedNote = previous == null || previous.path != note.path
        if (switchedNote) {
            showInNoteFind = false
            if (content.isBlank()) {
                if (viewMode == NoteViewMode.PREVIEW) {
                    viewMode = NoteViewMode.EDIT
                    PlatformBridge.savePref("view_mode", NoteViewMode.EDIT.name)
                    if (isLandscapePreview) {
                        isLandscapePreview = false
                        PlatformBridge.setLandscapePreview(false)
                    }
                }
            } else {
                if (viewMode == NoteViewMode.EDIT) {
                    viewMode = NoteViewMode.PREVIEW
                    PlatformBridge.savePref("view_mode", NoteViewMode.PREVIEW.name)
                }
            }
        }

        activeNote = note
        editorValue = TextFieldValue(content)
        activeWordCount = words
        lastSavedContent = content
        isDirty = false
        outline = parsedOutline
        outlineJumpRequest = null
        backlinks = parsedBacklinks
        activeMarkdownState = parsedAst
        activeMarkdownSource = content
    }

    private data class NoteLoadPayload(
        val content: String,
        val wordCount: Int,
        val outline: List<OutlineItem>,
        val backlinks: List<IndexedNote>,
        val markdownState: MarkdownAstState?,
    )

    private suspend fun parseMarkdownAst(raw: String): MarkdownAstState {
        val processed = MarkdownParserHelper.preprocessWikilinks(raw)
        return parseMarkdownFlow(
            content = processed,
            lookupLinks = true,
            flavour = gfmFlavour,
            parser = MarkdownParser(gfmFlavour),
            referenceLinkHandler = ReferenceLinkHandlerImpl(),
        ).first { it !is MarkdownAstState.Loading }
    }

    private fun clearCaches() {
        synchronized(cacheLock) {
            noteContentCache.clear()
            markdownAstCache.clear()
        }
    }

    private fun evictCachePath(path: String, isDirectory: Boolean) {
        val prefix = "$path/"
        synchronized(cacheLock) {
            if (isDirectory) {
                noteContentCache.keys.removeAll { it == path || it.startsWith(prefix) }
                markdownAstCache.keys.removeAll { it == path || it.startsWith(prefix) }
            } else {
                noteContentCache.remove(path)
                markdownAstCache.remove(path)
            }
        }
    }

    private fun clearActiveNote() {
        autoSaveJob?.cancel()
        parseJob?.cancel()
        lastFilePrefJob?.cancel()
        activeNote = null
        editorValue = TextFieldValue("")
        activeWordCount = 0
        lastSavedContent = ""
        isDirty = false
        outline = emptyList()
        outlineJumpRequest = null
        showInNoteFind = false
        backlinks = emptyList()
        activeMarkdownState = null
        activeMarkdownSource = ""
        PlatformBridge.savePref("last_file", "")
    }

    private fun sortTree(nodes: List<VaultNode>, parentDirPath: String? = vaultPath): List<VaultNode> {
        val pinned = pinnedPaths
        val orderList = parentDirPath?.let { customOrderByParent[File(it).absolutePath] }
        val mapped = nodes.map { node ->
            if (node.isDirectory) node.copy(children = sortTree(node.children, node.path)) else node
        }
        return mapped.sortedWith(
            Comparator { a, b ->
                val aPinned = a.path in pinned
                val bPinned = b.path in pinned
                if (aPinned != bPinned) return@Comparator if (aPinned) -1 else 1
                if (orderList != null) {
                    val idxA = orderList.indexOf(a.name)
                    val idxB = orderList.indexOf(b.name)
                    if (idxA >= 0 && idxB >= 0) return@Comparator idxA.compareTo(idxB)
                    if (idxA >= 0) return@Comparator -1
                    if (idxB >= 0) return@Comparator 1
                }
                if (a.isDirectory != b.isDirectory) return@Comparator if (a.isDirectory) -1 else 1
                if (sortMode == VaultSortMode.MODIFIED_DESC && !a.isDirectory) {
                    val cmp = b.modifiedAtMs.compareTo(a.modifiedAtMs)
                    if (cmp != 0) return@Comparator cmp
                }
                a.name.lowercase().compareTo(b.name.lowercase())
            },
        )
    }

    private fun updateHistoryFlags() {
        canGoBack = backStack.isNotEmpty()
        canGoForward = forwardStack.isNotEmpty()
    }

    private fun refreshTagsAndSearch() {
        allTags = searchService.allTags()
        if (selectedTag != null && allTags.none { it.first == selectedTag }) {
            selectedTag = null
        }
        searchResults = searchService.search(searchQuery, tagFilter = selectedTag)
    }

    fun clearStatusMessage() {
        statusMessage = null
    }

    private fun countWords(text: String): Int {
        var count = 0
        var inWord = false
        for (ch in text) {
            when {
                ch in '\u4E00'..'\u9FFF' -> {
                    count++
                    inWord = false
                }
                ch.isWhitespace() -> inWord = false
                else -> {
                    if (!inWord) {
                        count++
                        inWord = true
                    }
                }
            }
        }
        return count
    }

    fun dispose() {
        autoSaveJob?.cancel()
        parseJob?.cancel()
        indexJob?.cancel()
        prewarmJob?.cancel()
        lastFilePrefJob?.cancel()
        lanSyncService.stopServer()
        if (isLandscapePreview) {
            PlatformBridge.setLandscapePreview(false)
        }
        scope.cancel()
    }
}
