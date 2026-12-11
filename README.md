# Algo-Rhythm

**Your guitar teacher, right in your camera.**

Algo-Rhythm is an Android app that helps beginner guitar players learn chords and songs. Point your phone's front camera at your guitar and the app finds the neck, draws a guide over it, and puts numbered dots exactly where each finger goes, then gives you feedback when you're done.

Built for CISC482 (Fall 2026, University of Delaware) by **Kacey Dove, Amanda Smarr, Patrick Sweet, and Ben Kellner**.

---

## The three core tasks

| # | Task | Where in the app |
|---|------|------------------|
| 1 | **See a chord chart** for any chord in the library | Home → *Practice Chords* → pick a chord |
| 2 | **See finger placement on your own guitar** (live camera overlay) | Any chord or song screen: line the neck up with the guide until it turns green |
| 3 | **Learn a song** chord by chord | Home → *Learn a Song* → pick a song → *Start Song* |

Both chord practice and songs end with a **feedback card** (notes + technique score and a tip).

---

## How to run it

### Requirements
- **Android Studio** (latest stable; the project uses Android Gradle Plugin 9.4 and Gradle 9.6, which Android Studio downloads for you)
- **Android SDK 37** (compile/target), app runs on **Android 7.0 (API 24) or newer**
- A device or emulator **with a front camera** (the app asks for camera permission on first use)

### Steps
1. Clone the repo:
   ```bash
   git clone https://github.com/agsmarr/AlgoRhythm.git
   ```
2. In Android Studio: **File → Open** and pick the `AlgoRhythm` folder.
3. Let Gradle sync finish (first time takes a few minutes).
4. Pick a device or emulator and press **Run ▶**.
5. When asked, **allow camera access**.

### Using the emulator's camera
The emulator can use your computer's webcam as the phone's front camera:
- **Device Manager → ⋮ next to your emulator → Edit → Additional settings → Front camera → `webcam0`**, then **Cold Boot** the emulator.
- On a Mac, if it picks your iPhone instead of the built-in camera, turn off **Continuity Camera** on the iPhone (Settings → General → AirPlay & Continuity).

### Tips for good tracking
- Good lighting and a plain background behind the guitar.
- Keep the **headstock, nut and first 3 frets** in view.
- Start with the neck roughly on top of the on-screen guide. The status pill turns **green** ("Locked on") when it's tracking.

---

## Project structure

All app code is in `app/src/main/java/com/example/algorhythm/`.

| File | What it does |
|------|--------------|
| `MainActivity.kt` | App entry point, applies the theme and navigation |
| `AppNavigation.kt` | All screens/routes (home, song library, song screen, chord library, chord practice, camera test) |
| `HomeScreen.kt` | Home screen: *Practice Chords*, *Learn a Song*, *Camera Test* |
| `ChordLibrary.kt` | List of chords to practice |
| `ChordPractice.kt` | Practice one chord: camera guide, countdown, hold timer, feedback |
| `SongSelection.kt` | Song library (playable + locked songs) |
| `Songs.kt` | Chords and speed for each song, chord chart pictures |
| `PracticeScreen.kt` | Song screen: start card, countdown, progress bar, "Play X" + chord chart, feedback |
| `SongCamera.kt` | Live camera + neck guide overlay (nut, frets, strings, finger dots, X/O markers, status pill) |
| `NeckGuide.kt` | Guide geometry (fret spacing math), chord finger shapes, and the tracker that locks onto/follows the neck |
| `NeckFit.kt` | Image checks used by the tracker: neck edges, fret wires, nut |
| `FretboardDetector.kt`, `FretboardTracker.kt`, `GuitarNutTracker.kt` | Whole-frame fretboard + nut detection (used by Camera Test and as a backup when the guide is searching) |
| `ChordFingerGuide.kt` | Finger positions on detected fret wires (Camera Test screen) |
| `CameraTestScreen.kt`, `RecordingFrameDecoder.kt` | Camera Test screen: live camera or a recorded video for testing detection |
| `FeedbackCard.kt` | "Your Score" card with score rings and feedback lines |
| `BackButton.kt` | Shared back button |
| `ui/theme/` | Colors, fonts, typography |

