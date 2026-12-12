package com.madlauncher.ai

import android.content.Context
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One message as the model sees it. */
data class LlmTurn(val role: String, val content: String)

data class SamplingParams(
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val maxTokens: Int = 512,
    val contextLength: Int = 4096,
    val seed: Int = -1,
)

sealed interface EngineState {
    data object Idle : EngineState
    data class Loading(val model: String) : EngineState
    data class Ready(val model: String, val contextSize: Int) : EngineState
    data class Failed(val message: String) : EngineState
}

/**
 * Holds at most one loaded model. All native calls run on one thread; llama contexts are not
 * thread safe. The model is freed a while after the chat screen goes away.
 */
object LocalLlm {
    private val thread = Executors.newSingleThreadExecutor { r -> Thread(r, "mad-llm").apply { priority = Thread.NORM_PRIORITY } }
    private val dispatcher = thread.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val mutex = Mutex()

    @Volatile private var handle = 0L
    private var loadedKey: String? = null
    private var unloadJob: Job? = null

    private val _state = MutableStateFlow<EngineState>(EngineState.Idle)
    val state: StateFlow<EngineState> = _state

    @Volatile var generating = false
        private set

    /** Loads [model] with [contextLength] unless it is already loaded. */
    suspend fun ensure(context: Context, model: LocalModel, contextLength: Int): Result<Unit> = withContext(dispatcher) {
        unloadJob?.cancel()
        mutex.withLock {
            val key = model.path + "#" + contextLength
            if (handle != 0L && loadedKey == key) return@withLock Result.success(Unit)
            if (!LlamaBridge.ensureLoaded(context)) {
                val msg = LlamaBridge.loadError ?: "Local models are not available on this build."
                _state.value = EngineState.Failed(msg)
                return@withLock Result.failure(IllegalStateException(msg))
            }
            freeLocked()
            _state.value = EngineState.Loading(model.displayName)
            val h = LlamaBridge.nativeLoad(model.path, contextLength, 0)
            if (h == 0L) {
                val msg = "Couldn't load ${model.displayName}. The file may be broken or too big for this phone."
                _state.value = EngineState.Failed(msg)
                return@withLock Result.failure(IllegalStateException(msg))
            }
            handle = h
            loadedKey = key
            _state.value = EngineState.Ready(model.displayName, LlamaBridge.nativeContextSize(h))
            Result.success(Unit)
        }
    }

    /**
     * Streams a reply. Old turns (never the system prompt or the last turn) are dropped
     * when the prompt does not fit the context.
     */
    suspend fun generate(
        turns: List<LlmTurn>,
        params: SamplingParams,
        onText: (String) -> Unit,
    ): Result<String> = withContext(dispatcher) {
        mutex.withLock {
            val h = handle
            if (h == 0L) return@withLock Result.failure(IllegalStateException("No model loaded"))
            var work = turns
            val out = StringBuilder()
            val bytes = java.io.ByteArrayOutputStream()
            generating = true
            try {
                while (true) {
                    out.setLength(0)
                    val rc = LlamaBridge.nativeGenerate(
                        h,
                        work.map { it.role }.toTypedArray(),
                        work.map { it.content.toByteArray(Charsets.UTF_8) }.toTypedArray(),
                        params.temperature,
                        params.topP,
                        params.topK,
                        params.repeatPenalty,
                        params.maxTokens,
                        params.seed,
                    ) { chunk ->
                        bytes.reset()
                        bytes.write(chunk)
                        val text = bytes.toString(Charsets.UTF_8.name())
                        out.append(text)
                        onText(text)
                        true
                    }
                    when {
                        rc >= 0 -> return@withLock Result.success(out.toString())
                        rc == -2 -> {
                            val trimmed = dropOldest(work) ?: return@withLock Result.failure(
                                IllegalStateException("The conversation is too long for this context. Raise the context length or clear the chat."),
                            )
                            work = trimmed
                        }
                        rc == -1 -> return@withLock Result.failure(IllegalStateException("This model has no chat template MAD can use."))
                        else -> return@withLock Result.failure(IllegalStateException("The model stopped with an error ($rc)."))
                    }
                }
                @Suppress("UNREACHABLE_CODE")
                Result.success(out.toString())
            } finally {
                generating = false
            }
        }
    }

    private fun dropOldest(turns: List<LlmTurn>): List<LlmTurn>? {
        val firstDroppable = turns.indexOfFirst { it.role != "system" }
        if (firstDroppable < 0 || firstDroppable >= turns.size - 1) return null
        return turns.toMutableList().also { it.removeAt(firstDroppable) }
    }

    /** Safe from any thread. */
    fun stop() {
        val h = handle
        if (h != 0L) LlamaBridge.nativeStop(h)
    }

    /** Frees the model after [delayMs] unless someone uses it again. */
    fun unloadLater(delayMs: Long = 60_000L) {
        unloadJob?.cancel()
        unloadJob = scope.launch {
            delay(delayMs)
            mutex.withLock { freeLocked() }
        }
    }

    fun unloadNow() {
        unloadJob?.cancel()
        stop()
        scope.launch { mutex.withLock { freeLocked() } }
    }

    fun isLoaded(model: LocalModel): Boolean = handle != 0L && loadedKey?.startsWith(model.path + "#") == true

    private fun freeLocked() {
        val h = handle
        if (h != 0L) {
            LlamaBridge.nativeFree(h)
            handle = 0L
            loadedKey = null
            _state.value = EngineState.Idle
        }
    }
}
