package com.yalgud.tracking;

import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.modules.core.DeviceEventManagerModule;

public class TrackingEventEmitter {

    private static ReactApplicationContext reactContext;

    public static void register(ReactApplicationContext context) {
        reactContext = context;
    }

    public static void emit(String eventName, String data) {
        if (reactContext != null) {
            reactContext
                .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter.class)
                .emit(eventName, data);
        }
    }
}
