package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.event.CosmicGoldHoePulseEvents;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class CosmicGoldHoeItem extends HoeItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("4c9d7a1e-0e8b-4b3e-8a41-2c6f9f3b1d22");
   private static final int CHARGE_TICKS = 20;
   private static final int COOLDOWN_TICKS = 300;

   public CosmicGoldHoeItem() {
      super(new Tier() {
         public int getUses() {
            return 4320;
         }

         public float getSpeed() {
            return 16.0F;
         }

         public float getAttackDamageBonus() {
            return 0.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 33;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.COSMIC_GOLD_INGOT.get())});
         }
      }, 0, -1.0F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> original = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return original;
      } else {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(original);
         builder.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Cosmic Gold block reach", 0.5, Operation.MULTIPLY_TOTAL));
         return builder.build();
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
      super.onUseTick(level, living, stack, remainingUseDuration);
      if (living instanceof Player player) {
         if (!player.getCooldowns().isOnCooldown(this)) {
            int usedTicks = this.getUseDuration(stack) - remainingUseDuration;
            if (usedTicks >= 20) {
               if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                  CosmicGoldHoePulseEvents.startPulse(serverPlayer);
                  player.getCooldowns().addCooldown(this, 300);
               }

               player.stopUsingItem();
            }
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Hold RMB to fertilize surrounding flora. 15s cooldown."));
   }
}
