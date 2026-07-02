package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raid.RaiderType;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

public final class ThedullingRaiders {
   public static RaiderType STRATAGER;

   private ThedullingRaiders() {
   }

   public static void init(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> STRATAGER = RaiderType.create("stratager", (EntityType)ThedullingModEntities.STRATAGER.get(), new int[]{0, 0, 0, 1, 0, 1, 0, 1}));
   }
}
