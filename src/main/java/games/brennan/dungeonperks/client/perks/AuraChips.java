package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.aura.AuraClientState;
import games.brennan.dungeonperks.perks.aura.AuraCustomEffect;
import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraLadder;
import games.brennan.dungeonperks.perks.aura.AuraPicks;
import games.brennan.dungeonperks.perks.aura.AuraPreview;
import games.brennan.dungeonperks.perks.aura.AuraTogglePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * An aura perk's effects on its card, every one of them always there: a box each, filled green when the effect
 * is on and empty with a dark icon when it is off. With room, a box names its effect and says how far it
 * reaches; otherwise it is the icon alone, with its level once past I, and pointing at it says the rest.
 *
 * <p>Clicking a box asks the server to switch that effect ({@link AuraTogglePacket}). When as many are on as the
 * points allow, one more takes the place of the one longest on ({@link AuraPicks#clicked}); pointing at an
 * effect that is off shows which that is, its box dimmed with a dashed edge. A hovered point previews in gold:
 * an arrow by the one range it grows, or a last dashed chip saying what it does.</p>
 */
@OnlyIn(Dist.CLIENT)
final class AuraChips {

    private static final String KEY = "gui.dungeontrain.perks.aura.";
    private static final String STAT = "gui.dungeontrain.perks.stat.";
    private static final int ON_BG = 0x2C7A43, LEAVING_BG = 0x17351F, OFF_EDGE = 0x2A2E48;
    private static final int ON_TEXT = 0xFFFFFF, OFF_TEXT = 0x9AA0B8;
    private static final int TIP_GAP = 3, NEXT_GAP = 3, INSET = 1, TEXT_GAP = 3;
    private static final float MIN_SCALE = 0.4F, SMALL = 0.75F, DARK = 0.3F;
    /** Boxes at least this tall have room for a name over a range; auras with more effects than this never do. */
    private static final int NAMED_FROM = 16, NAMED_MOST = 5;

    /** Where each box was last drawn, for clicks. */
    private record Hit(float x0, float y0, float x1, float y1, ResourceLocation effect) {
        boolean contains(double mx, double my) {
            return mx >= x0 && mx < x1 && my >= y0 && my < y1;
        }
    }

    /** One effect: {@code range} in blocks, 0 while it is off; {@code next} the range a hovered point gives it, or 0. */
    private record Box(ResourceLocation effect, String name, String level, int range, int next) {
        boolean on() {
            return range > 0;
        }
    }

    /** The card's row: its boxes, and the gold words after them ({@code null} for none). */
    private record Row(List<Box> boxes, String words) {
        Row withoutWords() {
            return new Row(boxes, null);
        }
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static String hitsFor;
    private static boolean hitsNextLife;

    private AuraChips() {}

    /** How many effects are on, of how many can be; null before any can. {@code full} when no more fit. */
    record Count(Component text, boolean full) {}

    static Count count(AuraDef def, int points) {
        int limit = def.ladder().shape(points).count();
        if (limit <= 0) return null;
        int on = AuraPicks.on(AuraClientState.picks(def), limit).size();
        return new Count(Component.translatable(KEY + "count", on, limit), on >= limit);
    }

    /** The row from {@code x}, its foot at {@code bottom}, each box {@code size} tall. Returns the x it ends at (past its last gap). */
    static int render(GuiGraphics g, Font font, AuraDef def, int points, int preview, int x, int bottom, int right,
                      int size, int chipH, int pad, int gap, int gold, int a, boolean thisLife, double mx, double my) {
        HITS.clear();
        hitsFor = def.perkId();
        hitsNextLife = !thisLife;
        AuraLadder.Shape shape = def.ladder().shape(points);
        List<ResourceLocation> picks = AuraClientState.picks(def);
        Row row = row(def, shape, picks, points, preview);
        int room = right - x;
        boolean named = named(font, row, size, pad, gap, room);
        // the preview's words go before any box is drawn smaller
        if (rowWidth(font, row, size, pad, gap, named) > room) row = row.withoutWords();
        int width = rowWidth(font, row, size, pad, gap, named);
        float scale = width <= room ? 1F : Math.max(MIN_SCALE, room / (float) width);
        float top = bottom - size * scale;

        int cx = 0;
        Box pointed = null;
        for (Box b : row.boxes()) {
            int w = boxWidth(font, b, size, named);
            Hit hit = new Hit(x + cx * scale, top, x + (cx + w) * scale, bottom, b.effect());
            HITS.add(hit);
            if (hit.contains(mx, my)) pointed = b;
            cx += w + gap;
        }
        ResourceLocation leaving = pointed == null ? null : AuraPicks.makesRoom(picks, pointed.effect(), shape.count());

        g.pose().pushPose();
        g.pose().translate(x, top, 0);
        g.pose().scale(scale, scale, 1F);
        cx = 0;
        for (Box b : row.boxes()) {
            int w = boxWidth(font, b, size, named);
            drawBox(g, font, def, b, cx, w, size, named, b.effect().equals(leaving), gold, a);
            cx += w + gap;
        }
        if (row.words() != null) {
            int w = pad * 2 + font.width(row.words()), y = size - chipH;
            dashed(g, cx, y, w, chipH, argb(gold, a));
            g.drawString(font, row.words(), cx + pad, y + (chipH - font.lineHeight) / 2 + 1, argb(gold, a), false);
        }
        g.pose().popPose();
        if (pointed != null) tip(font, def, pointed, HITS.get(row.boxes().indexOf(pointed)), Math.round(top) - TIP_GAP, right, a);
        return x + Math.round((width + gap) * scale);
    }

    private static void drawBox(GuiGraphics g, Font font, AuraDef def, Box b, int x, int w, int size, boolean named,
                                boolean leaving, int gold, int a) {
        if (leaving) {
            g.fill(x, 0, x + w, size, argb(LEAVING_BG, a));
            dashed(g, x, 0, w, size, argb(ON_BG, a));
        } else if (b.on()) {
            g.fill(x, 0, x + w, size, argb(ON_BG, a));
        } else {
            g.renderOutline(x, 0, w, size, argb(OFF_EDGE, a));
        }
        int icon = size - 2 * INSET, tx = x + size + (named ? TEXT_GAP - INSET : 0), text = argb(b.on() ? ON_TEXT : OFF_TEXT, a);
        effect(def.iconOf(b.effect())).draw(g, x + INSET, INSET, icon, b.on(), a);
        if (!named) {
            int ty = (size - font.lineHeight) / 2 + 1;
            if (!b.level().isEmpty()) {
                g.drawString(font, b.level(), tx, ty, text, false);
                tx += font.width(b.level()) + NEXT_GAP;
            }
            if (b.next() > 0) g.drawString(font, arrow(b.next()), tx, ty, argb(gold, a), false);
            return;
        }
        int line = Math.round(font.lineHeight * SMALL), y = (size - (b.on() ? 2 * line : line)) / 2 + 1;
        small(g, font, b.name(), tx, y, text);
        if (b.on()) small(g, font, rangeText(b), tx, y + line, b.next() > 0 ? argb(gold, a) : text);
    }

    private static void tip(Font font, AuraDef def, Box b, Hit at, int bottom, int right, int a) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(b.name()));
        if (b.on()) lines.add(Component.literal(blocks(b.range())));
        AuraCustomEffect custom = def.custom().get(b.effect());
        if (custom != null && custom.descKey() != null) lines.add(Component.translatable(custom.descKey(),
            custom.descNumbers().stream().map(StatChips::number).toArray()));
        lines.add(Component.translatable(KEY + def.langGroup() + ".hint"));
        PaneCells.renderTip(font, lines, Math.round(at.x0()), bottom, right, a);
    }

    /** A click on an effect's box switches it; true when it hit one. */
    static boolean click(String perkId, double mx, double my) {
        if (!perkId.equals(hitsFor)) return false;
        for (Hit h : HITS) {
            if (h.contains(mx, my)) {
                PacketDistributor.sendToServer(new AuraTogglePacket(perkId, h.effect(), hitsNextLife));
                return true;
            }
        }
        return false;
    }

    /** The least width {@link #render} needs to draw every effect at full size: icons alone, without a preview's words. */
    static int fullWidth(Font font, AuraDef def, int points, int size, int pad, int gap) {
        AuraLadder.Shape shape = def.ladder().shape(points);
        return rowWidth(font, row(def, shape, AuraClientState.picks(def), points, -1), size, pad, gap, false);
    }

    private static Row row(AuraDef def, AuraLadder.Shape shape, List<ResourceLocation> picks, int points, int preview) {
        AuraLadder.Shape then = preview > points ? def.ladder().shape(preview) : shape;
        AuraPreview.Change change = AuraPreview.between(shape, then);
        List<ResourceLocation> on = AuraPicks.on(picks, shape.count());
        int grows = change.kind() == AuraPreview.Kind.ONE_RANGE ? change.index() : -1;
        List<Box> boxes = new ArrayList<>();
        for (ResourceLocation id : def.pool()) {
            int at = on.indexOf(id), level = def.level(id, shape.levelUps());
            boxes.add(new Box(id, name(id, level, def), level > 1 ? Integer.toString(level) : "",
                at < 0 ? 0 : def.range(id, shape, at), at >= 0 && at == grows ? def.range(id, then, at) : 0));
        }
        String group = KEY + def.langGroup();
        String words = switch (change.kind()) {
            // the range that grows belongs to a place nothing is on in yet
            case ONE_RANGE -> grows >= on.size() ? blocks(then.range(grows)) : null;
            case NEW -> Component.translatable(group + ".new").getString();
            case ALL_AND_NEW -> Component.translatable(group + ".all_new").getString();
            case ALL -> Component.translatable(group + ".all").getString();
            case LEVEL -> Component.translatable(group + ".level",
                Component.translatable("enchantment.level." + def.nextLevel(shape.levelUps()))).getString();
            case NONE -> null;
        };
        return new Row(boxes, words == null ? null : "→ " + words);
    }

    static String name(ResourceLocation id, int level, AuraDef def) {
        AuraCustomEffect custom = def.custom().get(id);
        MobEffect effect = custom == null ? BuiltInRegistries.MOB_EFFECT.get(id) : null;
        String base = custom != null ? Component.translatable(custom.nameKey()).getString()
            : effect == null ? id.getPath() : Component.translatable(effect.getDescriptionId()).getString();
        return level <= 1 ? base : base + " " + Component.translatable("enchantment.level." + level).getString();
    }

    private static PaneCells.Icon effect(ResourceLocation id) {
        return (g, x, y, size, lit, a) -> BuiltInRegistries.MOB_EFFECT.getHolder(id).ifPresent(effect -> {
            float c = lit ? 1F : DARK;
            g.blit(x, y, 0, size, size, Minecraft.getInstance().getMobEffectTextures().get(effect), c, c, c, a / 255F);
        });
    }

    private static String blocks(int n) {
        return Component.translatable(STAT + "unit.blocks", StatChips.number(n)).getString();
    }

    private static String arrow(int range) {
        return "→ " + blocks(range);
    }

    private static String rangeText(Box b) {
        return b.next() > 0 ? StatChips.number(b.range()) + " " + arrow(b.next()) : blocks(b.range());
    }

    /** Whether the boxes have room to name their effects, leaving any preview's words out if they must go. */
    private static boolean named(Font font, Row row, int size, int pad, int gap, int room) {
        return size >= NAMED_FROM && row.boxes().size() <= NAMED_MOST
            && rowWidth(font, row.withoutWords(), size, pad, gap, true) <= room;
    }

    private static int rowWidth(Font font, Row row, int size, int pad, int gap, boolean named) {
        int w = row.words() == null ? 0 : pad * 2 + font.width(row.words()) + gap;
        for (Box b : row.boxes()) w += boxWidth(font, b, size, named) + gap;
        return Math.max(0, w - gap);
    }

    private static int boxWidth(Font font, Box b, int size, boolean named) {
        if (named) {
            int text = Math.max(font.width(b.name()), b.on() ? font.width(rangeText(b)) : 0);
            return size + TEXT_GAP - INSET + (int) Math.ceil(text * SMALL) + TEXT_GAP;
        }
        int w = size;
        if (!b.level().isEmpty()) w += font.width(b.level()) + 1;
        if (b.next() > 0) w += (b.level().isEmpty() ? 0 : NEXT_GAP - 1) + font.width(arrow(b.next())) + 1;
        return w;
    }

    private static void small(GuiGraphics g, Font font, String text, int x, int y, int colour) {
        PaneCells.fit(g, x, y, SMALL, () -> g.drawString(font, text, 0, 0, colour, false));
    }

    private static int argb(int rgb, int a) {
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static void dashed(GuiGraphics g, int x, int y, int w, int h, int colour) {
        for (int i = x; i < x + w; i += 4) {
            g.fill(i, y, Math.min(i + 2, x + w), y + 1, colour);
            g.fill(i, y + h - 1, Math.min(i + 2, x + w), y + h, colour);
        }
        for (int j = y; j < y + h; j += 4) {
            g.fill(x, j, x + 1, Math.min(j + 2, y + h), colour);
            g.fill(x + w - 1, j, x + w, Math.min(j + 2, y + h), colour);
        }
    }
}
