package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.RodOfUltimatePowerItem;
import net.mcreator.thedulling.network.ChaosBeamStartS2CPacket;
import net.mcreator.thedulling.network.ChaosBeamStopS2CPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class ChaosBeamManager {
   public static final double MAX_RANGE = 32.0;
   public static final float BEAM_RADIUS = 0.3F;
   public static final int DAMAGE_INTERVAL_TICKS = 2;
   public static final float DAMAGE_PER_TICK_PULSE = 2.0F;
   public static final int INTRO_TICKS = 5;
   public static final int OUTRO_TICKS = 5;
   private static final ResourceKey<DamageType> CHAOS_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "chaos_damage"));
   private static final Map<UUID, ChaosBeamManager.ActiveChaosBeam> ACTIVE_BEAMS = new HashMap<>();
   private static final Set<UUID> EXTERNAL_ACTIVE = new HashSet<>();

   private ChaosBeamManager() {
   }

   public static void start(ServerPlayer player, boolean mainHand) {
      ChaosBeamManager.ActiveChaosBeam existing = ACTIVE_BEAMS.get(player.getUUID());
      if (existing == null || existing.releasing) {
         ChaosBeamManager.ActiveChaosBeam beam = new ChaosBeamManager.ActiveChaosBeam(player.getUUID(), mainHand);
         ACTIVE_BEAMS.put(player.getUUID(), beam);
         float pitch = 0.7F + player.level().random.nextFloat() * 0.1F;
         player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.8F, pitch);
         DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new ChaosBeamStartS2CPacket(player.getUUID(), mainHand));
      }
   }

   public static void startExternal(ServerPlayer player, boolean mainHand) {
      EXTERNAL_ACTIVE.add(player.getUUID());
      start(player, mainHand);
   }

   public static void stopExternal(ServerPlayer player) {
      EXTERNAL_ACTIVE.remove(player.getUUID());
      stop(player);
   }

   public static void stop(ServerPlayer player) {
      ChaosBeamManager.ActiveChaosBeam beam = ACTIVE_BEAMS.get(player.getUUID());
      if (beam != null && !beam.releasing) {
         EXTERNAL_ACTIVE.remove(player.getUUID());
         beam.releasing = true;
         beam.releaseTicks = 0;
         DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new ChaosBeamStopS2CPacket(player.getUUID()));
      }
   }

   public static void syncToPlayer(ServerPlayer player) {
      for (ChaosBeamManager.ActiveChaosBeam beam : ACTIVE_BEAMS.values()) {
         ServerPlayer owner = player.server.getPlayerList().getPlayer(beam.ownerId);
         if (owner != null && owner.serverLevel() == player.serverLevel() && !beam.releasing) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ChaosBeamStartS2CPacket(owner.getUUID(), beam.mainHand));
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE_BEAMS.isEmpty()) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            Iterator<Entry<UUID, ChaosBeamManager.ActiveChaosBeam>> it = ACTIVE_BEAMS.entrySet().iterator();

            while (it.hasNext()) {
               Entry<UUID, ChaosBeamManager.ActiveChaosBeam> entry = it.next();
               ChaosBeamManager.ActiveChaosBeam beam = entry.getValue();
               ServerPlayer player = server.getPlayerList().getPlayer(beam.ownerId);
               if (player != null && player.isAlive() && !player.isRemoved()) {
                  if (!beam.releasing) {
                     boolean usingOriginalRod = player.isUsingItem() && player.getUseItem().is((Item)ThedullingModItems.ROD_OF_CHAOS.get());
                     ItemStack mainHand = player.getMainHandItem();
                     boolean usingUltimateChaos = EXTERNAL_ACTIVE.contains(player.getUUID())
                        && mainHand.is((Item)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get())
                        && RodOfUltimatePowerItem.getMode(mainHand) == RodOfUltimatePowerItem.SpellMode.CHAOS;
                     boolean stillUsing = usingOriginalRod || usingUltimateChaos;
                     if (!stillUsing) {
                        stop(player);
                     }
                  }

                  beam.ageTicks++;
                  if (!beam.releasing && beam.ageTicks % 2 == 0) {
                     damageAlongBeam(player, beam.mainHand);
                  }

                  if (beam.releasing) {
                     beam.releaseTicks++;
                     if (beam.releaseTicks >= 5) {
                        it.remove();
                        EXTERNAL_ACTIVE.remove(beam.ownerId);
                     }
                  }
               } else {
                  it.remove();
                  EXTERNAL_ACTIVE.remove(beam.ownerId);
               }
            }
         }
      }
   }

   private static void damageAlongBeam(ServerPlayer player, boolean mainHand) {
      ServerLevel level = player.serverLevel();
      ChaosBeamManager.BeamTrace trace = traceBeam(level, player, mainHand);
      DamageSource source = chaosDamage(level);
      AABB hitbox = new AABB(trace.start, trace.end).inflate(1.300000011920929);

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, hitbox, e -> e.isAlive() && e != player && !e.isRemoved())) {
         if (target.getBoundingBox().inflate(0.3F).clip(trace.start, trace.end).isPresent()) {
            target.hurt(source, 2.0F);
         }
      }
   }

   public static ChaosBeamManager.BeamTrace traceBeam(Level level, Player player, boolean mainHand) {
      Vec3 start = computeBeamOrigin(player, mainHand, 1.0F);
      Vec3 look = player.getViewVector(1.0F).normalize();
      Vec3 end = start.add(look.scale(32.0));
      BlockHitResult blockHit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      if (blockHit.getType() != Type.MISS) {
         end = blockHit.getLocation();
      }

      return new ChaosBeamManager.BeamTrace(start, end);
   }

   public static Vec3 computeBeamOrigin(Player player, boolean mainHand, float partialTick) {
      Vec3 eye = player.getEyePosition(partialTick);
      Vec3 look = player.getViewVector(partialTick).normalize();
      Vec3 horizontalLook = new Vec3(look.x, 0.0, look.z);
      Vec3 right;
      if (horizontalLook.lengthSqr() < 1.0E-6) {
         float yawRad = (float)Math.toRadians((double)player.getYRot());
         right = new Vec3((double)(-Mth.cos(yawRad)), 0.0, (double)(-Mth.sin(yawRad)));
      } else {
         horizontalLook = horizontalLook.normalize();
         right = new Vec3(-horizontalLook.z, 0.0, horizontalLook.x);
      }

      int handSign;
      if (mainHand) {
         handSign = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
      } else {
         handSign = player.getMainArm() == HumanoidArm.RIGHT ? -1 : 1;
      }

      Vec3 sideOffset = right.scale(0.34 * (double)handSign);
      Vec3 forwardOffset = look.scale(0.28);
      Vec3 downOffset = new Vec3(0.0, -0.12, 0.0);
      return eye.add(sideOffset).add(forwardOffset).add(downOffset);
   }

   private static DamageSource chaosDamage(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CHAOS_DAMAGE));
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         syncToPlayer(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         syncToPlayer(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onPlayerDimensionChange(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer serverPlayer) {
         syncToPlayer(serverPlayer);
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      ACTIVE_BEAMS.clear();
      EXTERNAL_ACTIVE.clear();
   }

   private static final class ActiveChaosBeam {
      private final UUID ownerId;
      private final boolean mainHand;
      private int ageTicks;
      private boolean releasing;
      private int releaseTicks;

      private ActiveChaosBeam(UUID ownerId, boolean mainHand) {
         this.ownerId = ownerId;
         this.mainHand = mainHand;
         this.ageTicks = 0;
         this.releasing = false;
         this.releaseTicks = 0;
      }
   }

   public static final class BeamTrace {
      public final Vec3 start;
      public final Vec3 end;

      public BeamTrace(Vec3 start, Vec3 end) {
         this.start = start;
         this.end = end;
      }
   }
}
