package com.example.util

import android.util.Log
import com.example.BuildConfig

/**
 * Debug-gated structured logger replacing raw printStackTrace() calls.
 * Emits warnings/errors only in debug builds while safely remaining a no-op in release builds
 * and JVM unit test environments without Android Log stubs.
 */
object AppLogger {
    private const val DEFAULT_TAG = "ImposePrint"

    fun d(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        try {
            if (throwable != null) {
                Log.d(tag, message, throwable)
            } else {
                Log.d(tag, message)
            }
        } catch (_: Throwable) {
            // Safe no-op in plain JVM tests where android.util.Log is unmocked.
        }
    }

    fun i(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        try {
            if (throwable != null) {
                Log.i(tag, message, throwable)
            } else {
                Log.i(tag, message)
            }
        } catch (_: Throwable) {
            // Safe no-op in plain JVM tests where android.util.Log is unmocked.
        }
    }

    fun w(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        try {
            if (throwable != null) {
                Log.w(tag, message, throwable)
            } else {
                Log.w(tag, message)
            }
        } catch (_: Throwable) {
            // Safe no-op in plain JVM tests where android.util.Log is unmocked.
        }
    }

    fun e(tag: String = DEFAULT_TAG, message: String, throwable: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        try {
            if (throwable != null) {
                Log.e(tag, message, throwable)
            } else {
                Log.e(tag, message)
            }
        } catch (_: Throwable) {
            // Safe no-op in plain JVM tests where android.util.Log is unmocked.
        }
    }
}
