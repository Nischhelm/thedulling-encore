package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.BonelingEntity;
import net.mcreator.thedulling.entity.SavageSkeletonEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class RodOfNecromancyMinionManager {
   public static final int ROD_MINION_DURATION_TICKS = 300;
   public static final int SAVAGE_MINION_DURATION_TICKS = 600;

   private RodOfNecromancyMinionManager() {
   }

   public static boolean spawnBonelingPack(ServerLevel level, ServerPlayer owner) {
      List<BlockPos> positions = findSummonPositions(level, owner, 3);
      if (positions.isEmpty()) {
         BlockPos fallback = owner.blockPosition();
         if (!isStandable(level, fallback)) {
            return false;
         }

         positions.add(fallback);
      }

      despawnOldMinions(owner, true);

      for (int i = 0; i < 3; i++) {
         BlockPos pos = positions.get(i % positions.size());
         BonelingEntity boneling = (BonelingEntity)((EntityType)ThedullingModEntities.BONELING.get()).create(level);
         if (boneling != null) {
            boneling.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, owner.getYRot(), 0.0F);
            boneling.makeNecromancyMinion(owner, 300);
            boneling.setCustomName(Component.literal(owner.getName().getString() + "'s Boneling"));
            boneling.setCustomNameVisible(true);
            boneling.setPersistenceRequired();
            level.addFreshEntity(boneling);
            spawnSmoke(level, boneling);
         }
      }

      playSummonSound(level, owner.blockPosition(), owner.getRandom());
      return true;
   }

   public static boolean spawnSavageSkeletonMinion(ServerLevel level, ServerPlayer owner) {
      List<BlockPos> positions = findSummonPositions(level, owner, 1);
      if (positions.isEmpty()) {
         BlockPos fallback = owner.blockPosition();
         if (!isStandable(level, fallback)) {
            return false;
         }

         positions.add(fallback);
      }

      despawnOldMinions(owner, true);
      BlockPos pos = positions.get(0);
      SavageSkeletonEntity savage = (SavageSkeletonEntity)((EntityType)ThedullingModEntities.SAVAGE_SKELETON.get()).create(level);
      if (savage == null) {
         return false;
      } else {
         savage.moveTo((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5, owner.getYRot(), 0.0F);
         savage.makeNecromancyMinion(owner, 600);
         savage.setCustomName(Component.literal(owner.getName().getString() + "'s Savage Skeleton"));
         savage.setCustomNameVisible(true);
         savage.setPersistenceRequired();
         level.addFreshEntity(savage);
         spawnSmoke(level, savage);
         playSummonSound(level, pos, owner.getRandom());
         return true;
      }
   }

   public static void despawnOldMinions(ServerPlayer owner, boolean smoke) {
      UUID ownerUUID = owner.getUUID();

      for (ServerLevel level : owner.server.getAllLevels()) {
         for (Entity entity : level.getAllEntities()) {
            if (entity instanceof BonelingEntity boneling && ownerUUID.equals(boneling.getNecroOwnerUUID())) {
               despawnEntity(level, boneling, smoke);
               continue;
            }

            if (entity instanceof SavageSkeletonEntity savage && savage.isNecromancyMinion() && ownerUUID.equals(savage.getNecroOwnerUUID())) {
               despawnEntity(level, savage, smoke);
            }
         }
      }
   }

   public static void commandOwnedMinions(ServerPlayer owner, LivingEntity target) {
      if (target != null && target.isAlive()) {
         if (!target.getUUID().equals(owner.getUUID())) {
            if (!isOwnedMinion(owner, target)) {
               UUID ownerUUID = owner.getUUID();

               for (ServerLevel level : owner.server.getAllLevels()) {
                  for (Entity entity : level.getAllEntities()) {
                     if (entity.level() == target.level()) {
                        if (entity instanceof BonelingEntity) {
                           BonelingEntity boneling = (BonelingEntity)entity;
                           if (ownerUUID.equals(boneling.getNecroOwnerUUID())) {
                              boneling.setTarget(target);
                              continue;
                           }
                        }

                        if (entity instanceof SavageSkeletonEntity) {
                           SavageSkeletonEntity savage = (SavageSkeletonEntity)entity;
                           if (savage.isNecromancyMinion() && ownerUUID.equals(savage.getNecroOwnerUUID())) {
                              savage.setTarget(target);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean isOwnedMinion(ServerPlayer owner, Entity entity) {
      UUID ownerUUID = owner.getUUID();
      if (entity instanceof BonelingEntity boneling) {
         return ownerUUID.equals(boneling.getNecroOwnerUUID());
      } else {
         return !(entity instanceof SavageSkeletonEntity savage) ? false : savage.isNecromancyMinion() && ownerUUID.equals(savage.getNecroOwnerUUID());
      }
   }

   public static boolean sameOwnerMinions(Entity a, Entity b) {
      UUID ownerA = getMinionOwnerUUID(a);
      UUID ownerB = getMinionOwnerUUID(b);
      return ownerA != null && ownerA.equals(ownerB);
   }

   public static UUID getMinionOwnerUUID(Entity entity) {
      if (entity instanceof BonelingEntity boneling) {
         return boneling.getNecroOwnerUUID();
      } else {
         if (entity instanceof SavageSkeletonEntity savage && savage.isNecromancyMinion()) {
            return savage.getNecroOwnerUUID();
         }

         return null;
      }
   }

   private static void despawnEntity(ServerLevel level, Entity entity, boolean smoke) {
      if (smoke) {
         spawnSmoke(level, entity);
      }

      entity.discard();
   }

   public static void spawnSmoke(ServerLevel level, Entity entity) {
      level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + (double)entity.getBbHeight() * 0.5, entity.getZ(), 24, 0.35, 0.45, 0.35, 0.03);
   }

   private static void playSummonSound(ServerLevel level, BlockPos pos, RandomSource random) {
      float pitch = 1.2F + random.nextFloat() * 0.1F;
      level.playSound(null, pos, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, pitch);
   }

   private static List<BlockPos> findSummonPositions(ServerLevel level, ServerPlayer player, int maxCount) {
      BlockPos origin = player.blockPosition();
      double yawRad = (double)player.getYRot() * Math.PI / 180.0;
      Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
      List<BlockPos> candidates = new ArrayList<>();

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            if (dx != 0 || dz != 0) {
               Vec3 offset = new Vec3((double)dx, 0.0, (double)dz).normalize();
               if (!(offset.dot(forward) < 0.0)) {
                  BlockPos base = origin.offset(dx, 0, dz);
                  if (isStandable(level, base)) {
                     candidates.add(base);
                  } else if (isStandable(level, base.below())) {
                     candidates.add(base.below());
                  } else if (isStandable(level, base.above())) {
                     candidates.add(base.above());
                  }
               }
            }
         }
      }

      Collections.shuffle(candidates);
      return (List<BlockPos>)(candidates.size() > maxCount ? new ArrayList<>(candidates.subList(0, maxCount)) : candidates);
   }

   private static boolean isStandable(ServerLevel level, BlockPos pos) {
      if (!level.getWorldBorder().isWithinBounds(pos)) {
         return false;
      } else {
         BlockPos below = pos.below();
         BlockState belowState = level.getBlockState(below);
         if (!belowState.isFaceSturdy(level, below, Direction.UP)) {
            return false;
         } else if (level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty()) {
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
               ? false
               : level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
         } else {
            return false;
         }
      }
   }
}
