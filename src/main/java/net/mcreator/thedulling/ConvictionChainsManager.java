package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.network.ConvictionChainsStartS2CPacket;
import net.mcreator.thedulling.network.ConvictionChainsStopS2CPacket;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class ConvictionChainsManager {
   public static final double RANGE = 12.0;
   public static final double HALF_ANGLE_DEGREES = 45.0;
   public static final int DURATION_TICKS = 120;
   public static final int CHAIN_COUNT_MIN = 3;
   public static final int CHAIN_COUNT_MAX = 5;
   private static final Map<Integer, ConvictionChainsManager.ActiveBind> ACTIVE_BINDS = new HashMap<>();

   private ConvictionChainsManager() {
   }

   public static int previewTargetCount(ServerPlayer caster) {
      return findTargets(caster).size();
   }

   public static int cast(ServerPlayer caster) {
      List<LivingEntity> targets = findTargets(caster);
      if (targets.isEmpty()) {
         return 0;
      } else {
         int applied = 0;

         for (LivingEntity target : targets) {
            if (applyBind(caster, target)) {
               applied++;
            }
         }

         return applied;
      }
   }

   private static List<LivingEntity> findTargets(ServerPlayer caster) {
      ServerLevel level = caster.serverLevel();
      Vec3 eye = caster.getEyePosition();
      Vec3 look = caster.getViewVector(1.0F).normalize();
      double cosThreshold = Math.cos(Math.toRadians(45.0));
      AABB box = caster.getBoundingBox().inflate(12.0, 12.0, 12.0);
      List<LivingEntity> out = new ArrayList<>();

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !e.isRemoved())) {
         if (target != caster && (target.invulnerableTime <= 0 || !target.isInvulnerable()) && !(target.getMaxHealth() >= 100.0F)) {
            if (target instanceof Player) {
               Player otherPlayer = (Player)target;
               if (otherPlayer.isCreative() || otherPlayer.isSpectator()) {
                  continue;
               }
            }

            if (caster.hasLineOfSight(target)) {
               Vec3 targetCenter = target.getBoundingBox().getCenter();
               Vec3 toTarget = targetCenter.subtract(eye);
               double dist = toTarget.length();
               if (!(dist <= 0.001) && !(dist > 12.0)) {
                  Vec3 dir = toTarget.scale(1.0 / dist);
                  if (!(dir.dot(look) < cosThreshold)) {
                     out.add(target);
                  }
               }
            }
         }
      }

      return out;
   }

   private static boolean applyBind(ServerPlayer caster, LivingEntity target) {
      ServerLevel level = caster.serverLevel();
      if (level != target.level()) {
         return false;
      } else {
         ConvictionChainsManager.GroundInfo ground = findGroundBelow(level, target);
         if (ground == null) {
            return false;
         } else {
            boolean wasAirborne = target.getY() > ground.lockY + 0.35;
            List<Vec3> anchors = buildAnchors(level, target, ground.lockY, 3 + level.random.nextInt(3));
            ConvictionChainsManager.ActiveBind bind = new ConvictionChainsManager.ActiveBind(
               target.getId(), target.level().dimension(), target.getX(), ground.lockY, target.getZ(), level.getGameTime() + 120L, wasAirborne, anchors
            );
            ACTIVE_BINDS.put(target.getId(), bind);
            syncStart(level, bind);
            playChainBurstSounds(level, anchors, target);
            return true;
         }
      }
   }

   private static void playChainBurstSounds(ServerLevel level, List<Vec3> anchors, LivingEntity target) {
      for (Vec3 anchor : anchors) {
         switch (level.random.nextInt(4)) {
            case 0:
               level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.9F, 0.9F + level.random.nextFloat() * 0.25F);
               break;
            case 1:
               level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.9F, 0.85F + level.random.nextFloat() * 0.25F);
               break;
            case 2:
               level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.7F, 0.8F + level.random.nextFloat() * 0.3F);
               break;
            default:
               level.playSound(null, anchor.x, anchor.y, anchor.z, SoundEvents.CHAIN_FALL, SoundSource.PLAYERS, 0.85F, 0.8F + level.random.nextFloat() * 0.25F);
         }
      }

      level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8F, 0.65F);
   }

   private static List<Vec3> buildAnchors(ServerLevel level, LivingEntity target, double groundY, int count) {
      List<Vec3> anchors = new ArrayList<>(count);
      double centerX = target.getX();
      double centerZ = target.getZ();

      for (int i = 0; i < count; i++) {
         double angle = level.random.nextDouble() * Math.PI * 2.0;
         double radius = 0.85 + level.random.nextDouble() * 1.25;
         double x = centerX + Math.cos(angle) * radius;
         double z = centerZ + Math.sin(angle) * radius;
         double y = findAnchorGroundY(level, x, target.getY(), z, groundY);
         anchors.add(new Vec3(x, y + 0.05, z));
      }

      return anchors;
   }

   private static double findAnchorGroundY(ServerLevel level, double x, double startY, double z, double fallbackY) {
      MutableBlockPos pos = new MutableBlockPos(Mth.floor(x), Mth.floor(startY), Mth.floor(z));
      int minY = level.getMinBuildHeight();

      for (int y = pos.getY(); y >= minY; y--) {
         pos.set(Mth.floor(x), y, Mth.floor(z));
         if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
            return (double)y + 1.0;
         }
      }

      return fallbackY;
   }

   private static ConvictionChainsManager.GroundInfo findGroundBelow(ServerLevel level, LivingEntity target) {
      MutableBlockPos pos = new MutableBlockPos(Mth.floor(target.getX()), Mth.floor(target.getY()), Mth.floor(target.getZ()));
      int minY = level.getMinBuildHeight();

      for (int y = pos.getY(); y >= minY; y--) {
         pos.set(Mth.floor(target.getX()), y, Mth.floor(target.getZ()));
         if (level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
            return new ConvictionChainsManager.GroundInfo((double)y + 1.0);
         }
      }

      return null;
   }

   private static void syncStart(ServerLevel level, ConvictionChainsManager.ActiveBind bind) {
      DullingNetwork.CHANNEL
         .send(
            PacketDistributor.DIMENSION.with(level::dimension),
            new ConvictionChainsStartS2CPacket(
               bind.targetEntityId,
               bind.dimension.location().toString(),
               (int)Math.max(0L, bind.endGameTime - level.getGameTime()),
               bind.wasAirborne,
               bind.anchors
            )
         );
   }

   private static void syncStop(ServerLevel level, int targetId) {
      DullingNetwork.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), new ConvictionChainsStopS2CPacket(targetId));
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE_BINDS.isEmpty()) {
         Iterator<Entry<Integer, ConvictionChainsManager.ActiveBind>> it = ACTIVE_BINDS.entrySet().iterator();

         while (it.hasNext()) {
            ConvictionChainsManager.ActiveBind bind = it.next().getValue();
            ServerLevel level = event.getServer().getLevel(bind.dimension);
            if (level == null) {
               it.remove();
            } else if (level.getGameTime() >= bind.endGameTime) {
               syncStop(level, bind.targetEntityId);
               it.remove();
            } else {
               Entity var5 = level.getEntity(bind.targetEntityId);
               if (var5 instanceof LivingEntity) {
                  LivingEntity target = (LivingEntity)var5;
                  if (target.isAlive() && !target.isRemoved()) {
                     enforceBind(level, target, bind);
                     continue;
                  }
               }

               syncStop(level, bind.targetEntityId);
               it.remove();
            }
         }
      }
   }

   private static void enforceBind(ServerLevel level, LivingEntity target, ConvictionChainsManager.ActiveBind bind) {
      double x = bind.lockX;
      double z = bind.lockZ;
      double desiredY = bind.lockY;
      double currentY = target.getY();
      target.fallDistance = 0.0F;
      if (currentY > desiredY + 0.08) {
         double newY = Math.max(desiredY, currentY - 1.35);
         target.setDeltaMovement(0.0, -2.2, 0.0);
         target.teleportTo(x, newY, z);
         if (newY <= desiredY + 0.08) {
            level.playSound(null, x, desiredY, z, SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1.0F, 0.75F);
         }
      } else {
         target.setDeltaMovement(0.0, 0.0, 0.0);
         target.teleportTo(x, desiredY, z);
         target.setOnGround(true);
      }

      target.hurtMarked = true;
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      LivingEntity entity = event.getEntity();
      ConvictionChainsManager.ActiveBind removed = ACTIVE_BINDS.remove(entity.getId());
      if (removed != null && entity.level() instanceof ServerLevel level) {
         syncStop(level, entity.getId());
      }
   }

   @SubscribeEvent
   public static void onDimensionTravel(EntityTravelToDimensionEvent event) {
      if (event.getEntity() instanceof LivingEntity living) {
         ConvictionChainsManager.ActiveBind removed = ACTIVE_BINDS.remove(living.getId());
         if (removed != null && living.level() instanceof ServerLevel level) {
            syncStop(level, living.getId());
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      Player player = event.getEntity();
      ConvictionChainsManager.ActiveBind removed = ACTIVE_BINDS.remove(player.getId());
      if (removed != null && player.level() instanceof ServerLevel level) {
         syncStop(level, player.getId());
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      ACTIVE_BINDS.clear();
   }

   private static final class ActiveBind {
      private final int targetEntityId;
      private final ResourceKey<Level> dimension;
      private final double lockX;
      private final double lockY;
      private final double lockZ;
      private final long endGameTime;
      private final boolean wasAirborne;
      private final List<Vec3> anchors;

      private ActiveBind(
         int targetEntityId, ResourceKey<Level> dimension, double lockX, double lockY, double lockZ, long endGameTime, boolean wasAirborne, List<Vec3> anchors
      ) {
         this.targetEntityId = targetEntityId;
         this.dimension = dimension;
         this.lockX = lockX;
         this.lockY = lockY;
         this.lockZ = lockZ;
         this.endGameTime = endGameTime;
         this.wasAirborne = wasAirborne;
         this.anchors = anchors;
      }
   }

   private static final class GroundInfo {
      private final double lockY;

      private GroundInfo(double lockY) {
         this.lockY = lockY;
      }
   }
}
