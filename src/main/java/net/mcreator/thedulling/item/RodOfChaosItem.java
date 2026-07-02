package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ChaosBeamManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class RodOfChaosItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("7f5db8e7-0b2d-4e8d-9cfd-b3a44b4b7d61");
   private static final int MANA_PULSE_INTERVAL = 10;

   public RodOfChaosItem() {
      super(new Properties().durability(225).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_chaos.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Chaos mana cost", 1.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            serverPlayer.startUsingItem(hand);
            ChaosBeamManager.start(serverPlayer, hand == InteractionHand.MAIN_HAND);
            stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(stack);
         }
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
      if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer) {
         int usedTicks = this.getUseDuration(stack) - remainingUseDuration;
         if (usedTicks > 0 && usedTicks % 10 == 0) {
            int manaCost = Mth.ceil(Math.max(0.0, serverPlayer.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               serverPlayer.stopUsingItem();
               ChaosBeamManager.stop(serverPlayer);
            }
         }
      }
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
      super.releaseUsing(stack, level, entity, timeLeft);
      if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer) {
         ChaosBeamManager.stop(serverPlayer);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.VERGLASTEEL_INGOT.get()) || super.isValidRepairItem(toRepair, repair);
   }
}
