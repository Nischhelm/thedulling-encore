package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.RodOfNecromancyMinionManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class RodOfNecromancyItem extends Item {
   private static final UUID MANA_COST_UUID = UUID.fromString("c75e4b5d-91a4-42fb-b2a0-1e2f2fb91d24");

   public RodOfNecromancyItem() {
      super(new Properties().durability(150).rarity(Rarity.UNCOMMON));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else {
         if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            double rawCost = player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get());
            int cost = Mth.ceil(Math.max(0.0, rawCost));
            if (!ManaPlayerData.spendMana(serverPlayer, cost)) {
               return InteractionResultHolder.fail(stack);
            }

            boolean spawned = RodOfNecromancyMinionManager.spawnBonelingPack(serverLevel, serverPlayer);
            if (!spawned) {
               ManaPlayerData.giveMana(serverPlayer, cost);
               return InteractionResultHolder.fail(stack);
            }

            player.getCooldowns().addCooldown(this, 80);
            if (!player.getAbilities().instabuild) {
               stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResultHolder.success(stack);
         }

         return InteractionResultHolder.fail(stack);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is(Items.GHAST_TEAR) || super.isValidRepairItem(toRepair, repair);
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Multimap<Attribute, AttributeModifier> original = super.getAttributeModifiers(slot, stack);
      if (slot != EquipmentSlot.MAINHAND) {
         return original;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(original);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_UUID, "Rod of Necromancy mana cost", 3.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_necromancy.description_0"));
   }
}
