package net.mcreator.thedulling.item;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.gameevent.GameEvent;

public class GospelItem extends BowItem {
   private static final float FULL_DRAW_TICKS = 24.0F;
   private static final String PD_LAST_ARROW = "GospelLastArrowUUID";
   private static final String PD_LAST_ARROW_AMMO = "GospelLastArrowAmmo";
   private static final double DETONATE_MIN_SPEED_SQR = 0.01;

   private static boolean tryDetonateLastArrow(Level level, Player player) {
      if (level instanceof ServerLevel serverLevel) {
         CompoundTag pd = player.getPersistentData();
         if (!pd.hasUUID("GospelLastArrowUUID")) {
            return false;
         } else {
            UUID id = pd.getUUID("GospelLastArrowUUID");
            if (serverLevel.getEntity(id) instanceof AbstractArrow arrow) {
               if (arrow.isAlive() && !arrow.isRemoved()) {
                  if (arrow.getDeltaMovement().lengthSqr() <= 0.01) {
                     return false;
                  } else {
                     double x = arrow.getX();
                     double y = arrow.getY();
                     double z = arrow.getZ();
                     ItemStack ammoStack = ItemStack.EMPTY;
                     if (pd.contains("GospelLastArrowAmmo")) {
                        try {
                           ammoStack = ItemStack.of(pd.getCompound("GospelLastArrowAmmo"));
                        } catch (Exception var15) {
                           ammoStack = ItemStack.EMPTY;
                        }
                     }

                     arrow.discard();
                     pd.remove("GospelLastArrowUUID");
                     pd.remove("GospelLastArrowAmmo");
                     level.explode(player, x, y, z, 2.0F, ExplosionInteraction.TNT);
                     if (ammoStack.is(Items.TIPPED_ARROW)) {
                        spawnLingeringAuraFromTippedArrow(serverLevel, player, x, y, z, ammoStack);
                     }

                     return true;
                  }
               } else {
                  pd.remove("GospelLastArrowUUID");
                  pd.remove("GospelLastArrowAmmo");
                  return false;
               }
            } else {
               pd.remove("GospelLastArrowUUID");
               pd.remove("GospelLastArrowAmmo");
               return false;
            }
         }
      } else {
         return false;
      }
   }

   private static void spawnLingeringAuraFromTippedArrow(ServerLevel level, Player owner, double x, double y, double z, ItemStack tippedArrowStack) {
      Potion potion = PotionUtils.getPotion(tippedArrowStack);
      List<MobEffectInstance> effects = PotionUtils.getMobEffects(tippedArrowStack);
      boolean hasPotion = potion != null && potion != Potions.EMPTY;
      boolean hasEffects = effects != null && !effects.isEmpty();
      if (hasPotion || hasEffects) {
         AreaEffectCloud cloud = new AreaEffectCloud(level, x, y, z);
         cloud.setOwner(owner);
         cloud.setRadius(3.0F);
         cloud.setWaitTime(0);
         cloud.setRadiusOnUse(0.0F);
         if (hasPotion) {
            cloud.setPotion(potion);
         }

         int maxDur = 40;
         if (hasEffects) {
            for (MobEffectInstance eff : effects) {
               int d = eff.getDuration() / 8;
               if (d > 0) {
                  cloud.addEffect(new MobEffectInstance(eff.getEffect(), d, eff.getAmplifier(), eff.isAmbient(), eff.isVisible()));
                  if (d > maxDur) {
                     maxDur = d;
                  }
               }
            }
         }

         cloud.setDuration(maxDur);
         cloud.setRadiusPerTick(-cloud.getRadius() / (float)maxDur);
         level.addFreshEntity(cloud);
      }
   }

   public GospelItem() {
      super(new Properties().durability(474).rarity(Rarity.UNCOMMON));
   }

   public int getUseDuration(ItemStack itemstack) {
      return 72000;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      Component line = Component.empty()
         .append(Component.literal("Shift+RMB to ").withStyle(ChatFormatting.WHITE))
         .append(Component.literal("explode").withStyle(ChatFormatting.GOLD))
         .append(Component.literal(" arrows.").withStyle(ChatFormatting.WHITE));
      list.add(line);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.isShiftKeyDown()) {
         return !level.isClientSide && tryDetonateLastArrow(level, player) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
      } else {
         boolean hasAmmo = !player.getProjectile(stack).isEmpty();
         if (!player.getAbilities().instabuild && !hasAmmo) {
            return InteractionResultHolder.fail(stack);
         } else {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
         }
      }
   }

   public void releaseUsing(ItemStack bowStack, Level level, LivingEntity living, int timeLeft) {
      if (living instanceof Player player) {
         boolean creative = player.getAbilities().instabuild;
         int infinityLevel = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, bowStack);
         boolean infinity = creative || infinityLevel > 0;
         ItemStack ammoStack = player.getProjectile(bowStack);
         boolean hadAmmoFromInv = !ammoStack.isEmpty();
         if (hadAmmoFromInv || infinity) {
            if (!hadAmmoFromInv) {
               ammoStack = new ItemStack(Items.ARROW);
            }

            int chargeTicks = this.getUseDuration(bowStack) - timeLeft;
            float power = getPowerForTimeSlow(chargeTicks);
            if (!(power < 0.1F)) {
               if (!level.isClientSide) {
                  ArrowItem arrowItem = ammoStack.getItem() instanceof ArrowItem ai ? ai : (ArrowItem)Items.ARROW;
                  AbstractArrow arrow = arrowItem.createArrow(level, ammoStack, player);
                  arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 3.0F, 1.0F);
                  if (power >= 1.0F) {
                     arrow.setCritArrow(true);
                  }

                  int powerEnchant = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, bowStack);
                  if (powerEnchant > 0) {
                     arrow.setBaseDamage(arrow.getBaseDamage() + (double)powerEnchant * 0.5 + 0.5);
                  }

                  int punchEnchant = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, bowStack);
                  if (punchEnchant > 0) {
                     arrow.setKnockback(punchEnchant);
                  }

                  if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, bowStack) > 0) {
                     arrow.setSecondsOnFire(100);
                  }

                  bowStack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
                  if (infinity || creative && (ammoStack.is(Items.SPECTRAL_ARROW) || ammoStack.is(Items.TIPPED_ARROW))) {
                     arrow.pickup = Pickup.CREATIVE_ONLY;
                  }

                  CompoundTag ammoTag = new CompoundTag();
                  ammoStack.copyWithCount(1).save(ammoTag);
                  player.getPersistentData().put("GospelLastArrowAmmo", ammoTag);
                  level.addFreshEntity(arrow);
                  player.getPersistentData().putUUID("GospelLastArrowUUID", arrow.getUUID());
               }

               level.playSound(
                  null,
                  player.getX(),
                  player.getY(),
                  player.getZ(),
                  SoundEvents.ARROW_SHOOT,
                  SoundSource.PLAYERS,
                  1.0F,
                  1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + power * 0.5F
               );
               player.awardStat(Stats.ITEM_USED.get(this));
               player.gameEvent(GameEvent.PROJECTILE_SHOOT);
               if (!infinity && !creative && hadAmmoFromInv) {
                  ammoStack.shrink(1);
                  if (ammoStack.isEmpty()) {
                     player.getInventory().removeItem(ammoStack);
                  }
               }
            }
         }
      }
   }

   private static float getPowerForTimeSlow(int chargeTicks) {
      float f = (float)chargeTicks / 24.0F;
      f = (f * f + 2.0F * f) / 3.0F;
      return Math.min(f, 1.0F);
   }
}
