package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.minecraft.world.entity.LivingEntity;

public interface IColossusSpecial {
   int id();

   int durationTicks(ColossusEntity var1);

   void start(ColossusEntity var1, LivingEntity var2);

   boolean tick(ColossusEntity var1);

   void finish(ColossusEntity var1);
}
