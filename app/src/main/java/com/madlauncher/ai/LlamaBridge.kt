package com.madlauncher.ai

import android.content.Context

/** JNI entry points into libmadllama (llama.cpp). Load once with [ensureLoaded]. */
object LlamaBridge {
    fun interface TokenSink {
        /** Gets UTF-8 bytes for one or more whole characters. Return false to stop. */
        fun onToken(bytes: ByteArray): Boolean
    }

    @Volatile private var loaded: Boolean? = null
    @Volatile var loadError: String? = null
        private set

    /** True when the native library is present and this phone can run local models. */
    fun ensureLoaded(context: Context): Boolean {
        loaded?.let { return it }
        synchronized(this) {
            loaded?.let { return it }
            val ok = runCatching {
                System.loadLibrary("madllama")
                if (!nativeSupported()) {
                    loadError = "Local models need a 64-bit phone."
                    false
                } else {
                    nativeInit(context.applicationInfo.nativeLibraryDir)
                    true
                }
            }.getOrElse {
                loadError = it.message ?: it.javaClass.simpleName
                false
            }
            loaded = ok
            return ok
        }
    }

    @JvmStatic external fun nativeSupported(): Boolean
    @JvmStatic external fun nativeInit(nativeLibDir: String)
    @JvmStatic external fun nativeLoad(path: String, nCtx: Int, nThreads: Int): Long
    @JvmStatic external fun nativeFree(handle: Long)
    @JvmStatic external fun nativeContextSize(handle: Long): Int
    @JvmStatic external fun nativeStop(handle: Long)
    @JvmStatic external fun nativeGenerate(
        handle: Long,
        roles: Array<String>,
        contents: Array<ByteArray>,
        temperature: Float,
        topP: Float,
        topK: Int,
        repeatPenalty: Float,
        maxTokens: Int,
        seed: Int,
        sink: TokenSink,
    ): Int
}
