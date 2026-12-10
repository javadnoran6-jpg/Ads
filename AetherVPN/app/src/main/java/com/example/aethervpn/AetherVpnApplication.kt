package com.example.aethervpn

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.aethervpn.ads.AdRegistry
import com.example.aethervpn.service.TunnelController
import java.lang.ref.WeakReference

/**
 * Process entry point. Initializes the ad SDK once and shows App Open ads when the app returns
 * to the foreground. Activity callbacks keep track of the visible host activity, which the SDK needs.
 */
class AetherVpnApplication : Application() {

    private var hostActivity: WeakReference<Activity>? = null

    override fun onCreate() {
        super.onCreate()

        AdRegistry.manager.initialize(this)

        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

            override fun onActivityStarted(activity: Activity) {
                hostActivity = WeakReference(activity)
            }

            override fun onActivityResumed(activity: Activity) {
                AdRegistry.manager.onHostResumed()
            }

            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })

        ProcessLifecycleOwner.get().lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) showReturnAd()
        })
    }

    private fun showReturnAd() {
        val activity = hostActivity?.get() ?: return
        AdRegistry.manager.tryShowAppOpen(
            activity = activity,
            state = TunnelController.core.status.value.state,
            onFinished = {},
        )
    }
}
