package net.mcreator.thedulling.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class InfernoHandler {
   private static final String INFERNO_TICKS_KEY = "thedulling_inferno_ticks";
   private static final TagKey<Block> REPLACEABLE_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "replaceable"));

   private InfernoHandler() {
   }

   public static void applyInferno(LivingEntity entity, int durationTicks) {
      if (entity != null && durationTicks > 0) {
         CompoundTag data = entity.getPersistentData();
         int current = data.getInt("thedulling_inferno_ticks");
         if (durationTicks > current) {
            data.putInt("thedulling_inferno_ticks", durationTicks);
         }

         entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), durationTicks));
      }
   }

   public static int getInfernoTicks(LivingEntity entity) {
      return entity == null ? 0 : Math.max(0, entity.getPersistentData().getInt("thedulling_inferno_ticks"));
   }

   public static boolean hasInferno(LivingEntity entity) {
      return getInfernoTicks(entity) > 0;
   }

   public static void clearInferno(LivingEntity entity) {
      if (entity != null) {
         entity.getPersistentData().remove("thedulling_inferno_ticks");
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity entity = event.getEntity();
      Level level = entity.level();
      if (!level.isClientSide()) {
         int ticks = getInfernoTicks(entity);
         if (ticks > 0) {
            if (isFullySubmergedInWater(entity)) {
               extinguishInferno(entity, false);
            } else if (isFullySubmergedInPowderSnow(entity)) {
               meltPowderSnowAround(entity);
               extinguishInferno(entity, true);
            } else {
               entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), ticks));
               if (level instanceof ServerLevel sl && entity.getRandom().nextInt(12) == 0) {
                  double x = entity.getX();
                  double y = entity.getY() + 0.15;
                  double z = entity.getZ();
                  int count = 2 + entity.getRandom().nextInt(4);
                  sl.sendParticles(ParticleTypes.LAVA, x, y, z, count, 0.25, 0.1, 0.25, 0.02);
               }

               if (entity.tickCount % 10 == 0 && level instanceof ServerLevel sl) {
                  tryPlaceFire(sl, entity);
               }

               if (--ticks > 0) {
                  entity.getPersistentData().putInt("thedulling_inferno_ticks", ticks);
               } else {
                  entity.getPersistentData().remove("thedulling_inferno_ticks");
               }
            }
         }
      }
   }

   private static void extinguishInferno(LivingEntity entity, boolean fromPowderSnow) {
      clearInferno(entity);
      entity.clearFire();
      if (entity.level() instanceof ServerLevel sl) {
         sl.playSound(
            null,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            SoundEvents.GENERIC_EXTINGUISH_FIRE,
            SoundSource.PLAYERS,
            0.7F,
            1.4F + sl.random.nextFloat() * 0.2F
         );
      }
   }

   private static boolean isFullySubmergedInWater(LivingEntity entity) {
      return entity.isInWaterOrBubble() && entity.isEyeInFluid(FluidTags.WATER);
   }

   private static boolean isFullySubmergedInPowderSnow(LivingEntity entity) {
      Level level = entity.level();
      BlockPos feet = entity.blockPosition();
      BlockPos eye = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
      return level.getBlockState(feet).is(Blocks.POWDER_SNOW) && level.getBlockState(eye).is(Blocks.POWDER_SNOW);
   }

   private static void meltPowderSnowAround(LivingEntity entity) {
      if (entity.level() instanceof ServerLevel level) {
         int var12 = Mth.floor(entity.getBoundingBox().minX);
         int maxX = Mth.floor(entity.getBoundingBox().maxX);
         int minY = Mth.floor(entity.getBoundingBox().minY);
         int maxY = Mth.floor(entity.getBoundingBox().maxY + 0.25);
         int minZ = Mth.floor(entity.getBoundingBox().minZ);
         int maxZ = Mth.floor(entity.getBoundingBox().maxZ);

         for (int x = var12; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  BlockPos pos = new BlockPos(x, y, z);
                  if (level.getBlockState(pos).is(Blocks.POWDER_SNOW)) {
                     level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  }
               }
            }
         }
      }
   }

   private static void tryPlaceFire(ServerLevel level, LivingEntity entity) {
      BlockPos feetPos = entity.blockPosition();
      BlockState stateAtFeet = level.getBlockState(feetPos);
      if (level.getFluidState(feetPos).isEmpty()) {
         boolean isAir = stateAtFeet.isAir();
         boolean nonSolid = stateAtFeet.getCollisionShape(level, feetPos).isEmpty();
         boolean replaceable = stateAtFeet.canBeReplaced() || stateAtFeet.is(REPLACEABLE_TAG);
         boolean validTarget = isAir || nonSolid && replaceable;
         if (validTarget) {
            if (!stateAtFeet.is(Blocks.FIRE)) {
               BlockState fireState = BaseFireBlock.getState(level, feetPos);
               if (fireState != null && fireState.canSurvive(level, feetPos)) {
                  level.setBlock(feetPos, fireState, 3);
               }
            }
         }
      }
   }
}
