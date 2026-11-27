# Penguin Mod - Player Guide

![icon](src/main/resources/assets/penguinmod/icon.png)

## Finding penguins
Penguins live in snowy and icy biomes (snowy plains, ice spikes, snowy taiga, snowy slopes/beaches,
frozen rivers, peaks, groves, frozen oceans). They spawn in groups of 2-5 when new chunks are generated.
In creative you can use the **Penguin Spawn Egg** (Spawn Eggs tab) or `/summon penguinmod:penguin`.

## Taming a penguin
1. Take a **raw cod** and **drop it** (Q) near a grown-up penguin (within about 8 blocks).
2. The penguin waddles over and picks it up.
3. It holds the cod in its beak for **1 second**.
4. It eats the cod, hearts appear, and it switches to the **tamed model** (with the backpack).

Good to know:
* Only **adult** penguins pick up cod. **Baby penguins ignore it** and can't be tamed.
* The penguin takes one cod; the rest of a dropped stack stays on the ground.
* Only cod works for taming (salmon is for breeding only).
* Tamed penguins stay tamed, even after you leave and come back to the world.
* **Tamed penguins follow you** (the player who tamed them). They swim to you, slide to you on ice and teleport to you if you get more than ~24 blocks away.
* A penguin that is in love mode ignores dropped cod so it doesn't interrupt breeding.

## How penguins move
* They wander around on **any** block (grass, snow, ice, stone...) and sometimes go for a swim.
* **On ice** they flop onto their belly and **slide** along it, then stand back up.
* They **swim and dive** underwater (they can't drown), flap their flippers, and climb back out onto the shore.

## Breeding
Breeding is unchanged: **right-click** two adult penguins with **raw cod or salmon** (hold it in your
hand, don't drop it). Hearts appear and a baby penguin is born. Tamed and untamed penguins breed the
same way. Babies are always untamed and grow up in about 20 minutes (feed them to speed it up).

Tip: held cod also makes penguins follow you.

## Commands (creative / cheats)
* `/summon penguinmod:penguin ~ ~ ~` - an untamed penguin
* `/summon penguinmod:penguin ~ ~ ~ {Tamed:1b}` - a tamed penguin
* `/summon penguinmod:penguin ~ ~ ~ {Tamed:1b,Age:-24000}` - a tamed baby (shows the plain baby model)

## Troubleshooting
* *Penguin ignores the cod:* it must be an adult, untamed, not in love mode, and the cod needs about 2 seconds
  after dropping before it can be picked up.
* *Black/pink textures:* `penguin.png` and `tamed_penguin.png` both have to be 1024x1024.
* *Changing the tamed look:* edit `blockbench/tamed_penguin.bbmodel`, then run
  `python3 tools/generate_tamed_model.py` and rebuild.
