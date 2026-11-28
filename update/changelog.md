## 0.6.16.11
1. Add `/cec reload` to apply config changes without restarting, including bundled rules for optional mods. Rejected edits leave the active config and the file unchanged.
2. Support namespace wildcards in block rules.
3. Restore Forge contraption checks and cleanup, and fix Fabric contraption and minecart hooks.
4. Fix Fabric build dependencies and prefer Nexus when building.
5. Add Forge 1.18.2 support for Create 0.5.1h.

## 0.6.16.10
1. Fix runtime contraption size checks to use moved block coordinate spans instead of entity bounding boxes.
2. Add cluster diagnostics that report both internal block spans and entity bounding-box spans.
3. Slow block breaking for over-limit rope pulley contraptions.
4. Stop Mechanical Bearings from rotating over-limit contraptions.
5. Cache cluster limit results for hot-path pulley and bearing checks to avoid repeated full scans.

## 0.6.16.9
1. Improve mixin compatibility by replacing remaining `@Overwrite` hooks with cancellable injects where practical.
2. Prefix mixin handler names.

## 0.6.16.8
1. Add OPAC compatibility support.
2. Add Fabric 1.19.2 and Fabric 1.20.1 release targets with required dependency metadata.
3. Exclude Create train carriages from cluster length checks so long trains can keep moving.
4. Keep global cluster block notifications disabled by default while preserving nearby hints and overlays.
5. Improve release packaging and publishing reliability with reusable changelogs, remote checks, and resumable upload records.

## 0.3.8.3
1. New command for fix Create BlockEntity can't blockify (Not support train because this bug won't happen in train only in other moving structures like bearing). (type /cec for more)
2. Try to fix a Create entity problem.
3. Add spatial cluster validation for nearby contraptions to stop multi-entity bypasses of special block count limits.
4. Add a dedicated max speed cap for `MechanicalBearingBlockEntity` without increasing Create's original speed limit.
5. Added cluster warning sync with nearby actionbar hints, global chat broadcast, and a persistent crosshair overlay.

## 0.2.8.2
1. Add unmovable items to avoid duplicating item in an old Create version.

## 0.2.8.1
1. Add unmovable items to the default config to avoid duplicate item bugs in an old Create version.

## 0.2.8
1. Fix code bugs to decrease calculate cost.
2. Fix the debug problem.

## 0.2.7
1. Add a new ignored chance for player. The first broken will be ignored.
2. Rewrite Assembly feedback, now this feedback is clearer!

## 0.2.6
1. Fix the method to compat with Create:Big Cannon.
2. Fix match method to avoid minecraft:stone set to unmovable while minecraft: stone_slab and so on will be unmovable too.

## 0.2.5
1. Fix unmoved problem.

## 0.2.4
1. Change the main logic from overwriting to Inject to enhance compatible.
2. Add capability to 0.5.1j.

## 0.2.3-hotfix
1. Fix the crush problem when using Mohist server.

## 0.2.2
1. Change the main logic from overwriting to Inject to enhance compatible.

## 0.2.1
1. Fix item checker.
2. Added crash compatibility for some add-on mods.

## 0.2-beta
1. Add some missing parameters in the mod
2. Clean up the code structure
3. Added comments to config

## 0.1-alpha
1. publish demo mod.
