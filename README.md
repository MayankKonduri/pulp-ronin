# Pulp Ronin

**A fruit-slicing arcade game where the code draws every picture and makes every sound.**

Swipe your blade through flying fruit, chain combos, and don't hit the bombs. The game is written in Java and has no image or sound files: it creates the fruit, the juice, the music and the sound effects itself when it starts.

![Title screen of Pulp Ronin: a watermelon being sliced to start the game, an orange for Zen mode and a bomb to quit, on a wooden board](docs/screenshots/title-screen.png)

| Gameplay | Every fruit, whole and sliced |
|---|---|
| ![Slicing a watermelon and a coconut while a bomb flies past](docs/screenshots/gameplay.png) | ![All the fruits, whole and cut in half](docs/screenshots/fruit-gallery.png) |
| **A bomb about to go off** | **Results** |
| ![A bomb exploding in rays of light](docs/screenshots/bomb.png) | ![The results screen with the final score](docs/screenshots/game-over.png) |

## Play it

Copy one line, paste it, and press Enter. It downloads the game (about 33 MB) and starts it. You don't need to install Java.

**Windows 10 or 11:** open **PowerShell** from the Start menu and paste:

```powershell
curl.exe -fL -o "$env:TEMP\pulp-ronin.zip" "https://github.com/MayankKonduri/pulp-ronin/releases/download/v1.0.0/Pulp-Ronin-1.0.0-Windows-x64.zip"; New-Item -ItemType Directory -Force "$env:LOCALAPPDATA\Programs" | Out-Null; Remove-Item -Recurse -Force "$env:LOCALAPPDATA\Programs\Pulp Ronin" -ErrorAction SilentlyContinue; tar -xf "$env:TEMP\pulp-ronin.zip" -C "$env:LOCALAPPDATA\Programs"; $s = (New-Object -ComObject WScript.Shell).CreateShortcut("$env:APPDATA\Microsoft\Windows\Start Menu\Programs\Pulp Ronin.lnk"); $s.TargetPath = "$env:LOCALAPPDATA\Programs\Pulp Ronin\Pulp Ronin.exe"; $s.Save(); & "$env:LOCALAPPDATA\Programs\Pulp Ronin\Pulp Ronin.exe"
```

**Mac:** open **Terminal** and paste:

```bash
curl -fL -o /tmp/pulp-ronin.zip "https://github.com/MayankKonduri/pulp-ronin/releases/download/v1.0.0/Pulp-Ronin-1.0.0-macOS-$([ "$(uname -m)" = arm64 ] && echo AppleSilicon || echo Intel).zip" && ditto -x -k /tmp/pulp-ronin.zip ~/Applications && open ~/Applications/"Pulp Ronin.app"
```

To play again later, search for **Pulp Ronin** in the Start menu (Windows) or Spotlight (Mac). If a Mac asks about the microphone, click **Don't Allow**. The game never records anything.

<details>
<summary><b>Prefer to download by clicking instead?</b></summary>

Go to the **[latest release](https://github.com/MayankKonduri/pulp-ronin/releases/latest)**
and download the zip for your computer under **Assets**:

| Computer | File |
|---|---|
| Windows | `Pulp-Ronin-1.0.0-Windows-x64.zip` |
| Mac with Apple Silicon (M1, M2, M3, M4…; Apple menu → **About This Mac** shows "Chip: Apple") | `Pulp-Ronin-1.0.0-macOS-AppleSilicon.zip` |
| Mac with an Intel processor | `Pulp-Ronin-1.0.0-macOS-Intel.zip` |

* **Windows:** right-click the zip → **Extract All**, open the **Pulp Ronin** folder, double-click
  **Pulp Ronin.exe**. If you see "Windows protected your PC", click **More info** → **Run anyway**.
* **Mac:** double-click the zip, then drag **Pulp Ronin** into **Applications** and open it. Because the app is not
  from the App Store, macOS blocks the first launch: click **Done**, open **System Settings → Privacy & Security**,
  scroll down, click **Open Anyway** next to "Pulp Ronin", and confirm. After that it opens normally.

These warnings only appear for files downloaded through a web browser. The one-line commands above avoid them.

</details>

## How to play

**Click and drag** to slice. Cut 3 or more fruit in one swipe for a combo bonus.

- **Classic:** you have three lives. Each fruit you miss costs one, and slicing a bomb ends the game.
- **Zen:** 90 seconds with no bombs and no lives.

Watch for glowing fruit:

| Fruit | Effect |
|---|---|
| **Frost Plum** (icy blue) | Time slows to half speed for 6 seconds; frost creeps in from the screen edges. |
| **Golden Apple** | Double points for 8 seconds. |
| **Dragon Fruit** | Frenzy: a flurry of fruit pours in from both sides for 5.5 seconds (these never cost lives). |

Press `Esc` to pause, `M` to turn the sound on or off, and `F11` for full screen (`Ctrl` + `Cmd` + `F` on a Mac).

## Run it from the code

You need [Java 17 or newer](https://adoptium.net/). The first run takes a minute or two to download what it needs.

**Windows** (PowerShell):

```powershell
git clone https://github.com/MayankKonduri/pulp-ronin.git; cd pulp-ronin; .\mvnw.cmd javafx:run
```

**Mac or Linux** (Terminal):

```bash
git clone https://github.com/MayankKonduri/pulp-ronin.git && cd pulp-ronin && ./mvnw javafx:run
```

<details>
<summary><b>No git, or no Java yet?</b></summary>

* **No Java (or older than 17):** install the free **Eclipse Temurin JDK** from [adoptium.net](https://adoptium.net/).
  On Windows keep the installer's **"Add to PATH"** option selected. Then open a *new* terminal window.
* **No git:** on this GitHub page click the green **Code** button → **Download ZIP**, and unzip it. Open a terminal in
  the unzipped folder (the one containing `pom.xml`):
  * **Windows:** open the folder in File Explorer, click the address bar, type `powershell`, press Enter.
  * **Mac:** in Terminal type `cd ` (with a space), drag the folder onto the Terminal window, press Enter.

  Then run `sh mvnw javafx:run` (Mac/Linux) or `.\mvnw.cmd javafx:run` (Windows).
* **`'mvnw.cmd' is not recognized`:** in PowerShell the leading `.\` is required, and you must be inside the folder
  that contains `pom.xml`.
* Already have Maven installed? `mvn javafx:run` works too.

</details>

Want the technical details? See [How it works](docs/HOW_IT_WORKS.md): how the fruit is drawn and sliced, how the sound is made, all the controls, how to build the app, and troubleshooting.
