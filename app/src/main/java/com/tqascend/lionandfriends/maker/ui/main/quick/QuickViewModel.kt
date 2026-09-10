package com.tqascend.lionandfriends.maker.ui.main.quick

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.tqascend.lionandfriends.maker.data.datalocal.manager.AppDataManager
import com.tqascend.lionandfriends.maker.data.model.custom.CustomModel
import com.tqascend.lionandfriends.maker.data.model.custom.QuickMixItem
import com.tqascend.lionandfriends.maker.data.model.custom.SelectionIndex
import com.tqascend.lionandfriends.maker.core.helper.BitmapHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class QuickViewModel @Inject constructor(
    private val appDataManager: AppDataManager,
    @ApplicationContext private val context: Context,
    private val networkFlow: Flow<Boolean>
) : ViewModel() {
    private val mergingKeys = ConcurrentHashMap.newKeySet<String>()
    private val _items     = MutableStateFlow<List<QuickMixItem>>(emptyList())
    val items: StateFlow<List<QuickMixItem>> = _items.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    val networkOnline: StateFlow<Boolean> = networkFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    private val _readyKey = MutableSharedFlow<String>(
        // Offline layers can merge before QuickFragment reaches STARTED.
        // Replay completed keys so the first visible holders update immediately.
        replay = 64,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val readyKey: SharedFlow<String> = _readyKey.asSharedFlow()
    // ── MỚI: khai báo đủ ──────────────────────────────────────────────────
    private var backgroundJob: Job? = null
    private var visibleJob: Job? = null
    private val mergeJobs = ConcurrentHashMap<String, Job>()

    val keyToPosition = ConcurrentHashMap<String, Int>()
    // Each preview can download many PNG layers. Limiting whole-preview work
    // prevents the first six cards from competing for the same bandwidth.
    private val mergeDispatcher = Dispatchers.IO.limitedParallelism(4)
    private val mergeSlots = Semaphore(2)
    private val _visibleRange = MutableStateFlow(-1..-1)

    companion object {
        const val TOTAL_ITEMS = 20
        const val PAGE_SIZE = 6
        // Original preview resolution. At 380px each layer/canvas requires
        // more than twice the pixel work of this size, which delays the grid.
        const val MERGE_SIZE = 256
    }

    fun itemKey(item: QuickMixItem) =
        "${item.templateIndex}_${item.position}"  // dùng position thay hashCode

    fun visibleItems(items: List<QuickMixItem> = _items.value): List<QuickMixItem> {
        if (networkOnline.value) return items
        // Khi mất mạng: item local luôn được giữ; item online chỉ được giữ nếu
        // toàn bộ layer đã tải và ghép thành bitmap hoàn chỉnh trong cache.
        return items.filter { item ->
            !item.template.id.startsWith("online_") || bitmapCache.containsKey(itemKey(item))
        }
    }

    init {
        viewModelScope.launch {
            networkOnline.collect { isOnline ->
                if (!isOnline) {
                    backgroundJob?.cancel()
                    visibleJob?.cancel()
                    mergeJobs.values.forEach { it.cancel() }
                    mergeJobs.clear()
                    mergingKeys.clear()
                } else {
                    val all = _items.value
                    val range = _visibleRange.value
                    if (all.isNotEmpty() && range.first >= 0) {
                        updateVisibleRange(range.first, range.last, force = true)
                    }
                }
            }
        }
    }

    // ── GENERATE ──────────────────────────────────────────────────────────
    fun generate(initialOnline: Boolean? = null) {
        if (_items.value.isNotEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            _isLoading.value = true

            val isOnline = initialOnline ?: withContext(Dispatchers.Main) {
                networkFlow.first()
            }

            val templates = appDataManager.templates.value
            if (templates.isEmpty()) { _isLoading.value = false; return@launch }

            val available = if (isOnline) {
                templates
            } else {
                templates.filter { !it.id.startsWith("online_") }
            }

            if (available.isEmpty()) { _isLoading.value = false; return@launch }

            // Generate local previews for the first screen. Previously the list
            // was shuffled after creation, so the initial six cards could all be
            // remote templates and wait for every PNG layer to download.
            // Selections remain random; only the first-screen source is chosen
            // for immediate availability.
            val localTemplates = available.filterNot { it.id.startsWith("online_") }
            val firstScreenTemplates = localTemplates.ifEmpty { available }

            // ── Sinh đủ 20 items bằng cách random nhiều lần từ các template ──
            val all = mutableListOf<QuickMixItem>()
            repeat(TOTAL_ITEMS) { position ->
                val source = if (position < PAGE_SIZE) firstScreenTemplates else available
                val sourcePosition = if (position < PAGE_SIZE) position else position - PAGE_SIZE
                val template = source[sourcePosition % source.size]
                val idx      = templates.indexOf(template)
                val sel      = randomSelections(template)
                val resolved = resolvePaths(template, sel)
                all.add(QuickMixItem(idx, template, sel, resolved, position = position))
            }
            all.forEachIndexed { i, item -> keyToPosition[itemKey(item)] = i }
            _items.value = all
            _isLoading.value = false

// load ngay vùng đầu tiên
            all.take(PAGE_SIZE).forEach {
                requestMergeIfMissing(it)
            }
        }
    }


    // ── MERGE ALL (windowed) ───────────────────────────────────────────────
    private fun mergeAll(all: List<QuickMixItem>) {
        backgroundJob?.cancel()
        backgroundJob = viewModelScope.launch(mergeDispatcher) {
            all.chunked(2).forEach { batch ->
                if (!isActive) return@launch

                visibleJob?.join()

                batch.filter { !bitmapCache.containsKey(itemKey(it)) }
                    .map { async { mergeAndCache(it) } }
                    .awaitAll()
            }
        }
    }


    // ── MERGE AND CACHE ───────────────────────────────────────────────────
    private suspend fun mergeAndCache(item: QuickMixItem) {
        val key = itemKey(item)
        if (bitmapCache.containsKey(key)) {
            _readyKey.emit(key)  // SharedFlow emit trực tiếp, không cần withContext
            return
        }
        mergeSlots.withPermit {
            // It may have completed while this item was waiting for a slot.
            if (bitmapCache.containsKey(key)) return@withPermit
            val merged = mergeItem(item) ?: return@withPermit
            bitmapCache[key] = merged
            _readyKey.emit(key)
        }
    }
    fun requestMergeIfMissing(item: QuickMixItem) {
        val key = itemKey(item)

        if (bitmapCache.containsKey(key)) return
        if (item.template.id.startsWith("online_") && !networkOnline.value) return
        if (!mergingKeys.add(key)) return

        val job = viewModelScope.launch(mergeDispatcher, start = CoroutineStart.LAZY) {
            try {
                mergeAndCache(item)
            } finally {
                mergingKeys.remove(key)
                mergeJobs.remove(key)
            }
        }
        mergeJobs[key] = job
        job.start()
    }
    // ── VISIBLE RANGE (scroll) ────────────────────────────────────────────
    fun updateVisibleRange(first: Int, last: Int, force: Boolean = false) {
        val newRange = first..last
        if (!force && _visibleRange.value == newRange) return
        _visibleRange.value = newRange

        val all = _items.value
        if (all.isEmpty()) return

        val safeFirst = first.coerceIn(0, all.size)
        val safeLast  = (last + 1).coerceIn(0, all.size)
        if (safeFirst >= safeLast) return

        val missing = all.subList(safeFirst, safeLast)
            .filter { !bitmapCache.containsKey(itemKey(it)) }
        if (missing.isEmpty()) return

        visibleJob?.cancel()
        visibleJob = viewModelScope.launch(mergeDispatcher) {
            missing.forEach { item ->
                requestMergeIfMissing(item)
            }
        }
    }

    // ── FORCE GENERATE ────────────────────────────────────────────────────
    fun forceGenerate() {
        backgroundJob?.cancel()
        mergeJobs.values.forEach { it.cancel() }
        mergeJobs.clear()
        mergingKeys.clear()
        bitmapCache.values.forEach { if (!it.isRecycled) it.recycle() }
        bitmapCache.clear()
        keyToPosition.clear()
        _items.value    = emptyList()
        generate()
    }

    // ── REGENERATE AT ─────────────────────────────────────────────────────
    fun regenerateAt(pos: Int) {
        val current  = _items.value.toMutableList()
        val old      = current.getOrNull(pos) ?: return
        val sel      = randomSelections(old.template)
        val resolved = resolvePaths(old.template, sel)
        val newItem  = old.copy(selections = sel, resolvedPaths = resolved)
        current[pos] = newItem
        _items.value  = current

        bitmapCache.remove(itemKey(old))?.let { if (!it.isRecycled) it.recycle() }
        keyToPosition[itemKey(newItem)] = pos

        viewModelScope.launch(mergeDispatcher) {
            mergeAndCache(newItem)
        }
    }

    // ── MERGE ITEM ────────────────────────────────────────────────────────
    private suspend fun mergeItem(item: QuickMixItem): Bitmap? {
        // Dùng resolvedPaths có sẵn — không sort lại
        val paths = item.resolvedPaths.filterNotNull().filter { it.isNotBlank() }
        if (paths.isEmpty()) return null

        val loadedLayers = kotlinx.coroutines.coroutineScope {
            paths.map { path ->
                async(mergeDispatcher) {
                    runCatching {
                        Glide.with(context)
                            .asBitmap()
                            .load(path)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .override(MERGE_SIZE, MERGE_SIZE)  // ✅ dùng MERGE_SIZE
                            .submit()
                            .get()
                    }.getOrNull()
                }
            }.awaitAll()
        }

        // Ghép theo kiểu atomic: thiếu dù chỉ một layer thì item chưa hoàn tất.
        // Không tạo/cache bitmap một phần khi mạng bị tắt giữa lúc tải.
        if (loadedLayers.size != paths.size || loadedLayers.any { it == null }) return null
        val bitmaps = loadedLayers.filterNotNull()

        // Canvas merge trên Default dispatcher
        return withContext(Dispatchers.Default) {
            BitmapHelper.composeLayersFittedToFirstLayer(bitmaps, MERGE_SIZE)
        }
    }

    // ── RANDOM SELECTIONS ─────────────────────────────────────────────────
    private fun randomSelections(template: CustomModel): ArrayList<SelectionIndex> {
        val list = ArrayList<SelectionIndex>()
        template.listPath.forEachIndexed { bpIdx, bp ->
            val colorCount = bp.listPath.size
            if (colorCount == 0) { list.add(SelectionIndex(bpIdx, 0, 0)); return@forEachIndexed }
            val colorIdx = (0 until colorCount).random()
            val color    = bp.listPath[colorIdx]
            val paths    = color.listPath
            // Some catalogues contain the full-size layers followed by their
            // preview copies in the same array. The preview copies are cropped
            // for the picker and must never be used to compose a character.
            // Keep this in sync with RandomViewModel.
            val limited = if (paths.size > 6) paths.take(paths.size / 2) else paths
            val validIdx = limited.indices.filter { limited[it] != "none" && limited[it] != "dice" }
            val pathIdx  = if (validIdx.isNotEmpty()) validIdx.random() else limited.indices.random()
            list.add(SelectionIndex(bpIdx, colorIdx, pathIdx))
        }
        return list
    }

    // ── RESOLVE PATHS ─────────────────────────────────────────────────────
    private fun resolvePaths(template: CustomModel, sel: ArrayList<SelectionIndex>): List<String?> =
        template.listPath.mapIndexed { bpIdx, bp ->
            val s     = sel.getOrNull(bpIdx) ?: return@mapIndexed null
            val color = bp.listPath.getOrNull(s.colorIndex) ?: return@mapIndexed null
            val path  = color.listPath.getOrNull(s.pathIndex) ?: return@mapIndexed null
            if (path == "none") null else path
        }

    // ── CLEAR ─────────────────────────────────────────────────────────────
    override fun onCleared() {
        super.onCleared()
        backgroundJob?.cancel()
        mergeJobs.values.forEach { it.cancel() }
        mergeJobs.clear()
        bitmapCache.values.forEach { if (!it.isRecycled) it.recycle() }
        bitmapCache.clear()
    }
}
