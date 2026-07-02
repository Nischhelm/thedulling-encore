package net.mcreator.thedulling;

import net.mcreator.thedulling.item.SavantArmorItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class SavantHelmetEffects {
   private static final double RANGE = 24.0;
   private static final double RANGE_SQR = 576.0;
   private static final double HALF_ANGLE_DEG = 22.5;
   private static final double COS_HALF_ANGLE = Math.cos(Math.toRadians(22.5));
   private static final int SLOW_DURATION_TICKS = 80;
   private static final int SLOW_AMPLIFIER = 0;
   private static final int SCAN_INTERVAL_TICKS = 10;

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player.level().getGameTime() % 10L == 0L) {
               ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
               if (head.getItem() instanceof SavantArmorItem.Helmet) {
                  Vec3 eyePos = player.getEyePosition();
                  Vec3 look = player.getLookAngle().normalize();
                  AABB box = new AABB(
                     player.getX() - 24.0, player.getY() - 24.0, player.getZ() - 24.0, player.getX() + 24.0, player.getY() + 24.0, player.getZ() + 24.0
                  );

                  for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, box, e -> {
                     if (e == null || !e.isAlive()) {
                        return false;
                     } else if (e == player) {
                        return false;
                     } else if (e.getType().getCategory() != MobCategory.MONSTER) {
                        return false;
                     } else {
                        return e.isAlliedTo(player) ? false : player.distanceToSqr(e) <= 576.0;
                     }
                  })) {
                     Vec3 to = new Vec3(target.getX() - eyePos.x, target.getEyeY() - 0.1 - eyePos.y, target.getZ() - eyePos.z);
                     double lenSqr = to.lengthSqr();
                     if (!(lenSqr < 1.0E-6)) {
                        Vec3 dirTo = to.scale(1.0 / Math.sqrt(lenSqr));
                        double dot = look.dot(dirTo);
                        if (dot >= COS_HALF_ANGLE) {
                           target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, false, true, true));
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
