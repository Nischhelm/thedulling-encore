package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.ShadowSearcherEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ForlornGrowthSpawnHijackEvent {
   private static final ResourceLocation FORLORN_GROWTH_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "forlorn_growth");

   @SubscribeEvent
   public static void onFinalizeSpawn(FinalizeSpawn event) {
      Mob original = event.getEntity();
      if (original != null) {
         if (original.level() instanceof ServerLevel serverLevel) {
            if (original.getType() != ThedullingModEntities.SHADOW_SEARCHER.get()) {
               MobSpawnType spawnType = event.getSpawnType();
               if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
                  BlockPos spawnPos = original.blockPosition();
                  BlockPos belowPos = spawnPos.below();
                  boolean inForlornGrowth = serverLevel.getBiome(spawnPos).unwrapKey().map(key -> key.location().equals(FORLORN_GROWTH_ID)).orElse(false);
                  if (inForlornGrowth) {
                     if (serverLevel.getBlockState(belowPos).is((Block)ThedullingModBlocks.DISMYLIUM.get())) {
                        if (!serverLevel.random.nextBoolean()) {
                           if (hasClearHeadHeight(serverLevel, spawnPos, 5)) {
                              ShadowSearcherEntity replacement = (ShadowSearcherEntity)((EntityType)ThedullingModEntities.SHADOW_SEARCHER.get())
                                 .create(serverLevel);
                              if (replacement != null) {
                                 replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
                                 replacement.finalizeSpawn(serverLevel, event.getDifficulty(), spawnType, null, null);
                                 event.setSpawnCancelled(true);
                                 serverLevel.addFreshEntity(replacement);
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

   private static boolean hasClearHeadHeight(ServerLevel level, BlockPos basePos, int requiredBlocks) {
      for (int i = 0; i < requiredBlocks; i++) {
         BlockPos checkPos = basePos.above(i);
         BlockState state = level.getBlockState(checkPos);
         FluidState fluid = level.getFluidState(checkPos);
         if (!state.isAir() && !state.canBeReplaced()) {
            return false;
         }

         if (!fluid.isEmpty()) {
            return false;
         }
      }

      return true;
   }
}
