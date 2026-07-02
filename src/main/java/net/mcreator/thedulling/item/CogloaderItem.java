package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class CogloaderItem extends Item {
   private static final int RELOAD_TICKS = 25;

   public CogloaderItem() {
      super(new Properties().durability(100).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.cogloader.description_0"));
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
      super.inventoryTick(stack, level, entity, slotId, isSelected);
      if (!level.isClientSide) {
         if (entity instanceof Player player) {
            if (player.getOffhandItem().equals(stack)) {
               if (stack.getDamageValue() < stack.getMaxDamage()) {
                  CompoundTag tag = stack.getOrCreateTag();
                  int reloadSlot = tag.contains("CogReloadSlot") ? tag.getInt("CogReloadSlot") : -1;
                  int reloadTicks = tag.getInt("CogReloadTicks");
                  boolean playedMid = tag.getBoolean("CogReloadMid");
                  if (reloadSlot == -1) {
                     ItemStack arrowStack = findArrow(player);
                     if (!arrowStack.isEmpty() || player.getAbilities().instabuild) {
                        int selected = player.getInventory().selected;

                        for (int i = 0; i < 9; i++) {
                           if (i != selected) {
                              ItemStack hotbarStack = player.getInventory().getItem(i);
                              if (hotbarStack.getItem() instanceof CrossbowItem && !CrossbowItem.isCharged(hotbarStack)) {
                                 tag.putInt("CogReloadSlot", i);
                                 tag.putInt("CogReloadTicks", 0);
                                 tag.putBoolean("CogReloadMid", false);
                                 level.playSound(
                                    null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_START, SoundSource.PLAYERS, 1.0F, 1.0F
                                 );
                                 return;
                              }
                           }
                        }
                     }
                  } else if (reloadSlot >= 0 && reloadSlot <= 8) {
                     int selected = player.getInventory().selected;
                     ItemStack crossbowStack = player.getInventory().getItem(reloadSlot);
                     if (!(crossbowStack.getItem() instanceof CrossbowItem)) {
                        stopReload(tag);
                     } else if (reloadSlot == selected) {
                        stopReload(tag);
                     } else if (CrossbowItem.isCharged(crossbowStack)) {
                        stopReload(tag);
                     } else {
                        tag.putInt("CogReloadTicks", ++reloadTicks);
                        if (!playedMid && reloadTicks >= 12) {
                           level.playSound(
                              null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE, SoundSource.PLAYERS, 1.0F, 1.0F
                           );
                           tag.putBoolean("CogReloadMid", true);
                        }

                        if (reloadTicks >= 25) {
                           boolean creative = player.getAbilities().instabuild;
                           ItemStack arrowStack = findArrow(player);
                           if (arrowStack.isEmpty() && !creative) {
                              stopReload(tag);
                              return;
                           }

                           ItemStack projectile = creative ? new ItemStack(Items.ARROW) : arrowStack.copy();
                           projectile.setCount(1);
                           if (!creative) {
                              arrowStack.shrink(1);
                              if (arrowStack.isEmpty()) {
                                 player.getInventory().setChanged();
                              }
                           }

                           addChargedProjectile(crossbowStack, projectile);
                           CrossbowItem.setCharged(crossbowStack, true);
                           level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_LOADING_END, SoundSource.PLAYERS, 1.0F, 1.0F);
                           stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(InteractionHand.OFF_HAND));
                           stopReload(tag);
                        }
                     }
                  } else {
                     stopReload(tag);
                  }
               }
            }
         }
      }
   }

   private static ItemStack findArrow(Player player) {
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack s = player.getInventory().getItem(i);
         if (!s.isEmpty() && s.getItem() instanceof ArrowItem) {
            return s;
         }
      }

      return ItemStack.EMPTY;
   }

   private static void addChargedProjectile(ItemStack crossbow, ItemStack projectile) {
      CompoundTag tag = crossbow.getOrCreateTag();
      ListTag list;
      if (tag.contains("ChargedProjectiles", 9)) {
         list = tag.getList("ChargedProjectiles", 10);
      } else {
         list = new ListTag();
      }

      CompoundTag projTag = new CompoundTag();
      projectile.save(projTag);
      list.add(projTag);
      tag.put("ChargedProjectiles", list);
   }

   private static void stopReload(CompoundTag tag) {
      tag.putInt("CogReloadSlot", -1);
      tag.putInt("CogReloadTicks", 0);
      tag.putBoolean("CogReloadMid", false);
   }
}
