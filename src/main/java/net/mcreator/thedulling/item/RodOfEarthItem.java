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

public class RodOfEarthItem extends Item {
   private static final int COOLDOWN_TICKS = 5;
   private static final UUID ROD_OF_EARTH_MANA_COST_UUID = UUID.fromString("4f7d841f-1d63-45ff-9020-7ec2dc0f3ef6");
   private final Multimap<Attribute, AttributeModifier> defaultModifiers;

   public RodOfEarthItem() {
      super(new Properties().durability(200).rarity(Rarity.UNCOMMON));
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.put(
         (Attribute)ThedullingModAttributes.MANA_COST.get(),
         new AttributeModifier(ROD_OF_EARTH_MANA_COST_UUID, "thedulling.rod_of_earth.mana_cost", 1.0, Operation.ADDITION)
      );
      this.defaultModifiers = builder.build();
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      return slot == EquipmentSlot.MAINHAND ? this.defaultModifiers : super.getAttributeModifiers(slot, stack);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else {
         if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.fail(stack);
         }

         if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
         } else {
            BlockPos onPos = player.blockPosition().below();
            BlockState onState = level.getBlockState(onPos);
            boolean solid = !onState.isAir() && onState.getFluidState().isEmpty() && onState.isFaceSturdy(level, onPos, Direction.UP) && player.onGround();
            if (!solid) {
               return InteractionResultHolder.fail(stack);
            } else {
               double manaCostValue = player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get());
               int manaCost = Mth.ceil((float)Math.max(0.0, manaCostValue));
               if (manaCost > 0 && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  return InteractionResultHolder.fail(stack);
               } else {
                  level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 0.8F);
                  RodOfEarthWaveManager.start(serverLevel, serverPlayer, onPos);
                  player.getCooldowns().addCooldown(this, 5);
                  stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
                  return InteractionResultHolder.success(stack);
               }
            }
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.GAZE_ROD.get()) || super.isValidRepairItem(toRepair, repair);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_earth.description_0"));
   }
}
