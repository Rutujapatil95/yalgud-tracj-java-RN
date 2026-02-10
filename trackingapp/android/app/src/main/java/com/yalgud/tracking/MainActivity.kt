package com.trackingapp

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.content.Context

import com.facebook.react.ReactActivity
import com.facebook.react.ReactActivityDelegate
import com.facebook.react.defaults.DefaultNewArchitectureEntryPoint.fabricEnabled
import com.facebook.react.defaults.DefaultReactActivityDelegate

class MainActivity : ReactActivity() {

  override fun getMainComponentName(): String = "trackingapp"

  override fun createReactActivityDelegate(): ReactActivityDelegate =
      DefaultReactActivityDelegate(this, mainComponentName, fabricEnabled)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    requestDisableBatteryOptimization()
  }

  private fun requestDisableBatteryOptimization() {

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

      val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
      val packageName = packageName

      if (!pm.isIgnoringBatteryOptimizations(packageName)) {

        val intent = Intent(
          Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
          Uri.parse("package:$packageName")
        )

        startActivity(intent)
      }
    }
  }
}
