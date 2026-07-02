package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class GorelickTrust {
   public static final int MIN_TRUST = -250;
   public static final int MAX_TRUST = 1024;
   private static final String NBT_KEY = "thedulling_gorelick_trust";

   private GorelickTrust() {
   }

   public static int getTrust(Player player) {
      if (player == null) {
         return 0;
      } else {
         ensurePresent(player);
         return clamp(player.getPersistentData().getInt("thedulling_gorelick_trust"));
      }
   }

   public static int setTrust(Player player, int value) {
      if (player == null) {
         return 0;
      } else if (player.level().isClientSide) {
         return getTrust(player);
      } else {
         ensurePresent(player);
         int v = clamp(value);
         player.getPersistentData().putInt("thedulling_gorelick_trust", v);
         return v;
      }
   }

   public static int addTrust(Player player, int delta) {
      if (player == null) {
         return 0;
      } else if (player.level().isClientSide) {
         return getTrust(player);
      } else {
         int cur = getTrust(player);
         int next = clamp(cur + delta);
         player.getPersistentData().putInt("thedulling_gorelick_trust", next);
         return next;
      }
   }

   public static boolean trustAtLeast(Player player, int threshold) {
      return getTrust(player) >= threshold;
   }

   private static int clamp(int v) {
      return Mth.clamp(v, -250, 1024);
   }

   private static void ensurePresent(Player player) {
      CompoundTag tag = player.getPersistentData();
      if (!tag.contains("thedulling_gorelick_trust")) {
         tag.putInt("thedulling_gorelick_trust", 0);
      } else {
         int raw = tag.getInt("thedulling_gorelick_trust");
         int clamped = clamp(raw);
         if (raw != clamped) {
            tag.putInt("thedulling_gorelick_trust", clamped);
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerClone(Clone event) {
      Player oldP = event.getOriginal();
      Player newP = event.getEntity();
      CompoundTag oldTag = oldP.getPersistentData();
      int trust = oldTag.contains("thedulling_gorelick_trust") ? clamp(oldTag.getInt("thedulling_gorelick_trust")) : 0;
      newP.getPersistentData().putInt("thedulling_gorelick_trust", trust);
   }
}
