# Pulp Ronin — *The Way of the Juicy Blade*

A 2D fruit-slicing arcade game written entirely in **Java** with **JavaFX**. There are no image or sound files:
every fruit, the wooden cutting board, the juice, the paper-lantern lives, the music and the sound effects are
**generated procedurally in code** when the game starts.

![Gameplay](docs/screenshots/gameplay.png)

| Title screen | Every fruit, whole and sliced |
|---|---|
| ![Title](docs/screenshots/title-screen.png) | ![Fruit gallery](docs/screenshots/fruit-gallery.png) |
| **A bomb about to go off** | **Results** |
| ![Bomb](docs/screenshots/bomb.png) | ![Game over](docs/screenshots/game-over.png) |

---

## Build and run

### 1. Install a JDK (17 or newer)

You only need a Java Development Kit. You do **not** need to install Maven or JavaFX: the included
Maven Wrapper downloads Maven, and Maven downloads the right JavaFX build for your operating system.

Check your Java version:

```bash
java -version
```

It must report version 17 or higher. If it doesn't, install a JDK (for example
[Eclipse Temurin](https://adoptium.net/)) and make sure `JAVA_HOME` points to it, or that `java` is on your `PATH`.

### 2. Get the code

```bash
git clone https://github.com/MayankKonduri/ECE_422C_Recitation.git
```

```bash
cd ECE_422C_Recitation
```

### 3. Run the game

**Windows (Command Prompt or PowerShell):**

```bash
mvnw.cmd javafx:run
```

**macOS / Linux:**

```bash
./mvnw javafx:run
```

The first run takes a minute while Maven and JavaFX are downloaded into `~/.m2`. Later runs start in a few
seconds. If you already have Maven installed you can use `mvn javafx:run` instead.

> On macOS/Linux, if you see `permission denied`, make the wrapper executable once with `chmod +x mvnw`.

### Optional: build a standalone jar

```bash
mvnw.cmd package
```

(or `./mvnw package` on macOS/Linux) produces `target/pulp-ronin-all.jar`, which bundles JavaFX for the operating
system you built it on. Run it with:

```bash
java -jar target/pulp-ronin-all.jar
```

JavaFX prints a harmless `Unsupported JavaFX configuration` warning when started from a single jar; you can
ignore it.

---

## How to play

Fruit is tossed up from the bottom of the board. **Click and drag** to swing your blade through it.

| Control | Action |
|---|---|
| Click + drag | Slice |
| `Esc` / `P` / `Space` | Pause / resume (from the title screen, `Esc` quits) |
| `Enter` / `Space` | Start Classic from the title screen, retry on the results screen |
| `Q` (while paused) | Quit to the title screen |
| `1` / `2` | Start Classic / Zen from the title screen |
| `M` | Sound on/off (remembered between sessions) |
| `F11` | Full screen |
| `F2` | Save a screenshot to `~/Pictures/Pulp Ronin` |
| `F3` | Show frames per second |

Menus are sliced too: cut the watermelon to play **Classic**, the orange for **Zen**, or the bomb to quit.

### Rules

* **Classic** – You have three lives, shown as glowing paper lanterns. Every fruit that falls off the board unsliced
  burns one out. Slicing a **bomb** ends the game immediately. The game gets harder every 30 seconds
  ("STAGE 2, 3, ..."): waves get bigger, gaps get shorter, fruit flies faster and more bombs are mixed in.
* **Zen** – Ninety relaxing seconds with no bombs and no lives. Slice as much as you can.

### Scoring

* +1 for every fruit.
* **Combo:** slice 3 or more fruit in a single stroke for a bonus equal to the number of fruit
  ("4 FRUIT COMBO +4"). Reaching 4 in one stroke triggers **slow motion**.
* Your best score for each mode is saved in `~/.pulp-ronin/scores.properties`.

### Power-up fruit (rare, with a glowing halo)

| Fruit | Effect |
|---|---|
| **Frost Plum** (icy blue) | Time slows to half speed for 6 seconds; frost creeps in from the screen edges. |
| **Golden Apple** | Double points for 8 seconds. |
| **Dragon Fruit** | Frenzy: a flurry of fruit pours in from both sides for 5.5 seconds (these never cost lives). |

---

## Features

* **13 procedurally painted fruits**: watermelon, orange, lemon, lime, apple, kiwi, peach, plum, pomegranate,
  coconut, and the three power-ups. Each has its own skin texture (watermelon stripes, dimpled citrus peel,
  apple streaks and freckles, kiwi fuzz, velvety peach blush, plum bloom, leathery pomegranate, hairy coconut
  husk) and a detailed cut face (flesh, rind, pith, segments, seeds, pits, arils).
* **Real slicing geometry**: fruit splits along the exact angle of your swipe. Each half is resampled from the
  whole fruit, then tumbles in 3D, so you see the juicy face, then its edge, then the rounded back.
* **Live lighting**: soft drop shadows, a shadowed side and glossy specular highlights stay locked to the lantern
  light while the fruit spins.
* **Juice physics**: droplets with gravity and drag, expanding mist, drips from cut halves, and splatter stains
  that soak into the board and slowly fade.
* **Glowing tapered blade trail** built from a smoothed spline.
* **Bomb drama**: time nearly freezes, light rays burst out, then a white flash, shockwave, smoke, sparks,
  screen shake and a scorch mark. The blast flings everything else across the board.
* **Slow motion** on big combos, with a cinematic vignette.
* **Synthesised audio**: blade swooshes, wet splats, fuse crackle, explosion, taiko drums, a temple gong,
  koto plucks (Karplus-Strong string synthesis) for the title-screen music, and a reverb to tie it together.
* Animated title screen, score and combo popups, results screen with a rolling score count and a
  "NEW BEST!" stamp, pause screen, resizable window and full screen with HiDPI support.

---

## How it works

### Project layout

```
src/main/java/pulpronin/
├── PulpRoninApp.java     JavaFX entry point: window, loading screen, game loop, input
├── Launcher.java         Plain main() used by the runnable jar
├── core/                 Rules and simulation
│   ├── Game.java         State machine (menu, playing, results), scoring, combos, power-ups, lives
│   ├── World.java        Everything that flies: physics, blade collision, slicing, explosions, rendering
│   ├── Spawner.java      Wave patterns and the difficulty curve; solves launch velocities
│   ├── FramePacer.java   Smooths frame timing so motion stays fluid at 60 FPS
│   ├── Assets.java       Generates all art and sound in the background at start-up
│   ├── ScoreKeeper.java, HighScores.java, GameMode.java
├── entity/               Fruit, FruitHalf (3D tumbling halves), Bomb, Body, PowerUp
├── art/                  Procedural art
│   ├── FruitKind.java    Catalogue of fruits (size, juice colour, gloss, painter)
│   ├── FruitArtist.java  Base class for fruit painters (pixel pass + vector pass)
│   ├── WatermelonArtist, CitrusArtist, AppleArtist, KiwiArtist, StoneFruitArtist,
│   │   PomegranateArtist, CoconutArtist, DragonFruitArtist
│   ├── FruitSprites.java Pre-rendered sprites per fruit + on-demand sliced-half sprites
│   ├── WoodBoard.java    The cutting-board background
│   ├── SplatArt.java     Juice-splatter stain shapes
│   ├── BombArt.java, MiscArt.java (petals, smoke, frost, lanterns, window icon)
├── fx/                   Effects: ParticleSystem, StainLayer, Blade, Camera (shake/flash), TimeWarp, Popups
├── gfx/                  Rendering helpers: View (scaling + transforms), Shading, Noise, Pixmap, Argb,
│                         Fonts, TextFx, PngWriter
├── audio/                AudioEngine (real-time mixer + reverb), Synth (DSP), SoundBank, GameAudio
├── ui/                   Hud, MenuScreen, GameOverScreen, TitleArt, SliceRing (sliceable menu buttons)
└── dev/                  Developer tools: Autopilot, CaptureMode, Benchmark
```

### Procedural textures

Every texture is computed pixel by pixel from noise functions (`gfx/Noise.java`): Perlin noise and fractal
Brownian motion for natural variation, ridged noise for frost and wrinkles, and cellular (Worley) noise for
citrus pores, pomegranate arils and the bomb's glowing cracks. Pixel work runs on all CPU cores, then stems,
leaves, crowns and seeds are drawn with vector paths on a JavaFX `Canvas` and snapshotted into images. Sprites are
rendered at 2x resolution so they stay sharp on HiDPI screens.

### Lighting

Sprites contain only lighting that doesn't depend on rotation (edges darken as the surface turns away). The
directional part is painted live every frame: a radial gradient in each object's local frame darkens the side
facing away from the light, and a screen-aligned glossy highlight sits toward the light. Because of this split,
highlights stay put while a fruit spins underneath them.

### Slicing

Mouse events are turned into blade segments (`fx/Blade.java`), and every segment is tested against every fruit,
so even a very fast swipe that crosses a fruit between two frames still cuts it. When a cut lands,
`FruitHalf.split` resamples the fruit sprite into each half's own frame (cut line horizontal, everything above it
discarded). While flying, a half also tips over around its cut line. The projection of a tipped hemisphere is
computed analytically: a half-ellipse of skin, plus the cut face as an ellipse whose height is
`depth × sin(tilt)`, or the rounded back bulging past the cut when the face points away.

