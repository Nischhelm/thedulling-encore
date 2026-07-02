package net.mcreator.thedulling;

import net.mcreator.thedulling.network.StatueSyncS2CPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class StatueFreezeHandler {
   public static final String STATUE_TAG = "dulling_statue";
   private static final String NBT_INIT = "thedulling_statue_init";
   private static final String NBT_X = "thedulling_statue_x";
   private static final String NBT_Y = "thedulling_statue_y";
   private static final String NBT_Z = "thedulling_statue_z";
   private static final String NBT_YAW = "thedulling_statue_yaw";
   private static final String NBT_PITCH = "thedulling_statue_pitch";
   private static final String NBT_HEAD = "thedulling_statue_headYaw";
   private static final String NBT_BODY = "thedulling_statue_bodyYaw";

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity e = event.getEntity();
      if (!e.level().isClientSide) {
         if (e.level() instanceof ServerLevel) {
            boolean statue = e.getTags().contains("dulling_statue");
            CompoundTag pd = e.getPersistentData();
            if (!statue) {
               if (pd.getBoolean("thedulling_statue_init")) {
                  DullingNetwork.CHANNEL
                     .send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e), new StatueSyncS2CPacket(e.getId(), false, 0.0F, 0.0F, 0.0F, 0.0F));
                  e.setNoGravity(false);
                  pd.remove("thedulling_statue_init");
                  pd.remove("thedulling_statue_x");
                  pd.remove("thedulling_statue_y");
                  pd.remove("thedulling_statue_z");
                  pd.remove("thedulling_statue_yaw");
                  pd.remove("thedulling_statue_pitch");
                  pd.remove("thedulling_statue_headYaw");
                  pd.remove("thedulling_statue_bodyYaw");
               }
            } else {
               if (!pd.getBoolean("thedulling_statue_init")) {
                  pd.putBoolean("thedulling_statue_init", true);
                  pd.putDouble("thedulling_statue_x", e.getX());
                  pd.putDouble("thedulling_statue_y", e.getY());
                  pd.putDouble("thedulling_statue_z", e.getZ());
                  DullingNetwork.CHANNEL
                     .send(
                        PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e),
                        new StatueSyncS2CPacket(
                           e.getId(),
                           true,
                           pd.getFloat("thedulling_statue_yaw"),
                           pd.getFloat("thedulling_statue_pitch"),
                           pd.getFloat("thedulling_statue_headYaw"),
                           pd.getFloat("thedulling_statue_bodyYaw")
                        )
                     );
               }

               double fx = pd.getDouble("thedulling_statue_x");
               double fy = pd.getDouble("thedulling_statue_y");
               double fz = pd.getDouble("thedulling_statue_z");
               float yaw = pd.getFloat("thedulling_statue_yaw");
               float pitch = pd.getFloat("thedulling_statue_pitch");
               float head = pd.getFloat("thedulling_statue_headYaw");
               float body = pd.getFloat("thedulling_statue_bodyYaw");
               e.setDeltaMovement(Vec3.ZERO);
               e.fallDistance = 0.0F;
               e.setNoGravity(true);
               if (e instanceof ServerPlayer sp) {
                  sp.connection.teleport(fx, fy, fz, yaw, pitch);
               } else {
                  e.moveTo(fx, fy, fz, yaw, pitch);
               }

               e.setYHeadRot(head);
               e.yBodyRot = body;
               e.yBodyRotO = body;
               if (e instanceof Mob mob) {
                  mob.getNavigation().stop();
                  mob.setTarget(null);
                  mob.setAggressive(false);
               }
            }
         }
      }
   }
}
