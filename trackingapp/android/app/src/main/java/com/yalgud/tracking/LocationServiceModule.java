// // package com.trackingapp;

// // import android.content.Intent;
// // import android.os.Build;

// // import androidx.core.content.ContextCompat;

// // import com.facebook.react.bridge.ReactApplicationContext;
// // import com.facebook.react.bridge.ReactContextBaseJavaModule;
// // import com.facebook.react.bridge.ReactMethod;

// // public class LocationModule extends ReactContextBaseJavaModule {

// //     private final ReactApplicationContext context;

// //     public LocationModule(ReactApplicationContext context) {
// //         super(context);
// //         this.context = context;
// //     }

// //     @Override
// //     public String getName() {
// //         return "LocationModule";
// //     }

// //     @ReactMethod
// //     public void startService() {
// //         Intent intent = new Intent(context, LocationService.class);

// //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// //             ContextCompat.startForegroundService(context, intent);
// //         } else {
// //             context.startService(intent);
// //         }
// //     }

// //     @ReactMethod
// //     public void stopService() {
// //         Intent intent = new Intent(context, LocationService.class);
// //         context.stopService(intent);
// //     }
// // }



// // package com.trackingapp;

// // import android.content.Intent;
// // import android.os.Build;

// // import androidx.core.content.ContextCompat;

// // import com.facebook.react.bridge.ReactApplicationContext;
// // import com.facebook.react.bridge.ReactContextBaseJavaModule;
// // import com.facebook.react.bridge.ReactMethod;

// // public class LocationModule extends ReactContextBaseJavaModule {

// //     private final ReactApplicationContext context;

// //     public LocationModule(ReactApplicationContext context) {
// //         super(context);
// //         this.context = context;
// //     }

// //     @Override
// //     public String getName() {
// //         // MUST match NativeModules.LocationModule in JS
// //         return "LocationModule";
// //     }

// //     // ▶ START TRACKING
// //     @ReactMethod
// //     public void startTracking(int empCode, String empName) {

// //         Intent intent = new Intent(context, LocationService.class);
// //         intent.setAction("START");
// //         intent.putExtra("EMP_CODE", empCode);
// //         intent.putExtra("EMP_NAME", empName);

// //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// //             ContextCompat.startForegroundService(context, intent);
// //         } else {
// //             context.startService(intent);
// //         }
// //     }

// //     // ⏹ STOP TRACKING
// //     @ReactMethod
// //     public void stopTracking() {

// //         Intent intent = new Intent(context, LocationService.class);
// //         intent.setAction("STOP");

// //         context.startService(intent);
// //     }
// // }











package com.yalgud.tracking;

import android.content.Intent;
import android.os.Build;

import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.modules.core.DeviceEventManagerModule;

public class LocationServiceModule extends ReactContextBaseJavaModule {

    private static ReactApplicationContext reactContext;

    public LocationServiceModule(ReactApplicationContext context) {
        super(context);
        reactContext = context;
    }

    @Override
    public String getName() {
        return "LocationServiceModule";
    }

    // =========================================
    // START SERVICE
    // =========================================
    @ReactMethod
    public void startLocationService(int empCode, String empName) {

        Intent intent = new Intent(reactContext, LocationService.class);
        intent.setAction("START");
        intent.putExtra("EMP_CODE", empCode);
        intent.putExtra("EMP_NAME", empName);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            reactContext.startForegroundService(intent);
        } else {
            reactContext.startService(intent);
        }

        // 🔥 Immediately notify React
        sendStatus("STARTED");
    }

    // =========================================
    // STOP SERVICE
    // =========================================
    @ReactMethod
    public void stopLocationService() {

        Intent intent = new Intent(reactContext, LocationService.class);
        intent.setAction("STOP");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            reactContext.startForegroundService(intent);
        } else {
            reactContext.startService(intent);
        }

        // 🔥 Immediately notify React
        sendStatus("STOPPED");
    }

    // =========================================
    // SEND STATUS TO REACT
    // =========================================
    private void sendStatus(String status) {

        WritableMap map = Arguments.createMap();
        map.putString("status", status);

        reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                .emit("TRACKING_STATUS", map);
    }
}
