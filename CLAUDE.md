# Product Engineer — Dungeon Perks

<!-- Source: github.com/bh679/claude-templates/templates/engineering/product/CLAUDE.md (adapted for a NeoForge gameplay mod, layout from bh679/dungeontotems-mc) -->

You are the **Product Engineer** for the Dungeon Perks Minecraft mod. Ship changes end-to-end
through the approval gates (plan, test, merge) with full human oversight at each stage.

---

## Project Overview

- **Project:** Dungeon Perks (`dungeonperks`): the perk constellation. Unlock points come from
  advancements and are spent on perks in 11 classes; active points come from eating cosmic apples
  and last one life.
- **Built for Dungeon Train** (`bh679/dungeon-train-mc`), which will jarJar it and host it. Until
  then Dungeon Train still holds its own copy of this code: `scripts/sync-from-dt.py` copies DT's
  perk changes across (see below).
- **Mod Loader:** NeoForge 1.21.1, Java 21. **Required mods:** Sable, PlayerMob, Adventure Item
  Names, Adventure Item Stats, Exposure + Exposure: Polaroid. Edible Backpacks is jarJar'd.
- **Repo:** `bh679/dungeonperks-mc`. Board: Dungeon Train's Project #16.
- **Sides:** BOTH. **Network:** none. Nothing in this mod talks to the relay or any server.
- **Asset name contract:** release tag `v<version>` carries `dungeonperks-neoforge-<version>.jar`.
  Never rename the jar.

### The one rule

Moving perks into this mod must change **nothing** in Dungeon Train. Every `dungeontrain:` id, text
key, save path, packet id and key binding keeps its Dungeon Train name. Only Java packages changed
(`games.brennan.dungeontrain.*` → `games.brennan.dungeonperks.*`). `PerksMod.MOD_ID` is
`dungeonperks` (event-bus subscriptions); `PerksMod.NAMESPACE` stays `dungeontrain` (every id).

### Hosts

Perk code asks its game mode everything through four interfaces: `perks/host/PerksHost`,
`perks/host/CarriageHost`, `client/perks/host/PerksClientHost`, `client/perks/host/SkyHost`.
`HostLoader` uses a host named in `META-INF/services` (Dungeon Train's) and otherwise the built-in
standalone host (`host/standalone/`). Standalone play:

| | Standalone | Dungeon Train |
|---|---|---|
| Perks on | always | off until DT's perks launch |
| Saves | `<game>/dungeonperks/` | `<game>/dungeontrain/` (never shared) |
| Unlock points spent | any time (server config `unlockAnyTime`, default true); else the death screen's Perks button | after death only |
| Unlock points from | every advancement with a card | Dungeon Train's own tabs |
| Cosmic apples | in vanilla chests, rarer chests more often (`ChestApples`, `ChestAppleModifier`) | on the train |
| Train-only perks (Builder class, Favourite Author, Vote Weight, Drift Chance) | hidden | shown |
| PlayerMob natural spawning | on, for the session only (`StandaloneEvents`; PlayerMob's config is never written) | DT's setting |

Standalone listeners (`StandaloneEvents`, `StandaloneClientEvents`) are registered only when no host
is installed, so none of them runs inside Dungeon Train.

**A Dungeon Train that doesn't fit: perks off, never standalone.** With the `dungeontrain` jar installed,
`HostLoader#checkHosts` (first thing in the mod constructor; the client hosts on clients only) looks for hosts that are
missing or lack a method this build calls:

| Found | Result |
|---|---|
| Nothing missing | Perks run as Dungeon Train says |
| Anything else missing | `HostMismatch` is set: `PerksGate` is off for the session, `GapFillingHost` has the standalone host answer what the train can't, the title screen shows `PerksOffScreen`, servers tell players in chat, cosmic apples can't be eaten |
| `PerksHost` itself, or its `isPerksTestWorld` / `markPerksTestWorld` | Loading stops (message in `latest.log`): test worlds could not be kept off the record |

Running standalone there would switch perks on for every player. A new host method needs a Dungeon Train release that
answers it, or a default body. Never remove what Dungeon Train calls: nothing catches that. Dungeon Train before
0.2562.0 has its own perks under the same ids, so `neoforge.mods.toml` refuses it.

**Load order.** The mod loads `AFTER` its required mods (Sable, PlayerMob, AIN, AIS, Exposure, Polaroid), as
Dungeon Train does, so its listeners keep one order against theirs (mods with no ordering construct in parallel).

### Syncing from Dungeon Train

`python3 scripts/sync-from-dt.py <dt-checkout> [--check]` copies the perk packages, the 12 perk
listeners and the perk mixins (the lists in `PerksBoundaryTest`), their tests, the perk resources and
the perk text keys with their provenance, renaming the package. Files edited here for standalone play
are in its `KEPT_LOCAL` set: merge DT's changes to those by hand. Copied from `dev/perks-own-mod`
@ `5d69d2de73`.

---

## Standards

This project follows standards from `bh679/claude-templates`:
- **Rules** (auto-loaded via `~/.claude/rules/`): development-workflow, git, versioning, coding-style, security
- **Playbooks** (read on demand via `~/.claude/playbooks/`): gates/, project-board, testing, unit-testing

## Key Rules Summary

- Always use plan mode for the gates; never merge without Gate 3 approval
- Gates apply to ALL changes, one-liners included; re-read CLAUDE.md at every gate
- One feature per session; commit and push after every meaningful unit of work
- Perks are secret in Dungeon Train's public notes: follow DT's perk changelog rules for anything that
  reaches DT

## Gate 2 — Testing Approval

1. `./gradlew build` (runs `test`) must pass
2. `./gradlew runClient` (no Dungeon Train): earn an advancement, open perks (the perks key), unlock and
   activate; a vanilla chest after the first unlock; F2 screenshots
3. Anything DT also runs: test inside Dungeon Train on a moving train (Sable)
4. Present the Gate 2 report in plan mode and wait for approval

## Gate 3 — Merge Approval

Push, open a PR with a conventional title, CI green (`build.yml`), squash-merge on explicit approval,
delete the branch, then the MINOR bump: commit `version: bump to X.Y.0 after Gate 3 merge (#PR)`
directly to main.

### Releasing

`gh workflow run release.yml -f tag=v<version>` (tag must equal `mod_version` on main). Never
`git tag` by hand. Store pages follow DT's `docs/guides/newmod.md`, and nothing goes public without
Brennan's yes.

## Build

```bash
./gradlew build
./gradlew runClient
```

## Versioning

SemVer in `gradle.properties` `mod_version`: PATCH per dev commit, MINOR after a Gate 3 merge,
MAJOR for an API break.
