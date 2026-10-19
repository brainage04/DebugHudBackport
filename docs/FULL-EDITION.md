# Full edition

The layout is ported from the 26.4 Snapshot 2 client:
  - Information is split into titled boxes ("Position", "Performance Impactors", "Memory", "System Specs", ...), each with a coloured accent stripe on the screen edge.
  - Facts are drawn as `Name: value`, with the colons aligned and values in white.
  - Boxes fill two columns and stay in the column they were in on the previous frame, so they do not jump sides as their heights change.
  - The fps and version lines sit at the top of the left and right columns.

As in 26.4, you pick what is shown per entry:
  - `F3 + F6` opens the Debug Options screen, where each entry can be set to `Always`, `In Overlay` (only while F3 is open) or `Off`. Entries are listed in two sections, Debug Screen Text and Debug Renderers.
  - The `Default profile` and `Performance profile` buttons restore 26.4's built-in presets. The Performance profile keeps the fps line visible with F3 closed.
  - The `GUI Scale` button sets 26.4's separate GUI scale for the debug overlay (text, charts and pie): `Auto` (the default, half the largest scale that fits the window), a fixed scale, or `Unchanged`. It only ever makes the overlay smaller than the rest of the GUI, and is saved as `debugGuiScale` in `options.txt`, as in 26.4. As on 26.4's buttons, a caption wider than the button (German `GUI-Größe: Automatisch`) is clipped to it and slides back and forth instead of overflowing.
  - The screen's texts (title, warning, section headings, `Always`, `In Overlay`, the profile buttons, the search hint, the GUI Scale tooltip and the `F3 + Q` help line) use 26.4's own translations in every language that both 1.16.1 and 26.4 have (121 besides English), so a translated game shows them translated. The entry ids and the overlay's own text stay English, as 26.4's do.
  - The choice of entries is saved to `config/debughudbackport.json` in 26.4's `debug-profile.json` format.
  - Entries that 26.4 hides when debug info is reduced are hidden here too, and shown in italics in the options screen.

Where and when the overlay is drawn, as in 26.4:
  - It is drawn once per frame over everything else: after the HUD, any open screen (the pause screen included) and the toasts, not under them as 1.16.1's F3 screen is. It is crisp text on top of the pause screen's darkening.
  - It needs no world. `Always` entries show on the title screen, in the world selection and server list, and while a world loads, with entries that have nothing to show without a world (position, biome, looking at, ...) left out. `In Overlay` entries follow 1.16.1's F3 flag, so they show over any screen while F3 is open. As in 26.4, `F3` itself works over a screen too (1.16.1 only lets it be pressed with no screen open); 1.16.1 still turns it off when the title screen opens. Nothing is drawn before the game's first resource load has finished.
  - F1 hides it together with the HUD, but not while a screen is open.
  - The Debug Options screen (`F3 + F6`) draws the overlay itself, under its own background, instead of over the screen.
  - As in 26.4, the fps/tps charts, chunk map and profiler pie are part of the overlay and only show while at least one entry is shown.

