package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.ProphetEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ProphetDeathDullnodeHandler {
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int DULLNODE_POINT_COST = 15;
   private static final double MIN_DEAD_MAX_HEALTH = 10.0;
   private static final double PROPHET_RANGE = 16.0;

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (dead != null) {
         if (dead.level() instanceof ServerLevel level) {
            if (DullingWorldData.usesChunkSystem(level)) {
               if (!dead.getType().is(DULL_TYPES)) {
                  if (!((double)dead.getMaxHealth() <= 10.0)) {
                     BlockPos pos = dead.blockPosition();
                     AABB box = new AABB(pos).inflate(16.0);
                     if (!level.getEntitiesOfClass(ProphetEntity.class, box).isEmpty()) {
                        if (canSpendWithoutDroppingCurrentTier(level, 15)) {
                           BlockState existing = level.getBlockState(pos);
                           if (existing.getCollisionShape(level, pos).isEmpty()) {
                              boolean placed = level.setBlock(pos, ((Block)ThedullingModBlocks.DULLNODE.get()).defaultBlockState(), 3);
                              if (placed) {
                                 DullingPointsData.get(level).removePoints(level, 15);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean canSpendWithoutDroppingCurrentTier(ServerLevel level, int cost) {
      if (cost <= 0) {
         return true;
      } else {
         DullingWorldData worldData = DullingWorldData.get(level);
         DullingPointsData pointsData = DullingPointsData.get(level);
         int currentTier = worldData.getInfectionTier(level);
         int currentPoints = pointsData.getPoints(level);
         int requiredForCurrentTier = DullingWorldData.getPointRequirementForTier(currentTier);
         return currentPoints >= cost && currentPoints - cost >= requiredForCurrentTier;
      }
   }
}
