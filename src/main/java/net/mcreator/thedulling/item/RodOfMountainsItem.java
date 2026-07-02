package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.RodOfEarthWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.level.block.state.BlockState;

public class RodOfMountainsItem extends Item {
   private static final UUID MANA_COST_UUID_MAIN = UUID.fromString("c48f1db5-2397-4f0d-a0d4-e7b55f1e3d11");
   private static final UUID MANA_COST_UUID_OFF = UUID.fromString("3cb2f8a7-f5d2-4d3b-a640-1fd16b07e7a2");

   public RodOfMountainsItem() {
      super(new Properties().durability(300).rarity(Rarity.RARE));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
      b.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == EquipmentSlot.MAINHAND) {
         b.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_UUID_MAIN, "Rod of Mountains mana cost", 2.0, Operation.ADDITION)
         );
      } else if (slot == EquipmentSlot.OFFHAND) {
         b.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_UUID_OFF, "Rod of Mountains mana cost (offhand)", 2.0, Operation.ADDITION)
         );
      }

      return b.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else {
         if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BlockPos onPos = player.blockPosition().below();
            BlockState onState = level.getBlockState(onPos);
            boolean solid = !onState.isAir() && onState.getFluidState().isEmpty() && onState.isFaceSturdy(level, onPos, Direction.UP) && player.onGround();
            if (!solid) {
               return InteractionResultHolder.fail(stack);
            }

            int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (manaCost > 0 && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }

            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 0.6F);
            RodOfEarthWaveManager.startMountains(serverLevel, serverPlayer, onPos);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0, false, true));
            player.getCooldowns().addCooldown(this, 80);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            return InteractionResultHolder.success(stack);
         }

         return InteractionResultHolder.fail(stack);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.DULLWARK_CORE.get()) || super.isValidRepairItem(toRepair, repair);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_mountains.description_0"));
   }
}
