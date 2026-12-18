#!/usr/bin/env python3
"""Copy the shared perk code from a Dungeon Train checkout into this repo.

Dungeon Perks started as a copy of Dungeon Train's perk code (dungeon-train-mc, branch
dev/perks-own-mod). Until Dungeon Train deletes its copy and bundles this mod, perk changes may still
land there first. This script copies them across with the package renamed
(games.brennan.dungeontrain -> games.brennan.dungeonperks). Every id, text key, save path and key
binding keeps its `dungeontrain` name: only Java packages change.

    python3 scripts/sync-from-dt.py <dt-checkout>            # copy
    python3 scripts/sync-from-dt.py <dt-checkout> --check    # list what differs, change nothing

Files this mod owns (KEPT_LOCAL) are never overwritten.
"""
import argparse
import json
import re
import sys
from pathlib import Path

OLD_PKG = "games.brennan.dungeontrain"
NEW_PKG = "games.brennan.dungeonperks"
JAVA = Path("src/main/java")
TEST = Path("src/test/java")

PERK_PACKAGES = ["perks", "client/perks", "client/enginestar", "client/constellation"]

# Perk listeners and mixins that live outside the perk packages in Dungeon Train (PerksBoundaryTest).
PERK_LISTENERS = [
    "client/TradeValueTooltip", "client/ReenchantTooltip", "client/EnchantDamageTooltip",
    "client/CraftLevelStatsTooltip", "client/ChestSenseRenderer", "client/RestockVillagerButton",
    "client/AdvancementPerksButton", "client/ChestSenseGlow", "client/PerkClientEvents",
    "client/CraftLevelTierClient", "client/warlock/SummonLightningInput", "client/warlock/SacrificialBoltClient",
]
PERK_MIXINS = [
    "AbstractFurnaceCookingTimeMixin", "AbstractHorsePerkTameMixin", "AnvilMenuCrafterMixin",
    "BaseContainerBlockEntityCookingOwnerMixin", "BlockDropsEnchantOwnerMixin", "BrewingStandBrewmasterMixin",
    "CampfireCookingTimeMixin", "CatTameRollMixin", "CraftingResultQuickMoveMixin", "EnchantmentHelperCrafterMixin",
    "EnchantmentMenuCrafterMixin", "EnderChestSlotCosmicAppleMixin", "ItemStackEnchantOwnerMixin",
    "ItemStackPotionStackingMixin", "LivingEntityEnchantOwnerMixin", "LivingEntityLootingPerkMixin",
    "MinionRestMixin", "MinionSunlightMixin", "OcelotTameRollMixin", "ParrotTameRollMixin", "PlayerMobFeelingMixin",
    "PlayerMobFeelingsAccessor", "PotionContentsMergeMixin", "ProjectileThrowRangeMixin", "VaultServerDataInvoker",
    "VillagerVillageHeroMixin", "WolfTameRollMixin", "client.AbstractContainerScreenThrowableOutlineMixin",
    "client.AnvilScreenCrafterCapMixin", "client.EffectCardOrderMixin", "client.EnchantmentScreenCrafterCostMixin",
    "client.GuiThrowableOutlineMixin", "client.LevelRendererConstellationCloudMixin",
    "client.LevelRendererEntityTargetAccessor", "client.MerchantScreenSelectionAccessor",
    "client.MerchantScreenTradesTitleMixin",
]
# Mixins of an optional mod, in their own config with a plugin that checks the mod is installed.
NEMO_MIXINS = ["client.nemo.NemoButtonsClearBrewMixin"]
EXTRA_JAVA = ["mixin/NemoMixinPlugin"]

# Tests that check perk code against Dungeon Train's own code: they keep running in Dungeon Train.
TESTS_LEFT_IN_DT = {
    "perks/PerksGateTest.java", "perks/CosmicAppleLootTest.java", "perks/PerkRegistryTest.java",
    "perks/PerksBoundaryTest.java", "perks/tier1/TierOnePerksMathTest.java",
    "perks/tier1/CraftLevelStatsDurabilityTest.java", "client/perks/DeathStoryTest.java",
    "client/constellation/ConstellationCarpetSinkTest.java", "client/enginestar/StarLayoutPreviewTest.java",
    "client/enginestar/EngineStarLayoutsTest.java", "perks/PerkProgressionExportTest.java",
}
# Single test methods that check Dungeon Train as the host (its profiles, its train perks). Copied, but
# switched off here with @Disabled: they keep running in Dungeon Train.
DT_HOST_TEST_METHODS = {
    "perks/PerkProfilesTest.java": ["restorableProfiles"],
    "perks/PerkStatsTest.java": ["chipsMatchEffects", "lastFourClassChips"],
    "perks/PerkTreeTest.java": ["bundledLockedBuilderEntry", "bundledDriftChanceIsBuilderTierTwo"],
}
DISABLED = '@org.junit.jupiter.api.Disabled("checks Dungeon Train as the host; runs in Dungeon Train")'


