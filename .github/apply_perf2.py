B='app/src/main/java/com/videograbber/app/'
def edit(path, pairs):
    p=B+path
    s=open(p,encoding='utf-8').read()
    for a,b in pairs:
        assert s.count(a)==1,(path,a)
        s=s.replace(a,b)
    open(p,'w',encoding='utf-8').write(s)
def new(path, text):
    open(B+path,'w',encoding='utf-8').write(text)

edit('ui/AppShell.kt', [
('import dev.chrisbanes.haze.haze\n','import dev.chrisbanes.haze.haze\nimport kotlinx.coroutines.flow.distinctUntilChanged\nimport kotlinx.coroutines.flow.map\n'),
('    val state by vm.uiState.collectAsState()\n','''    // 外壳不订阅下载进度，避免进度变化带动整页重组。
    val shellFlow = remember(vm) { vm.uiState.map { it.withoutProgress() }.distinctUntilChanged() }
    val state by shellFlow.collectAsState(initial = remember(vm) { vm.uiState.value.withoutProgress() })
'''),
('''MainTab.DOWNLOADS -> DownloadsScreen(
                                                        state = state,''','''MainTab.DOWNLOADS -> DownloadsScreen(
                                                        state = vm.uiState.collectAsState().value,'''),
])
new('ui/ShellState.kt','''package com.videograbber.app.ui

import com.videograbber.app.i18n.UiText

/** 去掉下载任务里的进度字段，只保留外壳关心的内容。 */
internal fun MainUiState.withoutProgress(): MainUiState = copy(
    activeTasks = activeTasks.map {
        it.copy(
            downloadedBytes = 0L,
            totalBytes = -1L,
            speedBytesPerSec = 0L,
            progressPercent = -1f,
            statusDetail = UiText.Raw(""),
            segmentDone = 0,
            segmentTotal = 0
        )
    }
)
''')
edit('ui/screens/HomeScreen.kt', [
('var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }','var bitmap by remember(url) { mutableStateOf(ThumbnailCache.get(url)) }'),
('if (!previewMode && url.startsWith("http")) {\n            bitmap =','if (!previewMode && bitmap == null && url.startsWith("http")) {\n            bitmap ='),
('''                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
''','''                        ThumbnailCache.decodeAndPut(url, bytes)
'''),
])
new('ui/screens/ThumbnailCache.kt','''package com.videograbber.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache

/** 封面内存缓存（上限 16 MB），解码时按显示需要缩小。 */
internal object ThumbnailCache {
    private const val MAX_EDGE = 720

    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(url: String): Bitmap? = cache.get(url)

    fun decodeAndPut(url: String, bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            ?.also { cache.put(url, it) }
    }
}
''')
edit('download/DownloadEngine.kt', [
('''                        mergedSize += r
                    }
                }
''','''                        mergedSize += r
                    }
                }
                // 已写入输出文件的分片立即删除，减少临时空间占用。
                f.delete()
'''),
])
