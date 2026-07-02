package net.mcreator.thedullingmixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({LivingEntity.class})
public interface LivingEntityExperienceInvoker {
   @Invoker("getExperienceReward")
   int thedulling$invokeGetExperienceReward();
}
