package games.brennan.dungeonperks.client.constellation;

import games.brennan.dungeonperks.client.constellation.ConstellationMobs.Candidate;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which mobs are drawn again to keep them in front of the constellation. */
class ConstellationMobsTest {

    private static final Vector3f SOUTH = new Vector3f(0f, 0f, 1f);
    private static final double HALF_ANGLE = Math.toRadians(30);

    private static List<String> picked(Vec3 from, double size) {
        return ConstellationMobs.pick(List.of(new Candidate<>("mob", from, size)), SOUTH, HALF_ANGLE);
    }

    @Test
    void aFarMobInFrontOfTheStarsIsPicked() {
        assertEquals(List.of("mob"), picked(new Vec3(0, 0, 40), 1));
    }

    @Test
    void aNearMobIsLeftAlone() {
        assertTrue(picked(new Vec3(0, 0, ConstellationFar.DISTANCE - 2), 1).isEmpty());
    }

    @Test
    void oneReachingPastTheCutoffIsPicked() {
        assertEquals(List.of("mob"), picked(new Vec3(0, 0, ConstellationFar.DISTANCE - 1), 4));
    }

    @Test
    void oneBesideOrBehindIsLeftAlone() {
        assertTrue(picked(new Vec3(40, 0, 0), 1).isEmpty());
        assertTrue(picked(new Vec3(0, 0, -40), 1).isEmpty());
    }

    @Test
    void oneHalfInTheOpeningIsPicked() {
        double angle = HALF_ANGLE + Math.toRadians(2);
        Vec3 justOutside = new Vec3(40 * Math.sin(angle), 0, 40 * Math.cos(angle));
        assertTrue(picked(justOutside, 0.5).isEmpty());
        assertEquals(List.of("mob"), picked(justOutside, 4));
    }

    @Test
    void aCrowdIsCutToTheNearest() {
        List<Candidate<Integer>> crowd = new ArrayList<>();
        for (int i = 0; i < ConstellationMobs.MOST + 20; i++) crowd.add(new Candidate<>(i, new Vec3(0, 0, 20 + i), 1));
        Collections.reverse(crowd);
        List<Integer> kept = ConstellationMobs.pick(crowd, SOUTH, HALF_ANGLE);
        assertEquals(ConstellationMobs.MOST, kept.size());
        assertEquals(0, kept.getFirst());
        assertEquals(ConstellationMobs.MOST - 1, kept.getLast());
    }
}
