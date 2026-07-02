package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.minecraft.world.entity.LivingEntity;

public interface ISycophantAttack {
   void start(SycophantEntity var1, LivingEntity var2);

   boolean tick(SycophantEntity var1);

   void finish(SycophantEntity var1);
}
