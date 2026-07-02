package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class LanceOfErebusBeamManager {
   private static final List<LanceOfErebusBeamManager.Instance> ACTIVE = new LinkedList<>();
   private static final int BEAM_DURATION_TICKS = 30;
   private static final double BEAM_LENGTH = 42.0;
   private static final double DAMAGE_RADIUS = 1.0;
   private static final float DAMAGE = 2.0F;
   private static final float EXPLOSION_POWER = 0.75F;
   private static final double SCREEN_SHAKE_RANGE = 64.0;
   private static final float SCREEN_SHAKE_INTENSITY = 1.15F;

   private LanceOfErebusBeamManager() {
   }

   public static boolean isActive(ServerPlayer player) {
      if (player == null) {
         return false;
      } else {
         UUID id = player.getUUID();

         for (LanceOfErebusBeamManager.Instance instance : ACTIVE) {
            if (instance.ownerId.equals(id)) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean start(ServerPlayer player) {
      if (player == null || !(player.level() instanceof ServerLevel level) || !player.isAlive()) {
         return false;
      } else if (isActive(player)) {
         return false;
      } else {
         Vec3 dir = player.getLookAngle();
         if (dir.lengthSqr() < 1.0E-6) {
            return false;
         } else {
            dir = dir.normalize();
            Vec3 start = player.position().add(0.0, (double)player.getEyeHeight() - 0.1, 0.0).add(dir.scale(0.75));
            Vec3 end = start.add(dir.scale(42.0));
            playBeamStartEffects(level, player, start, end, dir);
            ACTIVE.add(new LanceOfErebusBeamManager.Instance(level, player, start, end));
            return true;
         }
      }
   }

   private static void playBeamStartEffects(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end, Vec3 dir) {
      sendShakeNearby(level, start, 30, 1.15F);
      SoundEvent beamSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbingbeam"));
      if (beamSound != null) {
         level.playSound(null, start.x, start.y, start.z, beamSound, player.getSoundSource(), 2.0F, 0.9F + level.random.nextFloat() * 0.2F);
      }

      KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.beam(start, end, 30, 1.0F, level.random.nextLong()));

      for (int i = 1; i <= 3; i++) {
         Vec3 torusCenter = start.add(dir.scale((double)i));
         KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.torus(torusCenter, torusCenter.add(dir), 30, 1.1F + (float)i * 0.18F, level.random.nextLong()));
      }
   }

   private static void sendShakeNearby(ServerLevel level, Vec3 pos, int ticks, float intensity) {
      double rangeSqr = 4096.0;

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         Iterator<LanceOfErebusBeamManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            LanceOfErebusBeamManager.Instance instance = iterator.next();
            if (!instance.tick()) {
               iterator.remove();
            }
         }
      }
   }

   private static final class Instance {
      private final ServerLevel level;
      private final UUID ownerId;
      private final Vec3 beamStart;
      private final Vec3 beamEnd;
      private int tick = 0;

      private Instance(ServerLevel level, ServerPlayer owner, Vec3 beamStart, Vec3 beamEnd) {
         this.level = level;
         this.ownerId = owner.getUUID();
         this.beamStart = beamStart;
         this.beamEnd = beamEnd;
      }

      private boolean tick() {
         if (this.level.getEntity(this.ownerId) instanceof LivingEntity owner && owner.isAlive()) {
            this.tick++;
            if (this.tick % 2 == 0) {
               KerAttackUtil.applyBeamDamage(this.level, owner, this.beamStart, this.beamEnd, 1.0, 2.0F, true, false);
            }

            Vec3 tip = KerAttackUtil.traceBeamTip(this.level, owner, this.beamStart, this.beamEnd);
            this.level.explode(owner, tip.x, tip.y, tip.z, 0.75F, ExplosionInteraction.MOB);
            return this.tick < 30;
         }

         return false;
      }
   }
}