def disable_methods(text: str, methods) -> str:
    for name in methods:
        pattern = re.compile(r"(\n([ \t]*)@Test\n)((?:[ \t]*@[^\n]*\n)*[ \t]*void " + re.escape(name) + r"\()")
        text, n = pattern.subn(lambda m: m.group(1) + m.group(2) + DISABLED + "\n" + m.group(3), text)
        if n != 1:
            sys.exit(f"test method not found once: {name}")
    return text
# Test helpers the copied tests need.
TEST_HELPERS = ["RepoPaths.java"]

# Copied tests that read a file this repo changes: (old, new) text swaps.
TEST_PATCHES = {
    # the perk_group tags' entries are optional objects here (see optional_tag)
    "perks/effects/crafter/EnchantGroupsTest.java": [(
        ".map(v -> v.getAsString())",
        ".map(v -> v.isJsonObject() ? v.getAsJsonObject().get(\"id\").getAsString() : v.getAsString())",
    )],
}


def patch_test(text: str, swaps) -> str:
    for old, new in swaps:
        if old not in text:
            sys.exit(f"test patch no longer applies: {old}")
        text = text.replace(old, new)
    return text

# Resources copied as they are (paths under src/main/resources; a trailing / copies the folder).
RESOURCES = [
    "assets/dungeontrain/plural_rules.json",
    "assets/dungeontrain/engine_star/",
    # the standalone host's own engine_star/constellation_window blocks wear DT's models
    "assets/dungeontrain/blockstates/engine_star.json",
    "assets/dungeontrain/blockstates/constellation_window.json",
    "assets/dungeontrain/models/block/engine_star.json",
    "assets/dungeontrain/models/block/constellation_window.json",
    "assets/dungeontrain/textures/gui/perks/",
    "assets/dungeontrain/shaders/post/chest_sense_outline.json",
    "assets/dungeontrain/shaders/program/chest_sense_edge.json",
    "assets/dungeontrain/shaders/program/chest_sense_edge.fsh",
    "data/dungeontrain/perks/",
    "data/dungeontrain/tags/entity_type/persuade/",
    "data/dungeontrain/tags/item/persuade/",
    "assets/dungeontrain/shaders/core/block_tear.json",
    "assets/dungeontrain/shaders/core/block_tear.vsh",
    "assets/dungeontrain/shaders/core/block_tear.fsh",
    "data/dungeontrain/tags/block/lightning_passes.json",
    "data/dungeontrain/tags/entity_type/persuade_never_targets.json",
    "data/dungeontrain/recipe/celestial_bite.json",
    "data/dungeontrain/recipe/violet_core.json",
] + [f"assets/dungeontrain/{kind}/item/{apple}.{ext}"
     for apple in ("cosmic_apple", "celestial_bite", "violet_core")
     for kind, ext in (("textures", "png"), ("models", "json"))]
# Repo files outside src/ that copied tests read.
REPO_FILES = ["scripts/perks/editor/engine-star/layout-fixture.json"]

# Mob effect icons, by effect id (perks/registry/PerkMobEffects); the ones Dungeon Train draws a texture for.
MOB_EFFECTS = ["perks", "pocket_brewing", "totem_cooldown", "save_ally_cooldown", "convert_cooldown",
               "chest_sense_cooldown", "chest_sense"]
ENCHANT_GROUP_TAGS = "data/dungeontrain/tags/enchantment/"

LANG = Path("src/main/resources/assets/dungeontrain/lang")
PROVENANCE = Path("localization/provenance")
# Text keys the code builds from parts the scan below can't see.
EXTRA_KEYS = ["item.dungeontrain.cosmic_apple.tooltip", "key.dungeontrain.perks", "key.categories.dungeontrain"]
EXTRA_KEY_PREFIXES = ["message.dungeontrain.cosmic_apple.ender_chest."]

