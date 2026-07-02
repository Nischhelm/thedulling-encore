package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.BloodVortexEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraftforge.registries.ForgeRegistries;

public class RodOfTormentItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("9bf7a6f2-1c0f-487b-9c64-bf8f3a4e6f18");

   public RodOfTormentItem() {
      super(new Properties().durability(225).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_torment.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Torment mana cost", 10.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            BloodVortexEntity vortex = new BloodVortexEntity((EntityType<? extends BloodVortexEntity>)ThedullingModEntities.BLOOD_VORTEX.get(), level);
            vortex.setOwnerPlayer(serverPlayer);
            double spawnDistance = 0.9;
            double spawnY = serverPlayer.getEyeY() - 0.18;
            double lookX = serverPlayer.getLookAngle().x;
            double lookY = serverPlayer.getLookAngle().y;
            double lookZ = serverPlayer.getLookAngle().z;
            vortex.moveTo(
               serverPlayer.getX() + lookX * spawnDistance,
               spawnY + lookY * spawnDistance,
               serverPlayer.getZ() + lookZ * spawnDistance,
               serverPlayer.getYRot(),
               serverPlayer.getXRot()
            );
            vortex.setDeltaMovement(serverPlayer.getLookAngle().normalize().scale(0.38));
            level.addFreshEntity(vortex);
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tormentcast"));
            if (sound != null) {
               float pitch = 0.95F + level.random.nextFloat() * 0.1F;
               level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
            }

            player.getCooldowns().addCooldown(this, 80);
            stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, true);
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.VERGLASTEEL_INGOT.get()) || super.isValidRepairItem(toRepair, repair);
   }
}
