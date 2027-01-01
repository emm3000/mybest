package com.emm.mybest.data

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Process
import android.util.Log
import com.emm.mybest.domain.repository.AppRestarter

class AppRestarterImpl(
    private val context: Context,
    private val mainHandler: Handler,
) : AppRestarter {

    override fun restart() {
        relaunchSoonerIfSomethingFails()
        mainHandler.postDelayed(::relaunch, CONFIRMATION_DELAY_MS)
    }

    private fun relaunchSoonerIfSomethingFails() {
        Thread.setDefaultUncaughtExceptionHandler { _, failure ->
            Log.e(TAG, "Failed while the app was about to relaunch", failure)
            relaunch()
        }
    }

    private fun relaunch() {
        val launcher = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
        context.startActivity(Intent.makeRestartActivityTask(launcher))
        Process.killProcess(Process.myPid())
    }
}

private const val TAG = "AppRestarter"
private const val CONFIRMATION_DELAY_MS = 1_500L
