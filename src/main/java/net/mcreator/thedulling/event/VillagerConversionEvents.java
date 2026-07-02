package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.VillageEaterEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class VillagerConversionEvents {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   private VillagerConversionEvents() {
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity() instanceof Villager villager) {
         if (villager.level() instanceof ServerLevel level) {
            if (!villager.isRemoved() && villager.isAlive()) {
               Entity attacker = event.getSource().getEntity();
               if (attacker != null && attacker.getType().is(DULL_TAG)) {
                  VillageEaterEntity eater = (VillageEaterEntity)((EntityType)ThedullingModEntities.VILLAGE_EATER.get()).create(level);
                  if (eater != null) {
                     eater.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
                     eater.setYHeadRot(villager.getYHeadRot());
                     eater.yBodyRot = villager.yBodyRot;
                     eater.finalizeSpawn(level, level.getCurrentDifficultyAt(villager.blockPosition()), MobSpawnType.CONVERSION, null, null);
                     level.addFreshEntity(eater);
                     villager.discard();
                  }
               }
            }
         }
      }
   }
}
