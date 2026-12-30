![Tuck — Your apps sort themselves into folders](docs/images/banner.png)

[![Download APK](https://img.shields.io/badge/Download-APK-124337)](https://github.com/intensivefootcream/tuck/releases/latest)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-287c57)](#compatibility)
[![Size under 60 KiB](https://img.shields.io/badge/Size-%3C60%20KiB-124337)](https://github.com/intensivefootcream/tuck/releases/latest)
[![No internet](https://img.shields.io/badge/Internet-none-287c57)](#permissions-and-privacy)

**Open one folder for all your travel apps. The next one you install can join it automatically.**

## The problem

On a Galaxy, [making a folder and adding apps](https://www.samsung.com/us/support/answer/ANS10001342/) takes a few gestures. Every new install gives you another icon to file. The [iPhone App Library](https://support.apple.com/en-gb/108324) handles that sorting automatically.

## The fix

Tuck gives Android its own app library alongside your existing launcher. Open it to see your apps grouped by purpose. Hold a folder to put a shortcut on Home. When you tap that shortcut, Tuck checks which apps are installed and opens the current folder.

```mermaid
flowchart TD
    Open["Open Tuck or a folder"] --> Read["Read launchable apps"]
    Change["App changes while visible"] --> Read
    Read --> Choice{"Saved move?"}
    Choice -->|Yes| Manual["Use your folder"]
    Choice -->|No| Sort["Check local rules and Android category"]
    Sort -->|Match| Auto["Use matching folder"]
    Sort -->|Unknown| Other["Put in Other"]
```

A folder can hold one app or many. The first six icons form a preview. Tap anywhere on the card to see all its apps. **Tuck leaves Samsung Home and DeX layouts alone.** Pinned folders are Android shortcuts into Tuck.

## What makes it different

| Task | Typical manually managed folder | Tuck |
|---|---|---|
| Add a new app | Choose a folder and place it there | Refreshes automatically when opened |
| Fix a mistake | Move the icon | Hold an app to save a choice for that package |
| Find a recent install | Browse your apps | Open Recently added |
| Access from Home | Open the launcher's folder | Pin a shortcut on a supported launcher |

## Previews

| Phone | Tablet or desktop window |
|---|---|
| <img src="docs/images/phone.png" width="235" alt="Phone preview with two folders per row"> | <img src="docs/images/tablet.png" width="580" alt="Wide layout preview showing five folders per row"> |
| Two columns in a typical phone window | Up to five columns on a tablet |

These are HTML layout previews with sample initials. The installed app displays icons from your device.

## Installation

1. Download **Tuck.apk** from the [latest release](https://github.com/intensivefootcream/tuck/releases/latest).
2. Open the APK. If Android asks, allow installation from the app that opened the file. You can turn that permission off after installation.
3. Open **Tuck**. Leave your default Home app as it is.
4. Hold a folder, then approve the Home shortcut if you want one.

## Permissions and privacy

| Access | Purpose | Required? |
|---|---|---|
| Launcher intent visibility | Find apps with a launchable icon in the current Android profile | Built in, no permission prompt |
| Home shortcut | Open a Tuck folder from Home | Optional, subject to launcher approval |

No internet permission, usage access, accessibility service, tracking, login or always-on process. Tuck checks for app changes while visible and checks again on resume. It stores folder choices, custom names and appearance locally. A pinned folder's name and shortcut icon are shared with your launcher. Clearing Tuck's data removes your choices.

## Usage

- **Folders** groups apps by purpose. Open a folder, then tap an app to launch it.
- **All apps** lists launchable icons alphabetically. **Recently added** sorts them by first install time, which can reflect a device restore.
- **Search** matches an app name, package or folder. Inside a folder it filters just that folder.
- **Hold an app** to choose a category or create a folder. The choice applies to every launcher entry in that package and survives updates. Select **Automatic** to undo it. Custom folders are manual. Empty folders disappear from the grid.
- **Hold a folder** or use **Pin** inside it. Remove a shortcut on Home as you would any other shortcut.
- **••• → Appearance** offers Follow system, Light and AMOLED black.
- **Keyboard** uses Ctrl+F for search, Enter to launch the first search result, arrows to navigate, Ctrl+M to move a focused app or pin a focused folder, and Esc to go back.

## Troubleshooting

<details><summary>Why is an app in Other or the wrong folder?</summary>

Android categories are optional and broad. Tuck also looks at known package IDs and words in app names. The local rules work best with English names and include some Danish apps. Hold the app to correct it.
</details>

<details><summary>Why is an app missing or appearing twice?</summary>

Open **••• → Refresh apps**. Only visible launcher activities in this profile are listed. Work profiles, Secure Folder and private spaces are separate. One package can expose multiple icons. A hidden launcher icon may still appear in Tuck if Android exposes it to other apps.
</details>

<details><summary>Why did pinning fail?</summary>

[Android shortcut pinning](https://developer.android.com/develop/ui/compose/system/shortcuts/creating-shortcuts) depends on your launcher. Try from the ordinary tablet Home screen. A DeX desktop may handle shortcuts differently. You can always open the same folder inside Tuck.
</details>

## Build from source

Use JDK 17, Gradle 8.14.3 and Android SDK 35. The project uses AGP 8.7.3 and framework APIs only.

```sh
sdkmanager 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
sh tests/run.sh
gradle :app:assembleDebug :app:lintDebug
```

For a signed release, set TUCK_STORE to an absolute path to your own keystore with alias **tuck** and TUCK_PASSWORD to its store and key password. Run `gradle :app:assembleRelease`. Without a keystore the release build remains unsigned. Builds signed with another key cannot update the official installation in place.

| Location | Responsibility |
|---|---|
| app/src/main/java/app/tuck/Sorter.java | Offline matching and fallback rules |
| app/src/main/java/app/tuck/LibraryActivity.java | App discovery, responsive grid, shortcuts and preferences |
| app/src/main/AndroidManifest.xml | Package visibility and activity declaration |
| tests/ | Standalone Java sorting checks |

## Compatibility

Android 10 and newer, targeting API 35. Built and signed with Android SDK 35. Sorting checks and a simulated Android 15 test cover browsing, search, launching and rescanning after an install. Physical phones, Samsung One UI, DeX and launcher pin confirmation still need device testing.

## Licence

[MIT](LICENSE) © intensivefootcream

<img src="docs/images/logo-128.png" width="48" alt="Tuck">
