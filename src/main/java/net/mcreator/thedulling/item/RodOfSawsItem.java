package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.SawbladeEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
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

public class RodOfSawsItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("2d1b0d6e-9f4b-44c8-bc40-0c7a4d1c1c27");

   public RodOfSawsItem() {
      super(new Properties().durability(122).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_saws.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.sidedSuccess(stack, true);
      } else if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            Vec3 look = player.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            if (flat.lengthSqr() < 1.0E-6) {
               flat = Vec3.directionFromRotation(0.0F, player.getYRot());
            }

            flat = flat.normalize();
            Vec3 spawnPos = player.position().add(0.0, 0.1, 0.0).add(flat.scale(0.95));
            SawbladeEntity sawblade = new SawbladeEntity((EntityType<SawbladeEntity>)ThedullingModEntities.SAWBLADE.get(), level);
            sawblade.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
            sawblade.setOwnerEntity(player);
            sawblade.setTravelDirection(flat);
            sawblade.setHurtDullAllies(true);
            level.addFreshEntity(sawblade);
            level.playSound(
               null,
               player.getX(),
               player.getY(),
               player.getZ(),
               SoundEvents.GRINDSTONE_USE,
               SoundSource.PLAYERS,
               0.85F,
               0.95F + level.random.nextFloat() * 0.15F
            );
            if (!player.getAbilities().instabuild) {
               stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResultHolder.sidedSuccess(stack, false);
         }
      } else {
         return InteractionResultHolder.fail(stack);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.GAZE_ROD.get()) || super.isValidRepairItem(toRepair, repair);
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Saws mana cost", 2.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }
}
