ARG Horror Toolkit - prepared Fabric project
Target: Minecraft Java 26.3 / Fabric / Java 25

BUILDING ON WINDOWS
1. Install JDK 25.
2. Install Gradle 9.7.1 or newer and make sure `gradle --version` works in Command Prompt.
3. Double-click BUILD-WINDOWS.bat.
4. When it succeeds, copy build\libs\arg-horror-mod-1.0.0.jar into .minecraft\mods.
5. Make sure Fabric Loader and Fabric API for Minecraft 26.3 are installed.

The supplied source ZIP did not include Gradle build files. This package adds those files and a Windows build helper. The source has not been compiled or tested in this environment; the available Java runtime here is Java 21 and Gradle is not installed, while Minecraft 26.3 requires Java 25 for this build.

Commands and features are documented in README.md.
