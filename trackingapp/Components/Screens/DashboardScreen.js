// // import React, { useEffect, useState } from "react";
// // import {
// //   View,
// //   Text,
// //   TouchableOpacity,
// //   StyleSheet,
// //   NativeModules,
// //   PermissionsAndroid,
// //   Platform,
// // } from "react-native";

// // import AsyncStorage from "@react-native-async-storage/async-storage";

// // const { LocationModule } = NativeModules;

// // export default function DashboardScreen() {
// //   const [supervisorCode, setSupervisorCode] = useState("");
// //   const [salesRouteCode, setSalesRouteCode] = useState("");
// //   const [userName, setUserName] = useState("");

// //   /* =========================
// //      📥 LOAD ASYNC STORAGE
// //   ========================== */
// //   useEffect(() => {
// //     const loadStoredData = async () => {
// //       try {
// //         const [
// //           supCode,
// //           routeCode,
// //           name,
// //           token,
// //         ] = await AsyncStorage.multiGet([
// //           "SUPERVISOR_CODE",
// //           "SALES_ROUTE_CODE",
// //           "USER_NAME",
// //           "JWT_TOKEN",
// //         ]);

// //         const supervisor = supCode[1];
// //         const route = routeCode[1];
// //         const user = name[1];
// //         const jwt = token[1];

// //         /* 🔍 CONSOLE LOGS (DEBUG) */
// //         console.log("📦 DASHBOARD STORAGE DATA");
// //         console.log("👤 SUPERVISOR_CODE:", supervisor);
// //         console.log("🛣 SALES_ROUTE_CODE:", route);
// //         console.log("🧑 USER_NAME:", user);
// //         console.log("🔑 JWT_TOKEN:", jwt);

// //         setSupervisorCode(supervisor || "");
// //         setSalesRouteCode(route || "");
// //         setUserName(user || "");

// //       } catch (error) {
// //         console.log("❌ STORAGE READ ERROR:", error);
// //       }
// //     };

// //     loadStoredData();
// //   }, []);

// //   /* =========================
// //      📍 LOCATION PERMISSION
// //   ========================== */
// //   const requestPermission = async () => {
// //     if (Platform.OS === "android") {
// //       const res = await PermissionsAndroid.request(
// //         PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
// //       );
// //       console.log("[JS] LOCATION PERMISSION:", res);
// //     }
// //   };

// //   /* =========================
// //      ▶️ START SERVICE
// //   ========================== */
// //   const start = async () => {
// //     await requestPermission();

// //     console.log("▶️ START TRACKING");
// //     console.log("Using SupervisorCode:", supervisorCode);
// //     console.log("Using SalesRouteCode:", salesRouteCode);

// //     LocationModule.startService();
// //   };

// //   /* =========================
// //      ⏹ STOP SERVICE
// //   ========================== */
// //   const stop = () => {
// //     console.log("⏹ STOP TRACKING");
// //     LocationModule.stopService();
// //   };

// //   return (
// //     <View style={styles.container}>
// //       <Text style={styles.title}>Tracking Dashboard</Text>

// //       {/* 🔍 SHOW STORED DATA */}
// //       <Text style={styles.info}>👤 {userName}</Text>
// //       <Text style={styles.info}>Supervisor Code: {supervisorCode}</Text>
// //       <Text style={styles.info}>Route Code: {salesRouteCode}</Text>

// //       <TouchableOpacity style={styles.startBtn} onPress={start}>
// //         <Text style={styles.text}>START</Text>
// //       </TouchableOpacity>

// //       <TouchableOpacity style={styles.stopBtn} onPress={stop}>
// //         <Text style={styles.text}>STOP</Text>
// //       </TouchableOpacity>
// //     </View>
// //   );
// // }

// // /* =========================
// //    🎨 STYLES (UNCHANGED)
// // ========================= */
// // const styles = StyleSheet.create({
// //   container: {
// //     flex: 1,
// //     backgroundColor: "#020617",
// //     justifyContent: "center",
// //     alignItems: "center",
// //   },
// //   title: {
// //     color: "#fff",
// //     fontSize: 24,
// //     marginBottom: 20,
// //   },
// //   info: {
// //     color: "#cbd5f5",
// //     fontSize: 16,
// //     marginBottom: 6,
// //   },
// //   startBtn: {
// //     backgroundColor: "green",
// //     padding: 16,
// //     width: 200,
// //     alignItems: "center",
// //     borderRadius: 12,
// //     marginBottom: 20,
// //     marginTop: 20,
// //   },
// //   stopBtn: {
// //     backgroundColor: "red",
// //     padding: 16,
// //     width: 200,
// //     alignItems: "center",
// //     borderRadius: 12,
// //   },
// //   text: {
// //     color: "#fff",
// //     fontWeight: "bold",
// //     fontSize: 18,
// //   },
// // });






// import React, { useEffect, useState } from "react";
// import {
//   View,
//   Text,
//   TouchableOpacity,
//   StyleSheet,
//   NativeModules,
//   PermissionsAndroid,
//   Platform,
//   Alert,
// } from "react-native";

