# Particle Rain

Replaces Minecraft's weather effects with prettier particle effects.

- [Mod description and download](https://modrinth.com/mod/particle-rain)
- [Update notes / changelog](https://https://github.com/PigCart/particle-rain/blob/main/CHANGELOG.md)

## AI generated PRs will be rejected
## TFOT client-side weather overrides

Test build: `4.0.5-tfot.3` (target: Minecraft 1.20.1 Forge).

The mod remains client-only. It uses the rain/thunder intensity sent to Minecraft by
the server for the current client world. With the new Forge-only shared-weather
option, it also carries the current client rain flag and rain/thunder intensity
into the next dimension when Minecraft replaces its client world. Subsequent
weather packets still take priority. It does not change server weather or send
weather packets.

In `config/particlerain/config.json`, the following section is added automatically
to an existing version-8 config without resetting the other options:

```json
"weatherOverrides": {
  "preserveDimensionWeather": true,
  "forceRainBiomes": [],
  "forceSnowBiomes": [],
  "disabledBiomes": [],
  "disabledDimensions": []
}
```

- `preserveDimensionWeather` (Forge 1.20.1, default true for TFOT): preserve the
  last received client weather across dimension changes. Use only when dimensions
  share their weather; turn off for independent world weather. No state persists
  across logins/disconnects. This does not bypass visual or audio exclusions.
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

### In-game validation (Forge 1.20.1)

1. Back up your config and launch the test version. Run `/particlerain debug` to
   get the current dimension ID, biome ID, effective precipitation, and rain level.
2. With shared weather enabled, join a rainy world, teleport to a second
   dimension, and return. Confirm the rain flag/intensity survives both changes,
   then test a clear-weather update from the server and repeat in clear weather.
   With the option off, each dimension uses only its own server weather.
   After-rain fog must not leak between dimensions.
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

If rain is missing despite the shared-weather option, check whether a clear
weather packet was sent after the transition. A client-only mod cannot know
unannounced server weather or distinguish a genuine clear update from an
incorrect server/proxy packet; the server remains authoritative.


### Weather packet diagnostic (Forge 1.20.1)

If actual rain is absent on joining a server or on changing dimensions, run
`/particlerain weatherdebug` while the problem is present. The command dumps a
bounded history of the latest eight world entries and each weather packet type
to `logs/latest.log`. It includes the raw packet values and world weather before
and after handling, plus the current live state. It records only weather packets
and world changes, not all network traffic; no packets are sent or modified by
the diagnostic. There is no per-frame/polling work or continuous log output.

For a reproducible trace, reconnect while rain is already active, switch
dimensions and return, then run the command before changing the server weather.
Optionally change the weather to clear and rain, then dump again.
