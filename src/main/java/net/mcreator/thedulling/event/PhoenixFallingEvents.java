package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class PhoenixFallingEvents {
   private static final float FALL_DAMAGE_MULT = 0.1F;
   private static final float MIN_FALL_DISTANCE_FOR_FIREBALLS = 5.0F;
   private static final float FAN_HALF_ANGLE_DEG = 30.0F;
   private static final float FIREBALL_POWER = 0.1F;
   private static final double SPAWN_FORWARD = 0.65;
   private static final double SPAWN_UP = 0.1;

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity ent = event.getEntity();
      if (!ent.level().isClientSide()) {
         if (hasPhoenixFalling(ent)) {
            DamageSource src = event.getSource();
            if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypes.FALL)) {
               event.setAmount(event.getAmount() * 0.1F);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingFall(LivingFallEvent event) {
      LivingEntity ent = event.getEntity();
      if (ent.level() instanceof ServerLevel level) {
         if (hasPhoenixFalling(ent)) {
            float dist = event.getDistance();
            if (!(dist <= 5.0F)) {
               if (isOnSolidGround(level, ent)) {
                  Vec3 look = ent.getLookAngle();
                  if (!(look.lengthSqr() < 1.0E-6)) {
                     look = look.normalize();
                     float rad = (float)Math.toRadians(30.0);
                     Vec3 left = look.yRot(rad).normalize();
                     Vec3 right = look.yRot(-rad).normalize();
                     spawnFireball(level, ent, left);
                     spawnFireball(level, ent, look);
                     spawnFireball(level, ent, right);
                  }
               }
            }
         }
      }
   }

   private static boolean hasPhoenixFalling(LivingEntity ent) {
      ItemStack boots = ent.getItemBySlot(EquipmentSlot.FEET);
      return boots.isEmpty() ? false : EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.PHOENIX_FALLING.get(), boots) > 0;
   }

   private static boolean isOnSolidGround(ServerLevel level, LivingEntity ent) {
      BlockPos below = ent.blockPosition().below();
      BlockState state = level.getBlockState(below);
      return state.isAir() ? false : state.blocksMotion();
   }

   private static void spawnFireball(ServerLevel level, LivingEntity shooter, Vec3 dir) {
      double x = shooter.getX() + dir.x * 0.65;
      double y = shooter.getEyeY() + 0.1;
      double z = shooter.getZ() + dir.z * 0.65;
      SmallFireball fb = new SmallFireball(level, shooter, dir.x * 0.1F, dir.y * 0.1F, dir.z * 0.1F);
      fb.setPos(x, y, z);
      fb.setDeltaMovement(dir.scale(0.6));
      level.addFreshEntity(fb);
   }
}
