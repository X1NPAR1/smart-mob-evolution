package com.smartmobevolution.mixin;

import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@link MobEntity}'s protected {@code goalSelector} field so the goal injector can
 * register evolved goals from outside the entity package. Read-only accessor — no behaviour is
 * modified, keeping the mixin footprint minimal per the surgical-mixin strategy.
 */
@Mixin(MobEntity.class)
public interface MobEntityAccessor {

    @Accessor("goalSelector")
    GoalSelector sme$getGoalSelector();
}
