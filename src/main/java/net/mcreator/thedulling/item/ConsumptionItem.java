package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.ConsumptionVortexEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

public class ConsumptionItem extends AxeItem {
   private static final int CHARGE_TICKS = 40;
   private static final int COOLDOWN_TICKS = 360;
   private static final double MAX_CAST_RANGE = 12.0;
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("3f9bb1a7-e50a-45dc-ae27-2e3894c2a632");
   private static final UUID ENTITY_REACH_UUID = UUID.fromString("d2864c5d-9b30-4c76-a4f4-03b5b00c62c8");
   private static final UUID MANA_COST_UUID = UUID.fromString("0df881c2-1a6b-45a9-9454-56ca49352b6a");
   private final Multimap<Attribute, AttributeModifier> consumptionMainhandModifiers = ImmutableMultimap.builder()
      .putAll(super.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND))
      .put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Consumption block reach", 1.0, Operation.MULTIPLY_BASE))
      .put((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ENTITY_REACH_UUID, "Consumption entity reach", 1.0, Operation.MULTIPLY_BASE))
      .put((Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_UUID, "Consumption mana cost", 8.0, Operation.ADDITION))
      .build();

   public ConsumptionItem() {
      super(new Tier() {
         public int getUses() {
            return 4397;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 14.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.DEVOURER_CORE.get())});
         }
      }, 1.0F, -3.2F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? this.consumptionMainhandModifiers : super.getDefaultAttributeModifiers(slot);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else {
         player.startUsingItem(hand);
         return InteractionResultHolder.consume(stack);
      }
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
      if (living instanceof Player player) {
         int elapsed = this.getUseDuration(stack) - remainingUseDuration;
         if (elapsed == 40) {
            if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
               if (!(player instanceof ServerPlayer serverPlayer)) {
                  living.stopUsingItem();
                  return;
               }

               int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
               if (manaCost > 0 && !ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                  living.stopUsingItem();
                  return;
               }

               Vec3 spawnPos = findSpawnPos(player);
               ConsumptionVortexEntity vortex = new ConsumptionVortexEntity(
                  (EntityType<? extends ConsumptionVortexEntity>)ThedullingModEntities.CONSUMPTION_VORTEX.get(), serverLevel
               );
               vortex.setOwnerUUID(player.getUUID());
               vortex.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
               serverLevel.addFreshEntity(vortex);
               SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "consumption"));
               if (sound != null) {
                  serverLevel.playSound(null, spawnPos.x, spawnPos.y, spawnPos.z, sound, SoundSource.PLAYERS, 1.5F, 1.0F);
               }

               player.getCooldowns().addCooldown(this, 360);
            }

            living.stopUsingItem();
         }
      }
   }

   private static Vec3 findSpawnPos(Player player) {
      Vec3 start = player.getEyePosition(1.0F);
      Vec3 look = player.getViewVector(1.0F).normalize();
      Vec3 end = start.add(look.scale(12.0));
      HitResult hit = player.level().clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      Vec3 pos = hit.getType() == Type.MISS ? end : hit.getLocation().subtract(look.scale(1.25));
      Vec3 minForward = start.add(look.scale(2.0));
      if (pos.distanceToSqr(start) < 4.0) {
         pos = minForward;
      }

      return pos;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.consumption.description_0"));
   }
}
