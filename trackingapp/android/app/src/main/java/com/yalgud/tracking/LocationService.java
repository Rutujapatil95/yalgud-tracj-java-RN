


// // // // // // // // // // package com.trackingapp;

// // // // // // // // // // import android.Manifest;
// // // // // // // // // // import android.app.*;
// // // // // // // // // // import android.content.Intent;
// // // // // // // // // // import android.content.SharedPreferences;
// // // // // // // // // // import android.content.pm.PackageManager;
// // // // // // // // // // import android.location.Location;
// // // // // // // // // // import android.os.*;
// // // // // // // // // // import android.util.Log;

// // // // // // // // // // import androidx.core.app.NotificationCompat;
// // // // // // // // // // import androidx.core.content.ContextCompat;

// // // // // // // // // // import com.google.android.gms.location.*;

// // // // // // // // // // import org.json.JSONObject;

// // // // // // // // // // import java.io.OutputStream;
// // // // // // // // // // import java.net.HttpURLConnection;
// // // // // // // // // // import java.net.URL;
// // // // // // // // // // import java.time.LocalDate;

// // // // // // // // // // public class LocationService extends Service {

// // // // // // // // // //     private static final String TAG = "TRACK_ANDROID";
// // // // // // // // // //     private static final String API_URL =
// // // // // // // // // //             "http://193.203.161.210:8002/api/tracking/event";

// // // // // // // // // //     // ===== CONFIG =====
// // // // // // // // // //     private static final long GPS_INTERVAL  = 10_000;
// // // // // // // // // //     private static final long TURN_INTERVAL = 60_000;
// // // // // // // // // //     private static final long STOP_TIME     = 3 * 60 * 1000;
// // // // // // // // // //     private static final float STOP_RADIUS  = 15f;
// // // // // // // // // //     private static final float STOP_SPEED   = 0.5f;

// // // // // // // // // //     // ===== PREFS =====
// // // // // // // // // //     private static final String PREFS = "tracking_prefs";
// // // // // // // // // //     private static final String KEY_SUP = "SUPERVISOR_CODE";
// // // // // // // // // //     private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
// // // // // // // // // //     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";

// // // // // // // // // //     private FusedLocationProviderClient fusedClient;
// // // // // // // // // //     private LocationCallback callback;
// // // // // // // // // //     private SharedPreferences prefs;

// // // // // // // // // //     private int supervisorCode;
// // // // // // // // // //     private int salesRouteCode;

// // // // // // // // // //     private boolean started;
// // // // // // // // // //     private boolean stopSent;

// // // // // // // // // //     private long lastTurnTime;
// // // // // // // // // //     private long stopStartTime;

// // // // // // // // // //     private Location lastLocation;

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     @Override
// // // // // // // // // //     public void onCreate() {
// // // // // // // // // //         super.onCreate();

// // // // // // // // // //         fusedClient = LocationServices.getFusedLocationProviderClient(this);
// // // // // // // // // //         prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

// // // // // // // // // //         // 🔥 ALWAYS restore from prefs
// // // // // // // // // //         supervisorCode = prefs.getInt(KEY_SUP, 0);
// // // // // // // // // //         salesRouteCode = prefs.getInt(KEY_ROUTE, 0);
// // // // // // // // // //         started = prefs.getBoolean(KEY_ACTIVE, false);

// // // // // // // // // //         Log.d(TAG, "SERVICE CREATED | sup=" + supervisorCode +
// // // // // // // // // //                 " route=" + salesRouteCode +
// // // // // // // // // //                 " active=" + started);
// // // // // // // // // //     }

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     @Override
// // // // // // // // // //     public int onStartCommand(Intent intent, int flags, int startId) {

// // // // // // // // // //         if (intent == null) return START_STICKY;

// // // // // // // // // //         String action = intent.getAction();
// // // // // // // // // //         Log.d(TAG, "ACTION = " + action);

// // // // // // // // // //         // ✅ ONLY START is allowed to read intent extras
// // // // // // // // // //         if ("START".equals(action)) {

// // // // // // // // // //             int sup = intent.getIntExtra(KEY_SUP, 0);
// // // // // // // // // //             int route = intent.getIntExtra(KEY_ROUTE, 0);

// // // // // // // // // //             if (sup <= 0 || route <= 0) {
// // // // // // // // // //                 Log.e(TAG, "START BLOCKED – invalid IDs");
// // // // // // // // // //                 return START_STICKY;
// // // // // // // // // //             }

// // // // // // // // // //             supervisorCode = sup;
// // // // // // // // // //             salesRouteCode = route;

// // // // // // // // // //             // 🔒 Persist session
// // // // // // // // // //             prefs.edit()
// // // // // // // // // //                     .putInt(KEY_SUP, supervisorCode)
// // // // // // // // // //                     .putInt(KEY_ROUTE, salesRouteCode)
// // // // // // // // // //                     .putBoolean(KEY_ACTIVE, true)
// // // // // // // // // //                     .apply();

// // // // // // // // // //             startForeground(1, createNotification());
// // // // // // // // // //             startTracking();
// // // // // // // // // //         }

// // // // // // // // // //         // ❗ STOP MUST IGNORE INTENT EXTRAS
// // // // // // // // // //         if ("STOP".equals(action)) {
// // // // // // // // // //             stopTracking();
// // // // // // // // // //         }