# This mod's own versions: never overwritten by a sync.
# Edited here for standalone play (unlocksInPlay, the standalone hosts): a sync reports, never overwrites.
KEPT_LOCAL = {
    "client/perks/ClassesList.java",  # asks the host which classes to list
    "perks/PerkTreeLoader.java",  # reads the host's tree first (HostResources)
    "client/enginestar/EngineStarLayouts.java",  # reads the host's layouts first (HostResources)
    "perks/PerksMod.java",
    "perks/host/HostLoader.java",
    "perks/host/PerksHost.java",
    "client/perks/host/PerksClientHost.java",
    "perks/net/PerkUnlockPacket.java",
    "client/perks/PerksScreen.java",
}


def rename(text: str) -> str:
    return text.replace(OLD_PKG, NEW_PKG)


def java_sources(dt: Path):
    base = dt / JAVA / OLD_PKG.replace(".", "/")
    for pkg in PERK_PACKAGES:
        for f in sorted((base / pkg).rglob("*.java")):
            yield f.relative_to(base)
    for name in PERK_LISTENERS + EXTRA_JAVA:
        yield Path(name + ".java")
    for name in PERK_MIXINS + NEMO_MIXINS:
        yield Path("mixin") / (name.replace(".", "/") + ".java")


def test_sources(dt: Path):
    base = dt / TEST / OLD_PKG.replace(".", "/")
    for pkg in PERK_PACKAGES:
        root = base / pkg
        if root.exists():
            for f in sorted(root.rglob("*.java")):
                yield f.relative_to(base)


def mixin_config(dt: Path) -> dict:
    """dungeonperks.mixins.json: the perk mixins, each on the side Dungeon Train's config puts it."""
    src = json.loads((dt / "src/main/resources/dungeontrain.mixins.json").read_text())
    common = [m for m in PERK_MIXINS if m in src.get("mixins", [])]
    client = [m for m in PERK_MIXINS if m in src.get("client", [])]
    missing = set(PERK_MIXINS) - set(common) - set(client)
    if missing:
        sys.exit(f"not in dungeontrain.mixins.json: {sorted(missing)}")
    return {
        "required": True,
        "minVersion": "0.8",
        "package": NEW_PKG + ".mixin",
        "compatibilityLevel": "JAVA_21",
        "refmap": "dungeonperks.refmap.json",
        "mixins": common,
        "client": client,
        "injectors": {"defaultRequire": 1},
    }


def nemo_config() -> dict:
    return {
        "required": False,
        "minVersion": "0.8",
        "package": NEW_PKG + ".mixin",
        "plugin": NEW_PKG + ".mixin.NemoMixinPlugin",
        "compatibilityLevel": "JAVA_21",
        "refmap": "dungeonperks.refmap.json",
        "mixins": [],
        "client": NEMO_MIXINS,
        "server": [],
        "injectors": {"defaultRequire": 0},
    }


def resources(dt: Path):
    """(relative path, bytes) of every resource file the perks use."""
    res = dt / "src/main/resources"
    names = list(RESOURCES)
    names += [f"assets/dungeontrain/textures/mob_effect/{e}.png" for e in MOB_EFFECTS
              if (res / f"assets/dungeontrain/textures/mob_effect/{e}.png").exists()]
    names += [f.relative_to(res).as_posix() for f in sorted((res / ENCHANT_GROUP_TAGS).glob("perk_group_*.json"))]
    for name in names:
        src = res / name
        files = sorted(f for f in src.rglob("*") if f.is_file()) if name.endswith("/") else [src]
        if not files or not all(f.exists() for f in files):
            sys.exit(f"missing in Dungeon Train: {src}")
        for f in files:
            data = f.read_bytes()
            if f.parent == res / ENCHANT_GROUP_TAGS and f.name.startswith("perk_group_"):
                data = optional_tag(data)
            yield f.relative_to(res), data


def optional_tag(data: bytes) -> bytes:
    """Every entry optional: DT's tags name enchantments from mods (and backports) a standalone world
    may not have, and one missing entry would drop the whole tag."""
    tag = json.loads(data)
    tag["values"] = [v if isinstance(v, dict) else {"id": v, "required": False} for v in tag["values"]]
    return (json.dumps(tag, indent=2) + "\n").encode()


