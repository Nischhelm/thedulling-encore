package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedullingmixin.EntityTypeCategoryAccessor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD
)
public class DullingEntityCategoryFix {
   @SubscribeEvent
   public static void onCommonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(() -> {
         forceWaterCategory((EntityType<?>)ThedullingModEntities.SEA_SHAMBLER.get(), MobCategory.WATER_AMBIENT);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.GLUTTON.get(), MobCategory.WATER_AMBIENT);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.FONTANUS.get(), MobCategory.WATER_AMBIENT);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.SUBJUGATOR.get(), MobCategory.WATER_CREATURE);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.SENTINEL.get(), MobCategory.WATER_CREATURE);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.SEAWALKER.get(), MobCategory.WATER_CREATURE);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.GULPER.get(), MobCategory.AXOLOTLS);
         forceWaterCategory((EntityType<?>)ThedullingModEntities.SALACIAN.get(), MobCategory.WATER_CREATURE);
      });
   }

   private static void forceWaterCategory(EntityType<?> type, MobCategory cat) {
      try {
         ((EntityTypeCategoryAccessor)type).thedulling$setCategory(cat);
      } catch (Throwable var3) {
         System.err.println("[TheDulling] Failed to patch MobCategory for " + type + " -> " + cat);
         var3.printStackTrace();
      }
   }
}
