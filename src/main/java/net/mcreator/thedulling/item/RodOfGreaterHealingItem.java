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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
import net.minecraftforge.registries.ForgeRegistries;

public class RodOfGreaterHealingItem extends Item {
   private static final UUID MAINHAND_MANA_COST_UUID = UUID.fromString("0e64a322-1b17-4d73-a2e0-2d2b04ff3101");

   public RodOfGreaterHealingItem() {
      super(new Properties().durability(195).rarity(Rarity.RARE));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_greater_healing.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Multimap<Attribute, AttributeModifier> base = super.getAttributeModifiers(slot, stack);
      if (slot != EquipmentSlot.MAINHAND) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(base);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MAINHAND_MANA_COST_UUID, "Rod of Greater Healing mana cost", 9.0, Operation.ADDITION)
         );
         return builder.build();
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player.getHealth() >= player.getMaxHealth()) {
         return InteractionResultHolder.fail(stack);
      } else {
         if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            double rawCost = player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get());
            int manaCost = Mth.ceil(Math.max(0.0, rawCost));
            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }

            player.heal(8.0F);
            level.playSound(
               null,
               player.getX(),
               player.getY(),
               player.getZ(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","block.amethyst_block.break")),
               SoundSource.PLAYERS,
               1.0F,
               1.0F
            );
            player.getCooldowns().addCooldown(this, 80);
            if (!player.getAbilities().instabuild) {
               stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.getItem() == ThedullingModItems.PLANGENT_SHARD.get() || super.isValidRepairItem(toRepair, repair);
   }
}
