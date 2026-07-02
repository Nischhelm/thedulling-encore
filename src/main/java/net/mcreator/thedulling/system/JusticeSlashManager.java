package net.mcreator.thedulling.system;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public final class JusticeSlashManager {
   private static final ResourceLocation JUSTICE_DAMAGE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "justice_damage");
   private static final int STEPS = 12;
   private static final double STEP_DIST = 1.0;
   private static final float WAVE_DAMAGE = 5.0F;
   private static final double HIT_RADIUS = 1.0;
   private static final long WAVE_COOLDOWN_TICKS = 10L;
   private static final String WAVE_CD_UNTIL = "thedulling:justice_wave_cd_until";
   private static final String WAVE_LAST_TICK = "thedulling:justice_wave_last_tick";
   private static final List<JusticeSlashManager.WaveTask> TASKS = new ArrayList<>();

   private JusticeSlashManager() {
   }

   public static void tryStartWave(ServerLevel level, LivingEntity owner) {
      tryStartWave(level, owner, true);
   }

   public static void tryStartWave(ServerLevel level, LivingEntity owner, boolean consumeCooldown) {
      if (owner instanceof Player p) {
         long now = level.getGameTime();
         if (p.getPersistentData().getLong("thedulling:justice_wave_last_tick") == now) {
            return;
         }

         float charge = p.getAttackStrengthScale(0.0F);
         if (charge < 0.999F) {
            return;
         }

         long until = p.getPersistentData().getLong("thedulling:justice_wave_cd_until");
         if (until > now) {
            return;
         }

         if (consumeCooldown) {
            p.resetAttackStrengthTicker();
         }

         p.getPersistentData().putLong("thedulling:justice_wave_cd_until", now + 10L);
         p.getPersistentData().putLong("thedulling:justice_wave_last_tick", now);
      }

      Vec3 dir = owner.getLookAngle();
      if (!(dir.lengthSqr() < 1.0E-6)) {
         dir = dir.normalize();
         Vec3 origin = owner.getEyePosition().subtract(0.0, (double)owner.getBbHeight() * 0.35, 0.0);
         JusticeSlashManager.WaveTask t = new JusticeSlashManager.WaveTask();
         t.dim = level.dimension();
         t.ownerId = owner.getId();
         t.origin = origin;
         t.dir = dir;
         t.step = 0;
         t.nextTick = level.getGameTime();
         TASKS.add(t);
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.level instanceof ServerLevel level) {
            if (!TASKS.isEmpty()) {
               long now = level.getGameTime();
               Iterator<JusticeSlashManager.WaveTask> it = TASKS.iterator();

               while (it.hasNext()) {
                  JusticeSlashManager.WaveTask t = it.next();
                  if (t.dim == level.dimension() && t.nextTick <= now) {
                     if (level.getEntity(t.ownerId) instanceof LivingEntity owner && owner.isAlive()) {
                        int nextStep = t.step + 1;
                        if (nextStep > 12) {
                           it.remove();
                           continue;
                        }

                        Vec3 pos = t.origin.add(t.dir.scale((double)nextStep * 1.0));
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
                        level.playSound(
                           null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.75F, 0.9F + level.random.nextFloat() * 0.2F
                        );
                        AABB box = new AABB(pos.x - 1.0, pos.y - 1.0, pos.z - 1.0, pos.x + 1.0, pos.y + 1.0, pos.z + 1.0);
                        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, lex -> lex.isAlive() && lex != owner);
                        if (!victims.isEmpty()) {
                           DamageSource src = justiceWaveSource(level, owner);

                           for (LivingEntity le : victims) {
                              if (t.alreadyHit.add(le.getUUID())) {
                                 le.hurt(src, 5.0F);
                              }
                           }
                        }

                        t.step = nextStep;
                        t.nextTick = now + 1L;
                        continue;
                     }

                     it.remove();
                  }
               }
            }
         }
      }
   }

   private static DamageSource justiceWaveSource(ServerLevel level, LivingEntity owner) {
      Reference<DamageType> holder = level.registryAccess()
         .registryOrThrow(Registries.DAMAGE_TYPE)
         .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, JUSTICE_DAMAGE_ID));
      return new DamageSource(holder, null, owner);
   }

   public static DamageSource justiceMeleeSource(ServerLevel level, LivingEntity owner) {
      Reference<DamageType> holder = level.registryAccess()
         .registryOrThrow(Registries.DAMAGE_TYPE)
         .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, JUSTICE_DAMAGE_ID));
      return new DamageSource(holder, owner, owner);
   }

   private static final class WaveTask {
      ResourceKey<Level> dim;
      int ownerId;
      Vec3 origin;
      Vec3 dir;
      int step;
      long nextTick;
      final Set<UUID> alreadyHit = new HashSet<>();
   }
}
