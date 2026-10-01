# Builds the test area of every test world. gradle/test-instances.gradle runs these lines on each
# version's dedicated server after its version-specific gamerules, so the area is identical in all
# instances. Only blocks, block states and entity NBT that exist in both 1.16.1 and 26.4 are used.
# The player spawns at (0.5, 4, 0.5) facing south (+Z), towards the area.

# Keep the area loaded while it is built (1.16.1 and 26.x load different spawn areas).
forceload add -16 -16 16 16

# Fluids set into the grass (Looking At Fluid, fluid tags).
fill 2 3 5 4 3 7 minecraft:water
fill -4 3 5 -2 3 7 minecraft:lava

# Block states and tags (Looking At Block).
setblock -1 4 3 minecraft:oak_stairs[facing=north]
setblock 1 4 3 minecraft:chest[facing=north]

# A 6-block pillar and a leaf canopy, so the heightmaps differ (Motion vs Motion (w/o Leaves)).
fill 0 4 10 0 9 10 minecraft:stone
fill -2 8 12 2 8 14 minecraft:oak_leaves[persistent=true]

# A glass hut with a torch inside (block light vs sky light).
fill 4 4 10 6 6 12 minecraft:glass hollow
setblock 5 4 11 minecraft:torch

# Entities to look at (Looking At Entity, entity tags), frozen in place.
summon minecraft:villager -3 4 3 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b,Silent:1b}
summon minecraft:armor_stand 3 4 3 {Invulnerable:1b,NoGravity:1b}

forceload remove all
