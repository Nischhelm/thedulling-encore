package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ShadowEchoStrikeManager {
   private static final List<ShadowEchoStrikeManager.PendingEcho> PENDING = new ArrayList<>();

   private ShadowEchoStrikeManager() {
   }

   public static void scheduleEcho(ServerLevel level, LivingEntity attacker, LivingEntity victim, float damage, int delayTicks) {
      if (level != null && attacker != null && victim != null) {
         if (!(damage <= 0.0F)) {
            PENDING.add(new ShadowEchoStrikeManager.PendingEcho(level.dimension(), attacker.getUUID(), victim.getUUID(), damage, Math.max(1, delayTicks)));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!PENDING.isEmpty()) {
            Iterator<ShadowEchoStrikeManager.PendingEcho> iterator = PENDING.iterator();

            while (iterator.hasNext()) {
               ShadowEchoStrikeManager.PendingEcho echo = iterator.next();
               echo.ticksLeft--;
               if (echo.ticksLeft <= 0) {
                  iterator.remove();
                  ServerLevel level = event.getServer().getLevel(echo.dimension);
                  if (level != null) {
                     Entity attackerEntity = level.getEntity(echo.attackerId);
                     Entity victimEntity = level.getEntity(echo.victimId);
                     if (attackerEntity instanceof LivingEntity) {
                        LivingEntity attacker = (LivingEntity)attackerEntity;
                        if (victimEntity instanceof LivingEntity) {
                           LivingEntity victim = (LivingEntity)victimEntity;
                           if (attacker.isAlive() && !attacker.isRemoved() && victim.isAlive() && !victim.isRemoved()) {
                              double x = victim.getX();
                              double y = victim.getY() + (double)victim.getBbHeight() * 0.5;
                              double z = victim.getZ();
                              level.sendParticles(ParticleTypes.SWEEP_ATTACK, x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
                              SoundSource soundSource = attacker instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE;
                              level.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, soundSource, 0.8F, 0.5F);
                              if (attacker instanceof Player player) {
                                 victim.hurt(player.damageSources().playerAttack(player), echo.damage);
                              } else {
                                 victim.hurt(attacker.damageSources().mobAttack(attacker), echo.damage);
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

   private static final class PendingEcho {
      private final ResourceKey<Level> dimension;
      private final UUID attackerId;
      private final UUID victimId;
      private final float damage;
      private int ticksLeft;

      private PendingEcho(ResourceKey<Level> dimension, UUID attackerId, UUID victimId, float damage, int ticksLeft) {
         this.dimension = dimension;
         this.attackerId = attackerId;
         this.victimId = victimId;
         this.damage = damage;
         this.ticksLeft = ticksLeft;
      }
   }
}