### Smooth 60 FPS

All drawing goes into one `Canvas`, using pre-rendered images and GPU-friendly gradients, with no per-frame
effects or clipping. Particles are pooled. On Windows, JavaFX fires frames every 16 ms (62.5 Hz) against a 60 Hz
display, which makes raw frame timestamps jump between 16 and 32 ms. `FramePacer` advances the simulation by the
average frame time instead, so motion stays smooth without drifting from real time.

### Sound

`audio/AudioEngine.java` runs its own thread that mixes any number of voices (with pitch, pan and reverb send)
into 16-bit stereo and streams it through `javax.sound.sampled`. Every effect in `SoundBank.java` is synthesised
from scratch: filtered noise with sweeping state-variable filters (swooshes, splats, explosions), pitch-dropping
sine waves (taiko, thuds), inharmonic partials (chimes, gong) and Karplus-Strong plucked strings (koto). If no audio
device is available the game simply runs silently.

---

## Developer options

These launch modes are handy for checking visuals and performance without playing:

```bash
mvnw.cmd javafx:run "-Djavafx.args=--capture shots"
```

An autopilot plays a scripted session and saves screenshots (plus a sprite sheet of every fruit) into `shots/`.

```bash
mvnw.cmd javafx:run "-Djavafx.args=--benchmark"
```

The autopilot plays Classic for 25 seconds and prints frame-rate and CPU-time statistics.

On macOS/Linux use `./mvnw javafx:run -Djavafx.args="--benchmark"`. Developer runs keep their scores in a temporary file, so they never touch your real high scores.

---

## Troubleshooting

* **`JAVA_HOME is not defined correctly`** – Set `JAVA_HOME` to your JDK folder (the one containing `bin/java`).
* **`release version 17 not supported` / `invalid target release`** – Your JDK is older than 17; install a newer
  one.
* **No sound** – Press `M` in case sound was muted. Without an audio output device the game runs silently.
* **Linux** – JavaFX needs the usual desktop libraries (GTK 3). On a minimal system install `libgtk-3-0`.

---

*All game code is Java. `mvnw` / `mvnw.cmd` are the standard Maven Wrapper launch scripts generated by Maven, and
`pom.xml` is the Maven build file.*
