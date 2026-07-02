package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.network.ApocalypseBeamPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class ApocalypseBeamManager {
   private static final Map<ResourceKey<Level>, Map<UUID, ApocalypseBeamManager.Instance>> ACTIVE = new HashMap<>();

   private ApocalypseBeamManager() {
   }

   public static void start(ServerLevel level, Vec3 origin) {
      start(level, origin, new ApocalypseBeamManager.Settings());
   }

   public static void start(ServerLevel level, Vec3 origin, ApocalypseBeamManager.Settings settings) {
      if (level != null && origin != null && settings != null) {
         ApocalypseBeamManager.Settings s = settings.copy();
         UUID id = UUID.randomUUID();
         ApocalypseBeamManager.Instance inst = new ApocalypseBeamManager.Instance(id, origin, s);
         ACTIVE.computeIfAbsent(level.dimension(), k -> new LinkedHashMap<>()).put(id, inst);
         ApocalypseBeamPackets.StartMessage msg = new ApocalypseBeamPackets.StartMessage(
            id,
            level.dimension().location(),
            origin.x,
            origin.y,
            origin.z,
            s.introTicks * 50,
            s.beamTicks * 50,
            s.riseHeight,
            s.maxSphereRadius,
            s.beamHeight,
            s.beamBaseRadius,
            s.beamTopRadius
         );

         for (ServerPlayer sp : level.players()) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), msg);
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            Map<UUID, ApocalypseBeamManager.Instance> map = ACTIVE.get(level.dimension());
            if (map != null && !map.isEmpty()) {
               Iterator<Entry<UUID, ApocalypseBeamManager.Instance>> it = map.entrySet().iterator();

               while (it.hasNext()) {
                  ApocalypseBeamManager.Instance inst = it.next().getValue();
                  tickInstance(level, inst);
                  inst.age++;
                  if (inst.age >= inst.settings.introTicks + inst.settings.beamTicks) {
                     triggerThunderstorm(level);
                     it.remove();
                  }
               }

               if (map.isEmpty()) {
                  ACTIVE.remove(level.dimension());
               }
            }
         }
      }
   }

   private static void tickInstance(ServerLevel level, ApocalypseBeamManager.Instance inst) {
      ApocalypseBeamManager.Settings s = inst.settings;
      if (inst.age < s.introTicks) {
         Vec3 center = getSphereCenter(inst);
         double targetRadius = s.introDestroyRadius;
         if (inst.age >= s.introTicks - 5) {
            targetRadius++;
         }

         destroySphereProgressive(level, inst, center, targetRadius);
      } else {
         int beamAge = inst.age - s.introTicks;
         if ((beamAge & 1) == 0) {
            destroyBeamColumnProgressive(level, inst);
         }
      }
   }

   private static Vec3 getSphereCenter(ApocalypseBeamManager.Instance inst) {
      ApocalypseBeamManager.Settings s = inst.settings;
      int age = inst.age;
      double riseT = Mth.clamp((double)(age - 5) / 20.0, 0.0, 1.0);
      return inst.origin.add(0.0, s.riseHeight * riseT, 0.0);
   }

   private static void destroySphereProgressive(ServerLevel level, ApocalypseBeamManager.Instance inst, Vec3 center, double targetRadius) {
      double inner = inst.sphereBreakProgress;
      if (!(inner >= targetRadius)) {
         double outer = Math.min(targetRadius, inner + inst.settings.sphereShellStep);
         double inner2 = inner * inner;
         double outer2 = outer * outer;
         MutableBlockPos mut = new MutableBlockPos();
         int minX = Mth.floor(center.x - outer);
         int maxX = Mth.floor(center.x + outer);
         int minY = Mth.floor(center.y - outer);
         int maxY = Mth.floor(center.y + outer);
         int minZ = Mth.floor(center.z - outer);
         int maxZ = Mth.floor(center.z + outer);

         for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  double dx = (double)x + 0.5 - center.x;
                  double dy = (double)y + 0.5 - center.y;
                  double dz = (double)z + 0.5 - center.z;
                  double dist2 = dx * dx + dy * dy + dz * dz;
                  if (!(dist2 > outer2) && !(dist2 < inner2)) {
                     mut.set(x, y, z);
                     eraseBlockOrFluid(level, mut);
                  }
               }
            }
         }

         inst.sphereBreakProgress = outer;
      }
   }

   private static void destroyBeamColumnProgressive(ServerLevel level, ApocalypseBeamManager.Instance inst) {
      ApocalypseBeamManager.Settings s = inst.settings;
      Vec3 base = inst.origin.add(0.0, s.riseHeight, 0.0);
      int beamAge = inst.age - s.introTicks;
      float totalBeamTicks = (float)s.beamTicks;
      float inT = Mth.clamp((float)beamAge / 5.0F, 0.0F, 1.0F);
      float outT = Mth.clamp((totalBeamTicks - (float)beamAge) / 5.0F, 0.0F, 1.0F);
      float envelope = Math.min(inT, outT);
      envelope = envelope * envelope * (3.0F - 2.0F * envelope);
      int currentBeamHeight = Math.max(0, Mth.floor((float)s.beamHeight * envelope));
      float currentBaseRadius = s.beamBaseRadius * envelope;
      float currentTopRadius = s.beamTopRadius * envelope;
      if (currentBeamHeight > 0 && !(currentBaseRadius <= 0.01F)) {
         double ringInner = inst.beamBreakProgress;
         double ringOuter = Math.min((double)currentBaseRadius, ringInner + s.beamShellStep);
         if (!(ringOuter <= ringInner + 1.0E-4)) {
            int minY = Mth.clamp(Mth.floor(base.y), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
            int maxY = Mth.clamp(minY + currentBeamHeight - 1, level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
            int totalYCount = maxY - minY + 1;
            if (totalYCount > 0) {
               int cx = Mth.floor(base.x);
               int cz = Mth.floor(base.z);
               MutableBlockPos mut = new MutableBlockPos();
               RandomSource rand = level.random;
               int yCursor = Mth.clamp(inst.beamYCursor, 0, totalYCount - 1);
               int slicesDone = 0;
               boolean completedSweep = false;

               while (slicesDone < s.beamYSlicesPerPulse) {
                  int y = minY + yCursor;
                  double frac = totalYCount <= 1 ? 0.0 : (double)yCursor / (double)(totalYCount - 1);
                  double radiusAtY = Mth.lerp(frac, (double)currentBaseRadius, (double)currentTopRadius);
                  if (radiusAtY > ringInner) {
                     double sliceInner = Math.min(radiusAtY, ringInner);
                     double sliceOuter = Math.min(radiusAtY, ringOuter);
                     if (sliceOuter > sliceInner + 1.0E-4) {
                        destroyBeamSlice(level, cx, cz, y, sliceInner, sliceOuter, mut, rand, base.x, base.z);
                     }
                  }

                  slicesDone++;
                  if (++yCursor >= totalYCount) {
                     yCursor = 0;
                     completedSweep = true;
                     break;
                  }
               }

               inst.beamYCursor = yCursor;
               if (completedSweep) {
                  inst.beamYCursor = 0;
                  inst.beamBreakProgress = ringOuter;
               }
            }
         }
      }
   }

   private static void destroyBeamSlice(
      ServerLevel level, int cx, int cz, int y, double innerRadius, double outerRadius, MutableBlockPos mut, RandomSource rand, double fxX, double fxZ
   ) {
      int ir = Mth.ceil(outerRadius);
      double inner2 = innerRadius * innerRadius;
      double outer2 = outerRadius * outerRadius;

      for (int dx = -ir; dx <= ir; dx++) {
         for (int dz = -ir; dz <= ir; dz++) {
            double dist2 = ((double)dx + 0.5) * ((double)dx + 0.5) + ((double)dz + 0.5) * ((double)dz + 0.5);
            if (!(dist2 > outer2) && !(dist2 < inner2)) {
               mut.set(cx + dx, y, cz + dz);
               if (canBeamAffect(level, mut) && eraseBlockOrFluid(level, mut)) {
                  Vec3 tipFx = new Vec3(fxX, (double)y + 0.5, fxZ);
                  playBeamBreakFx(level, tipFx, rand);
               }
            }
         }
      }
   }

   private static boolean canBeamAffect(ServerLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else if (!level.getFluidState(pos).isEmpty()) {
         return true;
      } else {
         BlockState state = level.getBlockState(pos);
         return state.isAir() ? false : state.getDestroySpeed(level, pos) >= 0.0F;
      }
   }

   private static boolean eraseBlockOrFluid(ServerLevel level, BlockPos pos) {
      if (level.isOutsideBuildHeight(pos)) {
         return false;
      } else if (!level.getFluidState(pos).isEmpty()) {
         return level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
      } else {
         BlockState state = level.getBlockState(pos);
         if (state.isAir()) {
            return false;
         } else {
            return state.getDestroySpeed(level, pos) < 0.0F ? false : level.destroyBlock(pos, false);
         }
      }
   }

   private static void playStartSound(ServerLevel level, Vec3 pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "apocalypse"));
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, 2.0F, 1.0F);
      }
   }

   private static void playBeamBreakFx(ServerLevel level, Vec3 pos, RandomSource rand) {
      level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.7F, 0.5F + rand.nextFloat() * 0.1F);
      level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
      level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 4, 0.15, 0.15, 0.15, 0.02);
   }

   private static void triggerThunderstorm(ServerLevel level) {
      int duration = 6000 + level.random.nextInt(6001);
      level.setWeatherParameters(0, duration, true, true);
   }

   private static final class Instance {
      final UUID id;
      final Vec3 origin;
      final ApocalypseBeamManager.Settings settings;
      int age;
      double sphereBreakProgress;
      double beamBreakProgress;
      int beamYCursor;

      Instance(UUID id, Vec3 origin, ApocalypseBeamManager.Settings settings) {
         this.id = id;
         this.origin = origin;
         this.settings = settings;
         this.age = 0;
         this.sphereBreakProgress = 0.0;
         this.beamBreakProgress = 0.0;
         this.beamYCursor = 0;
      }
   }

   public static final class Settings {
      public int introTicks = 100;
      public int beamTicks = 300;
      public double riseHeight = 2.0;
      public float maxSphereRadius = 1.0F;
      public int beamHeight = 320;
      public float beamBaseRadius = 2.4F;
      public float beamTopRadius = 0.5F;
      public double introDestroyRadius = 3.0;
      public double sphereShellStep = 0.65;
      public double beamShellStep = 0.45;
      public int beamYSlicesPerPulse = 20;

      public ApocalypseBeamManager.Settings introTicks(int v) {
         this.introTicks = Math.max(1, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamTicks(int v) {
         this.beamTicks = Math.max(1, v);
         return this;
      }

      public ApocalypseBeamManager.Settings riseHeight(double v) {
         this.riseHeight = v;
         return this;
      }

      public ApocalypseBeamManager.Settings maxSphereRadius(float v) {
         this.maxSphereRadius = Math.max(0.05F, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamHeight(int v) {
         this.beamHeight = Math.max(8, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamBaseRadius(float v) {
         this.beamBaseRadius = Math.max(0.25F, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamTopRadius(float v) {
         this.beamTopRadius = Math.max(0.1F, v);
         return this;
      }

      public ApocalypseBeamManager.Settings introDestroyRadius(double v) {
         this.introDestroyRadius = Math.max(0.0, v);
         return this;
      }

      public ApocalypseBeamManager.Settings sphereShellStep(double v) {
         this.sphereShellStep = Math.max(0.1, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamShellStep(double v) {
         this.beamShellStep = Math.max(0.1, v);
         return this;
      }

      public ApocalypseBeamManager.Settings beamYSlicesPerPulse(int v) {
         this.beamYSlicesPerPulse = Math.max(1, v);
         return this;
      }

      ApocalypseBeamManager.Settings copy() {
         ApocalypseBeamManager.Settings c = new ApocalypseBeamManager.Settings();
         c.introTicks = this.introTicks;
         c.beamTicks = this.beamTicks;
         c.riseHeight = this.riseHeight;
         c.maxSphereRadius = this.maxSphereRadius;
         c.beamHeight = this.beamHeight;
         c.beamBaseRadius = this.beamBaseRadius;
         c.beamTopRadius = this.beamTopRadius;
         c.introDestroyRadius = this.introDestroyRadius;
         c.sphereShellStep = this.sphereShellStep;
         c.beamShellStep = this.beamShellStep;
         c.beamYSlicesPerPulse = this.beamYSlicesPerPulse;
         return c;
      }
   }
}
