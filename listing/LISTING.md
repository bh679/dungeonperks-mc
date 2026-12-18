This mod is designed specifically for the [Dungeon Train modpack](https://modrinth.com/modpack/bEFyz3ji) / [mod](https://modrinth.com/mod/dungeon-train), but can be used independently.

## What it does

Dungeon Perks adds a constellation of perks you build up across lives. Press **P** to open it, or click the star beside Done on the advancements screen.

| | |
|:---:|---|
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/advancement-card.png" width="200" alt="Advancement card"> | **Advancements unlock perks.** Each advancement gives unlock points: 1 for a task, 2 for a goal, 3 for a challenge. Spend them to unlock a perk, or to rank one up. What you unlock stays with you. |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/cosmic-apple.png" width="64" alt="Cosmic Apple"> | **Cosmic Apples switch them on.** Eat an apple for active points, then put them into the perks you have unlocked. Active points last one life: when you die they go, and your unlocks stay for the next one. |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/chest.png" width="64" alt="Chest"> | **Find apples in chests.** Once a player in the game has unlocked a perk, Cosmic Apples start turning up in vanilla chests. Rarer chests hold them more often, along with the stronger Celestial Bite (5 points) and Violet Core (10 points). |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/violet-core.png" width="64" alt="Violet Core"> | **See your perks in the world.** Eating an apple opens the constellation as a star at your feet, or as a tear in the sky, a life each. |

## The perks

48 perks across 10 classes, each a branch of the constellation.

<img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/perks-tree.png" width="600" alt="The whole perks tree">

A few of them:

| Class | Some of its perks |
|---|---|
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-tank.png" width="16" alt=""> **Tank** | Health, Armour, Healing, Totem (a totem save without the item) |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-knight.png" width="16" alt=""> **Knight** | Damage, Crits, Vampirism, Debuff Aura, Kill Buff |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-speedster.png" width="16" alt=""> **Speedster** | Speed, Sprint Speed, Sprint Jump, Haste, Eating Speed |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-lover.png" width="16" alt=""> **Lover** | Pet Health, Friendliness, Share Hearts, Save Ally, Spare Enemies |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-trader.png" width="16" alt=""> **Trader** | Village Hero, Restock Villager, Reroll Trades, Persuade Enemy |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-hoarder.png" width="16" alt=""> **Hoarder** | Luck, Looting, Chest Sense, Stack Stew |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-crafter.png" width="16" alt=""> **Crafter** | Enchant Max, Enchant Bonus, Re-enchant, Enchant Cost, Craft Level Stats |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-alchemist.png" width="16" alt=""> **Alchemist** | Standless Brewing, Brewmaster, Stack Potions |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-warlock.png" width="16" alt=""> **Warlock** | Summon Mob, Convert Mob, Sacrificial Lightning, Throwables |
| <img src="https://raw.githubusercontent.com/bh679/dungeonperks-mc/main/listing/images/class-archivist.png" width="16" alt=""> **Archivist** | Extra Cam-Shots, Stackable Book and Quill |

Most perks have many ranks, and every perk's card in the menu shows what the next rank does.

## Only with Dungeon Train

- The Builder perks and a few others that only work on the Dungeon Train are left out when you play without it.

## Setup

- NeoForge 1.21.1.
- Install it on both the server and every client.
- Needs Sable, Interactive Player Mobs, Adventure Item Names, Adventure Item Stats, Exposure and Exposure: Polaroid.
- By default you can unlock perks any time. Set `unlockAnyTime` to `false` in the server config (`dungeonperks-server.toml`) and perks unlock only after death, from a Perks button on the death screen.
- Perks are saved per player in your game folder (`dungeonperks/`), so they follow you from world to world.
- Player Mobs spawn naturally while it runs, for that session only. Your Interactive Player Mobs config file is left as it is.
- It only talks to your own game: the server sends each player their perks and points. Nothing is sent anywhere else.

## Licence

PolyForm Shield 1.0.0. Source: [GitHub](https://github.com/bh679/dungeonperks-mc).
