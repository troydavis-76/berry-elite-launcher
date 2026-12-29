# Berry B Launcher

An Android home screen inspired by the look and gestures of BlackBerry 10. It adapts to any Android phone: tall or near-square screens, tablets and foldables, with or without a physical keyboard. Phones with a physical QWERTY keyboard (it was first developed on the Unihertz Titan 2 Elite, 1080x1200) also get letter shortcuts and "Just Type" search from the keyboard.

Free, no ads, no data collection. The app does not request the Internet permission: your notifications and messages never leave the phone (except a quick reply you choose to send).

> Independent project. Not affiliated with, endorsed by or connected to BlackBerry Limited or Unihertz. It contains no BlackBerry logo, icon, font or code.

The interface is available in English, French and Spanish. It follows the phone language (English when the language is not translated), or the one picked in Options > Language.

## Features

- **Hub**: all notifications in one list, with accounts, quick reply, mark as read, delete, pin and mute
- **Active frames**: recent apps as a 2x2 grid, with unread counters
- **App grid**: 4x4 pages, folders, hidden apps
- **Just type**: start typing on the keyboard to search apps and notifications; assign apps to keys
- **Peek**: long-press Home to glance at unread items
- **Lock screen** (optional): clock and unread counters drawn over the Android lock screen; fingerprint unlock keeps working
- **Call screen** (optional, off by default): full-screen caller photo, slide to answer or decline, quick replies by SMS, silence button. It is drawn over your Phone app, which still handles the call
- **Sounds**: original ringtones, notification and unlock sounds, made from scratch for this project
- **Favourites**: pinned apps and widgets
- Most features can be turned off or changed in Options, including a switch back to the dark classic look

## Permissions

| Permission | Why |
| --- | --- |
| Notification access | Fills the Hub |
| Usage access | Lists recent apps |
| Accessibility service | Draws the optional lock screen and call screen above the system ones. It does not read screen content; while the lock screen is shown it only listens for new windows, so that it can step aside for a call or an alarm |
| Phone, call log, contacts, SMS | Only for the optional call screen, asked for when you turn it on: answer and decline, show the caller, send the quick reply you tap |
| Calendar | Shows today's events in the Hub |
| Display over other apps, wallpaper, installed apps list | Launcher basics |

Each one is optional, apart from the list of installed apps. A feature whose access is refused simply stays off.

On recent Android versions, an APK installed outside a store may need *App info > ⋮ > Allow restricted settings* before notification access and accessibility can be turned on.

## Build

Open the project in Android Studio, or:

```
./gradlew assembleFullDebug
```

Two flavors: `full` (everything) and `play` (Google Play: no call log, quick replies open the messaging app). Release id: `io.github.troydavis_76.berryelite`.

Minimum: Android 8.0 (API 26). Release builds are signed only if `~/BerryEliteCle/signature.properties` exists (`storeFile`, `storePassword`, `keyAlias`).

## Status

Early test version, tried on a single phone model so far.

## License

GNU General Public License v3.0 only. See [LICENSE](LICENSE).
