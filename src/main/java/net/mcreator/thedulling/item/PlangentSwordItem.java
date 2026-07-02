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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class PlangentSwordItem extends SwordItem {
   private static final double REVEAL_RANGE = 24.0;
   private static final int GLOW_DURATION_TICKS = 200;
   private static final int COOLDOWN_TICKS = 5;
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("b0d2d78d-7d8f-4f9f-9e63-0ecf6522a5d4");
   private static final AttributeModifier MANA_COST_MODIFIER = new AttributeModifier(
      MANA_COST_MODIFIER_UUID, "Plangent Sword mana cost", 2.0, Operation.ADDITION
   );

   public PlangentSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 3900;
         }

         public float getSpeed() {
            return 6.0F;
         }

         public float getAttackDamageBonus() {
            return 5.0F;
         }

         public int getLevel() {
            return 2;
         }

         public int getEnchantmentValue() {
            return 24;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.PLANGENT_SHARD.get())});
         }
      }, 3, -2.3F, new Properties());
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put((Attribute)ThedullingModAttributes.MANA_COST.get(), MANA_COST_MODIFIER);
      }

      return builder.build();
   }

   private static int getCurrentManaCost(Player player) {
      double totalCost = Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get()));
      return Mth.ceil(totalCost);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!player.isShiftKeyDown()) {
         return InteractionResultHolder.pass(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide) {
            if (!(player instanceof ServerPlayer sp)) {
               return InteractionResultHolder.pass(stack);
            }

            AABB box = player.getBoundingBox().inflate(24.0);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player && !e.isAlliedTo(player));
            if (targets.isEmpty()) {
               return InteractionResultHolder.pass(stack);
            }

            int manaCost = getCurrentManaCost(player);
            if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }

            for (LivingEntity target : targets) {
               target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, true));
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.getCooldowns().addCooldown(this, 5);
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Sneak+RMB to reveal nearby foes."));
   }
}
