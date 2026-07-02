package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.util.ShadowOrbManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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

public class RodOfShadowsItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("a6bb7eb6-e6e5-4ff1-bf68-7f6818fc2a15");
   private static final int COOLDOWN_TICKS = 200;

   public RodOfShadowsItem() {
      super(new Properties().durability(175).rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_shadows.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      if (slot == EquipmentSlot.MAINHAND) {
         Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
         builder.putAll(super.getDefaultAttributeModifiers(slot));
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Shadows mana cost", 6.0, Operation.ADDITION)
         );
         return builder.build();
      } else {
         return super.getDefaultAttributeModifiers(slot);
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (level.isClientSide()) {
            return InteractionResultHolder.sidedSuccess(stack, true);
         } else {
            if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
               return InteractionResultHolder.fail(stack);
            }

            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            } else {
               Vec3 spawnPos = player.getEyePosition().add(player.getLookAngle().scale(1.25));
               ShadowOrbManager.start(serverLevel, spawnPos, player);
               stack.hurtAndBreak(1, serverPlayer, broken -> broken.broadcastBreakEvent(hand));
               player.getCooldowns().addCooldown(this, 200);
               player.awardStat(Stats.ITEM_USED.get(this));
               serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_DEATH, SoundSource.PLAYERS, 1.0F, 0.2F);
               emitInkRing(serverLevel, player);
               return InteractionResultHolder.sidedSuccess(stack, false);
            }
         }
      }
   }

   private static void emitInkRing(ServerLevel level, Player player) {
      double radius = 1.35;
      double y = player.getY() + 0.15;
      int points = 18;

      for (int i = 0; i < points; i++) {
         double angle = (Math.PI * 2) * (double)i / (double)points;
         double x = player.getX() + Math.cos(angle) * radius;
         double z = player.getZ() + Math.sin(angle) * radius;
         level.sendParticles(ParticleTypes.SQUID_INK, x, y, z, 1, 0.0, 0.02, 0.0, 0.0);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.getItem() == ThedullingModItems.SHADOW_STEEL.get() || super.isValidRepairItem(toRepair, repair);
   }
}