// import AsyncStorage from "@react-native-async-storage/async-storage";

// /* ✅ Correct native module */
// const { LocationModule } = NativeModules;

// export default function DashboardScreen() {

//   const [empCode, setEmpCode] = useState("");
//   const [isTracking, setIsTracking] = useState(false);
//   const [statusText, setStatusText] = useState("Trip not started");

//   useEffect(() => {
//     let mounted = true;

//     const loadData = async () => {
//       const emp = await AsyncStorage.getItem("EMP_CODE");
//       const active = await AsyncStorage.getItem("TRACKING_ACTIVE");

//       if (!mounted) return;

//       setEmpCode(emp || "");

//       if (active === "true") {
//         setIsTracking(true);
//         setStatusText("Trip running");
//       }
//     };

//     loadData();
//     return () => {
//       mounted = false;
//     };
//   }, []);

//   const requestPermission = async () => {
//     if (Platform.OS !== "android") return true;

//     const fine = await PermissionsAndroid.request(
//       PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
//     );
//     if (fine !== PermissionsAndroid.RESULTS.GRANTED) return false;

//     if (Platform.Version >= 29) {
//       const bg = await PermissionsAndroid.request(
//         PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
//       );
//       if (bg !== PermissionsAndroid.RESULTS.GRANTED) return false;
//     }

//     return true;
//   };

//   // ▶ START
//   const start = async () => {
//     if (isTracking) return;

//     if (!empCode) {
//       Alert.alert("Error", "Employee code not found");
//       return;
//     }

//     const granted = await requestPermission();
//     if (!granted) return;

//     try {
//       LocationModule.startTracking(Number(empCode));

//       await AsyncStorage.setItem("TRACKING_ACTIVE", "true");
//       setIsTracking(true);
//       setStatusText("Trip started");

//     } catch (e) {
//       console.log("❌ Start error:", e);
//       Alert.alert("Error", "Failed to start tracking");
//     }
//   };

//   // ⏹ STOP
//   const stop = async () => {
//     if (!isTracking) return;

//     try {
//       LocationModule.stopTracking();

//       await AsyncStorage.setItem("TRACKING_ACTIVE", "false");
//       setIsTracking(false);
//       setStatusText("Trip stopped");

//     } catch (e) {
//       console.log("❌ Stop error:", e);
//       Alert.alert("Error", "Failed to stop tracking");
//     }
//   };4174

//   return (
//     <View style={styles.container}>
//       <Text style={styles.title}>Live Tracking</Text>

//       <Text style={styles.info}>Employee Code: {empCode}</Text>

//       <Text
//         style={[
//           styles.status,
//           { color: isTracking ? "green" : "red" },
//         ]}
//       >
//         {statusText}
//       </Text>

//       <TouchableOpacity
//         style={[styles.startBtn, { opacity: isTracking ? 0.5 : 1 }]}
//         onPress={start}
//         disabled={isTracking}
//       >
//         <Text style={styles.text}>START</Text>
//       </TouchableOpacity>

//       <TouchableOpacity
//         style={[styles.stopBtn, { opacity: !isTracking ? 0.5 : 1 }]}
//         onPress={stop}
//         disabled={!isTracking}
//       >
//         <Text style={styles.text}>STOP</Text>
//       </TouchableOpacity>
//     </View>
//   );
// }

// const styles = StyleSheet.create({
//   container: {
//     flex: 1,
//     justifyContent: "center",
//     alignItems: "center",
//     backgroundColor: "#fff",
//   },
//   title: {
//     fontSize: 26,
//     fontWeight: "bold",
//     marginBottom: 20,
//   },
//   info: {
//     fontSize: 16,
//     marginBottom: 6,
//   },
//   status: {
//     marginTop: 10,
//     marginBottom: 20,
//     fontSize: 16,
//     fontWeight: "bold",
//   },
//   startBtn: {
//     backgroundColor: "green",
//     padding: 16,
//     marginTop: 20,
//     width: 180,
//     alignItems: "center",
//     borderRadius: 6,
//   },
//   stopBtn: {
//     backgroundColor: "red",
//     padding: 16,
//     marginTop: 12,
//     width: 180,
//     alignItems: "center",
//     borderRadius: 6,
//   },
//   text: {
//     color: "#fff",
//     fontWeight: "bold",
//     fontSize: 16,
//   },
// });


















import React, { useEffect, useState } from "react";
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  NativeModules,
  PermissionsAndroid,
  Platform,
  Alert,
  DeviceEventEmitter,
  ActivityIndicator,
} from "react-native";

import AsyncStorage from "@react-native-async-storage/async-storage";

const { LocationServiceModule } = NativeModules;

