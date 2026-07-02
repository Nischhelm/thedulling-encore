package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RodOfFireItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("5b1a86c3-56fb-4e52-a126-3d31cf91d0b0");

   public RodOfFireItem() {
      super(new Properties().stacksTo(1).durability(125).fireResistant().rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_fire.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.sidedSuccess(stack, true);
      } else if (!(player instanceof ServerPlayer serverPlayer)) {
         return InteractionResultHolder.fail(stack);
      } else {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            Vec3 eyePos = player.getEyePosition();
            Vec3 forward = player.getLookAngle().normalize();
            Vec3 spawnPos = eyePos.add(forward.scale(0.7));
            float[] yawOffsets = new float[]{-22.5F, 0.0F, 22.5F};

            for (float yawOffset : yawOffsets) {
               Vec3 dir = Vec3.directionFromRotation(player.getXRot(), player.getYRot() + yawOffset).normalize();
               SmallFireball fireball = new SmallFireball(level, player, dir.x, dir.y, dir.z);
               fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
               level.addFreshEntity(fireball);
            }

            level.playSound(
               null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F
            );
            if (!player.getAbilities().instabuild) {
               stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResultHolder.sidedSuccess(stack, false);
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is(Items.BLAZE_ROD) || super.isValidRepairItem(toRepair, repair);
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Fire mana cost", 1.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }
}
