package net.mcreator.thedulling.item;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

public class OverloaderItem extends CrossbowItem {
   public static final int MAX_ARROWS = 3;
   private static final int BURST_DELAY_TICKS = 10;
   private static final float ARROW_POWER = 3.15F;
   private static final float INACCURACY = 1.0F;
   private static final float MULTISHOT_SPREAD_DEGREES = 5.0F;
   private static final String TAG_CHARGED_PROJECTILES = "ChargedProjectiles";
   private static final String TAG_BURST_REMAINING = "OverloaderBurstRemaining";
   private static final String TAG_BURST_TIMER = "OverloaderBurstTimer";
   private static final String TAG_BURST_YAW = "OverloaderBurstYaw";
   private static final String TAG_BURST_PITCH = "OverloaderBurstPitch";
   private static final String TAG_SOUND_START_PLAYED = "OverloaderStartSoundPlayed";
   private static final String TAG_SOUND_MID_PLAYED = "OverloaderMidSoundPlayed";

   public OverloaderItem() {
      super(new Properties().durability(1978).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Shift+RMB after loading once to load up to 3 arrows at once. Fires all in quick succession."));
   }

   public Predicate<ItemStack> getSupportedHeldProjectiles() {
      return s -> s.is(ItemTags.ARROWS);
   }

   public Predicate<ItemStack> getAllSupportedProjectiles() {
      return s -> s.is(ItemTags.ARROWS);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (isBurstActive(stack)) {
         return InteractionResultHolder.fail(stack);
      } else {
         int loaded = getLoadedCount(stack);
         if (loaded > 0) {
            if (loaded < 3 && player.isShiftKeyDown()) {
               if (!player.getAbilities().instabuild && player.getProjectile(stack).isEmpty()) {
                  return InteractionResultHolder.fail(stack);
               } else {
                  resetLoadSoundFlags(stack);
                  player.startUsingItem(hand);
                  return InteractionResultHolder.consume(stack);
               }
            } else {
               if (!level.isClientSide) {
                  startBurst(level, player, hand, stack);
               }

               return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            }
         } else if (!player.getAbilities().instabuild && player.getProjectile(stack).isEmpty()) {
            return InteractionResultHolder.fail(stack);
         } else {
            resetLoadSoundFlags(stack);
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
         }
      }
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseTicks) {
      if (!level.isClientSide) {
         if (living instanceof Player player) {
            int chargeDuration = getChargeDuration(stack);
            int used = this.getUseDuration(stack) - remainingUseTicks;
            float f = (float)used / (float)chargeDuration;
            CompoundTag tag = stack.getOrCreateTag();
            if (f < 0.2F) {
               if (!tag.getBoolean("OverloaderStartSoundPlayed")) {
                  tag.putBoolean("OverloaderStartSoundPlayed", true);
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), getStartSound(stack), SoundSource.PLAYERS, 0.5F, 1.0F);
               }
            } else if (f >= 0.5F && !tag.getBoolean("OverloaderMidSoundPlayed")) {
               tag.putBoolean("OverloaderMidSoundPlayed", true);
               level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 0.5F, 1.0F);
            }
         }
      }
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
      if (living instanceof Player player) {
         int used = this.getUseDuration(stack) - timeLeft;
         float f = (float)used / (float)getChargeDuration(stack);
         if (!(f < 1.0F)) {
            int loaded = getLoadedCount(stack);
            if (loaded < 3) {
               if (player.getAbilities().instabuild || !player.getProjectile(stack).isEmpty()) {
                  if (!level.isClientSide && loadOneProjectile(player, stack)) {
                     setOverloaderChargedFlag(stack, true);
                     resetLoadSoundFlags(stack);
                     level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0F, 1.0F);
                  }
               }
            }
         }
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide) {
         if (entity instanceof Player player) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
               int remaining = tag.getInt("OverloaderBurstRemaining");
               if (remaining > 0) {
                  boolean inHand = selected || player.getOffhandItem() == stack;
                  if (!inHand) {
                     clearBurst(tag);
                  } else {
                     int timer = tag.getInt("OverloaderBurstTimer");
                     if (timer > 0) {
                        tag.putInt("OverloaderBurstTimer", timer - 1);
                     } else {
                        InteractionHand hand = player.getMainHandItem() == stack ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                        float yaw = tag.getFloat("OverloaderBurstYaw");
                        float pitch = tag.getFloat("OverloaderBurstPitch");
                        shootNext(level, player, stack, hand, yaw, pitch);
                        if (--remaining > 0 && getLoadedCount(stack) > 0) {
                           tag.putInt("OverloaderBurstRemaining", remaining);
                           tag.putInt("OverloaderBurstTimer", 10);
                        } else {
                           clearBurst(tag);
                           if (getLoadedCount(stack) <= 0) {
                              setOverloaderChargedFlag(stack, false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isBurstActive(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && tag.getInt("OverloaderBurstRemaining") > 0;
   }

   private static void clearBurst(CompoundTag tag) {
      tag.remove("OverloaderBurstRemaining");
      tag.remove("OverloaderBurstTimer");
      tag.remove("OverloaderBurstYaw");
      tag.remove("OverloaderBurstPitch");
   }

   private static void resetLoadSoundFlags(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      tag.putBoolean("OverloaderStartSoundPlayed", false);
      tag.putBoolean("OverloaderMidSoundPlayed", false);
   }

   private static SoundEvent getStartSound(ItemStack crossbow) {
      int qc = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.QUICK_CHARGE, crossbow);

      return switch (qc) {
         case 1 -> SoundEvents.CROSSBOW_QUICK_CHARGE_1;
         case 2 -> SoundEvents.CROSSBOW_QUICK_CHARGE_2;
         case 3 -> SoundEvents.CROSSBOW_QUICK_CHARGE_3;
         default -> SoundEvents.CROSSBOW_LOADING_START;
      };
   }

   public static int getChargeDuration(ItemStack crossbow) {
      int qc = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.QUICK_CHARGE, crossbow);
      return Mth.clamp(25 - 5 * qc, 5, 25);
   }

   private static void setOverloaderChargedFlag(ItemStack stack, boolean charged) {
      CrossbowItem.setCharged(stack, charged);
   }

   public static int getLoadedCount(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag == null) {
         return 0;
      } else {
         return !tag.contains("ChargedProjectiles", 9) ? 0 : tag.getList("ChargedProjectiles", 10).size();
      }
   }

   public static float getOverloadRatio(ItemStack stack) {
      int c = getLoadedCount(stack);
      return c <= 0 ? 0.0F : (float)c / 3.0F;
   }

   private static boolean loadOneProjectile(Player player, ItemStack crossbow) {
      if (getLoadedCount(crossbow) >= 3) {
         return false;
      } else {
         ItemStack ammoRef = player.getProjectile(crossbow);
         boolean creative = player.getAbilities().instabuild;
         if (ammoRef.isEmpty() && !creative) {
            return false;
         } else {
            ItemStack toStore;
            if (creative && ammoRef.isEmpty()) {
               toStore = new ItemStack(Items.ARROW);
            } else {
               toStore = ammoRef.copy();
            }

            toStore.setCount(1);
            addChargedProjectile(crossbow, toStore);
            if (!creative && !ammoRef.isEmpty()) {
               ammoRef.shrink(1);
            }

            setOverloaderChargedFlag(crossbow, getLoadedCount(crossbow) > 0);
            return true;
         }
      }
   }

   private static void addChargedProjectile(ItemStack crossbow, ItemStack projectile) {
      CompoundTag tag = crossbow.getOrCreateTag();
      ListTag list = tag.contains("ChargedProjectiles", 9) ? tag.getList("ChargedProjectiles", 10) : new ListTag();
      CompoundTag saved = new CompoundTag();
      projectile.save(saved);
      list.add(saved);
      tag.put("ChargedProjectiles", list);
   }

   private static ItemStack popFirstChargedProjectile(ItemStack crossbow) {
      CompoundTag tag = crossbow.getOrCreateTag();
      if (!tag.contains("ChargedProjectiles", 9)) {
         return ItemStack.EMPTY;
      } else {
         ListTag list = tag.getList("ChargedProjectiles", 10);
         if (list.isEmpty()) {
            return ItemStack.EMPTY;
         } else {
            CompoundTag first = list.getCompound(0);
            list.remove(0);
            if (list.isEmpty()) {
               tag.remove("ChargedProjectiles");
               setOverloaderChargedFlag(crossbow, false);
            } else {
               tag.put("ChargedProjectiles", list);
               setOverloaderChargedFlag(crossbow, true);
            }

            return ItemStack.of(first);
         }
      }
   }

   private static void startBurst(Level level, Player player, InteractionHand hand, ItemStack crossbow) {
      int loaded = getLoadedCount(crossbow);
      if (loaded <= 0) {
         setOverloaderChargedFlag(crossbow, false);
      } else {
         CompoundTag tag = crossbow.getOrCreateTag();
         tag.putFloat("OverloaderBurstYaw", player.getYRot());
         tag.putFloat("OverloaderBurstPitch", player.getXRot());
         crossbow.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
         player.awardStat(Stats.ITEM_USED.get(crossbow.getItem()));
         shootNext(level, player, crossbow, hand, tag.getFloat("OverloaderBurstYaw"), tag.getFloat("OverloaderBurstPitch"));
         int remaining = Math.min(3, loaded) - 1;
         if (remaining > 0) {
            tag.putInt("OverloaderBurstRemaining", remaining);
            tag.putInt("OverloaderBurstTimer", 10);
            player.getCooldowns().addCooldown(crossbow.getItem(), 1 + remaining * 10);
         } else {
            clearBurst(tag);
         }
      }
   }

   private static void shootNext(Level level, Player player, ItemStack crossbow, InteractionHand hand, float yaw, float pitch) {
      ItemStack ammo = popFirstChargedProjectile(crossbow);
      if (!ammo.isEmpty()) {
         boolean creative = player.getAbilities().instabuild;
         int piercing = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PIERCING, crossbow);
         boolean multishot = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MULTISHOT, crossbow) > 0;
         spawnCrossbowArrow(level, player, crossbow, ammo, pitch, yaw, piercing, creative, false);
         if (multishot) {
            spawnCrossbowArrow(level, player, crossbow, ammo, pitch, yaw - 5.0F, piercing, creative, true);
            spawnCrossbowArrow(level, player, crossbow, ammo, pitch, yaw + 5.0F, piercing, creative, true);
         }

         float soundPitch = getVanillaCrossbowShootPitch(level);
         level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, soundPitch);
      }
   }

   private static void spawnCrossbowArrow(
      Level level, Player player, ItemStack crossbow, ItemStack ammo, float pitch, float yaw, int piercing, boolean creative, boolean simulated
   ) {
      if (ammo.getItem() instanceof ArrowItem arrowItem) {
         ItemStack ammoCopy = ammo.copy();
         ammoCopy.setCount(1);
         AbstractArrow arrow = arrowItem.createArrow(level, ammoCopy, player);
         arrow.setOwner(player);
         arrow.setShotFromCrossbow(true);
         arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
         if (piercing > 0) {
            arrow.setPierceLevel((byte)piercing);
         }

         if (creative || simulated) {
            arrow.pickup = Pickup.CREATIVE_ONLY;
         }

         arrow.shootFromRotation(player, pitch, yaw, 0.0F, 3.15F, 1.0F);
         level.addFreshEntity(arrow);
      }
   }

   private static float getVanillaCrossbowShootPitch(Level level) {
      return 1.0F / (level.getRandom().nextFloat() * 0.5F + 1.0F) + 0.2F;
   }
}
