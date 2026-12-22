package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.effects.lover.FriendKind;
import games.brennan.dungeonperks.perks.effects.lover.FriendTogglePacket;
import games.brennan.dungeonperks.perks.effects.lover.FriendToggles;
import games.brennan.dungeonperks.perks.effects.lover.FriendTogglesClientState;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * A Lover perk's Helps switches on its card: one small icon per {@link FriendKind} at the right end of
 * the stat row, switched-off ones dark with a line through. Pointing at one names it; clicking asks the
 * server to switch it ({@link FriendTogglePacket}). The Helps page ({@link FriendsPane}) shows the same, bigger.
 */
@OnlyIn(Dist.CLIENT)
final class FriendChips {

    static final String KEY = "gui.dungeontrain.perks.helps.";
    private static final int GAP = 2, STRIKE = 0xC9C9D4, OVER_ITEMS = 200;

    private record Hit(int x0, int y0, int x1, int y1, FriendKind kind) {
        boolean contains(double mx, double my) {
            return mx >= x0 && mx < x1 && my >= y0 && my < y1;
        }
    }

    private static final List<Hit> HITS = new ArrayList<>();
    private static String hitsFor;

    private FriendChips() {}

    /** Whether {@code perkId}'s card carries the row. */
    static boolean has(String perkId) {
        return FriendToggles.PERKS.contains(perkId);
    }

    static Item icon(FriendKind kind) {
        return switch (kind) {
            case PLAYERS -> Items.PLAYER_HEAD;
            case FRIENDS -> Items.POPPY;
            case PETS -> Items.BONE;
            case SUMMONS -> Items.ZOMBIE_HEAD;
            case CONVERTS -> Items.GOLDEN_APPLE;
        };
    }

    static Component name(FriendKind kind) {
        return Component.translatable(KEY + kind.id());
    }

    static boolean on(String perkId, FriendKind kind) {
        return FriendTogglesClientState.get().allows(perkId, kind);
    }

    /** The row's width with icons {@code size} square. */
    static int width(int size) {
        int n = FriendKind.values().length;
        return n * size + (n - 1) * GAP;
    }

    /** The row ending at {@code right}, its top at {@code y}; names the pointed icon in a box over it. */
    static void render(GuiGraphics g, Font font, String perkId, int right, int y, int size, int screenW, int a,
                       double mx, double my) {
        HITS.clear();
        hitsFor = perkId;
        int x = right - width(size);
        FriendKind pointed = null;
        int px = 0;
        for (FriendKind kind : FriendKind.values()) {
            boolean lit = on(perkId, kind);
            Hit hit = new Hit(x, y, x + size, y + size, kind);
            HITS.add(hit);
            if (hit.contains(mx, my)) {
                pointed = kind;
                px = x + size / 2;
            }
            PaneCells.item(icon(kind)).draw(g, x, y, size, lit, a);
            if (!lit) strike(g, x, y, size, a);
            x += size + GAP;
        }
        if (pointed != null) HoverBox.show(font, name(pointed), null, List.of(), px, y - 2, screenW, a);
    }

    /** The line through a switched-off icon, drawn over the item. */
    static void strike(GuiGraphics g, int x, int y, int size, int a) {
        g.pose().pushPose();
        g.pose().translate(0, 0, OVER_ITEMS);
        g.fill(x, y + size / 2, x + size, y + size / 2 + 1, (a << 24) | STRIKE);
        g.pose().popPose();
    }

    /** A click on an icon switches it; true when it hit one. */
    static boolean click(String perkId, double mx, double my) {
        if (!perkId.equals(hitsFor)) return false;
        for (Hit h : HITS) {
            if (h.contains(mx, my)) {
                toggle(perkId, h.kind());
                return true;
            }
        }
        return false;
    }

    static void toggle(String perkId, FriendKind kind) {
        PacketDistributor.sendToServer(new FriendTogglePacket(perkId, kind.id()));
    }
}
