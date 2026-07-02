package net.mcreator.thedulling.event;

import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.MoonGravityManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.item.ExoItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ExoArmorEvents {
   private static final String AIR_MANA_TIMER_TAG = "ExoAirManaTimer";

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer player) {
            if (!player.level().isClientSide()) {
               CompoundTag data = player.getPersistentData();
               boolean fullSet = isWearingFullExoSet(player);
               if (!fullSet) {
                  if (MoonGravityManager.hasMoonGravity(player)) {
                     MoonGravityManager.setMoonGravity(player, false);
                  }

                  data.remove("ExoAirManaTimer");
               } else {
                  if (!MoonGravityManager.hasMoonGravity(player)) {
                     MoonGravityManager.setMoonGravity(player, true);
                  }

                  if (isNaturallyAirborne(player)) {
                     int timer = data.getInt("ExoAirManaTimer") + 1;
                     if (timer >= 20) {
                        restoreMana(player, 1);
                        timer = 0;
                     }

                     data.putInt("ExoAirManaTimer", timer);
                  } else {
                     data.putInt("ExoAirManaTimer", 0);
                  }
               }
            }
         }
      }
   }

   private static void restoreMana(ServerPlayer player, int amount) {
      if (amount > 0) {
         int currentMana = ManaPlayerData.getCurrentMana(player);
         int maxMana = Mth.floor((float)player.getAttributeValue((Attribute)ThedullingModAttributes.MANA.get()));
         int newMana = Math.min(maxMana, currentMana + amount);
         if (newMana > currentMana) {
            ManaPlayerData.setCurrentMana(player, newMana);
         }
      }
   }

   private static boolean isNaturallyAirborne(Player player) {
      return !player.onGround()
         && !player.isInWaterOrBubble()
         && !player.onClimbable()
         && !player.isPassenger()
         && !player.getAbilities().flying
         && !player.isFallFlying();
   }

   private static boolean isWearingFullExoSet(Player player) {
      ItemStack head = player.getInventory().getArmor(3);
      ItemStack chest = player.getInventory().getArmor(2);
      ItemStack legs = player.getInventory().getArmor(1);
      ItemStack feet = player.getInventory().getArmor(0);
      return head.getItem() instanceof ExoItem && chest.getItem() instanceof ExoItem && legs.getItem() instanceof ExoItem && feet.getItem() instanceof ExoItem;
   }
}
