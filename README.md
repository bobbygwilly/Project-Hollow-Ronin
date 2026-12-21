# Hollow Ronin — development milestone 0.2
Standalone combat design and tooling for Minecraft 26.1.2 / NeoForge (Java 25).
Not a playable mod release yet. No Minecraft JAR was built.

## Start here
Open simulator/Hollow-Ronin-Lab.html in a browser. It is self-contained and works offline. Choose an attack, scrub time, play at reduced speed, edit timings, range and movement, test a boss versus different player damage profiles, and export CSV. Copy exported attacks.csv over shared/attacks.csv and regenerate the simulator via node tools/build-simulator.cjs.

## Architecture
- shared/attacks.csv is the canonical 20 TPS attack table. Timings are ticks; ranges/travel/lift are in blocks; damage in health points; spin in degrees. Staff modes: remote, hover (unarmed), recall (wielded body-origin attack), return (staff-origin recall strike). Staff travel is independent of body movement.
- core/ contains the independent Java boss combat state machine and a runnable test harness. Incoming requests are clamped at the next quarter-health threshold and per-hit cap; phase transitions lock damage for 50 ticks. One active-window hit per target. The adapter must apply actual damage after armor/mod events, persist state, and synchronize visuals.
- simulator/ has a procedural articulated voxel rig (not final geometry or texture) and a separate approximation of combat behavior. It is not Minecraft physics and does not validate mod compatibility.
- mod/ contains the NeoForge integration scaffold. It is deliberately not wired to a registered boss entity yet. The entity adapter, final rendered model and registration must be implemented and tested with real dependencies.

## Development targets
Minecraft 26.1.2, NeoForge, Java 25, optional plan to use GeckoLib 5.x for the client rig. Exact NeoForge and GeckoLib dependency versions should be confirmed against the target instance. No pack-specific dependencies; do not add natural world generation until opted in. Use manual summon for early development.

## Test core (PowerShell)
Run .\test-core.ps1 from this directory. It detects JAVA_HOME if it contains javac, otherwise the installed Oracle JDK 25 location, then PATH. Only uses JDK.

## Next milestone
1. Obtain official MDK and correct NeoForge version; build and launch a blank dev client and dedicated server.
2. Register the boss entity and server tick adapter; wire phase gate into the final damage path and preserve save/reload.
3. Generate GeckoLib model/texture and animations; map attack ticks to server-authoritative effects.
4. Test giant damage, healing, modded armor/flying players, multiplayer, despawn and chunk reload. No claim of compatibility before testing.

Sources: https://www.feed-the-beast.com/modpacks/135-ftb-evolution-2 ; https://github.com/NeoForgeMDKs/MDK-26.1.2-ModDevGradle ; https://wiki.geckolib.com/docs/geckolib5/entities/intro/


The lab also exports root motion samples as JSON (per tick, not GeckoLib-ready limb animation) and has an endgame stress preset. Run node tools/test-simulator.cjs for offline JS smoke tests using a mocked canvas/DOM; this does not replace a visual browser test.

## Living staff design (v0.2)
The lab now supplies an independent staff pose and modes for remote sweeps, upright hover while Ronin attacks unarmed, recall-and-wield, and a damaging recall path. Remote attack hit zones follow staff coordinates rather than boss coordinates. Each preview starts from a standardized hover position; persistent cross-attack weapon state, target-oriented server world transforms, collision mesh, and live entity synchronization are still integration tasks. Camera uses a positive adjustable elevation and coherent projected depth. The motion export includes staff path and attack-local damage origin; the displayed recall grip is adjusted to the procedural hand, not an exported final GeckoLib animation.
