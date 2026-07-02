package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DefenseWaveManager {
   public static final int TELEGRAPH_TICKS = 20;
   public static final int BLAST_TICKS = 20;
   public static final int TOTAL_TICKS = 40;
   public static final double TELEGRAPH_RADIUS = 24.0;
   public static final double TELEGRAPH_RING_THICKNESS = 1.0;
   public static final double BLAST_MAX_RADIUS = 9.0;
   public static final float BLAST_DAMAGE = 20.0F;
   private static final double FX_PACKET_RANGE = 160.0;
   private static final double FX_PACKET_RANGE_SQR = 25600.0;
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final TagKey<Block> REPLACEABLE_BLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "replaceable"));
   private static final ResourceKey<DamageType> ENERGYWAVE_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "energywave_damage")
   );
   private static final Map<ResourceKey<Level>, List<DefenseWaveManager.ActiveWave>> ACTIVE_BY_DIMENSION = new HashMap<>();

   private DefenseWaveManager() {
   }

   public static void start(ServerLevel level, Vec3 origin) {
      start(level, origin, null);
   }

   public static void start(ServerLevel level, Vec3 origin, Entity owner) {
      DefenseWaveManager.ActiveWave wave = new DefenseWaveManager.ActiveWave(
         UUID.randomUUID(), origin, owner == null ? null : owner.getUUID(), level.dimension(), level.getGameTime()
      );
      ACTIVE_BY_DIMENSION.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(wave);
      playStartSound(level, origin);
      sendFxPacket(level, wave);
   }

   private static void playStartSound(ServerLevel level, Vec3 origin) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "defensewave"));
      if (sound != null) {
         float pitch = 0.96F + level.random.nextFloat() * 0.1F;
         level.playSound(null, origin.x, origin.y, origin.z, sound, SoundSource.HOSTILE, 2.0F, pitch);
      }
   }

   private static void sendFxPacket(ServerLevel level, DefenseWaveManager.ActiveWave wave) {
      for (ServerPlayer player : level.players()) {
         if (!(player.distanceToSqr(wave.origin) > 25600.0)) {
            DullingNetwork.CHANNEL
               .send(
                  PacketDistributor.PLAYER.with(() -> player),
                  new DefenseWaveStartS2CPacket(wave.id, level.dimension().location(), wave.origin.x, wave.origin.y, wave.origin.z, wave.startGameTime)
               );
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<DefenseWaveManager.ActiveWave> active = ACTIVE_BY_DIMENSION.get(level.dimension());
            if (active != null && !active.isEmpty()) {
               Iterator<DefenseWaveManager.ActiveWave> it = active.iterator();

               while (it.hasNext()) {
                  DefenseWaveManager.ActiveWave wave = it.next();
                  wave.tick(level);
                  if (wave.finished()) {
                     it.remove();
                  }
               }

               if (active.isEmpty()) {
                  ACTIVE_BY_DIMENSION.remove(level.dimension());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      ACTIVE_BY_DIMENSION.clear();
   }

   private static boolean canAffect(LivingEntity entity, UUID ownerUuid) {
      if (entity == null || !entity.isAlive() || entity.isRemoved()) {
         return false;
      } else if (ownerUuid != null && ownerUuid.equals(entity.getUUID())) {
         return false;
      } else if (entity.getType().is(DULL_ENTITY_TAG)) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         return true;
      }
   }

   private static DamageSource makeDamageSource(ServerLevel level, Entity owner) {
      Holder<DamageType> holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ENERGYWAVE_DAMAGE);
      return owner == null ? new DamageSource(holder) : new DamageSource(holder, owner);
   }

   private static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static double blastFrontRadiusForTick(int blastTick) {
      float progress = (float)(blastTick + 1) / 20.0F;
      return 9.0 * (double)easeOutCubic(progress);
   }

   private static int shellForDistance(double distance) {
      for (int i = 0; i < 20; i++) {
         if (distance <= blastFrontRadiusForTick(i)) {
            return i;
         }
      }

      return 19;
   }

   private static boolean shouldProcessBlock(BlockState state, FluidState fluid) {
      return state.is(REPLACEABLE_BLOCK_TAG) ? true : !fluid.isEmpty();
   }

   private static void clearOrBreakBlock(ServerLevel level, BlockPos pos, Entity owner) {
      BlockState state = level.getBlockState(pos);
      FluidState fluid = level.getFluidState(pos);
      if (!state.isAir() || !fluid.isEmpty()) {
         if (state.is(REPLACEABLE_BLOCK_TAG)) {
            level.destroyBlock(pos, false, owner);
            state = level.getBlockState(pos);
            fluid = level.getFluidState(pos);
         }

         if (!fluid.isEmpty()) {
            if (state.hasProperty(BlockStateProperties.WATERLOGGED) && Boolean.TRUE.equals(state.getValue(BlockStateProperties.WATERLOGGED))) {
               level.setBlock(pos, (BlockState)state.setValue(BlockStateProperties.WATERLOGGED, Boolean.FALSE), 3);
            } else {
               if (state.getBlock() instanceof LiquidBlock || state.isAir() || state.canBeReplaced()) {
                  level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
               }
            }
         }
      }
   }

   private static final class ActiveWave {
      private final UUID id;
      private final Vec3 origin;
      private final UUID ownerUuid;
      private final ResourceKey<Level> dimension;
      private final long startGameTime;
      private int age = 0;
      private boolean blockShellsPrepared = false;
      private final List<BlockPos>[] blockShells = new ArrayList[20];
      private final HashSet<UUID> hitTargets = new HashSet<>();

      private ActiveWave(UUID id, Vec3 origin, UUID ownerUuid, ResourceKey<Level> dimension, long startGameTime) {
         this.id = id;
         this.origin = origin;
         this.ownerUuid = ownerUuid;
         this.dimension = dimension;
         this.startGameTime = startGameTime;

         for (int i = 0; i < 20; i++) {
            this.blockShells[i] = new ArrayList<>();
         }
      }

      private void tick(ServerLevel level) {
         this.age++;
         int blastTick = this.age - 20 - 1;
         if (blastTick >= 0 && blastTick < 20) {
            if (blastTick == 0) {
               level.playSound(
                  null,
                  this.origin.x,
                  this.origin.y,
                  this.origin.z,
                  SoundEvents.GENERIC_EXPLODE,
                  SoundSource.HOSTILE,
                  2.0F,
                  0.5F + level.random.nextFloat() * 0.1F
               );
            }

            if (!this.blockShellsPrepared) {
               this.prepareBlockShells(level);
            }

            this.processBlockShell(level, blastTick);
            this.processDamage(level, blastTick);
         }
      }

      private void prepareBlockShells(ServerLevel level) {
         int minX = Mth.floor(this.origin.x - 9.0);
         int maxX = Mth.floor(this.origin.x + 9.0);
         int minY = Mth.floor(this.origin.y - 9.0);
         int maxY = Mth.floor(this.origin.y + 9.0);
         int minZ = Mth.floor(this.origin.z - 9.0);
         int maxZ = Mth.floor(this.origin.z + 9.0);
         double radiusSqr = 81.0;

         for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  BlockPos pos = new BlockPos(x, y, z);
                  double dx = (double)x + 0.5 - this.origin.x;
                  double dy = (double)y + 0.5 - this.origin.y;
                  double dz = (double)z + 0.5 - this.origin.z;
                  double distSqr = dx * dx + dy * dy + dz * dz;
                  if (!(distSqr > radiusSqr)) {
                     BlockState state = level.getBlockState(pos);
                     FluidState fluid = level.getFluidState(pos);
                     if (DefenseWaveManager.shouldProcessBlock(state, fluid)) {
                        int shell = DefenseWaveManager.shellForDistance(Math.sqrt(distSqr));
                        this.blockShells[shell].add(pos.immutable());
                     }
                  }
               }
            }
         }

         this.blockShellsPrepared = true;
      }

      private void processBlockShell(ServerLevel level, int blastTick) {
         Entity owner = this.ownerUuid == null ? null : level.getEntity(this.ownerUuid);

         for (BlockPos pos : this.blockShells[blastTick]) {
            DefenseWaveManager.clearOrBreakBlock(level, pos, owner);
         }
      }

      private void processDamage(ServerLevel level, int blastTick) {
         double frontRadius = DefenseWaveManager.blastFrontRadiusForTick(blastTick);
         AABB box = new AABB(
            this.origin.x - frontRadius,
            this.origin.y - frontRadius,
            this.origin.z - frontRadius,
            this.origin.x + frontRadius,
            this.origin.y + frontRadius,
            this.origin.z + frontRadius
         );
         Entity owner = this.ownerUuid == null ? null : level.getEntity(this.ownerUuid);
         DamageSource source = DefenseWaveManager.makeDamageSource(level, owner);

         for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> DefenseWaveManager.canAffect(e, this.ownerUuid))) {
            if (!this.hitTargets.contains(target.getUUID())) {
               Vec3 center = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               double distance = center.distanceTo(this.origin);
               if (distance <= frontRadius) {
                  this.hitTargets.add(target.getUUID());
                  target.hurt(source, 20.0F);
               }
            }
         }
      }

      private boolean finished() {
         return this.age >= 40;
      }
   }
}
