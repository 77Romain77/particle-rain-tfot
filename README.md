# Particle Rain

Replaces Minecraft's weather effects with prettier particle effects.

- [Mod description and download](https://modrinth.com/mod/particle-rain)
- [Update notes / changelog](https://https://github.com/PigCart/particle-rain/blob/main/CHANGELOG.md)

## AI generated PRs will be rejected
## TFOT client-side weather overrides

Test build: `4.0.5-tfot.6` (target: Minecraft 1.20.1 Forge).

The mod remains client-only. It uses the rain/thunder intensity sent to Minecraft by
the server for the current client world. Weather synchronization is the server's
responsibility (on TFOT, [Weather Settings TFOT](https://github.com/77Romain77/weathersettings-tfot)).
Particle Rain does not intercept weather packets, copy weather between worlds, change
server weather, or send weather packets. It resets its own particle counters, caches
and sound state when the client world is replaced.

In `config/particlerain/config.json`, the following section is added automatically
to an existing version-8 config without resetting the other options:

```json
"weatherOverrides": {
  "forceRainBiomes": [],
  "forceSnowBiomes": [],
  "disabledBiomes": [],
  "disabledDimensions": []
}
```

The obsolete `preserveDimensionWeather` option from earlier TFOT builds is
removed automatically on config load; all existing weather override lists and
other version-8 settings are retained.

- `forceRainBiomes`: use rain precipitation in these biomes when the world is rainy.
- `forceSnowBiomes`: use snow precipitation in these biomes when the world is rainy.
- `disabledBiomes`: no Particle Rain effects at matching biome positions, including
  fog, wind/dust, rain, snow, streaks and registered particles. Weather audio is
  also muted whenever the camera is inside a disabled biome.
- `disabledDimensions`: turn off Particle Rain's weather particles and weather audio
  throughout the listed dimensions.

Biome lists accept IDs (e.g. `minecraft:desert`) or tags (e.g.
`#minecraft:is_overworld`). Dimension lists take dimension IDs, not biome IDs or
dimension type IDs. All lists default to empty. Exclusions win over all forced
precipitation, and forced rain wins if the same biome matches both rain and snow.
Individual particle settings (enabled, block lists, biome lists and density) are
still respected. Weather in an enabled neighbouring biome can be visible across
the border; effects cannot enter the excluded biome.

Edit the file while Minecraft is closed, or use the Weather Overrides menu in the
mod's existing configuration screen (`/particlerain`). All rules are local to
the client. On 1.20.1 the optional vanilla precipitation rendering also respects
the rules. Other mods' unrelated particles and sounds are not cleared.

### Indoor precipitation protection

The surface cache is calculated from the actual loaded client chunk sections,
rather than scanning down from the server's motion-blocking heightmap. Empty
sections and air are skipped; thin collidable custom blocks, fluids and full
visual occluders block precipitation even when the heightmap omits them.
Ignored blocks are still respected. All spawn paths use the same cached surface
including rain splashes on exposed blocks. The debug output includes both
vanilla heightmaps, the calculated surface and the player's Y coordinate.

Falling rain and snow no longer persist under the cached surface of their
current column. Moving particles reuse the existing height cache, refreshing
their column height only when moving to a new X/Z block or when the cache is
invalidated. Custom falling precipitation also checks the actual traveled
segment with its existing collision ray to avoid tunneling through thin blocks.
This is automatic, does not scan roofs on every render frame, and does not
change the simulation of dust, fog or surface splashes, or the weather ignore
list. Blocks with no collision or occlusion, or explicitly ignored by
configuration, can still let precipitation through.

### In-game validation (Forge 1.20.1)

1. Back up your config and launch the test version. Run `/particlerain debug` to
   get the current dimension ID, biome ID, effective precipitation, and rain level.
2. Join a rainy world, teleport to a synchronized dimension, then to a clear
   dimension and back. Confirm particles follow the server's weather without
   carrying rain or after-rain fog between worlds. Test a clear-weather update
   from the server as well.
3. Put a dry biome ID in `forceRainBiomes`. Check rainy and clear weather there,
   checking rain, splashes, rain sound, and the absence of dust-storm effects.
4. Repeat with `forceSnowBiomes` and check for snow and snow sound.
5. Put your custom biome in `disabledBiomes` and walk across its boundary. Mod
   particles must not spawn in or enter it, and weather sounds must stop when the
   camera enters it. Verify the effects return when the camera leaves.
6. Test `disabledDimensions`, including a dimension with rain enabled on the
   server, and a switch back to a rainy enabled dimension.
7. Test a conflicting force/disable rule; exclusion must take precedence.
8. Disconnect and reconnect to the same dimension ID; no previous-world cache or
   after-weather effect should persist.
9. During rain and snow, test normal roofs, slabs, a tall dome, open roof gaps,
   and a view of outdoor precipitation from inside; verify that weather is
   visible outside but no falling particles persist under covered columns.

If rain is missing, use `/particlerain debug` to inspect the actual client rain
level and effective precipitation. For TFOT's server-side synchronization, use
`/tfotweather status`. A client-only mod cannot know unannounced server weather;
the server remains authoritative.
