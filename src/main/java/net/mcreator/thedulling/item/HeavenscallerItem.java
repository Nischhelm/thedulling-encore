package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.HolyBladeEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

public class HeavenscallerItem extends SwordItem {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("7ec14de8-87b5-45ee-a0dd-2b38280f6d76");
   private static final UUID BLOCK_REACH_MODIFIER_UUID = UUID.fromString("e8b8ec8a-d42f-406b-8db1-5f8395f7c6b2");
   private static final UUID ENTITY_REACH_MODIFIER_UUID = UUID.fromString("1c4b9a0c-b796-43e8-9a52-28f1724cb544");

   public HeavenscallerItem() {
      super(new Tier() {
         public int getUses() {
            return 0;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 11.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 20;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 3, -2.5F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.heavenscaller.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Heavenscaller mana cost", 5.0, Operation.ADDITION)
         );
         builder.put(
            (Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_MODIFIER_UUID, "Heavenscaller block reach", 1.0, Operation.MULTIPLY_TOTAL)
         );
         builder.put(
            (Attribute)ForgeMod.ENTITY_REACH.get(),
            new AttributeModifier(ENTITY_REACH_MODIFIER_UUID, "Heavenscaller entity reach", 1.0, Operation.MULTIPLY_TOTAL)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            HolyBladeEntity blade = new HolyBladeEntity((EntityType<? extends HolyBladeEntity>)ThedullingModEntities.HOLY_BLADE.get(), level);
            blade.setOwnerPlayer(serverPlayer);
            double spawnDistance = 0.9;
            double spawnY = serverPlayer.getEyeY() - 0.12;
            Vec3 look = serverPlayer.getLookAngle().normalize();
            blade.moveTo(
               serverPlayer.getX() + look.x * spawnDistance,
               spawnY + look.y * spawnDistance,
               serverPlayer.getZ() + look.z * spawnDistance,
               serverPlayer.getYRot(),
               serverPlayer.getXRot()
            );
            blade.setDeltaMovement(look.scale(0.34));
            level.addFreshEntity(blade);
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "holybladecast"));
            if (sound != null) {
               float pitch = 0.95F + level.random.nextFloat() * 0.1F;
               level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
            }

            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, true);
      }
   }
}
