package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ThedullingDamageTypes;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class SweepingStormRadialEvents {
   private static final List<SweepingStormRadialEvents.PendingHit> QUEUE = new ArrayList<>();

   public static void queueRadialHits(ServerLevel level, Player attacker, float originalAttackDamage) {
      double radius = 3.0;
      double radiusSqr = 9.0;

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, attacker.getBoundingBox().inflate(3.0, 1.25, 3.0), e -> e.isAlive() && e != attacker && !attacker.isAlliedTo(e)
      )) {
         if (!(attacker.distanceToSqr(target) > 9.0)) {
            int delay = 4 + level.random.nextInt(9);
            QUEUE.add(
               new SweepingStormRadialEvents.PendingHit(
                  level, attacker.getUUID(), target.getId(), originalAttackDamage * 0.5F, level.getGameTime() + (long)delay
               )
            );
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!QUEUE.isEmpty()) {
            Iterator<SweepingStormRadialEvents.PendingHit> it = QUEUE.iterator();

            while (it.hasNext()) {
               SweepingStormRadialEvents.PendingHit hit = it.next();
               ServerLevel level = hit.level();
               if (level == null) {
                  it.remove();
               } else if (level.getGameTime() >= hit.executeGameTime()) {
                  it.remove();
                  Player attacker = level.getPlayerByUUID(hit.attackerUuid());
                  if (attacker != null && attacker.isAlive()) {
                     Entity e = level.getEntity(hit.targetId());
                     if (e instanceof LivingEntity) {
                        LivingEntity target = (LivingEntity)e;
                        if (target.isAlive()) {
                           Reference<DamageType> holder = level.registryAccess()
                              .registryOrThrow(Registries.DAMAGE_TYPE)
                              .getHolderOrThrow(ThedullingDamageTypes.SWEEPING_STORM_RADIAL);
                           DamageSource src = new DamageSource(holder, attacker, attacker);
                           target.hurt(src, hit.damage());
                           double x = target.getX();
                           double y = target.getY() + (double)target.getBbHeight() * 0.5;
                           double z = target.getZ();
                           level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
                           float pitch = 1.1F + level.random.nextFloat() * 0.2F;
                           level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, pitch);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static record PendingHit(ServerLevel level, UUID attackerUuid, int targetId, float damage, long executeGameTime) {
   }
}