export default function DashboardScreen() {

  const [empCode, setEmpCode] = useState("");
  const [empName, setEmpName] = useState("");
  const [isTracking, setIsTracking] = useState(false);
  const [loading, setLoading] = useState(false);
  const [statusText, setStatusText] = useState("Trip not started");

  // =========================================
  // LOAD DATA
  // =========================================
  useEffect(() => {

    const loadData = async () => {
      const emp = await AsyncStorage.getItem("EMP_CODE");
      const name = await AsyncStorage.getItem("EMP_NAME");
      const active = await AsyncStorage.getItem("TRACKING_ACTIVE");

      if (emp) setEmpCode(emp);
      if (name) setEmpName(name);

      if (active === "true") {
        setIsTracking(true);
        setStatusText("Trip running");
      }
    };

    loadData();
  }, []);

  // =========================================
  // LISTEN TO NATIVE STATUS
  // =========================================
  useEffect(() => {

    const subscription = DeviceEventEmitter.addListener(
      "TRACKING_STATUS",
      async event => {

        console.log("📡 Native Status:", event);

        setLoading(false);

        if (event.status === "STARTED") {
          setIsTracking(true);
          setStatusText("Trip running");
          await AsyncStorage.setItem("TRACKING_ACTIVE", "true");
        }

        if (event.status === "STOPPED") {
          setIsTracking(false);
          setStatusText("Trip stopped");
          await AsyncStorage.setItem("TRACKING_ACTIVE", "false");
        }

        if (event.status === "FAILED") {
          setIsTracking(false);
          setStatusText("Trip not started");
          await AsyncStorage.setItem("TRACKING_ACTIVE", "false");
          Alert.alert("Error", "Failed to start tracking");
        }
      }
    );

    return () => subscription.remove();

  }, []);

  // =========================================
  // PERMISSION
  // =========================================
  const requestPermission = async () => {

    if (Platform.OS !== "android") return true;

    const fine = await PermissionsAndroid.request(
      PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
    );

    if (fine !== PermissionsAndroid.RESULTS.GRANTED) return false;

    if (Platform.Version >= 29) {
      const bg = await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
      );
      if (bg !== PermissionsAndroid.RESULTS.GRANTED) return false;
    }

    return true;
  };

  // =========================================
  // START
  // =========================================
  const startTrip = async () => {

    if (isTracking || loading) return;

    if (!empCode) {
      Alert.alert("Error", "Employee code missing");
      return;
    }

    const granted = await requestPermission();
    if (!granted) {
      Alert.alert("Permission Required", "Location permission required");
      return;
    }

    try {

      setLoading(true);
      setStatusText("Starting trip...");

      // 🔥 Instant UI update (don’t wait GPS)
      setIsTracking(true);
      setStatusText("Trip running");
      await AsyncStorage.setItem("TRACKING_ACTIVE", "true");

      LocationServiceModule.startLocationService(
        Number(empCode),
        String(empName)
      );

    } catch (e) {
      console.log("Start error:", e);
      setLoading(false);
      setIsTracking(false);
      setStatusText("Trip not started");
      Alert.alert("Error", "Failed to start tracking");
    }
  };

  // =========================================
  // STOP
  // =========================================
  const stopTrip = async () => {

    if (!isTracking) return;

    try {

      LocationServiceModule.stopLocationService();

      setIsTracking(false);
      setStatusText("Trip stopped");
      await AsyncStorage.setItem("TRACKING_ACTIVE", "false");

    } catch (e) {
      console.log("Stop error:", e);
      Alert.alert("Error", "Failed to stop tracking");
    }
  };

  // =========================================
  // UI
  // =========================================
  return (
    <View style={styles.container}>

      <Text style={styles.title}>Live Tracking</Text>

      <Text style={styles.info}>Employee Code: {empCode}</Text>
      <Text style={styles.info}>Employee Name: {empName}</Text>

      <Text
        style={[
          styles.status,
          { color: isTracking ? "green" : "red" }
        ]}
      >
        {statusText}
      </Text>

      {loading && <ActivityIndicator size="large" color="blue" />}

      <TouchableOpacity
        style={[styles.startBtn, { opacity: isTracking ? 0.5 : 1 }]}
        onPress={startTrip}
        disabled={isTracking}
      >
        <Text style={styles.btnText}>START</Text>
      </TouchableOpacity>

      <TouchableOpacity
        style={[styles.stopBtn, { opacity: !isTracking ? 0.5 : 1 }]}
        onPress={stopTrip}
        disabled={!isTracking}
      >
        <Text style={styles.btnText}>STOP</Text>
      </TouchableOpacity>

    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    justifyContent: "center",
    alignItems: "center",
    backgroundColor: "#fff",
  },
  title: {
    fontSize: 26,
    fontWeight: "bold",
    marginBottom: 20,
  },
  info: {
    fontSize: 16,
    marginBottom: 6,
  },
  status: {
    marginTop: 10,
    marginBottom: 20,
    fontSize: 16,
    fontWeight: "bold",
  },
  startBtn: {
    backgroundColor: "green",
    padding: 16,
    marginTop: 20,
    width: 200,
    alignItems: "center",
    borderRadius: 8,
  },
  stopBtn: {
    backgroundColor: "red",
    padding: 16,
    marginTop: 12,
    width: 200,
    alignItems: "center",
    borderRadius: 8,
  },
  btnText: {
    color: "#fff",
    fontWeight: "bold",
    fontSize: 16,
  },
});
