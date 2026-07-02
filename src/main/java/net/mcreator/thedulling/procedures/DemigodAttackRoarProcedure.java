package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class DemigodAttackRoarProcedure {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int ROAR_TOTAL_TICKS = 75;
   private static final int SOUND_DELAY_TICKS = 20;
   private static final int EFFECT_TICK = 40;
   private static final double ROAR_RADIUS = 64.0;
   private static final int SHAKE_TICKS = 60;
   private static final float SHAKE_INTENSITY = 1.15F;

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 0) {
               DemigodroarProcedure.execute(entity);
               if (entity instanceof LivingEntity le) {
                  le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 75, 255, false, false));
               }
            }

            if (t == 20) {
               AABB box = entity.getBoundingBox().inflate(64.0);
               sLevel.playSound(
                  null,
                  entity.blockPosition(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "demigodroar")),
                  SoundSource.HOSTILE,
                  10.0F,
                  1.0F
               );

               for (ServerPlayer p : sLevel.getEntitiesOfClass(ServerPlayer.class, box)) {
                  if (p.isAlive()) {
                     ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeS2CPacket(60, 1.15F));
                  }
               }
            }

            if (t == 40) {
               AABB box = entity.getBoundingBox().inflate(64.0);

               for (LivingEntity e : sLevel.getEntitiesOfClass(LivingEntity.class, box)) {
                  if (e.isAlive() && !e.getType().is(DULL_TAG)) {
                     e.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), 600, 0, false, true));
                     e.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.CONDEMNATION.get(), 600, 0, false, true));
                  }
               }
            }

            if (t >= 75) {
               pd.putInt("dg_attack", 0);
               pd.putInt("dg_last_attack", 1);
            }
         }
      }
   }
}
