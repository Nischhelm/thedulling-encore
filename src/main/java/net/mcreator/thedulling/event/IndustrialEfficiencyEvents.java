package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class IndustrialEfficiencyEvents {
   private static final UUID INDUSTRIAL_EFFICIENCY_REACH_UUID = UUID.fromString("9ef9b0ec-b823-44fb-bd71-06a9399a3f2d");
   private static final double SURVIVAL_REACH_BONUS = 2.25;
   private static final double CREATIVE_REACH_BONUS = 2.5;

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         AttributeInstance reach = player.getAttribute((Attribute)ForgeMod.BLOCK_REACH.get());
         if (reach != null) {
            boolean active = isHoldingIndustrialEfficiencyTool(player);
            double desiredAmount = player.getAbilities().instabuild ? 2.5 : 2.25;
            AttributeModifier current = reach.getModifier(INDUSTRIAL_EFFICIENCY_REACH_UUID);
            if (!active) {
               if (current != null) {
                  reach.removeModifier(INDUSTRIAL_EFFICIENCY_REACH_UUID);
               }
            } else {
               if (current == null || current.getAmount() != desiredAmount) {
                  if (current != null) {
                     reach.removeModifier(INDUSTRIAL_EFFICIENCY_REACH_UUID);
                  }

                  reach.addTransientModifier(
                     new AttributeModifier(INDUSTRIAL_EFFICIENCY_REACH_UUID, "Industrial Efficiency block reach", desiredAmount, Operation.ADDITION)
                  );
               }
            }
         }
      }
   }

   private static boolean isHoldingIndustrialEfficiencyTool(Player player) {
      return hasIndustrialEfficiency(player.getMainHandItem()) || hasIndustrialEfficiency(player.getOffhandItem());
   }

   private static boolean hasIndustrialEfficiency(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.INDUSTRIAL_EFFICIENCY.get(), stack) > 0
         : false;
   }
}
