package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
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

public class RodOfHealingItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("9c4c67e7-3db7-4fb6-a13f-4b89f749fdd5");
   private static final Multimap<Attribute, AttributeModifier> MAINHAND_ATTRIBUTES;

   public RodOfHealingItem() {
      super(new Properties().durability(115).rarity(Rarity.RARE));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? MAINHAND_ATTRIBUTES : super.getDefaultAttributeModifiers(slot);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(itemstack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(itemstack);
      } else if (player.getHealth() >= player.getMaxHealth()) {
         return InteractionResultHolder.fail(itemstack);
      } else {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!player.getAbilities().instabuild && ManaPlayerData.getCurrentMana(player) < manaCost) {
            return InteractionResultHolder.fail(itemstack);
         } else {
            if (!level.isClientSide()) {
               if (!(player instanceof ServerPlayer serverPlayer)) {
                  return InteractionResultHolder.fail(itemstack);
               }

               if (!player.getAbilities().instabuild && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  return InteractionResultHolder.fail(itemstack);
               }

               player.heal(4.0F);
               player.getCooldowns().addCooldown(this, 20);
               if (!player.getAbilities().instabuild) {
                  itemstack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
               }
            }

            return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.ELDERWOOD_ROD.get()) || super.isValidRepairItem(toRepair, repair);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_healing.description_0"));
   }

   static {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.put(
         (Attribute)ThedullingModAttributes.MANA_COST.get(),
         new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Healing mana cost", 3.0, Operation.ADDITION)
      );
      MAINHAND_ATTRIBUTES = builder.build();
   }
}
