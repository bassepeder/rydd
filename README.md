# Rydd

A to-do app for Android, heavily inspired by Things 3.

Things 3 is my favourite to-do app, but it only runs on Apple's devices. I wanted it on my Android phone, so I'm building my own. The plan is to copy its lists, its look and the way it feels as closely as I can, and add a few things I've missed. Rydd isn't affiliated with Cultured Code, who make Things.

Rydd means "tidy up" in Norwegian.

## What works so far

- Inbox, Today with This Evening, Upcoming, Anytime, Someday and the Logbook
- Projects and areas
- To-dos that open in place, with notes
- Dates and deadlines, and typing dates like `fri` or `in 3 days`
- Swipe to schedule or select, press and hold to reorder, and drag the plus button to place a new to-do

## Building

```
./gradlew installDebug
```

You need JDK 17 or newer and the Android SDK.

## License

GPL-3.0. See [LICENSE](LICENSE). The Inter font is under the SIL Open Font License, see [Inter-OFL.txt](app/src/main/assets/Inter-OFL.txt).
