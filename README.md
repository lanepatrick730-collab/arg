# ARG Horror Toolkit (Fabric, Minecraft 26.3)

## Build
1. Go to https://fabricmc.net/develop , pick Minecraft 26.3, name the mod `argmod`, package `com.argmod`, tick "Split client and common sources". Download the template (it gives you a working build.gradle / gradle.properties with the right Loom + loader + Fabric API 0.156.0+26.3; needs JDK 25).
2. Delete the template's example classes, then copy this zip's `src/` over the template's `src/` (overwrite fabric.mod.json if asked).
3. `./gradlew build` -> jar in build/libs/. Or `./gradlew runClient` to test.

## Commands (singleplayer, cheats on)
/watcher spawn [pose]      spawn 5 blocks in front of you
/watcher poses             list all 16 poses
/watcher pose <pose>       change nearest Watcher's pose      (poseall = every Watcher)
/watcher next              cycle to the next pose
/watcher mode <idle|stalk|chase|frozen>
/watcher goto              teleport nearest Watcher to where you're looking
/watcher here | behind     3 blocks in front of / behind you, facing you
/watcher look              turn it to face you
/watcher remove            delete all Watchers

/arg terrain <flat|hills|crater|spikes|dead|abyss|corrupt|clear> [radius 4-96]
/arg undo                  reverts the last terrain change

/leavelock on|off          client command, default ON
/leavelock message <text>  fixed message (resetmessage = escalating default messages)

## Notes
- Terrain commands rewrite chunks that already exist. For brand-new chunks to generate differently you need a worldgen datapack / custom world preset.
- The leave lock blocks the in-game "Save and Quit" button only. Closing the window or Alt+F4 still works (and should).
- Poses are plain rotations in client/WatcherModel.java setupAnim(); tweak the numbers and re-run runClient.
