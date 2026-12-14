# Cooking Simulator — Java / libGDX port

A complete desktop port of the Scratch game **Cooking Simulator**
(`Cooking Simulator.sb3`), rebuilt with [libGDX](https://libgdx.com/) and runnable
from IntelliJ IDEA.

The original Scratch project was decoded block by block: every backdrop, costume,
sound, variable, broadcast, clone and timer is reproduced here. Scratch clones
and broadcasts are modelled with Java objects and a fixed 30 Hz state machine, so
movement, baking times and the ending speech match the original.

## Download

A ready-to-run jar is attached to the
[latest release](https://github.com/ollygold-hfs/cooking-simulator-java/releases/latest).
It bundles the game, all artwork/music and the LWJGL natives, so no Gradle or
library downloads are needed — only Java 17 or newer:

```bat
java -jar cooking-simulator-1.0.0.jar
```

To build it yourself:

```bat
gradlew.bat fatJar
```

## Requirements

- **JDK 17 or newer** (JDK 21 tested)
- **IntelliJ IDEA** (Community or Ultimate)
- No Gradle installation needed — the Gradle wrapper is included.

## Run it in IntelliJ IDEA

1. `File ▸ Open…` and select the `CookingSimulatorJava` folder.
2. IntelliJ detects the Gradle build and downloads libGDX automatically.
   Wait for the Gradle sync to finish.
3. Open `src/main/java/com/cookingsim/Lwjgl3Launcher.java`.
4. Click the green ▶ arrow next to `main` and choose **Run 'Lwjgl3Launcher'**.

The window opens at 960×720 (a 2× scale of the 480×360 Scratch stage).

### Alternative: run from a terminal

```bat
gradlew.bat run
```

## Controls

| Key | Action |
| --- | --- |
| `W` `A` `S` `D` (or arrows) | Move Ben |
| Mouse click | Press “Enter The Simulation” on the title screen |
| `R` | Restart from the title screen |
| `Esc` | Quit |

## How to play

1. Click **Enter The Simulation**.
2. Walk into the green **Continue →** box.
3. Walk over the bread loaf to pick it up.
4. Carry it into the oven (the bread follows you).
5. When it is baked, **one** piece of toast appears near the oven — grab it
   before the ants reach it. If they get there first, they eat it and you have
   to bake another.
6. Walk to **D-Money Dance** and deliver it. Repeat the bake until you have
   delivered exactly **5** toasted breads.
7. Enjoy the ending: once the fifth bread is handed over, the music slows and
   drops in pitch while D-Money gives his speech.

## Project layout

```
CookingSimulatorJava/
├── build.gradle                     libGDX 1.14.2, LWJGL3 backend
├── settings.gradle
├── gradlew / gradlew.bat            Gradle wrapper 8.14.3
├── src/main/java/com/cookingsim/
│   ├── Lwjgl3Launcher.java          desktop entry point
│   ├── CookingSim.java              ApplicationListener
│   ├── GameScreen.java              viewport, input, fixed-step loop
│   ├── Assets.java                  textures, costumes, music and sounds
│   ├── World.java                   scenes, variables, collisions, game flow
│   ├── Player.java                  Ben (WASD physics, 0.8 damping)
│   ├── Oven.java                    5.0 bake timer
│   ├── CarriedBread.java            loaf that follows Ben into the oven
│   ├── Toast.java                   toast pickup and delivery
│   ├── Ant.java                     ants that eat unattended toast
│   ├── DMoney.java                  customer speech / ending sequence
│   ├── Entity.java, SpriteEntity.java
│   ├── SpeechBubble.java            Scratch-style say bubbles
│   ├── BubbleRenderer.java
│   └── gfx/Costume.java             Scratch costume metrics and drawing
└── src/main/resources/
    ├── images/                      original Scratch artwork (SVG pre-rendered to PNG)
    └── audio/                       original Scratch WAV music and sound effects
```

Scratch SVG costumes were pre-rendered at 3× with jsvg so the game only loads
PNGs at runtime. All sprite positions, sizes and rotation centres are taken from
the original `project.json`.

## Adjustments requested for this port

- The oven drops **one** toast per bake instead of a burst, so D-Money's order
  of **exactly 5** requires five separate bakes.
- **Ants** swarm every fresh toast. If Ben does not touch the toast in time,
  they eat it and another bake is required. Ants give up as soon as the toast
  is picked up.
- The original **ending pitch effect** is reproduced: when the fifth bread is
  delivered, the still-playing music lowers by 2 pitch units every 1/30 s
  (Scratch's `2^(pitch/120)` playback rate), bottoming out three octaves down
  during D-Money's speech, then resetting on the Boardwalk screen.
- The galaxy music keeps playing through the kitchen and only stops on the
  Boardwalk ending screen, matching the original's continuous soundtrack.
- The oven ding plays once per bake instead of overlapping on every clone.
- No extra on-screen text was added; all visible wording comes from the original
  Scratch artwork and speech bubbles.
- Small quality-of-life additions: `R` to restart, `Esc` to quit, arrow keys as
  an alternative to WASD, and speech bubbles are kept inside the window.

## Development switches

These are optional `-D` flags used while porting and testing; normal play needs
none of them:

```bat
gradlew.bat run -Dcookingsim.scene=kitchen
gradlew.bat run -Dcookingsim.autoplay=true
gradlew.bat run "-Dcookingsim.shots=C:\temp\shots" -Dcookingsim.exitAfterMs=10000
```

Possible scenes: `hay`, `galaxy`, `portal`, `kitchen`, `carry`, `toasts`,
`celebrate`, `money`, `boardwalk`.

## Credits

- Original game and artwork: **Ziggy**
- Scratch-to-Java/libGDX port built with **DeepSeek** (AI coding assistant in
  OpenCode)

## License

Released under the [MIT License](LICENSE).
