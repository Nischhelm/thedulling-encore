package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.DemigodEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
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
public final class DemigodDivineCrystalPassive {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final double RADIUS = 32.0;
   private static final double RADIUS_SQ = 1024.0;

   private DemigodDivineCrystalPassive() {
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim != null) {
         if (victim.level() instanceof ServerLevel sl) {
            if (!victim.getType().is(DULL_TAG)) {
               if (!(victim.getMaxHealth() <= 4.0F)) {
                  AABB box = victim.getBoundingBox().inflate(32.0);
                  boolean nearDemigod = !sl.getEntitiesOfClass(DemigodEntity.class, box, dg -> dg.isAlive() && dg.distanceToSqr(victim) <= 1024.0).isEmpty();
                  if (nearDemigod) {
                     BlockPos pos = victim.blockPosition();
                     BlockState at = sl.getBlockState(pos);
                     if (at.getFluidState().isEmpty()) {
                        if (at.isAir() || at.getCollisionShape(sl, pos).isEmpty()) {
                           if (!at.is((Block)ThedullingModBlocks.DIVINE_CRYSTAL_CORE.get())) {
                              sl.setBlock(pos, ((Block)ThedullingModBlocks.DIVINE_CRYSTAL_CORE.get()).defaultBlockState(), 3);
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
