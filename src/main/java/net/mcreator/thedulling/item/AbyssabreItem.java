package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.DullingChargeSystem;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.LightningOrbEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.procedures.AbyssabreLivingEntityIsHitWithToolProcedure;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class AbyssabreItem extends SwordItem {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("6cc5909e-820e-43df-baa4-2d1173f2d001");

   public AbyssabreItem() {
      super(new Tier() {
         public int getUses() {
            return 0;
         }

         public float getSpeed() {
            return 0.0F;
         }

         public float getAttackDamageBonus() {
            return 6.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 3, -2.5F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_MODIFIER_UUID, "Abyssabre mana cost", 3.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(itemstack);
      } else if (level.isClientSide) {
         return InteractionResultHolder.sidedSuccess(itemstack, true);
      } else if (player instanceof ServerPlayer serverPlayer) {
         int cost = Mth.ceil(Math.max(0.0, serverPlayer.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, cost)) {
            return InteractionResultHolder.fail(itemstack);
         } else {
            playElectricitySound((ServerLevel)level, serverPlayer);
            removeNearbyCharge((ServerLevel)level, serverPlayer);
            fireLightningOrb((ServerLevel)level, serverPlayer);
            return InteractionResultHolder.success(itemstack);
         }
      } else {
         return InteractionResultHolder.fail(itemstack);
      }
   }

   private static void playElectricitySound(ServerLevel level, Player player) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"));
      if (sound != null) {
         level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.35F, 0.85F + level.getRandom().nextFloat() * 0.35F);
      }
   }

   private static void removeNearbyCharge(ServerLevel level, Player player) {
      AABB area = player.getBoundingBox().inflate(8.0);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, area, entity -> entity.isAlive() && entity != player && DullingChargeSystem.isCharged(entity)
      )) {
         DullingChargeSystem.removeCharge(target);
      }
   }

   private static void fireLightningOrb(ServerLevel level, Player player) {
      Vec3 dir = player.getLookAngle();
      if (!(dir.lengthSqr() < 1.0E-6)) {
         dir = dir.normalize();
         Vec3 start = player.getEyePosition().add(dir.scale(1.1));
         LightningOrbEntity.shoot(level, player, start, dir);
      }
   }

   public boolean hurtEnemy(ItemStack itemstack, LivingEntity entity, LivingEntity sourceentity) {
      boolean retval = super.hurtEnemy(itemstack, entity, sourceentity);
      AbyssabreLivingEntityIsHitWithToolProcedure.execute(entity);
      return retval;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.abyssabre.description_0"));
   }
}
