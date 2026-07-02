package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class FleetingDaggerItem extends SwordItem {
   private static final int DASH_COOLDOWN_TICKS = 5;
   private static final double DASH_HORIZONTAL_SPEED = 1.0;
   private static final double DASH_VERTICAL_BOOST = 0.25;
   private static final UUID MANA_COST_UUID = UUID.fromString("9d2ee2e6-f7f5-4c84-b2e8-8b42f470f4b7");

   public FleetingDaggerItem() {
      super(new Tier() {
         public int getUses() {
            return 1776;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 2.0F;
         }

         public int getLevel() {
            return 3;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.CATALYST.get())});
         }
      }, 3, -2.0F, new Properties());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.putAll(base);
         b.put((Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_UUID, "Fleeting Dagger mana cost", 1.0, Operation.ADDITION));
         return b.build();
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else {
         Vec3 look = player.getLookAngle();
         Vec3 dir = new Vec3(look.x, 0.0, look.z);
         if (dir.lengthSqr() < 1.0E-4) {
            return InteractionResultHolder.pass(stack);
         } else {
            dir = dir.normalize();
            if (!level.isClientSide) {
               if (!(player instanceof ServerPlayer serverPlayer)) {
                  return InteractionResultHolder.pass(stack);
               }

               int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
               if (manaCost > 0 && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  return InteractionResultHolder.fail(stack);
               }

               Vec3 impulse = dir.scale(1.0).add(0.0, 0.25, 0.0);
               player.setDeltaMovement(impulse);
               player.setOnGround(false);
               player.fallDistance = 0.0F;
               player.hurtMarked = true;
               player.getCooldowns().addCooldown(this, 5);
               if (level instanceof ServerLevel serverLevel) {
                  serverLevel.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(), 22, 0.25, 0.08, 0.25, 0.02);

                  for (int i = 0; i < 12; i++) {
                     double t = (double)i / 11.0;
                     double px = player.getX() - dir.x * t * 0.9;
                     double pz = player.getZ() - dir.z * t * 0.9;
                     serverLevel.sendParticles(ParticleTypes.CLOUD, px, player.getY() + 0.1, pz, 1, 0.02, 0.02, 0.02, 0.0);
                  }
               }

               level.playSound(null, player.blockPosition(), SoundEvents.PARROT_FLY, SoundSource.PLAYERS, 0.9F, 1.2F);
            }

            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.fleeting_dagger.description_0"));
   }
}
