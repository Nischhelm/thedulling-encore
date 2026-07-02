package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.event.DestructionDashHandler;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

public class DestructionItem extends SwordItem {
   private static final int CHARGE_TICKS = 30;
   private static final int COOLDOWN_TICKS = 160;
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("8f4d8f6c-bf2a-4d83-a7ea-88d1a6d0f5a1");
   private static final UUID ENTITY_REACH_UUID = UUID.fromString("b8cb4dc5-c14a-4b8e-9e64-e7695b7992e0");
   private static final UUID MANA_COST_UUID = UUID.fromString("3b7f2d1f-3f88-4cbb-a962-6d6c5f6f3d2a");
   private final Multimap<Attribute, AttributeModifier> destructionMainhandModifiers = ImmutableMultimap.builder()
      .putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND))
      .put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Destruction block reach", 1.0, Operation.MULTIPLY_BASE))
      .put((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ENTITY_REACH_UUID, "Destruction entity reach", 1.0, Operation.MULTIPLY_BASE))
      .put((Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_UUID, "Destruction mana cost", 4.0, Operation.ADDITION))
      .build();

   public DestructionItem() {
      super(new Tier() {
         public int getUses() {
            return 4739;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 11.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.DESTROYER_CORE.get())});
         }
      }, 3, -2.6F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? this.destructionMainhandModifiers : super.getDefaultAttributeModifiers(slot);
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
      if (living instanceof Player player) {
         int elapsed = this.getUseDuration(stack) - remainingUseDuration;
         if (elapsed == 30) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
               int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
               if (manaCost > 0 && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  living.stopUsingItem();
                  return;
               }

               DestructionDashHandler.startDash(serverPlayer);
               player.getCooldowns().addCooldown(this, 160);
            }

            living.stopUsingItem();
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.destruction.description_0"));
   }
}
