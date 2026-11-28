# Profit Meter

Know what an inDrive ride is worth before you accept it.
Developed by Abu Hurairah.

Reads the fare and pickup distance on inDrive ride requests, lets you type the drop distance,
and shows an estimated profit panel on top of the request.
It never taps, accepts or rejects anything. It has no internet permission.

## Build the APK with GitHub (no Android Studio needed)

1. Create a free account at github.com, then click **New repository**. Name it `ProfitMeter` (private is fine). Create it.
2. On the new repository page click **uploading an existing file**. Open this project folder on your PC,
   select EVERYTHING inside it and drag it into the browser. Click **Commit changes**.
3. Check that a folder named `.github` was uploaded. Hidden folders are sometimes skipped. If it is missing:
   click **Add file > Create new file**, type `.github/workflows/build.yml` as the name (typing the slashes makes folders),
   paste in the contents of `build-workflow.yml`, and commit.
4. Open the **Actions** tab. A run called **Build APK** starts by itself (or click it, then **Run workflow**).
   It takes about 5 to 10 minutes. It runs the unit tests first, then builds.
5. When it shows a green tick, open the run and download **ProfitMeter-APK** from the Artifacts section.
   Unzip it to get `app-debug.apk`, copy it to your phone and install it
   (allow "install unknown apps" for the app you opened it from; ignore the Play Protect "unrecognised app" notice).
6. If the run fails (red cross), open it, copy the red error lines and paste them to Claude.

Every build is signed with the same key, so a new APK installs over the old one and keeps your permission.

## First-time setup on the phone

Open Profit Meter and follow the steps on the Home screen (Accessibility permission, "Allow restricted settings",
and the Xiaomi battery tips). Then set your petrol price and bike average in Settings.

## Layout

- `calc/`     profit maths (pure Kotlin, unit-tested)
- `parse/`    turns inDrive screen data into fare and pickup distance (pure Kotlin, unit-tested)
- `session/`  remembers the open ride, clears it when it changes
- `service/`  the accessibility service and screen reader
- `overlay/`  the floating panel
- `settings/` saved settings
- `ui/`       the app screens
