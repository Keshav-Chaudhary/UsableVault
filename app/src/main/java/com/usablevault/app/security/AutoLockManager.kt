package com.usablevault.app.security

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AutoLockTimeout(val displayName: String, val timeoutMillis: Long) {
    IMMEDIATELY("Immediately", 0L),
    THIRTY_SECONDS("30 Seconds", 30_000L),
    ONE_MINUTE("1 Minute", 60_000L),
    FIVE_MINUTES("5 Minutes", 300_000L),
    NEVER("Never", -1L)
}

class AutoLockManager(
    private val onLockRequested: () -> Unit
) : DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private val handler: Handler? by lazy {
        try {
            Handler(Looper.getMainLooper())
        } catch (_: Throwable) {
            null
        }
    }

    private val _timeoutSetting = MutableStateFlow(AutoLockTimeout.IMMEDIATELY)
    val timeoutSetting: StateFlow<AutoLockTimeout> = _timeoutSetting.asStateFlow()

    private var backgroundTimestamp: Long = 0L
    private var isAppInBackground = false
    private var activeActivityCount = 0

    private val inactivityRunnable = Runnable {
        if (_timeoutSetting.value != AutoLockTimeout.NEVER) {
            onLockRequested()
        }
    }

    fun updateTimeoutSetting(setting: AutoLockTimeout) {
        _timeoutSetting.value = setting
        resetInactivityTimer()
    }

    fun onUserInteraction() {
        if (!isAppInBackground) {
            resetInactivityTimer()
        }
    }

    fun resetInactivityTimer() {
        handler?.removeCallbacks(inactivityRunnable)
        val timeoutMs = _timeoutSetting.value.timeoutMillis
        if (timeoutMs > 0) {
            handler?.postDelayed(inactivityRunnable, timeoutMs)
        }
    }

    fun attachToApplication(application: Application) {
        try {
            application.registerActivityLifecycleCallbacks(this)
        } catch (_: Throwable) {}
    }

    fun detachFromApplication(application: Application) {
        try {
            application.unregisterActivityLifecycleCallbacks(this)
        } catch (_: Throwable) {}
        handler?.removeCallbacks(inactivityRunnable)
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        handleAppForegrounded()
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        handleAppBackgrounded()
    }

    private fun handleAppForegrounded() {
        isAppInBackground = false
        val timeoutMs = _timeoutSetting.value.timeoutMillis

        if (backgroundTimestamp > 0 && timeoutMs >= 0) {
            val elapsed = System.currentTimeMillis() - backgroundTimestamp
            if (timeoutMs == 0L || elapsed >= timeoutMs) {
                onLockRequested()
            }
        }
        resetInactivityTimer()
    }

    private fun handleAppBackgrounded() {
        isAppInBackground = true
        backgroundTimestamp = System.currentTimeMillis()
        handler?.removeCallbacks(inactivityRunnable)

        if (_timeoutSetting.value == AutoLockTimeout.IMMEDIATELY) {
            onLockRequested()
        }
    }

    // ActivityLifecycleCallbacks implementation
    override fun onActivityStarted(activity: Activity) {
        activeActivityCount++
        if (activeActivityCount == 1 && isAppInBackground) {
            handleAppForegrounded()
        }
    }

    override fun onActivityStopped(activity: Activity) {
        activeActivityCount--
        if (activeActivityCount <= 0) {
            activeActivityCount = 0
            handleAppBackgrounded()
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityResumed(activity: Activity) {
        resetInactivityTimer()
    }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
