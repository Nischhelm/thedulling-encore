package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ConvictionChainsManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class RodOfConvictionItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("2d155bd7-f8a2-4d3c-b2f8-ec94fa232e4d");

   public RodOfConvictionItem() {
      super(new Properties().durability(225).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_conviction.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Conviction mana cost", 6.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player instanceof ServerPlayer serverPlayer) {
         int affected = ConvictionChainsManager.previewTargetCount(serverPlayer);
         if (affected <= 0) {
            return InteractionResultHolder.fail(stack);
         } else {
            int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            } else {
               int applied = ConvictionChainsManager.cast(serverPlayer);
               if (applied <= 0) {
                  return InteractionResultHolder.fail(stack);
               } else {
                  player.getCooldowns().addCooldown(this, 60);
                  stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
                  return InteractionResultHolder.consume(stack);
               }
            }
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, true);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.VERGLASTEEL_INGOT.get()) || super.isValidRepairItem(toRepair, repair);
   }
}
