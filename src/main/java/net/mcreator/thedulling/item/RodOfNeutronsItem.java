package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.util.RadiationFieldManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class RodOfNeutronsItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("cf425f17-11c6-4e2f-92d3-7c41e29f5e7f");
   private static final int COOLDOWN_TICKS = 200;

   public RodOfNeutronsItem() {
      super(new Properties().durability(238).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_neutrons.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      if (slot == EquipmentSlot.MAINHAND) {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(super.getDefaultAttributeModifiers(slot));
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Neutrons mana cost", 5.0, Operation.ADDITION)
         );
         return builder.build();
      } else {
         return super.getDefaultAttributeModifiers(slot);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.RAW_THORIUM.get()) || super.isValidRepairItem(toRepair, repair);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (level.isClientSide()) {
         return InteractionResultHolder.sidedSuccess(stack, true);
      } else {
         if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }

            Vec3 spawnPos = player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0);
            RadiationFieldManager.start(serverLevel, spawnPos);
            stack.hurtAndBreak(1, serverPlayer, broken -> broken.broadcastBreakEvent(hand));
            player.getCooldowns().addCooldown(this, 200);
            player.awardStat(Stats.ITEM_USED.get(this));
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "geigercounter"));
            if (sound != null) {
               serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            }

            return InteractionResultHolder.sidedSuccess(stack, false);
         }

         return InteractionResultHolder.fail(stack);
      }
   }
}
