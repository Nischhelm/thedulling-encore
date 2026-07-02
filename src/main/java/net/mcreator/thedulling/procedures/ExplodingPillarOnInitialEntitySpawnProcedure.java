package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.entity.ExplodingPillarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraftforge.registries.ForgeRegistries;

public class ExplodingPillarOnInitialEntitySpawnProcedure {
   public static void execute(LevelAccessor world, double x, double y, double z, Entity entity) {
      if (entity != null) {
         if (entity instanceof ExplodingPillarEntity) {
            ((ExplodingPillarEntity)entity).setAnimation("spawn");
         }

         if (world instanceof Level _level) {
            if (!_level.isClientSide()) {
               _level.playSound(
                  null,
                  BlockPos.containing(x, y, z),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "pillar")),
                  SoundSource.HOSTILE,
                  0.5F,
                  1.0F
               );
            } else {
               _level.playLocalSound(
                  x, y, z, (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "pillar")), SoundSource.HOSTILE, 0.5F, 1.0F, false
               );
            }
         }

         ThedullingMod.queueServerWork(39, () -> {
            if (world instanceof Level _levelx && !_levelx.isClientSide()) {
               _levelx.explode(null, x, y, z, 2.0F, ExplosionInteraction.MOB);
            }

            if (entity instanceof LivingEntity _entity) {
               _entity.setHealth(0.0F);
            }
         });
      }
   }
}
