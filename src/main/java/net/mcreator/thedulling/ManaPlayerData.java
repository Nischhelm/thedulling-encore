package net.mcreator.thedulling;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

public class ManaPlayerData {
   private static final String KEY_CURRENT_MANA = "thedulling_current_mana";
   private static final String KEY_PERMANENT_MANA = "thedulling_permanent_mana";
   private static final String KEY_EMERALD_APPLE_USED = "thedulling_emerald_apple_used";
   private static final String KEY_XP_MANA_PROGRESS = "thedulling_xp_mana_progress";
   private static final UUID PERMANENT_MANA_UUID = UUID.fromString("6d21d77d-5d8d-48bb-a33f-fcd2d0182f53");

   private static CompoundTag getPersisted(Player player) {
      CompoundTag persisted = player.getPersistentData().getCompound("PlayerPersisted");
      player.getPersistentData().put("PlayerPersisted", persisted);
      return persisted;
   }

   public static int getPermanentManaBonus(Player player) {
      return getPersisted(player).getInt("thedulling_permanent_mana");
   }

   public static boolean hasConsumedEmeraldApple(Player player) {
      return getPersisted(player).getBoolean("thedulling_emerald_apple_used");
   }

   public static void markConsumedEmeraldApple(Player player) {
      getPersisted(player).putBoolean("thedulling_emerald_apple_used", true);
   }

   public static int getMaxMana(Player player) {
      AttributeInstance attribute = player.getAttribute((Attribute)ThedullingModAttributes.MANA.get());
      return attribute == null ? 0 : Math.max(0, Mth.floor(attribute.getValue()));
   }

   public static boolean isInfiniteMana(Player player) {
      return player != null && player.level() != null ? player.level().getGameRules().getBoolean(ThedullingModGameRules.INFINITEMANA) : false;
   }

   public static int getCurrentMana(Player player) {
      CompoundTag tag = getPersisted(player);
      int maxMana = getMaxMana(player);
      if (isInfiniteMana(player)) {
         return maxMana;
      } else if (!tag.contains("thedulling_current_mana")) {
         tag.putInt("thedulling_current_mana", maxMana);
         return maxMana;
      } else {
         int currentMana = Mth.clamp(tag.getInt("thedulling_current_mana"), 0, maxMana);
         if (currentMana != tag.getInt("thedulling_current_mana")) {
            tag.putInt("thedulling_current_mana", currentMana);
         }

         return currentMana;
      }
   }

   public static void setCurrentMana(Player player, int value) {
      if (player != null) {
         int maxMana = getMaxMana(player);
         int clamped = Mth.clamp(value, 0, maxMana);
         if (isInfiniteMana(player)) {
            clamped = maxMana;
         }

         CompoundTag tag = getPersisted(player);
         if (!tag.contains("thedulling_current_mana") || tag.getInt("thedulling_current_mana") != clamped) {
            tag.putInt("thedulling_current_mana", clamped);
            if (player instanceof ServerPlayer serverPlayer) {
               sync(serverPlayer);
            }
         }
      }
   }

   public static void giveMana(Player player, int amount) {
      if (player != null) {
         if (isInfiniteMana(player)) {
            setCurrentMana(player, getMaxMana(player));
         } else if (amount > 0) {
            setCurrentMana(player, getCurrentMana(player) + amount);
         }
      }
   }

   public static void refillToFull(Player player) {
      setCurrentMana(player, getMaxMana(player));
   }

   public static boolean spendMana(Player player, int amount) {
      if (amount <= 0) {
         return true;
      } else if (isInfiniteMana(player)) {
         return true;
      } else {
         int current = getCurrentMana(player);
         if (current < amount) {
            return false;
         } else {
            setCurrentMana(player, current - amount);
            return true;
         }
      }
   }

   public static void addPermanentMana(ServerPlayer player, int amount) {
      if (amount > 0) {
         int oldMax = getMaxMana(player);
         int oldCurrent = getCurrentMana(player);
         CompoundTag tag = getPersisted(player);
         tag.putInt("thedulling_permanent_mana", tag.getInt("thedulling_permanent_mana") + amount);
         reapplyPermanentManaModifier(player);
         int newMax = getMaxMana(player);
         int gainedCapacity = Math.max(0, newMax - oldMax);
         setCurrentMana(player, oldCurrent + gainedCapacity);
         sync(player);
      }
   }

   public static void reapplyPermanentManaModifier(ServerPlayer player) {
      AttributeInstance attribute = player.getAttribute((Attribute)ThedullingModAttributes.MANA.get());
      if (attribute != null) {
         attribute.removeModifier(PERMANENT_MANA_UUID);
         int permanentBonus = getPermanentManaBonus(player);
         if (permanentBonus > 0) {
            attribute.addPermanentModifier(
               new AttributeModifier(PERMANENT_MANA_UUID, "thedulling.permanent_mana_bonus", (double)permanentBonus, Operation.ADDITION)
            );
         }
      }
   }

   public static int getXpManaProgress(Player player) {
      return Mth.clamp(getPersisted(player).getInt("thedulling_xp_mana_progress"), 0, 4);
   }

   public static void setXpManaProgress(Player player, int value) {
      getPersisted(player).putInt("thedulling_xp_mana_progress", Mth.clamp(value, 0, 4));
   }

   public static void addXpTowardMana(ServerPlayer player, int xpAmount) {
      if (xpAmount > 0) {
         int maxMana = getMaxMana(player);
         if (maxMana <= 0) {
            setXpManaProgress(player, 0);
         } else {
            int currentMana = getCurrentMana(player);
            if (currentMana >= maxMana) {
               setXpManaProgress(player, 0);
            } else {
               int totalProgress = getXpManaProgress(player) + xpAmount;
               int manaToRestore = totalProgress / 5;
               int remainder = totalProgress % 5;
               if (manaToRestore <= 0) {
                  setXpManaProgress(player, remainder);
               } else {
                  int room = maxMana - currentMana;
                  int manaApplied = Math.min(manaToRestore, room);
                  if (manaApplied > 0) {
                     giveMana(player, manaApplied);
                  }

                  if (currentMana + manaApplied >= maxMana) {
                     remainder = 0;
                  }

                  setXpManaProgress(player, remainder);
               }
            }
         }
      }
   }

   public static void sync(ServerPlayer player) {
      DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ManaSyncS2CPacket(getCurrentMana(player), getMaxMana(player)));
   }
}
