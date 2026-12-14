<p align="center">
  <img src="docs/icon.svg" width="120" alt="Rydd icon">
</p>

<h1 align="center">Rydd</h1>

<p align="center">
  <img src="docs/screenshots/today.png" width="200" alt="Today">
  <img src="docs/screenshots/card.png" width="200" alt="A to-do opened in place">
  <img src="docs/screenshots/project.png" width="200" alt="A project with headings">
  <img src="docs/screenshots/home-dark.png" width="200" alt="Lists and projects in dark mode">
</p>

A to-do app for Android, heavily inspired by Things 3.

Things 3 is my favourite to-do app, but it only runs on Apple's devices. I wanted it on my Android phone, so I'm building my own. The lists, the way a to-do opens in place, the plus button you can drag and most of the look are copied from Things as closely as I could manage. Rydd isn't affiliated with Cultured Code, who make Things.

Rydd means "tidy up" in Norwegian.

## What it does

- Inbox, Today with This Evening, Upcoming, Anytime, Someday and the Logbook
- Projects with headings, and areas
- To-dos that open in place, with notes, checklists and tags
- Dates, deadlines and repeating to-dos, and typing dates like `fri` or `in 3 days`
- Reminders you can complete or snooze from the notification
- Swipe to schedule or select, press and hold to reorder, and drag the plus button to place a new to-do
- Pull down on a list to search
- Events from your calendar in Today and Upcoming
- Sync between your devices through a WebDAV server or a shared folder, if you want it
- A Today widget, sharing to the Inbox and a quick settings tile
- Light and dark mode, with pure black for OLED screens, and backups to a file

## Translations

Rydd is in English and Norwegian so far. Most of the text is in `app/src/main/res/values/strings.xml`. Copy it into a new `values-xx` folder and translate it, and add the words for typed dates to `DateWords` in `DateParser.kt`. Pull requests are welcome.

## Syncing

Sync is off until you turn it on. It works with any WebDAV server (Nextcloud, a NAS and so on) or a folder that something like Syncthing keeps the same on your devices.

There's no Google Drive sync, and frankly I'm in no rush to add it. I'd rather my to-dos live on something I own.

## Getting it

I've put Rydd on [Google Play](https://play.google.com/store/apps/details?id=app.rydd) for 39 kr, about $4. You're just as welcome to clone the code and build it yourself. Getting it from Google Play is a way to support me and further work on Rydd.

## Building

```
./gradlew installDebug
```

You need JDK 17 or newer and the Android SDK.

## Privacy

Rydd doesn't collect anything about you. The details are in [PRIVACY.md](PRIVACY.md).

## License

GPL-3.0. See [LICENSE](LICENSE). The Inter font is under the SIL Open Font License, see [Inter-OFL.txt](app/src/main/assets/Inter-OFL.txt).
