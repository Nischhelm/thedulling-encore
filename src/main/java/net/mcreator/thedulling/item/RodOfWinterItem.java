package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.IceBoulderEntity;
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

public class RodOfWinterItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("6c9f6c3d-0df2-4d7e-9be3-f370cb69fe14");
   private static final Multimap<Attribute, AttributeModifier> MAINHAND_ATTRIBUTES;

   public RodOfWinterItem() {
      super(new Properties().durability(275).fireResistant().rarity(Rarity.RARE));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? MAINHAND_ATTRIBUTES : super.getDefaultAttributeModifiers(slot);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(itemstack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(itemstack);
      } else {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!player.getAbilities().instabuild && ManaPlayerData.getCurrentMana(player) < manaCost) {
            return InteractionResultHolder.fail(itemstack);
         } else {
            if (!level.isClientSide()) {
               if (!(player instanceof ServerPlayer serverPlayer)) {
                  return InteractionResultHolder.fail(itemstack);
               }

               if (!player.getAbilities().instabuild && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  return InteractionResultHolder.fail(itemstack);
               }

               Vec3 look = player.getLookAngle();
               Vec3 spawnPos = player.position().add(0.0, (double)player.getEyeHeight() - 0.15, 0.0).add(look.scale(0.8));
               IceBoulderEntity boulder = new IceBoulderEntity((EntityType<? extends IceBoulderEntity>)ThedullingModEntities.ICE_BOULDER.get(), level);
               boulder.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), player.getXRot());
               double horizontalSpeed = 1.05;
               double verticalBoost = 0.28;
               Vec3 velocity = new Vec3(look.x * horizontalSpeed, look.y * 0.45 + verticalBoost, look.z * horizontalSpeed);
               boulder.setDeltaMovement(velocity);
               level.addFreshEntity(boulder);
               level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1.0F, 0.5F);
               player.getCooldowns().addCooldown(this, 60);
               if (!player.getAbilities().instabuild) {
                  itemstack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
               }
            }

            return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide());
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.getItem() == ThedullingModItems.VERGLASTEEL_INGOT.get() || super.isValidRepairItem(toRepair, repair);
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_winter.description_0"));
   }

   static {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.put(
         (Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Winter mana cost", 6.0, Operation.ADDITION)
      );
      MAINHAND_ATTRIBUTES = builder.build();
   }
}