// // // // // // // // // //         return START_STICKY;
// // // // // // // // // //     }

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     private void startTracking() {

// // // // // // // // // //         if (ContextCompat.checkSelfPermission(
// // // // // // // // // //                 this, Manifest.permission.ACCESS_FINE_LOCATION)
// // // // // // // // // //                 != PackageManager.PERMISSION_GRANTED) return;

// // // // // // // // // //         LocationRequest request = new LocationRequest.Builder(
// // // // // // // // // //                 Priority.PRIORITY_HIGH_ACCURACY,
// // // // // // // // // //                 GPS_INTERVAL
// // // // // // // // // //         ).build();

// // // // // // // // // //         callback = new LocationCallback() {
// // // // // // // // // //             @Override
// // // // // // // // // //             public void onLocationResult(LocationResult result) {

// // // // // // // // // //                 Location loc = result.getLastLocation();
// // // // // // // // // //                 if (loc == null || loc.getAccuracy() > 50) return;

// // // // // // // // // //                 lastLocation = loc;
// // // // // // // // // //                 handleLocation(loc);
// // // // // // // // // //             }
// // // // // // // // // //         };

// // // // // // // // // //         fusedClient.requestLocationUpdates(
// // // // // // // // // //                 request, callback, Looper.getMainLooper());

// // // // // // // // // //         Log.d(TAG, "TRACKING STARTED");
// // // // // // // // // //     }

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     private void handleLocation(Location loc) {

// // // // // // // // // //         long now = System.currentTimeMillis();

// // // // // // // // // //         // ▶ START (once)
// // // // // // // // // //         if (!started) {
// // // // // // // // // //             sendEvent("START", loc, 0);
// // // // // // // // // //             started = true;
// // // // // // // // // //             lastTurnTime = now;

// // // // // // // // // //             prefs.edit().putBoolean(KEY_ACTIVE, true).apply();

// // // // // // // // // //             Log.d(TAG, "START SENT");
// // // // // // // // // //             return;
// // // // // // // // // //         }

// // // // // // // // // //         // 🔒 Block if session inactive
// // // // // // // // // //         if (!prefs.getBoolean(KEY_ACTIVE, false)) return;

// // // // // // // // // //         // ▶ TURN every 1 min
// // // // // // // // // //         if (!stopSent && now - lastTurnTime >= TURN_INTERVAL) {
// // // // // // // // // //             sendEvent("TURN", loc, 0);
// // // // // // // // // //             lastTurnTime = now;
// // // // // // // // // //             Log.d(TAG, "TURN SENT");
// // // // // // // // // //         }

// // // // // // // // // //         // ▶ AUTO STOP
// // // // // // // // // //         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;
// // // // // // // // // //         float distance = lastLocation.distanceTo(loc);

// // // // // // // // // //         if (speed < STOP_SPEED && distance < STOP_RADIUS) {

// // // // // // // // // //             if (stopStartTime == 0) stopStartTime = now;

// // // // // // // // // //             if (!stopSent && now - stopStartTime >= STOP_TIME) {
// // // // // // // // // //                 long mins = (now - stopStartTime) / 60000;
// // // // // // // // // //                 sendEvent("STOP", loc, mins);
// // // // // // // // // //                 stopSent = true;
// // // // // // // // // //                 Log.d(TAG, "STOP SENT");
// // // // // // // // // //             }

// // // // // // // // // //         } else {
// // // // // // // // // //             stopStartTime = 0;
// // // // // // // // // //             stopSent = false;
// // // // // // // // // //         }
// // // // // // // // // //     }

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     private void stopTracking() {

// // // // // // // // // //         if (callback != null)
// // // // // // // // // //             fusedClient.removeLocationUpdates(callback);

// // // // // // // // // //         // 🔥 LOAD ONLY FROM PREFS (NEVER INTENT)
// // // // // // // // // //         supervisorCode = prefs.getInt(KEY_SUP, 0);
// // // // // // // // // //         salesRouteCode = prefs.getInt(KEY_ROUTE, 0);

// // // // // // // // // //         if (supervisorCode > 0 && salesRouteCode > 0 && lastLocation != null) {
// // // // // // // // // //             sendEvent("END", lastLocation, 0);
// // // // // // // // // //             Log.d(TAG, "END SENT");
// // // // // // // // // //         } else {
// // // // // // // // // //             Log.e(TAG, "END BLOCKED – missing persisted session");
// // // // // // // // // //         }

// // // // // // // // // //         // clear session
// // // // // // // // // //         prefs.edit().putBoolean(KEY_ACTIVE, false).apply();

// // // // // // // // // //         stopForeground(true);
// // // // // // // // // //         stopSelf();
// // // // // // // // // //     }

// // // // // // // // // //     // =====================================================
// // // // // // // // // //     private void sendEvent(String type, Location loc, long stopMinutes) {

// // // // // // // // // //         new Thread(() -> {
// // // // // // // // // //             try {
// // // // // // // // // //                 JSONObject payload = new JSONObject();
// // // // // // // // // //                 payload.put("SalesRouteCode", salesRouteCode);
// // // // // // // // // //                 payload.put("SupervisorCode", supervisorCode);
// // // // // // // // // //                 payload.put("TripDate", LocalDate.now().toString());
// // // // // // // // // //                 payload.put("EventType", type);
// // // // // // // // // //                 payload.put("EventTime", System.currentTimeMillis());
// // // // // // // // // //                 payload.put("StopDurationMinutes", stopMinutes);

// // // // // // // // // //                 JSONObject location = new JSONObject();
// // // // // // // // // //                 location.put("lat", loc.getLatitude());
// // // // // // // // // //                 location.put("lng", loc.getLongitude());
// // // // // // // // // //                 payload.put("Location", location);

// // // // // // // // // //                 Log.d(TAG, "SENDING → " + payload);

// // // // // // // // // //                 HttpURLConnection conn =
// // // // // // // // // //                         (HttpURLConnection) new URL(API_URL).openConnection();
// // // // // // // // // //                 conn.setRequestMethod("POST");
// // // // // // // // // //                 conn.setRequestProperty("Content-Type", "application/json");
// // // // // // // // // //                 conn.setDoOutput(true);

// // // // // // // // // //                 OutputStream os = conn.getOutputStream();
// // // // // // // // // //                 os.write(payload.toString().getBytes("UTF-8"));
// // // // // // // // // //                 os.close();

// // // // // // // // // //                 Log.d(TAG, "SERVER RESPONSE = " + conn.getResponseCode());
// // // // // // // // // //                 conn.disconnect();

// // // // // // // // // //             } catch (Exception e) {
// // // // // // // // // //                 Log.e(TAG, "SEND ERROR", e);
// // // // // // // // // //             }
// // // // // // // // // //         }).start();
// // // // // // // // // //     }

// // // // // // // // // //     private Notification createNotification() {

// // // // // // // // // //         String channelId = "tracking_channel";

// // // // // // // // // //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// // // // // // // // // //             NotificationChannel channel = new NotificationChannel(
// // // // // // // // // //                     channelId,
// // // // // // // // // //                     "Tracking",
// // // // // // // // // //                     NotificationManager.IMPORTANCE_LOW);
// // // // // // // // // //             getSystemService(NotificationManager.class)
// // // // // // // // // //                     .createNotificationChannel(channel);
// // // // // // // // // //         }

// // // // // // // // // //         return new NotificationCompat.Builder(this, channelId)
// // // // // // // // // //                 .setContentTitle("Tracking Active")
// // // // // // // // // //                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
// // // // // // // // // //                 .setOngoing(true)
// // // // // // // // // //                 .build();
// // // // // // // // // //     }

// // // // // // // // // //     @Override
// // // // // // // // // //     public IBinder onBind(Intent intent) {
// // // // // // // // // //         return null;
// // // // // // // // // //     }
// // // // // // // // // // }
















// // // // // // // // // package com.trackingapp;

// // // // // // // // // import android.Manifest;
// // // // // // // // // import android.app.*;
// // // // // // // // // import android.content.Intent;
// // // // // // // // // import android.content.SharedPreferences;
// // // // // // // // // import android.content.pm.PackageManager;
// // // // // // // // // import android.location.Location;
// // // // // // // // // import android.os.*;
// // // // // // // // // import android.util.Log;

// // // // // // // // // import androidx.core.app.NotificationCompat;
// // // // // // // // // import androidx.core.content.ContextCompat;

// // // // // // // // // import com.google.android.gms.location.*;

// // // // // // // // // import org.json.JSONObject;

// // // // // // // // // import java.io.OutputStream;
// // // // // // // // // import java.net.HttpURLConnection;
// // // // // // // // // import java.net.URL;
// // // // // // // // // import java.time.LocalDate;

// // // // // // // // // public class LocationService extends Service {

// // // // // // // // //     private static final String TAG = "TRACK_ANDROID";
// // // // // // // // //     private static final String API_URL =
// // // // // // // // //             "http://193.203.161.210:8002/api/tracking/event";

// // // // // // // // //     // ================= CONFIG =================
// // // // // // // // //     private static final long GPS_INTERVAL  = 10_000;       // 10 sec
// // // // // // // // //     private static final long TURN_INTERVAL = 60_000;       // 1 min
// // // // // // // // //     private static final long STOP_TIME     = 5 * 60 * 1000;// 5 min
// // // // // // // // //     private static final float STOP_RADIUS  = 15f;
// // // // // // // // //     private static final float STOP_SPEED   = 0.5f;

// // // // // // // // //     // ================= PREFS =================
// // // // // // // // //     private static final String PREFS = "tracking_prefs";
// // // // // // // // //     private static final String KEY_SUP = "SUPERVISOR_CODE";
// // // // // // // // //     private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
// // // // // // // // //     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";

// // // // // // // // //     private FusedLocationProviderClient fusedClient;
// // // // // // // // //     private LocationCallback callback;
// // // // // // // // //     private SharedPreferences prefs;

// // // // // // // // //     // 🔥 BACKGROUND THREAD (CRITICAL)
// // // // // // // // //     private HandlerThread locationThread;
// // // // // // // // //     private Handler locationHandler;

// // // // // // // // //     private int supervisorCode;
// // // // // // // // //     private int salesRouteCode;

// // // // // // // // //     private boolean started = false;
// // // // // // // // //     private boolean stopSent = false;

// // // // // // // // //     private long lastTurnTime = 0;
// // // // // // // // //     private long stopStartTime = 0;

// // // // // // // // //     private Location lastLocation;
// // // // // // // // //     private Location stopAnchor;
// // // // // // // // //     private boolean stopAnchorLocked = false;

// // // // // // // // //     // =====================================================
// // // // // // // // //     @Override
// // // // // // // // //     public void onCreate() {
// // // // // // // // //         super.onCreate();

// // // // // // // // //         Log.d(TAG, "SERVICE CREATED");

// // // // // // // // //         fusedClient = LocationServices.getFusedLocationProviderClient(this);
// // // // // // // // //         prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

// // // // // // // // //         // 🔥 Background thread for GPS
// // // // // // // // //         locationThread = new HandlerThread("LocationThread");
// // // // // // // // //         locationThread.start();
// // // // // // // // //         locationHandler = new Handler(locationThread.getLooper());
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     @Override
// // // // // // // // //     public int onStartCommand(Intent intent, int flags, int startId) {

// // // // // // // // //         if (intent == null) return START_STICKY;

// // // // // // // // //         String action = intent.getAction();
// // // // // // // // //         Log.d(TAG, "ACTION = " + action);

// // // // // // // // //         if ("START".equals(action)) {

// // // // // // // // //             supervisorCode = intent.getIntExtra(KEY_SUP, 0);
// // // // // // // // //             salesRouteCode = intent.getIntExtra(KEY_ROUTE, 0);

// // // // // // // // //             if (supervisorCode <= 0 || salesRouteCode <= 0) {
// // // // // // // // //                 Log.e(TAG, "INVALID START PARAMS");
// // // // // // // // //                 return START_STICKY;
// // // // // // // // //             }

// // // // // // // // //             prefs.edit()
// // // // // // // // //                     .putInt(KEY_SUP, supervisorCode)
// // // // // // // // //                     .putInt(KEY_ROUTE, salesRouteCode)
// // // // // // // // //                     .putBoolean(KEY_ACTIVE, true)
// // // // // // // // //                     .apply();

// // // // // // // // //             startForeground(1, createNotification());
// // // // // // // // //             startTracking();
// // // // // // // // //         }

// // // // // // // // //         if ("STOP".equals(action)) {
// // // // // // // // //             stopTracking();
// // // // // // // // //         }

// // // // // // // // //         return START_STICKY;
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     private void startTracking() {

// // // // // // // // //         if (ContextCompat.checkSelfPermission(
// // // // // // // // //                 this, Manifest.permission.ACCESS_FINE_LOCATION)
// // // // // // // // //                 != PackageManager.PERMISSION_GRANTED) {

// // // // // // // // //             Log.e(TAG, "LOCATION PERMISSION DENIED");
// // // // // // // // //             return;
// // // // // // // // //         }

// // // // // // // // //         LocationRequest request = new LocationRequest.Builder(
// // // // // // // // //                 Priority.PRIORITY_HIGH_ACCURACY,
// // // // // // // // //                 GPS_INTERVAL
// // // // // // // // //         ).build();

// // // // // // // // //         callback = new LocationCallback() {
// // // // // // // // //             @Override
// // // // // // // // //             public void onLocationResult(LocationResult result) {

// // // // // // // // //                 Log.d(TAG, "GPS CALLBACK FIRED");

// // // // // // // // //                 Location loc = result.getLastLocation();
// // // // // // // // //                 if (loc == null) {
// // // // // // // // //                     Log.e(TAG, "LOCATION NULL");
// // // // // // // // //                     return;
// // // // // // // // //                 }

// // // // // // // // //                 Log.d(TAG, "LOCATION → " +
// // // // // // // // //                         loc.getLatitude() + "," + loc.getLongitude() +
// // // // // // // // //                         " acc=" + loc.getAccuracy());

// // // // // // // // //                 if (loc.getAccuracy() > 50) return;

// // // // // // // // //                 handleLocation(loc);
// // // // // // // // //             }
// // // // // // // // //         };

// // // // // // // // //         // 🔥 CRITICAL CHANGE (HandlerThread)
// // // // // // // // //         fusedClient.requestLocationUpdates(
// // // // // // // // //                 request,
// // // // // // // // //                 callback,
// // // // // // // // //                 locationHandler.getLooper()
// // // // // // // // //         );

// // // // // // // // //         Log.d(TAG, "TRACKING STARTED (GPS REQUEST REGISTERED)");
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     private void handleLocation(Location loc) {

// // // // // // // // //         long now = System.currentTimeMillis();

// // // // // // // // //         if (!started) {
// // // // // // // // //             Log.d(TAG, "START EVENT");
// // // // // // // // //             sendEvent("START", loc, 0);
// // // // // // // // //             started = true;
// // // // // // // // //             lastTurnTime = now;
// // // // // // // // //             lastLocation = loc;
// // // // // // // // //             return;
// // // // // // // // //         }

// // // // // // // // //         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;

// // // // // // // // //         // -------- STOP LOGIC --------
// // // // // // // // //         if (speed < STOP_SPEED) {

// // // // // // // // //             if (!stopAnchorLocked) {
// // // // // // // // //                 stopAnchor = loc;
// // // // // // // // //                 stopAnchorLocked = true;
// // // // // // // // //                 stopStartTime = now;
// // // // // // // // //                 Log.d(TAG, "STOP ANCHOR LOCKED");
// // // // // // // // //             }

// // // // // // // // //             if (!stopSent && now - stopStartTime >= STOP_TIME) {
// // // // // // // // //                 long mins = (now - stopStartTime) / 60000;
// // // // // // // // //                 Log.d(TAG, "STOP EVENT (" + mins + " mins)");
// // // // // // // // //                 sendEvent("STOP", stopAnchor, mins);
// // // // // // // // //                 stopSent = true;
// // // // // // // // //             }
// // // // // // // // //             return;
// // // // // // // // //         }

// // // // // // // // //         // -------- MOVING --------
// // // // // // // // //         stopAnchorLocked = false;
// // // // // // // // //         stopSent = false;
// // // // // // // // //         stopStartTime = 0;

// // // // // // // // //         if (now - lastTurnTime >= TURN_INTERVAL) {
// // // // // // // // //             Log.d(TAG, "TURN EVENT");
// // // // // // // // //             sendEvent("TURN", loc, 0);
// // // // // // // // //             lastTurnTime = now;
// // // // // // // // //         }

// // // // // // // // //         lastLocation = loc;
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     private void stopTracking() {

// // // // // // // // //         Log.d(TAG, "STOP TRACKING");

// // // // // // // // //         if (callback != null)
// // // // // // // // //             fusedClient.removeLocationUpdates(callback);

// // // // // // // // //         Location endLoc = lastLocation != null ? lastLocation : stopAnchor;

// // // // // // // // //         if (endLoc != null) {
// // // // // // // // //             Log.d(TAG, "END EVENT");
// // // // // // // // //             sendEvent("END", endLoc, 0);
// // // // // // // // //         }

// // // // // // // // //         prefs.edit().putBoolean(KEY_ACTIVE, false).apply();

// // // // // // // // //         stopForeground(true);
// // // // // // // // //         stopSelf();
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     private void sendEvent(String type, Location loc, long stopMinutes) {

// // // // // // // // //         new Thread(() -> {
// // // // // // // // //             try {
// // // // // // // // //                 JSONObject payload = new JSONObject();
// // // // // // // // //                 payload.put("SalesRouteCode", salesRouteCode);
// // // // // // // // //                 payload.put("SupervisorCode", supervisorCode);
// // // // // // // // //                 payload.put("TripDate", LocalDate.now().toString());
// // // // // // // // //                 payload.put("EventType", type);
// // // // // // // // //                 payload.put("EventTime", System.currentTimeMillis());
// // // // // // // // //                 payload.put("StopDurationMinutes", stopMinutes);

// // // // // // // // //                 JSONObject location = new JSONObject();
// // // // // // // // //                 location.put("lat", loc.getLatitude());
// // // // // // // // //                 location.put("lng", loc.getLongitude());
// // // // // // // // //                 payload.put("Location", location);

// // // // // // // // //                 Log.d(TAG, "API SEND → " + payload);

// // // // // // // // //                 HttpURLConnection conn =
// // // // // // // // //                         (HttpURLConnection) new URL(API_URL).openConnection();
// // // // // // // // //                 conn.setRequestMethod("POST");
// // // // // // // // //                 conn.setRequestProperty("Content-Type", "application/json");
// // // // // // // // //                 conn.setDoOutput(true);

// // // // // // // // //                 OutputStream os = conn.getOutputStream();
// // // // // // // // //                 os.write(payload.toString().getBytes("UTF-8"));
// // // // // // // // //                 os.close();

// // // // // // // // //                 Log.d(TAG, "SERVER RESPONSE = " + conn.getResponseCode());
// // // // // // // // //                 conn.disconnect();

// // // // // // // // //             } catch (Exception e) {
// // // // // // // // //                 Log.e(TAG, "API ERROR", e);
// // // // // // // // //             }
// // // // // // // // //         }).start();
// // // // // // // // //     }

// // // // // // // // //     // =====================================================
// // // // // // // // //     private Notification createNotification() {

// // // // // // // // //         String channelId = "tracking_channel";

// // // // // // // // //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// // // // // // // // //             NotificationChannel channel = new NotificationChannel(
// // // // // // // // //                     channelId,
// // // // // // // // //                     "Tracking",
// // // // // // // // //                     NotificationManager.IMPORTANCE_LOW);
// // // // // // // // //             getSystemService(NotificationManager.class)
// // // // // // // // //                     .createNotificationChannel(channel);
// // // // // // // // //         }

// // // // // // // // //         return new NotificationCompat.Builder(this, channelId)
// // // // // // // // //                 .setContentTitle("Tracking Active")
// // // // // // // // //                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
// // // // // // // // //                 .setOngoing(true)
// // // // // // // // //                 .build();
// // // // // // // // //     }

// // // // // // // // //     @Override
// // // // // // // // //     public IBinder onBind(Intent intent) {
// // // // // // // // //         return null;
// // // // // // // // //     }
// // // // // // // // // }





























// // // // // // // // package com.trackingapp;

// // // // // // // // import android.Manifest;
// // // // // // // // import android.app.*;
// // // // // // // // import android.content.Intent;
// // // // // // // // import android.content.SharedPreferences;
// // // // // // // // import android.content.pm.PackageManager;
// // // // // // // // import android.location.Location;
// // // // // // // // import android.os.*;
// // // // // // // // import android.util.Log;

// // // // // // // // import androidx.core.app.NotificationCompat;
// // // // // // // // import androidx.core.content.ContextCompat;

// // // // // // // // import com.google.android.gms.location.*;

// // // // // // // // import org.json.JSONObject;

// // // // // // // // import java.io.OutputStream;
// // // // // // // // import java.net.HttpURLConnection;
// // // // // // // // import java.net.URL;
// // // // // // // // import java.time.LocalDate;

// // // // // // // // public class LocationService extends Service {

// // // // // // // //     private static final String TAG = "TRACK_ANDROID";
// // // // // // // //     private static final String API_URL =
// // // // // // // //             "http://193.203.161.210:8002/api/tracking/event";

// // // // // // // //     private static final long GPS_INTERVAL = 10_000;
// // // // // // // //     private static final long TURN_INTERVAL = 60_000;
// // // // // // // //     private static final long STOP_INTERVAL = 4 * 60 * 1000;
// // // // // // // //     private static final float STOP_SPEED = 0.5f;

// // // // // // // //     private static final String PREFS = "tracking_prefs";
// // // // // // // //     private static final String KEY_SUP = "SUPERVISOR_CODE";
// // // // // // // //     private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
// // // // // // // //     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";

// // // // // // // //     private FusedLocationProviderClient fusedClient;
// // // // // // // //     private LocationCallback callback;
// // // // // // // //     private HandlerThread locationThread;
// // // // // // // //     private Handler locationHandler;
// // // // // // // //     private PowerManager.WakeLock wakeLock;

// // // // // // // //     private int supervisorCode;
// // // // // // // //     private int salesRouteCode;

// // // // // // // //     private boolean started = false;
// // // // // // // //     private boolean isStopped = false;

// // // // // // // //     private long lastTurnTime = 0;
// // // // // // // //     private long stopStartTime = 0;
// // // // // // // //     private long lastStopSentTime = 0;
// // // // // // // //     private long lastHeartbeatTime = 0;

// // // // // // // //     private Location lastLocation;
// // // // // // // //     private Location stopAnchor;

// // // // // // // //     // =====================================================
// // // // // // // //     @Override
// // // // // // // //     public void onCreate() {
// // // // // // // //         super.onCreate();

// // // // // // // //         Log.d(TAG, "SERVICE CREATED");

// // // // // // // //         fusedClient = LocationServices.getFusedLocationProviderClient(this);

// // // // // // // //         locationThread = new HandlerThread("LocationThread");
// // // // // // // //         locationThread.start();
// // // // // // // //         locationHandler = new Handler(locationThread.getLooper());

// // // // // // // //         PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
// // // // // // // //         wakeLock = pm.newWakeLock(
// // // // // // // //                 PowerManager.PARTIAL_WAKE_LOCK,
// // // // // // // //                 "TrackingApp::WakeLock"
// // // // // // // //         );
// // // // // // // //         wakeLock.acquire();

// // // // // // // //         Log.d(TAG, "WAKE LOCK ACQUIRED");
// // // // // // // //     }

// // // // // // // //     // =====================================================
// // // // // // // //     @Override
// // // // // // // //     public int onStartCommand(Intent intent, int flags, int startId) {

// // // // // // // //         if (intent == null) return START_STICKY;

// // // // // // // //         // 🔥 MUST BE FIRST – OTHERWISE APP CRASHES
// // // // // // // //         startForeground(1, createNotification());
// // // // // // // //         Log.d(TAG, "FOREGROUND STARTED");

// // // // // // // //         String action = intent.getAction();
// // // // // // // //         Log.d(TAG, "ACTION = " + action);

// // // // // // // //         if ("START".equals(action)) {

// // // // // // // //             supervisorCode = intent.getIntExtra(KEY_SUP, 0);
// // // // // // // //             salesRouteCode = intent.getIntExtra(KEY_ROUTE, 0);

// // // // // // // //             if (supervisorCode <= 0 || salesRouteCode <= 0) {
// // // // // // // //                 Log.e(TAG, "INVALID PARAMS – STOPPING SERVICE");
// // // // // // // //                 stopSelf();
// // // // // // // //                 return START_NOT_STICKY;
// // // // // // // //             }

// // // // // // // //             getSharedPreferences(PREFS, MODE_PRIVATE)
// // // // // // // //                     .edit()
// // // // // // // //                     .putBoolean(KEY_ACTIVE, true)
// // // // // // // //                     .apply();

// // // // // // // //             startTracking();
// // // // // // // //         }

// // // // // // // //         if ("STOP".equals(action)) {
// // // // // // // //             stopTracking();
// // // // // // // //         }

// // // // // // // //         return START_STICKY;
// // // // // // // //     }

// // // // // // // //     // =====================================================
// // // // // // // //     private void startTracking() {

// // // // // // // //         if (ContextCompat.checkSelfPermission(
// // // // // // // //                 this, Manifest.permission.ACCESS_FINE_LOCATION)
// // // // // // // //                 != PackageManager.PERMISSION_GRANTED) {
// // // // // // // //             Log.e(TAG, "LOCATION PERMISSION DENIED");
// // // // // // // //             return;
// // // // // // // //         }

// // // // // // // //         LocationRequest request = new LocationRequest.Builder(
// // // // // // // //                 Priority.PRIORITY_HIGH_ACCURACY,
// // // // // // // //                 GPS_INTERVAL
// // // // // // // //         ).build();

// // // // // // // //         callback = new LocationCallback() {
// // // // // // // //             @Override
// // // // // // // //             public void onLocationResult(LocationResult result) {

// // // // // // // //                 Location loc = result.getLastLocation();
// // // // // // // //                 if (loc == null) return;

// // // // // // // //                 Log.d(TAG, "GPS → " + loc.getLatitude() + "," +
// // // // // // // //                         loc.getLongitude() + " speed=" + loc.getSpeed());

// // // // // // // //                 handleLocation(loc);
// // // // // // // //             }
// // // // // // // //         };

// // // // // // // //         fusedClient.requestLocationUpdates(
// // // // // // // //                 request,
// // // // // // // //                 callback,
// // // // // // // //                 locationHandler.getLooper()
// // // // // // // //         );

// // // // // // // //         Log.d(TAG, "GPS TRACKING STARTED");
// // // // // // // //     }

// // // // // // // //     // =====================================================
// // // // // // // //     private void handleLocation(Location loc) {

// // // // // // // //         long now = System.currentTimeMillis();
// // // // // // // //         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;

// // // // // // // //         if (!started) {
// // // // // // // //             sendEvent("START", loc, 0);
// // // // // // // //             started = true;
// // // // // // // //             lastTurnTime = now;
// // // // // // // //             lastHeartbeatTime = now;
// // // // // // // //             lastLocation = loc;
// // // // // // // //             return;
// // // // // // // //         }

// // // // // // // //         if (now - lastHeartbeatTime >= STOP_INTERVAL) {
// // // // // // // //             Log.d(TAG, "HEARTBEAT LOCATION");
// // // // // // // //             sendEvent("LOCATION", loc, 0);
// // // // // // // //             lastHeartbeatTime = now;
// // // // // // // //         }

// // // // // // // //         if (speed < STOP_SPEED) {

// // // // // // // //             if (!isStopped) {
// // // // // // // //                 isStopped = true;
// // // // // // // //                 stopStartTime = now;
// // // // // // // //                 stopAnchor = loc;
// // // // // // // //                 lastStopSentTime = 0;
// // // // // // // //                 Log.d(TAG, "STOP DETECTED");
// // // // // // // //             }

// // // // // // // //             if (now - stopStartTime >= STOP_INTERVAL &&
// // // // // // // //                     (lastStopSentTime == 0 ||
// // // // // // // //                             now - lastStopSentTime >= STOP_INTERVAL)) {

// // // // // // // //                 long mins = (now - stopStartTime) / 60000;
// // // // // // // //                 sendEvent("STOP", stopAnchor, mins);
// // // // // // // //                 lastStopSentTime = now;
// // // // // // // //             }
// // // // // // // //             return;
// // // // // // // //         }

// // // // // // // //         if (isStopped) {
// // // // // // // //             Log.d(TAG, "MOVING RESUMED");
// // // // // // // //         }

// // // // // // // //         isStopped = false;
// // // // // // // //         stopStartTime = 0;
// // // // // // // //         lastStopSentTime = 0;

// // // // // // // //         if (now - lastTurnTime >= TURN_INTERVAL) {
// // // // // // // //             sendEvent("TURN", loc, 0);
// // // // // // // //             lastTurnTime = now;
// // // // // // // //         }

// // // // // // // //         lastLocation = loc;
// // // // // // // //     }

    
// // // // // // // //     private void stopTracking() {

// // // // // // // //         Log.d(TAG, "STOP TRACKING");

// // // // // // // //         if (callback != null)
// // // // // // // //             fusedClient.removeLocationUpdates(callback);

// // // // // // // //         if (lastLocation != null)
// // // // // // // //             sendEvent("END", lastLocation, 0);

// // // // // // // //         if (wakeLock != null && wakeLock.isHeld())
// // // // // // // //             wakeLock.release();

// // // // // // // //         stopForeground(true);
// // // // // // // //         stopSelf();
// // // // // // // //     }

// // // // // // // //     // =====================================================
// // // // // // // //     private void sendEvent(String type, Location loc, long stopMinutes) {

// // // // // // // //         new Thread(() -> {
// // // // // // // //             try {
// // // // // // // //                 JSONObject payload = new JSONObject();
// // // // // // // //                 payload.put("SalesRouteCode", salesRouteCode);
// // // // // // // //                 payload.put("SupervisorCode", supervisorCode);
// // // // // // // //                 payload.put("TripDate", LocalDate.now().toString());
// // // // // // // //                 payload.put("EventType", type);
// // // // // // // //                 payload.put("EventTime", System.currentTimeMillis());
// // // // // // // //                 payload.put("StopDurationMinutes", stopMinutes);

// // // // // // // //                 JSONObject location = new JSONObject();
// // // // // // // //                 location.put("lat", loc.getLatitude());
// // // // // // // //                 location.put("lng", loc.getLongitude());
// // // // // // // //                 payload.put("Location", location);

// // // // // // // //                 Log.d(TAG, "SEND → " + payload);

// // // // // // // //                 HttpURLConnection conn =
// // // // // // // //                         (HttpURLConnection) new URL(API_URL).openConnection();
// // // // // // // //                 conn.setRequestMethod("POST");
// // // // // // // //                 conn.setRequestProperty("Content-Type", "application/json");
// // // // // // // //                 conn.setDoOutput(true);

// // // // // // // //                 OutputStream os = conn.getOutputStream();
// // // // // // // //                 os.write(payload.toString().getBytes("UTF-8"));
// // // // // // // //                 os.close();

// // // // // // // //                 Log.d(TAG, "RESPONSE → " + conn.getResponseCode());
// // // // // // // //                 conn.disconnect();

// // // // // // // //             } catch (Exception e) {
// // // // // // // //                 Log.e(TAG, "API ERROR", e);
// // // // // // // //             }
// // // // // // // //         }).start();
// // // // // // // //     }

// // // // // // // //     // =====================================================
// // // // // // // //     private Notification createNotification() {

// // // // // // // //         String channelId = "tracking_channel";

// // // // // // // //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// // // // // // // //             NotificationManager nm =
// // // // // // // //                     (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

// // // // // // // //             NotificationChannel channel = new NotificationChannel(
// // // // // // // //                     channelId,
// // // // // // // //                     "Tracking",
// // // // // // // //                     NotificationManager.IMPORTANCE_LOW
// // // // // // // //             );
// // // // // // // //             nm.createNotificationChannel(channel);
// // // // // // // //         }

// // // // // // // //         return new NotificationCompat.Builder(this, channelId)
// // // // // // // //                 .setContentTitle("Tracking Active")
// // // // // // // //                 .setContentText("Location tracking running")
// // // // // // // //                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
// // // // // // // //                 .setOngoing(true)
// // // // // // // //                 .build();
// // // // // // // //     }

// // // // // // // //     @Override
// // // // // // // //     public IBinder onBind(Intent intent) {
// // // // // // // //         return null;
// // // // // // // //     }
// // // // // // // // }






























// // // // // // // package com.trackingapp;

// // // // // // // import android.Manifest;
// // // // // // // import android.app.*;
// // // // // // // import android.content.Intent;
// // // // // // // import android.content.SharedPreferences;
// // // // // // // import android.content.pm.PackageManager;
// // // // // // // import android.location.Location;
// // // // // // // import android.os.*;
// // // // // // // import android.util.Log;

// // // // // // // import androidx.core.app.NotificationCompat;
// // // // // // // import androidx.core.content.ContextCompat;

// // // // // // // import com.google.android.gms.location.*;

// // // // // // // import org.json.JSONObject;

// // // // // // // import java.io.OutputStream;
// // // // // // // import java.net.HttpURLConnection;
// // // // // // // import java.net.URL;
// // // // // // // import java.time.LocalDate;

// // // // // // // public class LocationService extends Service {

// // // // // // //     private static final String TAG = "TRACK_ANDROID";
// // // // // // //     private static final String API_URL =
// // // // // // //             "http://193.203.161.210:8002/api/tracking/event";

// // // // // // //     private static final long GPS_INTERVAL = 10_000;
// // // // // // //     private static final long TURN_INTERVAL = 60_000;
// // // // // // //     private static final long STOP_INTERVAL = 4 * 60 * 1000;
// // // // // // //     private static final float STOP_SPEED = 0.5f;

// // // // // // //     private static final String PREFS = "tracking_prefs";
// // // // // // //     private static final String KEY_SUP = "SUPERVISOR_CODE";
// // // // // // //     private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
// // // // // // //     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";
// // // // // // //     private static final int NOTIF_ID = 1001;

// // // // // // //     private FusedLocationProviderClient fusedClient;
// // // // // // //     private LocationCallback callback;
// // // // // // //     private HandlerThread locationThread;
// // // // // // //     private Handler locationHandler;
// // // // // // //     private PowerManager.WakeLock wakeLock;

// // // // // // //     private int supervisorCode;
// // // // // // //     private int salesRouteCode;

// // // // // // //     private boolean started = false;
// // // // // // //     private boolean isStopped = false;
// // // // // // //     private boolean isForeground = false;

// // // // // // //     private long lastTurnTime = 0;
// // // // // // //     private long stopStartTime = 0;
// // // // // // //     private long lastStopSentTime = 0;
// // // // // // //     private long lastHeartbeatTime = 0;

// // // // // // //     private Location lastLocation;
// // // // // // //     private Location stopAnchor;

// // // // // // //     // =====================================================
// // // // // // //     @Override
// // // // // // //     public void onCreate() {
// // // // // // //         super.onCreate();

// // // // // // //         Log.d(TAG, "SERVICE CREATED");

// // // // // // //         fusedClient = LocationServices.getFusedLocationProviderClient(this);

// // // // // // //         locationThread = new HandlerThread("LocationThread");
// // // // // // //         locationThread.start();
// // // // // // //         locationHandler = new Handler(locationThread.getLooper());

// // // // // // //         PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
// // // // // // //         if (wakeLock == null) {
// // // // // // //             wakeLock = pm.newWakeLock(
// // // // // // //                     PowerManager.PARTIAL_WAKE_LOCK,
// // // // // // //                     "TrackingApp::WakeLock"
// // // // // // //             );
// // // // // // //             wakeLock.setReferenceCounted(false);
// // // // // // //             wakeLock.acquire();
// // // // // // //         }
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     @Override
// // // // // // //     public int onStartCommand(Intent intent, int flags, int startId) {

// // // // // // //         SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

// // // // // // //         // 🔥 OS restarted service
// // // // // // //         if (intent == null) {
// // // // // // //             boolean active = prefs.getBoolean(KEY_ACTIVE, false);
// // // // // // //             if (active) {
// // // // // // //                 supervisorCode = prefs.getInt(KEY_SUP, 0);
// // // // // // //                 salesRouteCode = prefs.getInt(KEY_ROUTE, 0);
// // // // // // //                 startForegroundSafe();
// // // // // // //                 startTracking();
// // // // // // //             }
// // // // // // //             return START_STICKY;
// // // // // // //         }

// // // // // // //         String action = intent.getAction();
// // // // // // //         Log.d(TAG, "ACTION = " + action);

// // // // // // //         if ("START".equals(action)) {

// // // // // // //             supervisorCode = intent.getIntExtra(KEY_SUP, 0);
// // // // // // //             salesRouteCode = intent.getIntExtra(KEY_ROUTE, 0);

// // // // // // //             if (supervisorCode <= 0 || salesRouteCode <= 0) {
// // // // // // //                 stopSelf();
// // // // // // //                 return START_NOT_STICKY;
// // // // // // //             }

// // // // // // //             prefs.edit()
// // // // // // //                     .putBoolean(KEY_ACTIVE, true)
// // // // // // //                     .putInt(KEY_SUP, supervisorCode)
// // // // // // //                     .putInt(KEY_ROUTE, salesRouteCode)
// // // // // // //                     .apply();

// // // // // // //             startForegroundSafe();
// // // // // // //             startTracking();
// // // // // // //         }

// // // // // // //         if ("STOP".equals(action)) {
// // // // // // //             prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
// // // // // // //             stopTracking();
// // // // // // //         }

// // // // // // //         return START_STICKY;
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private void startForegroundSafe() {
// // // // // // //         if (!isForeground) {
// // // // // // //             startForeground(NOTIF_ID, createNotification());
// // // // // // //             isForeground = true;
// // // // // // //             Log.d(TAG, "FOREGROUND STARTED");
// // // // // // //         }
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private void startTracking() {

// // // // // // //         if (callback != null) return;

// // // // // // //         if (ContextCompat.checkSelfPermission(
// // // // // // //                 this, Manifest.permission.ACCESS_FINE_LOCATION)
// // // // // // //                 != PackageManager.PERMISSION_GRANTED) {
// // // // // // //             return;
// // // // // // //         }

// // // // // // //         LocationRequest request = new LocationRequest.Builder(
// // // // // // //                 Priority.PRIORITY_HIGH_ACCURACY,
// // // // // // //                 GPS_INTERVAL
// // // // // // //         ).build();

// // // // // // //         callback = new LocationCallback() {
// // // // // // //             @Override
// // // // // // //             public void onLocationResult(LocationResult result) {
// // // // // // //                 Location loc = result.getLastLocation();
// // // // // // //                 if (loc != null) handleLocation(loc);
// // // // // // //             }
// // // // // // //         };

// // // // // // //         fusedClient.requestLocationUpdates(
// // // // // // //                 request,
// // // // // // //                 callback,
// // // // // // //                 locationHandler.getLooper()
// // // // // // //         );
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private void handleLocation(Location loc) {

// // // // // // //         long now = System.currentTimeMillis();
// // // // // // //         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;

// // // // // // //         if (!started) {
// // // // // // //             sendEvent("START", loc, 0);
// // // // // // //             started = true;
// // // // // // //             lastTurnTime = now;
// // // // // // //             lastHeartbeatTime = now;
// // // // // // //             lastLocation = loc;
// // // // // // //             return;
// // // // // // //         }

// // // // // // //         if (now - lastHeartbeatTime >= STOP_INTERVAL) {
// // // // // // //             sendEvent("LOCATION", loc, 0);
// // // // // // //             lastHeartbeatTime = now;
// // // // // // //         }

// // // // // // //         if (speed < STOP_SPEED) {

// // // // // // //             if (!isStopped) {
// // // // // // //                 isStopped = true;
// // // // // // //                 stopStartTime = now;
// // // // // // //                 stopAnchor = loc;
// // // // // // //                 lastStopSentTime = 0;
// // // // // // //             }

// // // // // // //             if (now - stopStartTime >= STOP_INTERVAL &&
// // // // // // //                     (lastStopSentTime == 0 ||
// // // // // // //                             now - lastStopSentTime >= STOP_INTERVAL)) {

// // // // // // //                 long mins = (now - stopStartTime) / 60000;
// // // // // // //                 sendEvent("STOP", stopAnchor, mins);
// // // // // // //                 lastStopSentTime = now;
// // // // // // //             }
// // // // // // //             return;
// // // // // // //         }

// // // // // // //         isStopped = false;
// // // // // // //         stopStartTime = 0;
// // // // // // //         lastStopSentTime = 0;

// // // // // // //         if (now - lastTurnTime >= TURN_INTERVAL) {
// // // // // // //             sendEvent("TURN", loc, 0);
// // // // // // //             lastTurnTime = now;
// // // // // // //         }

// // // // // // //         lastLocation = loc;
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private void stopTracking() {

// // // // // // //         if (callback != null) {
// // // // // // //             fusedClient.removeLocationUpdates(callback);
// // // // // // //             callback = null;
// // // // // // //         }

// // // // // // //         if (lastLocation != null)
// // // // // // //             sendEvent("END", lastLocation, 0);

// // // // // // //         if (wakeLock != null && wakeLock.isHeld())
// // // // // // //             wakeLock.release();

// // // // // // //         stopForeground(true);
// // // // // // //         stopSelf();
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private void sendEvent(String type, Location loc, long stopMinutes) {

// // // // // // //         new Thread(() -> {
// // // // // // //             try {
// // // // // // //                 JSONObject payload = new JSONObject();
// // // // // // //                 payload.put("SalesRouteCode", salesRouteCode);
// // // // // // //                 payload.put("SupervisorCode", supervisorCode);
// // // // // // //                 payload.put("TripDate", LocalDate.now().toString());
// // // // // // //                 payload.put("EventType", type);
// // // // // // //                 payload.put("EventTime", System.currentTimeMillis());
// // // // // // //                 payload.put("StopDurationMinutes", stopMinutes);

// // // // // // //                 JSONObject location = new JSONObject();
// // // // // // //                 location.put("lat", loc.getLatitude());
// // // // // // //                 location.put("lng", loc.getLongitude());
// // // // // // //                 payload.put("Location", location);

// // // // // // //                 HttpURLConnection conn =
// // // // // // //                         (HttpURLConnection) new URL(API_URL).openConnection();
// // // // // // //                 conn.setRequestMethod("POST");
// // // // // // //                 conn.setRequestProperty("Content-Type", "application/json");
// // // // // // //                 conn.setDoOutput(true);

// // // // // // //                 OutputStream os = conn.getOutputStream();
// // // // // // //                 os.write(payload.toString().getBytes("UTF-8"));
// // // // // // //                 os.close();

// // // // // // //                 conn.getResponseCode();
// // // // // // //                 conn.disconnect();

// // // // // // //             } catch (Exception e) {
// // // // // // //                 Log.e(TAG, "API ERROR", e);
// // // // // // //             }
// // // // // // //         }).start();
// // // // // // //     }

// // // // // // //     // =====================================================
// // // // // // //     private Notification createNotification() {

// // // // // // //         String channelId = "tracking_channel";

// // // // // // //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// // // // // // //             NotificationManager nm =
// // // // // // //                     (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

// // // // // // //             NotificationChannel channel = new NotificationChannel(
// // // // // // //                     channelId,
// // // // // // //                     "Tracking",
// // // // // // //                     NotificationManager.IMPORTANCE_LOW
// // // // // // //             );
// // // // // // //             nm.createNotificationChannel(channel);
// // // // // // //         }

// // // // // // //         return new NotificationCompat.Builder(this, channelId)
// // // // // // //                 .setContentTitle("Tracking Active")
// // // // // // //                 .setContentText("Location tracking running")
// // // // // // //                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
// // // // // // //                 .setOngoing(true)
// // // // // // //                 .build();
// // // // // // //     }

// // // // // // //     @Override
// // // // // // //     public IBinder onBind(Intent intent) {
// // // // // // //         return null;
// // // // // // //     }
// // // // // // // }












// // package com.trackingapp;

// // import android.Manifest;
// // import android.app.*;
// // import android.content.Intent;
// // import android.content.SharedPreferences;
// // import android.content.pm.PackageManager;
// // import android.location.Location;
// // import android.os.*;
// // import android.util.Log;

// // import androidx.core.app.NotificationCompat;
// // import androidx.core.content.ContextCompat;

// // import com.google.android.gms.location.*;

// // import org.json.JSONObject;

// // import java.io.OutputStream;
// // import java.net.HttpURLConnection;
// // import java.net.URL;
// // import java.time.LocalDate;

// // public class LocationService extends Service {

// //     private static final String TAG = "TRACK_ANDROID";

// //     private static final String API_URL =
// //             "http://193.203.161.210:8002/api/tracking/event";

// //     private static final long GPS_INTERVAL = 10_000;          
// //     private static final long TURN_INTERVAL = 60_000;         
// //     private static final long STOP_INTERVAL = 4 * 60 * 1000;  
// //     private static final float STOP_SPEED = 0.5f;             
// //     private static final float START_ACCURACY = 25f;          

// //     private static final String PREFS = "tracking_prefs";
// //     private static final String KEY_EMP = "EMP_CODE";
// //     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";
// //     private static final int NOTIF_ID = 1001;

// //     private FusedLocationProviderClient fusedClient;
// //     private LocationCallback callback;
// //     private HandlerThread locationThread;
// //     private Handler locationHandler;
// //     private PowerManager.WakeLock wakeLock;

// //     private int empCode;
// //     private String tripId;

// //     private boolean started = false;
// //     private boolean isStopped = false;
// //     private boolean isForeground = false;

// //     private long lastTurnTime = 0;
// //     private long stopStartTime = 0;
// //     private long lastStopSentTime = 0;
// //     private long lastHeartbeatTime = 0;

// //     private Location lastLocation;
// //     private Location stopAnchor;

// //     /* ===================================================== */
// //     @Override
// //     public void onCreate() {
// //         super.onCreate();

// //         Log.d(TAG, "SERVICE CREATED");

// //         fusedClient = LocationServices.getFusedLocationProviderClient(this);

// //         locationThread = new HandlerThread("LocationThread");
// //         locationThread.start();
// //         locationHandler = new Handler(locationThread.getLooper());

// //         PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
// //         wakeLock = pm.newWakeLock(
// //                 PowerManager.PARTIAL_WAKE_LOCK,
// //                 "TrackingApp::WakeLock"
// //         );
// //         wakeLock.setReferenceCounted(false);
// //         wakeLock.acquire();

// //         Log.d(TAG, "WAKELOCK ACQUIRED");
// //     }

    
// //     @Override
// //     public int onStartCommand(Intent intent, int flags, int startId) {

// //         SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

// //         if (intent == null) {
// //             boolean active = prefs.getBoolean(KEY_ACTIVE, false);
// //             if (active) {
// //                 empCode = prefs.getInt(KEY_EMP, 0);
// //                 startForegroundSafe();
// //                 startTracking();
// //             }
// //             return START_STICKY;
// //         }

// //         String action = intent.getAction();
// //         Log.d(TAG, "ACTION => " + action);

// //         if ("START".equals(action)) {

// //             empCode = intent.getIntExtra(KEY_EMP, 0);
// //             if (empCode <= 0) {
// //                 Log.e(TAG, "INVALID EMP CODE");
// //                 stopSelf();
// //                 return START_NOT_STICKY;
// //             }

// //             tripId = empCode + "_" + System.currentTimeMillis();
// //             Log.d(TAG, "TRIP ID => " + tripId);

// //             prefs.edit()
// //                     .putBoolean(KEY_ACTIVE, true)
// //                     .putInt(KEY_EMP, empCode)
// //                     .apply();

// //             startForegroundSafe();
// //             startTracking();
// //         }

// //         if ("STOP".equals(action)) {
// //             prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
// //             stopTracking();
// //         }

// //         return START_STICKY;
// //     }

// //     /* ===================================================== */
// //     private void startForegroundSafe() {
// //         if (!isForeground) {
// //             startForeground(NOTIF_ID, createNotification());
// //             isForeground = true;
// //             Log.d(TAG, "FOREGROUND STARTED");
// //         }
// //     }

// //     /* ===================================================== */
// //     private void startTracking() {

// //         if (callback != null) return;

// //         if (ContextCompat.checkSelfPermission(
// //                 this, Manifest.permission.ACCESS_FINE_LOCATION)
// //                 != PackageManager.PERMISSION_GRANTED) {
// //             Log.e(TAG, "LOCATION PERMISSION NOT GRANTED");
// //             return;
// //         }

// //         LocationRequest request = new LocationRequest.Builder(
// //                 Priority.PRIORITY_HIGH_ACCURACY,
// //                 GPS_INTERVAL
// //         ).build();

// //         callback = new LocationCallback() {
// //             @Override
// //             public void onLocationResult(LocationResult result) {
// //                 Location loc = result.getLastLocation();
// //                 if (loc != null) {
// //                     Log.d(TAG, "LOCATION => "
// //                             + loc.getLatitude() + "," + loc.getLongitude()
// //                             + " acc=" + loc.getAccuracy()
// //                             + " speed=" + loc.getSpeed());
// //                     handleLocation(loc);
// //                 }
// //             }
// //         };

// //         fusedClient.requestLocationUpdates(
// //                 request,
// //                 callback,
// //                 locationHandler.getLooper()
// //         );

// //         fusedClient.getLastLocation().addOnSuccessListener(loc -> {
// //             if (loc != null) {
// //                 Log.d(TAG, "LAST LOCATION => "
// //                         + loc.getLatitude() + "," + loc.getLongitude());
// //                 handleLocation(loc);
// //             }
// //         });
// //     }

// //     /* ===================================================== */
// //     private void handleLocation(Location loc) {

// //         long now = System.currentTimeMillis();
// //         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;

// //         if (!started) {
// //             if (loc.getAccuracy() > START_ACCURACY) {
// //                 Log.d(TAG, "WAITING FOR GPS ACCURACY...");
// //                 return;
// //             }

// //             Log.d(TAG, "START EVENT SENT");
// //             sendEvent("START", loc, 0);
// //             started = true;
// //             lastTurnTime = now;
// //             lastHeartbeatTime = now;
// //             lastLocation = loc;
// //             return;
// //         }

// //         if (now - lastHeartbeatTime >= STOP_INTERVAL) {
// //             Log.d(TAG, "HEARTBEAT LOCATION");
// //             sendEvent("LOCATION", loc, 0);
// //             lastHeartbeatTime = now;
// //         }

// //         if (speed < STOP_SPEED) {

// //             if (!isStopped) {
// //                 Log.d(TAG, "STOP DETECTED");
// //                 isStopped = true;
// //                 stopStartTime = now;
// //                 lastStopSentTime = 0;
// //             }

// //             stopAnchor = loc;

// //             if (now - stopStartTime >= STOP_INTERVAL &&
// //                     (lastStopSentTime == 0 ||
// //                             now - lastStopSentTime >= STOP_INTERVAL)) {

// //                 long mins = (now - stopStartTime) / 60000;
// //                 Log.d(TAG, "STOP EVENT => " + mins + " mins");
// //                 sendEvent("STOP", stopAnchor, mins);
// //                 lastStopSentTime = now;
// //             }
// //             return;
// //         }

// //         if (isStopped) {
// //             Log.d(TAG, "MOVEMENT RESUMED");
// //         }

// //         isStopped = false;
// //         stopStartTime = 0;
// //         lastStopSentTime = 0;

// //         if (now - lastTurnTime >= TURN_INTERVAL) {
// //             Log.d(TAG, "TURN EVENT");
// //             sendEvent("TURN", loc, 0);
// //             lastTurnTime = now;
// //         }

// //         lastLocation = loc;
// //     }

    
// //     private void stopTracking() {

// //         fusedClient.getLastLocation().addOnSuccessListener(loc -> {
// //             if (loc != null) {
// //                 Log.d(TAG, "END EVENT (FRESH GPS)");
// //                 sendEvent("END", loc, 0);
// //             } else if (lastLocation != null) {
// //                 Log.d(TAG, "END EVENT (LAST LOCATION)");
// //                 sendEvent("END", lastLocation, 0);
// //             }
// //             cleanup();
// //         });
// //     }

// //     private void cleanup() {

// //         if (callback != null) {
// //             fusedClient.removeLocationUpdates(callback);
// //             callback = null;
// //         }

// //         if (wakeLock != null && wakeLock.isHeld()) {
// //             wakeLock.release();
// //             Log.d(TAG, "WAKELOCK RELEASED");
// //         }

// //         stopForeground(true);
// //         stopSelf();
// //         Log.d(TAG, "SERVICE STOPPED");
// //     }

// //     /* ===================================================== */
// //     private void sendEvent(String type, Location loc, long stopMinutes) {

// //         new Thread(() -> {
// //             HttpURLConnection conn = null;
// //             try {
// //                 JSONObject payload = new JSONObject();
// //                 payload.put("EmpCode", empCode);
// //                 payload.put("TripId", tripId);
// //                 payload.put("TripDate", LocalDate.now().toString());
// //                 payload.put("EventType", type);
// //                 payload.put("EventTime", System.currentTimeMillis());
// //                 payload.put("StopDurationMinutes", stopMinutes);

// //                 JSONObject location = new JSONObject();
// //                 location.put("lat", loc.getLatitude());
// //                 location.put("lng", loc.getLongitude());
// //                 payload.put("Location", location);

// //                 Log.d(TAG, "PAYLOAD => " + payload);

// //                 conn = (HttpURLConnection) new URL(API_URL).openConnection();
// //                 conn.setRequestMethod("POST");
// //                 conn.setConnectTimeout(15000);
// //                 conn.setReadTimeout(15000);
// //                 conn.setRequestProperty("Content-Type", "application/json");
// //                 conn.setDoOutput(true);

// //                 OutputStream os = conn.getOutputStream();
// //                 os.write(payload.toString().getBytes("UTF-8"));
// //                 os.flush();
// //                 os.close();

// //                 Log.d(TAG, "API RESPONSE => " + conn.getResponseCode());

// //             } catch (Exception e) {
// //                 Log.e(TAG, "API ERROR", e);
// //             } finally {
// //                 if (conn != null) conn.disconnect();
// //             }
// //         }).start();
// //     }

// //     /* ===================================================== */
// //     private Notification createNotification() {

// //         String channelId = "tracking_channel";

// //         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
// //             NotificationChannel channel = new NotificationChannel(
// //                     channelId,
// //                     "Tracking",
// //                     NotificationManager.IMPORTANCE_LOW
// //             );
// //             ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
// //                     .createNotificationChannel(channel);
// //         }

// //         return new NotificationCompat.Builder(this, channelId)
// //                 .setContentTitle("Tracking Active")
// //                 .setContentText("Location tracking running")
// //                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
// //                 .setOngoing(true)
// //                 .build();
// //     }

// //     @Override
// //     public IBinder onBind(Intent intent) {
// //         return null;
// //     }
// // }








// package com.yalgud.tracking;

// import android.Manifest;
// import android.app.*;
// import android.content.Intent;
// import android.content.pm.PackageManager;
// import android.location.Location;
// import android.os.*;
// import android.util.Log;

// import androidx.core.app.NotificationCompat;
// import androidx.core.content.ContextCompat;

// import com.google.android.gms.location.*;

// import org.json.JSONObject;

// import java.io.OutputStream;
// import java.net.HttpURLConnection;
// import java.net.URL;
// import java.time.LocalDate;

// public class LocationService extends Service {

//     private static final String TAG = "TRACK_ANDROID_DEBUG";
//     private static final String API_URL =
//             "http://193.203.161.210:8002/api/tracking/event";

//     private static final long GPS_INTERVAL = 10000; // 10 sec
//     private static final long TURN_INTERVAL = 120000; // 2 min
//     private static final float STOP_DISTANCE_THRESHOLD = 10f; // meters
//     private static final long STOP_TIME_THRESHOLD = 240000; // 4 min
//     private static final int NOTIF_ID = 1001;

//     private FusedLocationProviderClient fusedClient;
//     private LocationCallback locationCallback;
//     private HandlerThread locationThread;

//     private int empCode;
//     private String EmpNameEngEng = "";
//     private String tripId;

//     private boolean trackingStarted = false;
//     private boolean stopEventSent = false;

//     private long stationaryStartTime = 0;
//     private long lastTurnTime = 0;

//     private Location lastLocation;

//     // ===============================
//     // SERVICE CREATED
//     // ===============================
//     @Override
//     public void onCreate() {
//         super.onCreate();
//         Log.d(TAG, "🔥 Service Created");

//         startForeground(NOTIF_ID, createNotification());

//         fusedClient = LocationServices.getFusedLocationProviderClient(this);

//         locationThread = new HandlerThread("LocationThread");
//         locationThread.start();
//     }

//     // ===============================
//     // START / STOP COMMAND
//     // ===============================
//     @Override
//     public int onStartCommand(Intent intent, int flags, int startId) {

//         if (intent == null) return START_STICKY;

//         String action = intent.getAction();
//         Log.d(TAG, "📌 Action: " + action);

//         if ("START".equals(action)) {

//             if (trackingStarted) {
//                 Log.d(TAG, "⚠ Already tracking. Ignoring duplicate START.");
//                 return START_STICKY;
//             }

//             empCode = intent.getIntExtra("EMP_CODE", 0);
//             EmpNameEngEng = intent.getStringExtra("EMP_NAME");

//             if (empCode <= 0) {
//                 Log.e(TAG, "❌ Invalid empCode");
//                 stopSelf();
//                 return START_NOT_STICKY;
//             }

//             tripId = empCode + "_" + System.currentTimeMillis();

//             trackingStarted = true;
//             stopEventSent = false;
//             stationaryStartTime = 0;
//             lastTurnTime = 0;
//             lastLocation = null;

//             startTracking();
//         }

//         if ("STOP".equals(action)) {
//             stopTracking();
//         }

//         return START_STICKY;
//     }

//     // ===============================
//     // START TRACKING
//     // ===============================
//     private void startTracking() {

//         if (locationCallback != null) return;

//         if (ContextCompat.checkSelfPermission(
//                 this,
//                 Manifest.permission.ACCESS_FINE_LOCATION
//         ) != PackageManager.PERMISSION_GRANTED) {

//             Log.e(TAG, "❌ Location permission not granted");
//             stopSelf();
//             return;
//         }

//         // ⚡ Try instant last known location
//         fusedClient.getLastLocation().addOnSuccessListener(location -> {
//             if (location != null && trackingStarted) {
//                 Log.d(TAG, "⚡ Using last known location");
//                 handleLocation(location);
//             }
//         });

//         LocationRequest request = new LocationRequest.Builder(
//                 Priority.PRIORITY_HIGH_ACCURACY,
//                 GPS_INTERVAL
//         ).build();

//         locationCallback = new LocationCallback() {
//             @Override
//             public void onLocationResult(LocationResult result) {
//                 Location loc = result.getLastLocation();
//                 if (loc != null && trackingStarted) {
//                     handleLocation(loc);
//                 }
//             }
//         };

//         fusedClient.requestLocationUpdates(
//                 request,
//                 locationCallback,
//                 locationThread.getLooper()
//         );

//         Log.d(TAG, "📡 Location updates started");
//     }

//     // ===============================
//     // HANDLE LOCATION LOGIC
//     // ===============================
//     private void handleLocation(Location loc) {

//         Log.d(TAG, "📍 Location: " + loc.getLatitude() + "," + loc.getLongitude());

//         long currentTime = System.currentTimeMillis();

//         // FIRST LOCATION → START
//         if (lastLocation == null) {

//             sendEvent("START", loc);
//             lastTurnTime = currentTime;

//             Log.d(TAG, "🚀 START event sent");

//             lastLocation = loc;
//             return;
//         }

//         float distance = lastLocation.distanceTo(loc);
//         Log.d(TAG, "📏 Distance: " + distance);

//         // 🔄 TURN every 2 minutes
//         if (currentTime - lastTurnTime >= TURN_INTERVAL) {

//             sendEvent("TURN", loc);
//             lastTurnTime = currentTime;

//             Log.d(TAG, "🔄 TURN event sent");
//         }

//         // 🛑 STOP after 4 min same place
//         if (distance < STOP_DISTANCE_THRESHOLD) {

//             if (stationaryStartTime == 0) {
//                 stationaryStartTime = currentTime;
//                 Log.d(TAG, "⏳ Stationary timer started");
//             }

//             long duration = currentTime - stationaryStartTime;
//             Log.d(TAG, "⏱ Stationary duration: " + duration);

//             if (duration >= STOP_TIME_THRESHOLD && !stopEventSent) {

//                 sendEvent("STOP", loc);
//                 stopEventSent = true;

//                 Log.d(TAG, "🛑 STOP event sent");
//             }

//         } else {
//             stationaryStartTime = 0;
//             stopEventSent = false;
//             Log.d(TAG, "🚗 Movement detected");
//         }

//         lastLocation = loc;
//     }

//     // ===============================
//     // STOP TRACKING
//     // ===============================
//     private void stopTracking() {

//         Log.d(TAG, "🛑 Manual STOP clicked");

//         if (lastLocation != null) {
//             sendEvent("END", lastLocation);
//             Log.d(TAG, "🏁 END event sent");
//         }

//         if (locationCallback != null) {
//             fusedClient.removeLocationUpdates(locationCallback);
//             locationCallback = null;
//         }

//         trackingStarted = false;

//         stopForeground(true);
//         stopSelf();
//     }

//     // ===============================
//     // SEND EVENT TO BACKEND
//     // ===============================
//     private void sendEvent(String type, Location loc) {

//         new Thread(() -> {
//             try {

//                 JSONObject payload = new JSONObject();
//                 payload.put("EmpCode", empCode);
//                 payload.put("EmpNameEngEng", EmpNameEngEng);
//                 payload.put("TripId", tripId);
//                 payload.put("TripDate", LocalDate.now().toString());
//                 payload.put("EventType", type);
//                 payload.put("EventTime", System.currentTimeMillis());

//                 JSONObject location = new JSONObject();
//                 location.put("lat", loc.getLatitude());
//                 location.put("lng", loc.getLongitude());
//                 payload.put("Location", location);

//                 Log.d(TAG, "📦 Sending Payload: " + payload.toString());

//                 HttpURLConnection conn =
//                         (HttpURLConnection) new URL(API_URL).openConnection();

//                 conn.setRequestMethod("POST");
//                 conn.setRequestProperty("Content-Type", "application/json");
//                 conn.setConnectTimeout(15000);
//                 conn.setReadTimeout(15000);
//                 conn.setDoOutput(true);

//                 OutputStream os = conn.getOutputStream();
//                 os.write(payload.toString().getBytes("UTF-8"));
//                 os.flush();
//                 os.close();

//                 int responseCode = conn.getResponseCode();
//                 Log.d(TAG, "🌐 Response Code: " + responseCode);

//                 conn.disconnect();

//             } catch (Exception e) {
//                 Log.e(TAG, "❌ API ERROR", e);
//             }
//         }).start();
//     }

//     // ===============================
//     // FOREGROUND NOTIFICATION
//     // ===============================
//     private Notification createNotification() {

//         String channelId = "tracking_channel";

//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             NotificationChannel channel = new NotificationChannel(
//                     channelId,
//                     "Tracking",
//                     NotificationManager.IMPORTANCE_LOW
//             );
//             getSystemService(NotificationManager.class)
//                     .createNotificationChannel(channel);
//         }

//         return new NotificationCompat.Builder(this, channelId)
//                 .setContentTitle("Tracking Active")
//                 .setContentText("Live location running")
//                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
//                 .setOngoing(true)
//                 .build();
//     }

//     @Override
//     public IBinder onBind(Intent intent) {
//         return null;
//     }
// }




package com.yalgud.tracking;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.*;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.*;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public class LocationService extends Service {

    private static final String TAG = "TRACK_ANDROID_DEBUG";
    private static final String API_URL =
            "http://193.203.161.210:8002/api/tracking/event";

    private static final long GPS_INTERVAL = 10000;
    private static final long TURN_INTERVAL = 120000;
    private static final float STOP_DISTANCE_THRESHOLD = 10f;
    private static final long STOP_TIME_THRESHOLD = 240000;
    private static final int NOTIF_ID = 1001;

    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;
    private HandlerThread locationThread;

    private int empCode;
    private String empNameEng = "";   
    private String tripId;

    private boolean trackingStarted = false;
    private boolean stopEventSent = false;

    private long stationaryStartTime = 0;
    private long lastTurnTime = 0;

    private Location lastLocation;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, " Service Created");

        startForeground(NOTIF_ID, createNotification());

        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        locationThread = new HandlerThread("LocationThread");
        locationThread.start();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) return START_STICKY;

        String action = intent.getAction();
        Log.d(TAG, "📌 Action: " + action);

        if ("START".equals(action)) {

            if (trackingStarted) {
                Log.d(TAG, "⚠ Already tracking.");
                return START_STICKY;
            }

            empCode = intent.getIntExtra("EMP_CODE", 0);

            // ✅ Correct usage
            empNameEng = intent.getStringExtra("EMP_NAME");
            if (empNameEng == null) empNameEng = "";
            empNameEng = empNameEng.trim();

            if (empCode <= 0) {
                Log.e(TAG, "❌ Invalid empCode");
                stopSelf();
                return START_NOT_STICKY;
            }

            tripId = empCode + "_" + System.currentTimeMillis();

            trackingStarted = true;
            stopEventSent = false;
            stationaryStartTime = 0;
            lastTurnTime = 0;
            lastLocation = null;

            startTracking();
        }

        if ("STOP".equals(action)) {
            stopTracking();
        }

        return START_STICKY;
    }

    private void startTracking() {

        if (locationCallback != null) return;

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {

            Log.e(TAG, "❌ Location permission missing");
            stopSelf();
            return;
        }

        fusedClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null && trackingStarted) {
                handleLocation(location);
            }
        });

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                GPS_INTERVAL
        ).build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {
                Location loc = result.getLastLocation();
                if (loc != null && trackingStarted) {
                    handleLocation(loc);
                }
            }
        };

        fusedClient.requestLocationUpdates(
                request,
                locationCallback,
                locationThread.getLooper()
        );
    }

    private void handleLocation(Location loc) {

        long currentTime = System.currentTimeMillis();

        if (lastLocation == null) {
            sendEvent("START", loc);
            lastTurnTime = currentTime;
            lastLocation = loc;
            return;
        }

        float distance = lastLocation.distanceTo(loc);

        if (currentTime - lastTurnTime >= TURN_INTERVAL) {
            sendEvent("TURN", loc);
            lastTurnTime = currentTime;
        }

        if (distance < STOP_DISTANCE_THRESHOLD) {

            if (stationaryStartTime == 0)
                stationaryStartTime = currentTime;

            long duration = currentTime - stationaryStartTime;

            if (duration >= STOP_TIME_THRESHOLD && !stopEventSent) {
                sendEvent("STOP", loc);
                stopEventSent = true;
            }

        } else {
            stationaryStartTime = 0;
            stopEventSent = false;
        }

        lastLocation = loc;
    }

    private void stopTracking() {

        if (lastLocation != null) {
            sendEvent("END", lastLocation);
        }

        if (locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
            locationCallback = null;
        }

        trackingStarted = false;
        stopForeground(true);
        stopSelf();
    }

    private void sendEvent(String type, Location loc) {

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {

                JSONObject payload = new JSONObject();
                payload.put("EmpCode", empCode);
                payload.put("EmpNameEng", empNameEng);  
                payload.put("TripId", tripId);
                payload.put("TripDate", LocalDate.now().toString());
                payload.put("EventType", type);
                payload.put("EventTime", System.currentTimeMillis());

                JSONObject location = new JSONObject();
                location.put("lat", loc.getLatitude());
                location.put("lng", loc.getLongitude());
                payload.put("Location", location);

                URL url = new URL(API_URL);
                conn = (HttpURLConnection) url.openConnection();

                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();

                conn.getResponseCode();

            } catch (Exception e) {
                Log.e(TAG, "❌ API ERROR", e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private Notification createNotification() {

        String channelId = "tracking_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Tracking",
                    NotificationManager.IMPORTANCE_LOW
            );
            getSystemService(NotificationManager.class)
                    .createNotificationChannel(channel);
        }

        return new NotificationCompat.Builder(this, channelId)
                .setContentTitle("Tracking Active")
                .setContentText("Live location running")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