### How the camera tracking works (short version)
1. Every ~120 ms a frame from the front camera is shrunk to a small grayscale image.
2. The tracker searches near the on-screen guide for the neck's two long **edges**, the bright **fret wires**, and the **nut**.
3. Fret positions come from the standard fret-spacing formula, `distance to fret n = scale × (1 − 2^(−n/12))`, matched to the visible wires and anchored on the nut (frets alone look the same shifted by one fret).
4. Once two checks agree it **locks on**, then follows the neck while your hand covers the frets. Bad frames are ignored, and it re-searches if it loses the neck.
5. The guide glides toward each new position at 60 fps, so it moves smoothly instead of jumping.

---

## Design evolution

**Sketches & storyboards → paper prototype → mid-fi Figma → Android app**

- **Pitch / sketches:** an app that watches you play through the camera (and eventually the mic), shows chord charts and finger placement, and teaches songs.
- **Mid-fi (Figma):** home screen, song library, song start card, step-by-step "Play X" screens over a guitar neck with a chord chart, feedback screen with score rings, and a chord library split into major/minor chords.
- **Final build:**
  - The static guitar-neck image from the mid-fi became a **live camera** with a neck guide that locks onto the user's real guitar.
  - The chord chart moved from the bottom corner to the **top-right** so it doesn't cover the neck where the finger dots are.
  - The fretboard box and dots were redesigned after testing: the first version jittered and dots could land a fret off, so the guide now **eases smoothly**, ignores bad frames, and **anchors on the nut**.
  - Finger dots got bigger, numbered to match the chord chart, with a pulsing halo, plus **X / O** markers for muted/open strings.
  - Back buttons added on every screen; chord practice got the same countdown → play → feedback flow as songs.

> TODO (team): add links to sketches/storyboards, paper prototype photos, the Figma file, critique notes, and the final video.

---

## Design principles applied

- **Feedback:** status pill changes from "Line up your guitar" to a green "✓ Locked on"; countdown before playing; progress bar; score card at the end.
- **Natural mapping:** finger dots are drawn directly on the user's own fretboard instead of an abstract diagram, and numbered the same way as the chord chart.
- **Consistency:** the same purple/orange palette, fonts (Irish Grover / Jockey One), cards and button styles everywhere; "Play X"/"Hold X" and the chord chart sit in the same spots on song and chord screens.
- **Visibility & contrast:** large orange dots with a white ring stand out on a dark fretboard; the guide outline is subtle so the dots are the focus.
- **Constraints / error prevention:** songs that aren't ready are shown as locked; the guide only locks after two checks agree, so it doesn't jump to the wrong object.
- **Proximity / layout:** instructions and the chart are grouped at the top, leaving the lower part of the screen clear for the guitar.

---

## Known limitations

- **Scores are placeholders.** The feedback card shows random scores for now; real scoring (checking fingers on the camera and notes with the microphone) is future work.
- Tracking expects a right-handed player facing the front camera, with decent lighting.

---

## Team contributions

| Member | GitHub | Main contributions |
|--------|--------|--------------------|
| Amanda Smarr | `agsmarr` | Home screen, song library, song screen (start card, countdown, progress bar, chord display), theme |
| Patrick Sweet | `pgsweet` | CameraX setup, fretboard + nut detection and tracking, Camera Test screen |
| Kacey Dove | `kjdove` | Chord library and chord practice screens, chord charts, home navigation |
| Ben Kellner | `BMKellner` | Neck guide tracking (`NeckGuide`/`NeckFit`), song/chord camera overlay, feedback card, song data, back buttons, merging branches |

---

## Sources, assets and credits

- **Fonts:** Irish Grover, Jockey One and Paytone One from [Google Fonts](https://fonts.google.com) (open-source font licenses).
- **Libraries:** Jetpack Compose, Material 3, Material Icons Extended, Navigation Compose, and CameraX (Android Jetpack).
- **Chord chart images** (`res/drawable/*_chord.png`): TODO (team): credit where these came from.
- **Fret spacing formula:** standard 12-tone equal temperament fret placement (see the "Fret" article on Wikipedia).
- **AI assistance:** parts of the camera neck-guide tracking, overlay, feedback card and chord-practice flow were developed with help from Anthropic's Claude, then tested and adjusted by the team.