Debug keys:
  - `F3 + 1` toggles the profiler pie chart and `F3 + 2` toggles the fps (and tps) charts, as in 26.4. Vanilla 1.16.1's `Shift + F3` and `Alt + F3` still work.
  - `F3 + B` and `F3 + G` switch the `entity_hitboxes` and `chunk_borders` renderers, as in 26.4: with F3 open between `In Overlay` and `Off`, with it closed between `Always` and `Off`. Unlike 1.16.1's versions, the choice is saved.
  - `F3 + F6` is listed in the `F3 + Q` help.
  - Over a screen, `F3` combinations work as in 26.4 instead of 1.16.1's "debug keys only with no screen open". A key the open screen uses (typing in a text field, `Esc`, `Tab`) goes to the screen first, and what it leaves goes on to the debug keys:
    - `F3 + F6` closes the Debug Options screen when it is the open screen, and otherwise opens it in place of the open screen: the pause screen, the inventory and other container screens, the title screen. Screens that 26.4 does not let another screen replace (the death screen, loading and connecting screens, confirmation and error screens) ignore it. It never reaches a mod that binds plain `F6` (Atum's reset), as before.
    - `F3 + B`, `F3 + G`, `F3 + A`, `F3 + D`, `F3 + H`, `F3 + I`, `F3 + C`, `F3 + N`, `F3 + P`, `F3 + T`, `F3 + 1` and `F3 + 2` run as in game, and `F3 + B`, `F3 + G` and the other entry changes refresh the Debug Options screen's list. Without a world (title screen) the ones that need a player do nothing, except `F3 + N`, which says that switching game mode is not allowed, as in 26.4.
    - Not extended: `F3 + F4` (the game mode switcher opens only with no screen, as in 26.4), `F3 + Esc`, and `F3 + F` and `F3 + Q`, which 26.4 does not have.
    - As in 26.4, opening a screen releases `F3` as far as the debug keys go: with `F3` held, the `F3 + F6` that opens the Debug Options screen is followed by combinations only after `F3` is pressed again (a second `F6` with `F3` still held does nothing, and does not reach Atum either). As in 26.4, the letter of a combination still reaches the open screen, so `F3 + B` in the search box also types `b`.
    - Plain `F3` toggles the overlay over a screen when released, as in 26.4, unless it was just used in a combination or the screen uses the key itself. Holding `Shift` or `Alt` as it is released still shows the profiler or fps charts, as 1.16.1's `Shift + F3` and `Alt + F3` do.
  - The profiler pie is 26.4's: drawn with the debug screen at the debug overlay's scale, with dotted node paths wrapped over several lines, and moved up above the fps/tps charts when both are shown. As in 26.4, digit keys only walk the pie's tree while F3 is not held, so `F3 + 1` and `F3 + 2` no longer also open slice 1 or 2.
  - The fps and tps charts are 26.4's (`30 fps`/`60 fps` and frame limit lines, `min`/`avg`/`max` in whole milliseconds, colour by frame time). 1.16.1 records only how long each server tick ran, not 26.4's split into tick, scheduled tasks, other work and idle time, so the tps chart shows each 50 ms tick slot with the tick's own time stacked on it and no task or other segments.

All 15 of 26.4's debug renderers are ported, drawn the way 26.4 draws them (lines a fixed number of pixels wide and faded into the fog like the terrain, translucent fills, camera-facing labels):
  - `3d_crosshair` (in the default profile, so it shows with F3 open, as in 1.16.1; drawn after the hand with the hand's projection and no fog, as in 26.4, so Speed and sprint field of view changes do not resize it and lava does not hide it), `chunk_borders`, `entity_hitboxes`, `visualize_water_levels`, `visualize_collision_boxes`, `visualize_block_light_levels`, `visualize_sky_light_levels`, `visualize_sky_light_sections` and `visualize_chunks_on_server` (with 26.4's chunk status map in the middle of the screen, F3 open or not) work as in 26.4.
  - `visualize_heightmap` shows the client's heightmaps. 1.16.1 does not send `MOTION_BLOCKING_NO_LEAVES` to the client, so it is computed from the client's blocks the first time a chunk is drawn.
  - `visualize_solid_faces` works as in 26.4, but glass hides its red faces: 26.4 draws glass after the debug fills, 1.16.1 before.
  - `chunk_section_paths` and `chunk_section_visibility` draw 1.16.1's own section graph, which records one source direction per section where 26.4 records several. As in 26.4, sections without blocks are left out.
  - `chunk_section_octree` draws 26.4's octree built from the sections with blocks that 1.16.1 renders that frame; 1.16.1 itself has no octree.
  - `visualize_entity_supporting_blocks` works out the block each entity stands on with 26.4's rule, because 1.16.1 entities do not track it.
  - `visualize_chunks_on_server` labels chunks with 1.16.1's own server chunk debug text (ticket level and status).
  - Lines and labels are fogged the way 26.4 fogs them (quads, fans and points are not, and neither is the 3D crosshair, which 26.4 draws with fog off): towards the frame's fog colour by the larger of an environmental ramp over the distance from the camera and a render distance ramp over the larger of the horizontal and vertical distance, with lava, blindness, water, rain, Nether and boss fog environments. 26.4's line shader gets the distances per vertex and interpolates them along the line, so a tall guide whose ends are both far away is faded along its whole length. 1.16.1's world is 256 blocks tall where 26.4's is 384 (Y -64 to 320), so a chunk border guide spans less height here, and at the same Y it can be less faded than in 26.4.

Entries use 1.16.1's data where 26.4's does not exist:
  - `fps` names the present mode from the VSync setting (`fifo` on, `immediate` off) and shows the monitor refresh rate in whole hertz.
  - `simple_performance_impactors` shows Graphics (Fabulous! is 1.16's transparency shader), Clouds, Biome Blend and Mipmaps.
  - `chunk_generation_stats` shows the chunk generator, biome source and sea level. It also shows the four climate noise values when the biome source is multi-noise (the Nether in 1.16.1). 1.16.1 has no density functions to list.
  - `heightmap` shows the worldgen (WG) heightmaps only when a chunk still has them, because 1.16.1 discards them once a chunk is generated.
  - `chunk_source_stats` and `entity_render_stats` show entity totals; 1.16.1 has no entity sections or simulation distance.
  - `gpu_utilization` times each frame on the GPU with OpenGL timestamp queries, as 26.4 does. It needs OpenGL 3.3 or `ARB_timer_query` and shows 0% without them.
  - `sound_cache` counts 1.16.1's cache of decoded sounds. Their size is recorded when a sound is decoded, because 1.16.1 drops the data once it is handed to OpenAL.
  - The Help box leaves out 26.4's `F3 + 3` (ping chart) and `F3 + 4` (lightmap) line; neither chart exists here.
