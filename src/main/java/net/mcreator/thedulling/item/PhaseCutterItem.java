package net.mcreator.thedulling.item;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.mcreator.thedulling.PhaseBlinkVfxManager;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PhaseCutterItem extends SwordItem {
   private static final int MARK_DURATION_TICKS = 200;
   private static final double BLINK_MAX_RANGE = 12.0;
   private static final double BLINK_BEHIND_DIST = 1.6;
   private static final float BACKSLASH_DAMAGE = 8.0F;
   private static final int BASE_COOLDOWN_TICKS = 40;
   private static final int EXTRA_COOLDOWN_PER_BLINK = 10;
   private static final int BLINK_INTERVAL_TICKS = 4;
   private static final int BLINK_IFRAMES_TICKS = 6;
   private static final String TAG_MARK_OWNER = "thedulling_phase_mark_owner";
   private static final String TAG_MARK_EXP = "thedulling_phase_mark_expires";
   private static final String TAG_CHAIN_ACTIVE = "thedulling_phase_chain_active";
   private static final String TAG_CHAIN_IDS = "thedulling_phase_chain_ids";
   private static final String TAG_CHAIN_INDEX = "thedulling_phase_chain_idx";
   private static final String TAG_CHAIN_NEXT_TICK = "thedulling_phase_chain_next";
   private static final String TAG_BLINKS_DONE = "thedulling_phase_blinks_done";
   private static final String TAG_IFRAMES_UNTIL = "thedulling_phase_iframes_until";

   public PhaseCutterItem() {
      super(new Tier() {
         public int getUses() {
            return 8800;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 5.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 19;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.ZEALOT_CORE.get())});
         }
      }, 3, -1.0F, new Properties().fireResistant());
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      if (!attacker.level().isClientSide) {
         long now = attacker.level().getGameTime();
         target.getPersistentData().putUUID("thedulling_phase_mark_owner", attacker.getUUID());
         target.getPersistentData().putLong("thedulling_phase_mark_expires", now + 200L);
         target.level().playSound(null, target.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
      }

      return super.hurtEnemy(stack, target, attacker);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.pass(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player.getPersistentData().getBoolean("thedulling_phase_chain_active")) {
         return InteractionResultHolder.fail(stack);
      } else {
         List<LivingEntity> targets = findMarkedTargets(level, player, 12.0);
         if (targets.isEmpty()) {
            return InteractionResultHolder.pass(stack);
         } else {
            int[] ids = targets.stream().mapToInt(Entity::getId).toArray();
            player.getPersistentData().putBoolean("thedulling_phase_chain_active", true);
            player.getPersistentData().putIntArray("thedulling_phase_chain_ids", ids);
            player.getPersistentData().putInt("thedulling_phase_chain_idx", 0);
            player.getPersistentData().putInt("thedulling_phase_blinks_done", 0);
            long now = level.getGameTime();
            player.getPersistentData().putLong("thedulling_phase_chain_next", now);
            return InteractionResultHolder.success(stack);
         }
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      if (!level.isClientSide && entity instanceof Player player) {
         long now = level.getGameTime();
         long iframesUntil = player.getPersistentData().getLong("thedulling_phase_iframes_until");
         if (iframesUntil > 0L && now >= iframesUntil) {
            player.setInvulnerable(false);
            player.getPersistentData().remove("thedulling_phase_iframes_until");
         }

         boolean holdingThis = selected && player.getMainHandItem() == stack || player.getOffhandItem() == stack;
         if (holdingThis) {
            if (player.getPersistentData().getBoolean("thedulling_phase_chain_active")) {
               long next = player.getPersistentData().getLong("thedulling_phase_chain_next");
               if (now >= next) {
                  int[] ids = player.getPersistentData().getIntArray("thedulling_phase_chain_ids");
                  int idx = player.getPersistentData().getInt("thedulling_phase_chain_idx");
                  if (idx >= ids.length) {
                     int blinksDone = Math.max(0, player.getPersistentData().getInt("thedulling_phase_blinks_done"));
                     int extra = Math.max(0, blinksDone - 1) * 10;
                     int totalCooldown = 40 + extra;
                     player.getCooldowns().addCooldown(this, totalCooldown);
                     player.setInvulnerable(false);
                     player.getPersistentData().remove("thedulling_phase_iframes_until");
                     player.getPersistentData().remove("thedulling_phase_chain_active");
                     player.getPersistentData().remove("thedulling_phase_chain_ids");
                     player.getPersistentData().remove("thedulling_phase_chain_idx");
                     player.getPersistentData().remove("thedulling_phase_chain_next");
                     player.getPersistentData().remove("thedulling_phase_blinks_done");
                  } else {
                     Entity e = level.getEntity(ids[idx]);
                     boolean advanced = true;
                     if (e instanceof LivingEntity target && target.isAlive() && isMarkedBy(target, player, now)) {
                        Vec3 behind = target.position().subtract(target.getLookAngle().normalize().scale(1.6));
                        Vec3 safe = findSafeStandPos(level, behind);
                        if (safe == null) {
                           Vec3 closer = target.position().subtract(target.getLookAngle().normalize().scale(0.96));
                           safe = findSafeStandPos(level, closer);
                        }

                        if (safe != null) {
                           player.setInvulnerable(true);
                           player.getPersistentData().putLong("thedulling_phase_iframes_until", now + 6L);
                           performBlink(level, player, safe);
                           this.doBackslash(level, player, target, stack);
                           player.getPersistentData()
                              .putInt("thedulling_phase_blinks_done", player.getPersistentData().getInt("thedulling_phase_blinks_done") + 1);
                        }
                     }

                     if (advanced) {
                        player.getPersistentData().putInt("thedulling_phase_chain_idx", idx + 1);
                        player.getPersistentData().putLong("thedulling_phase_chain_next", now + 4L);
                     }
                  }
               }
            }
         }
      }
   }

   private static List<LivingEntity> findMarkedTargets(Level level, Player owner, double range) {
      long now = level.getGameTime();
      AABB box = owner.getBoundingBox().inflate(range);
      List<LivingEntity> list = level.getEntitiesOfClass(
         LivingEntity.class, box, e -> e.isAlive() && e != owner && isMarkedBy(e, owner, now) && owner.hasLineOfSight(e)
      );
      if (list.isEmpty()) {
         return list;
      } else {
         Vec3 eye = owner.getEyePosition();
         Vec3 look = owner.getLookAngle().normalize();
         return list.stream().sorted(Comparator.<LivingEntity>comparingDouble(e -> {
            Vec3 to = e.getEyePosition().subtract(eye);
            double along = Math.max(0.0, to.dot(look));
            Vec3 closest = eye.add(look.scale(along));
            return e.getEyePosition().distanceToSqr(closest);
         }).thenComparingDouble(owner::distanceTo)).collect(Collectors.toList());
      }
   }

   private static boolean isMarkedBy(LivingEntity target, Player owner, long now) {
      if (!target.getPersistentData().hasUUID("thedulling_phase_mark_owner")) {
         return false;
      } else {
         UUID markOwner = target.getPersistentData().getUUID("thedulling_phase_mark_owner");
         long exp = target.getPersistentData().getLong("thedulling_phase_mark_expires");
         return owner.getUUID().equals(markOwner) && now <= exp;
      }
   }

   private static void performBlink(Level level, Player player, Vec3 to) {
      Vec3 fromCenter = player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0);
      if (level instanceof ServerLevel serverLevel) {
         PhaseBlinkVfxManager.spawn(serverLevel, fromCenter);
      }

      player.teleportTo(to.x, to.y, to.z);
      player.resetFallDistance();
      Vec3 toCenter = player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0);
      if (level instanceof ServerLevel serverLevel) {
         PhaseBlinkVfxManager.spawn(serverLevel, toCenter);
      }

      level.playSound(null, BlockPos.containing(player.position()), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
   }

   private void doBackslash(Level level, Player player, LivingEntity target, ItemStack weapon) {
      Vec3 toTarget = target.position().subtract(player.position());
      float yaw = (float)(Mth.atan2(toTarget.z, toTarget.x) * (180.0 / Math.PI)) - 90.0F;
      player.setYRot(yaw);
      player.setYHeadRot(yaw);
      DamageSource magic = level.damageSources().magic();
      target.invulnerableTime = 0;
      target.hurt(magic, 8.0F);
      level.playSound(null, BlockPos.containing(target.position()), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9F, 1.2F);
      player.sweepAttack();
      player.swing(InteractionHand.MAIN_HAND, true);
      weapon.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
   }

   private static Vec3 findSafeStandPos(Level level, Vec3 suggested) {
      double[] yOffsets = new double[]{0.0, 0.5, 1.0, -0.5, -1.0};

      for (double yOff : yOffsets) {
         BlockPos feet = BlockPos.containing(suggested.x, suggested.y + yOff, suggested.z);
         if (isStandable(level, feet)) {
            return new Vec3((double)feet.getX() + 0.5, (double)feet.getY(), (double)feet.getZ() + 0.5);
         }
      }

      return null;
   }

   private static boolean isStandable(Level level, BlockPos feetPos) {
      BlockPos headPos = feetPos.above();
      BlockState feet = level.getBlockState(feetPos);
      BlockState head = level.getBlockState(headPos);
      boolean spaceFeet = feet.getCollisionShape(level, feetPos).isEmpty();
      boolean spaceHead = head.getCollisionShape(level, headPos).isEmpty();
      boolean solidBelow = level.getBlockState(feetPos.below()).isSolid();
      return spaceFeet && spaceHead && solidBelow;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.phase_cutter.description_0"));
   }
}
