package games.brennan.dungeonperks.perks.effects.warlock;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * Points a converted mob at an enemy, or calls it off. Hoglins, zoglins, piglins and breezes read their
 * target from their brain's memory and ignore {@link Mob#setTarget}, so both are written.
 */
final class ConvertTargets {

    private ConvertTargets() {}

    /** Makes the mob forget whoever it was after, and stop walking to them. */
    static void letGo(Mob mob) {
        mob.setTarget(null);
        mob.setAggressive(false);
        Brain<?> brain = mob.getBrain(); // erasing a memory the mob doesn't have does nothing
        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        brain.eraseMemory(MemoryModuleType.UNIVERSAL_ANGER);
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        mob.getNavigation().stop();
    }

    /** Sends the mob at {@code enemy}, unless a {@link LivingChangeTargetEvent} listener refuses. */
    static void fight(Mob mob, LivingEntity enemy) {
        mob.setTarget(enemy);
        Brain<?> brain = mob.getBrain();
        if (!brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) return;
        LivingChangeTargetEvent event = CommonHooks.onLivingChangeTarget(mob, enemy,
            LivingChangeTargetEvent.LivingTargetType.BEHAVIOR_TARGET);
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (event.isCanceled() || target == null) return;
        brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
        brain.setMemory(MemoryModuleType.ANGRY_AT, target.getUUID()); // piglins drop a target they aren't angry at
    }
}
