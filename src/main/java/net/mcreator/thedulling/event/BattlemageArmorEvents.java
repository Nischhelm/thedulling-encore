package net.mcreator.thedulling.event;

import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.item.BattlemageItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BattlemageArmorEvents {
   private static final String DAMAGE_BUFFER_TAG = "BattlemageManaDamageBuffer";

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         if (!player.level().isClientSide()) {
            CompoundTag data = player.getPersistentData();
            if (!isWearingFullBattlemageSet(player)) {
               data.remove("BattlemageManaDamageBuffer");
            } else {
               float damageTaken = event.getAmount();
               if (!(damageTaken <= 0.0F)) {
                  float bufferedDamage = data.getFloat("BattlemageManaDamageBuffer") + damageTaken;
                  int manaGain = Mth.floor(bufferedDamage / 5.0F);
                  if (manaGain > 0) {
                     int currentMana = ManaPlayerData.getCurrentMana(player);
                     int maxMana = Mth.floor((float)player.getAttributeValue((Attribute)ThedullingModAttributes.MANA.get()));
                     int newMana = Math.min(maxMana, currentMana + manaGain);
                     if (newMana > currentMana) {
                        ManaPlayerData.setCurrentMana(player, newMana);
                     }

                     bufferedDamage -= (float)manaGain * 5.0F;
                  }

                  data.putFloat("BattlemageManaDamageBuffer", bufferedDamage);
               }
            }
         }
      }
   }

   private static boolean isWearingFullBattlemageSet(Player player) {
      ItemStack head = player.getInventory().getArmor(3);
      ItemStack chest = player.getInventory().getArmor(2);
      ItemStack legs = player.getInventory().getArmor(1);
      ItemStack feet = player.getInventory().getArmor(0);
      return head.getItem() instanceof BattlemageItem
         && chest.getItem() instanceof BattlemageItem
         && legs.getItem() instanceof BattlemageItem
         && feet.getItem() instanceof BattlemageItem;
   }
}
