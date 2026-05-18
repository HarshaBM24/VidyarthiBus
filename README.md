# Vidyarthi-Bus 🚌
### MindMatrix VTU Internship Program — Project 21
### Android App Development using GenAI — Infrastructure Track

---

## Overview
Vidyarthi-Bus is a **Crowdsourced Bus Alert** Android app. Students already on the bus
report the "Crowd Status" (Empty / Seated / Full). Students waiting at the next stop see this
data in real-time to decide whether to wait or find an alternative (Shared Auto).

---

## Features Implemented
| Feature | Details |
|---|---|
| 🟢🟡🔴 Crowd Meter | Horizontal progress bar, color-coded per status |
| 📣 One-tap Report | "I'm on the bus" button with 3 status levels |
| 📍 Location Check | GPS verification — only users near the route can report |
| ⏱ 15-min Auto-Expiry | Stale reports reset to Empty automatically |
| 🔴 Real-time Updates | Firebase Realtime DB pushes updates sub-second |
| 🚗 Shared Auto Numbers | Tap-to-call alternative transport contacts |
| 🔄 Swipe to Refresh | Pull-to-refresh on home screen |

---

## Tech Stack
- **Language:** Kotlin
- **UI:** XML Layouts + ViewBinding + Material Design 3
- **Architecture:** MVVM (ViewModel + StateFlow)
- **Database:** Firebase Realtime Database
- **Location:** Google Play Services FusedLocationProvider
- **Async:** Kotlin Coroutines + Flow

---

## Project Structure
```
app/src/main/java/com/vidyarthibus/
├── data/
│   ├── model/
│   │   ├── BusRoute.kt          # Route data class
│   │   ├── CrowdReport.kt       # Report + CrowdStatus enum
│   │   └── RouteStatus.kt       # Aggregated live status
│   └── repository/
│       └── BusRepository.kt     # All Firebase operations
├── ui/
│   ├── splash/
│   │   └── SplashActivity.kt    # Seeds Firebase, 2s delay
│   ├── home/
│   │   ├── MainActivity.kt      # Route list screen
│   │   ├── MainViewModel.kt     # Home state management
│   │   └── RouteAdapter.kt      # RecyclerView adapter
│   └── report/
│       ├── ReportActivity.kt    # Detail + report screen
│       └── ReportViewModel.kt   # Report state management
└── util/
    ├── Extensions.kt            # toast(), toRelativeTime(), etc.
    └── LocationUtil.kt          # GPS helpers
```

---

## Firebase Realtime Database Structure
```json
{
  "routes": {
    "route_1": {
      "routeId": "route_1",
      "routeNumber": "Bus 1",
      "routeName": "College Express",
      "startPoint": "City Center",
      "endPoint": "VTU Campus",
      "stops": ["City Center", "Market Stop", "Bridge Stop", "VTU Gate", "VTU Campus"]
    }
  },
  "route_status": {
    "route_1": {
      "crowdStatus": "EMPTY",
      "lastUpdated": 1700000000000,
      "reportCount": 12
    }
  },
  "reports": {
    "route_1": {
      "-NxABCDEF": {
        "routeId": "route_1",
        "status": "FULL",
        "timestamp": 1700000000000,
        "userLat": 12.345,
        "userLng": 77.678,
        "stopName": "Market Stop"
      }
    }
  },
  "shared_autos": {
    "route_1": ["+91-98765-43210", "+91-87654-32109"]
  }
}
```

---

## Setup Instructions

### Step 1: Firebase Project
1. Go to [console.firebase.google.com](https://console.firebase.google.com)
2. Create a new project: **"vidyarthi-bus"**
3. Add an **Android app** with package name: `com.vidyarthibus`
4. Download **`google-services.json`** and replace `app/google-services.json`

### Step 2: Enable Firebase Realtime Database
1. In Firebase Console → **Realtime Database** → Create Database
2. Choose your region (asia-south1 for India)
3. Start in **test mode** (for development)
4. Go to **Rules** tab and paste the contents of `firebase_database.rules.json`

### Step 3: Open in Android Studio
1. Open Android Studio (Electric Eel or newer)
2. **File → Open** → select the `VidyarthiBus` folder
3. Wait for Gradle sync to complete
4. Connect an Android device (API 24+) or start an emulator

### Step 4: Run
1. Click the ▶ **Run** button
2. The app auto-seeds 4 default routes on first launch
3. Tap a route → view live crowd meter → submit a report

---

## Security Rules (firebase_database.rules.json)
```json
{
  "rules": {
    "routes": { ".read": true, ".write": false },
    "route_status": { ".read": true, "$routeId": { ".write": true } },
    "reports": { ".read": false, "$routeId": { ".write": true } },
    "shared_autos": { ".read": true, ".write": false }
  }
}
```

---

## Success Criteria (from spec)
- ✅ Crowd Meter updates for all users on the route instantly (Firebase real-time listener)
- ✅ Location check prevents off-route reports (`LocationUtil.isNearBusRoute()`)
- ✅ UI is lightweight and fast (single-activity per screen, ViewBinding, no heavy libraries)
- ✅ 15-minute auto-expiry of stale reports (`RouteStatus.isDataFresh()`)

---

## Future Enhancements
- Firebase Auth (anonymous auth per device)
- Admin panel to add/edit routes
- Push notifications when route goes Full
- Map view of bus stops
- Stop-level crowd reporting