def perk_keys(dt: Path, java_texts) -> set:
    """The text keys perk code uses: literal keys, keys under a literal prefix, and the extras."""
    english = json.loads((dt / "src/main/resources" / LANG.relative_to("src/main/resources") / "en_us.json").read_text())
    strings = set()
    for text in java_texts:
        strings.update(re.findall(r'"([^"\\\n]*)"', text))
    literal = {s for s in strings if ".dungeontrain." in s}
    prefixes = [s for s in literal if s.endswith(".")] + EXTRA_KEY_PREFIXES
    # keys spelled "<kind>." + NAMESPACE + ".<rest>": the code holds ".<rest>"
    tails = [s[1:] for s in strings if s.startswith(".") and len(s) > 4]
    keys = set()
    for k in english:
        tail = k.split("dungeontrain.", 1)[-1]
        if k in literal or k in EXTRA_KEYS or any(k.startswith(p) for p in prefixes) \
                or any(tail.startswith(t) for t in tails):
            keys.add(k)
    for effect in MOB_EFFECTS:
        if f"effect.dungeontrain.{effect}" in english:
            keys.add(f"effect.dungeontrain.{effect}")
    for apple in ("cosmic_apple", "celestial_bite", "violet_core"):
        keys.add(f"item.dungeontrain.{apple}")
    return keys


def lang_files(dt: Path, keys: set):
    """Each locale's lang file and provenance, cut to {@code keys}, in Dungeon Train's key order."""
    for f in sorted((dt / LANG).glob("*.json")):
        lang = json.loads(f.read_text())
        cut = {k: v for k, v in lang.items() if k in keys}
        yield LANG / f.name, json.dumps(cut, ensure_ascii=False, indent=2) + "\n"
        prov_file = dt / PROVENANCE / f.name
        if prov_file.exists():
            prov = json.loads(prov_file.read_text())
            yield PROVENANCE / f.name, json.dumps({k: v for k, v in prov.items() if k in keys},
                                                  ensure_ascii=False, indent=2) + "\n"


def plan(dt: Path, out: Path):
    """Yield (destination, text) for every file a sync writes."""
    for rel in java_sources(dt):
        if rel.as_posix() in KEPT_LOCAL:
            print(f"kept local (merge Dungeon Train's changes by hand): {rel}")
            continue
        src = dt / JAVA / OLD_PKG.replace(".", "/") / rel
        if not src.exists():
            sys.exit(f"missing in Dungeon Train: {src}")
        yield out / JAVA / NEW_PKG.replace(".", "/") / rel, rename(src.read_text())
    for rel in list(test_sources(dt)) + [Path(h) for h in TEST_HELPERS]:
        if rel.as_posix() in TESTS_LEFT_IN_DT:
            continue
        src = dt / TEST / OLD_PKG.replace(".", "/") / rel
        text = disable_methods(rename(src.read_text()), DT_HOST_TEST_METHODS.get(rel.as_posix(), []))
        text = patch_test(text, TEST_PATCHES.get(rel.as_posix(), []))
        yield out / TEST / NEW_PKG.replace(".", "/") / rel, text
    java_texts = [(dt / JAVA / OLD_PKG.replace(".", "/") / rel).read_text() for rel in java_sources(dt)]
    res = out / "src/main/resources"
    for rel, data in resources(dt):
        yield res / rel, data
    for rel, text in lang_files(dt, perk_keys(dt, java_texts)):
        yield out / rel, text
    for name in REPO_FILES:
        yield out / name, (dt / name).read_bytes()
    yield res / "dungeonperks.mixins.json", json.dumps(mixin_config(dt), indent=2) + "\n"
    yield res / "dungeonperks.nemo.mixins.json", json.dumps(nemo_config(), indent=2) + "\n"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("dt", type=Path, help="Dungeon Train checkout")
    ap.add_argument("--check", action="store_true", help="list differences, write nothing")
    args = ap.parse_args()
    out = Path(__file__).resolve().parent.parent
    changed = 0
    for dest, text in plan(args.dt.resolve(), out):
        data = text if isinstance(text, bytes) else text.encode()
        if dest.exists() and dest.read_bytes() == data:
            continue
        changed += 1
        print(("would write " if args.check else "write ") + str(dest.relative_to(out)))
        if not args.check:
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(data)
    print(f"{changed} file(s) {'differ' if args.check else 'written'}")
    return 1 if (args.check and changed) else 0


if __name__ == "__main__":
    sys.exit(main())
