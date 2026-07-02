package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.LevelAccessor;

public class StainEntityDiesProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z, Entity entity) {
      if (entity != null) {
         boolean var10000;
         label42: {
            if (entity instanceof LivingEntity _livEnt0 && _livEnt0.hasEffect((MobEffect)ThedullingModMobEffects.YVXZCURE.get())) {
               var10000 = true;
               break label42;
            }

            var10000 = false;
         }

         if (var10000 && !world.isClientSide() && world.getServer() != null) {
            world.getServer().getPlayerList().broadcastSystemMessage(Component.literal("CREATOR... YOU ARE SO BEAUTIFUL. "), false);
         }

         label36: {
            if (entity instanceof LivingEntity _livEnt2 && _livEnt2.hasEffect((MobEffect)ThedullingModMobEffects.YVXZCURE.get())) {
               var10000 = true;
               break label36;
            }

            var10000 = false;
         }

         if (!var10000) {
            if (!world.isClientSide() && world.getServer() != null) {
               world.getServer().getPlayerList().broadcastSystemMessage(Component.literal("FOOLISH HERETIC. DEATH IS NOT OUR END."), false);
            }

            ThedullingMod.queueServerWork(
               4000,
               () -> {
                  if (!world.isClientSide() && world.getServer() != null) {
                     world.getServer()
                        .getPlayerList()
                        .broadcastSystemMessage(Component.literal("WE RISE AGAIN, HERETIC. ONLY THAT WHICH IS GUARDED BY THE PRIEST CAN UNMAKE US."), false);
                  }

                  if (world instanceof ServerLevel _level) {
                     Entity entityToSpawn = ((EntityType)ThedullingModEntities.STAIN.get())
                        .spawn(_level, BlockPos.containing(x, y, z), MobSpawnType.MOB_SUMMONED);
                     if (entityToSpawn != null) {
                        entityToSpawn.setYRot(world.getRandom().nextFloat() * 360.0F);
                     }
                  }
               }
            );
         }
      }
   }
}
