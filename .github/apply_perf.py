p='app/src/main/java/com/videograbber/app/ui/MainViewModel.kt'
s=open(p,encoding='utf-8').read()
def rep(a,b):
    global s
    assert s.count(a)==1,a
    s=s.replace(a,b)
start=s.index('            cookieTokenSaved = tokenStorage.hasToken(),')
end=s.index('    val uiState: StateFlow<MainUiState>')
s=s[:start]+'''        )
    )

'''+s[end:]
rep('''    private val downloadJobs = mutableMapOf<String, Job>()
''','''    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        loadSavedCredentialState()
    }

    // Keystore 解密较慢，放到后台，避免阻塞首屏。
    private fun loadSavedCredentialState() {
        viewModelScope.launch {
            val (tokenSaved, cookieSaved, hashes) = withContext(Dispatchers.IO) {
                Triple(
                    tokenStorage.hasToken(),
                    cookieStorage.hasCookies(),
                    PlatformCookieSite.entries.mapNotNull { site ->
                        runCatching { platformCookieStore.savedFingerprint(site) }
                            .getOrNull()?.let { site to it }
                    }.toMap()
                )
            }
            // 加载期间用户刚保存的值优先。
            _uiState.update {
                it.copy(
                    cookieTokenSaved = it.cookieTokenSaved || tokenSaved,
                    cookieSaved = it.cookieSaved || cookieSaved,
                    platformCookieHashes = hashes + it.platformCookieHashes
                )
            }
        }
    }
''')
rep('''        val job = viewModelScope.launch {
            try {
                val result = DownloadEngine.runDownload(''','''        val throttle = ProgressThrottle()
        val job = viewModelScope.launch {
            try {
                val result = DownloadEngine.runDownload(''')
rep('''                    onUpdate = { updated ->
                        _uiState.update { state ->
                            state.copy(
                                activeTasks = state.activeTasks.map {
                                    if (it.id == updated.id) updated else it
                                }
                            )
                        }
                    }''','''                    onUpdate = { updated ->
                        if (throttle.shouldEmit(updated.status)) {
                            _uiState.update { state ->
                                state.copy(
                                    activeTasks = state.activeTasks.map {
                                        if (it.id == updated.id) updated else it
                                    }
                                )
                            }
                        }
                    }''')
open(p,'w',encoding='utf-8').write(s)

open('app/src/main/java/com/videograbber/app/ui/ProgressThrottle.kt','w',encoding='utf-8').write('''package com.videograbber.app.ui

import com.videograbber.app.domain.model.DownloadStatus

/** 限制单个任务的进度刷新频率；状态变化时立即放行。 */
internal class ProgressThrottle(
    private val intervalMs: Long = 250L,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private var lastStatus: DownloadStatus? = null
    private var lastEmitMs = 0L

    @Synchronized
    fun shouldEmit(status: DownloadStatus): Boolean {
        val now = clock()
        if (status == lastStatus && now - lastEmitMs < intervalMs) return false
        lastStatus = status
        lastEmitMs = now
        return true
    }
}
''')
