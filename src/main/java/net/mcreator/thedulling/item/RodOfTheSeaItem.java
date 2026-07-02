package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.WaterBoltEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class RodOfTheSeaItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("4b9d2f65-f8d8-4490-9313-9b6aeb6fc6d3");

   public RodOfTheSeaItem() {
      super(new Properties().durability(115).rarity(Rarity.COMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_the_sea.description_0"));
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
            Vec3 spawnPos = player.getEyePosition().add(look.scale(0.7));
            WaterBoltEntity bolt = new WaterBoltEntity((EntityType<? extends WaterBoltEntity>)ThedullingModEntities.WATER_BOLT.get(), level);
            bolt.setOwner(player);
            bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
            bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.35F, 0.0F);
            level.addFreshEntity(bolt);
            level.playSound(
               null, player.getX(), player.getY(), player.getZ(), SoundEvents.DROWNED_SHOOT, SoundSource.PLAYERS, 0.9F, 1.15F + level.random.nextFloat() * 0.1F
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
      return repair.is(Items.PRISMARINE_SHARD) || super.isValidRepairItem(toRepair, repair);
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of the Sea mana cost", 1.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }
}
