package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SkySplitterItem extends AxeItem {
   private static final double MAX_RANGE = 32.0;
   private static final int COOLDOWN_TICKS = 10;
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("3df3f4af-c85c-4d1d-8f9d-0b4d4cc6d8d1");
   private static final AttributeModifier MANA_COST_MODIFIER = new AttributeModifier(MANA_COST_MODIFIER_UUID, "Sky Splitter mana cost", 1.0, Operation.ADDITION);

   public SkySplitterItem() {
      super(new Tier() {
         public int getUses() {
            return 6000;
         }

         public float getSpeed() {
            return 10.0F;
         }

         public float getAttackDamageBonus() {
            return 14.0F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 19;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.STAIN_FRAGMENT.get())});
         }
      }, 1.0F, -2.8F, new Properties());
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put((Attribute)ThedullingModAttributes.MANA_COST.get(), MANA_COST_MODIFIER);
      }

      return builder.build();
   }

   private static int getCurrentManaCost(Player player) {
      double totalCost = Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get()));
      return Mth.ceil(totalCost);
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.translatable("item.thedulling.sky_splitter.description_1"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide) {
            if (!(player instanceof ServerPlayer sp)) {
               return InteractionResultHolder.pass(stack);
            }

            int manaCost = getCurrentManaCost(player);
            if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }
         }

         Vec3 eye = player.getEyePosition();
         Vec3 look = player.getViewVector(1.0F);
         Vec3 end = eye.add(look.scale(32.0));
         EntityHitResult ehr = getEntityHit(player, eye, end);
         Vec3 hitPos;
         if (ehr != null) {
            hitPos = ehr.getLocation();
         } else {
            BlockHitResult bhr = level.clip(new ClipContext(eye, end, Block.COLLIDER, Fluid.NONE, player));
            if (bhr.getType() != Type.MISS) {
               hitPos = Vec3.atCenterOf(bhr.getBlockPos());
            } else {
               hitPos = end;
            }
         }

         if (!level.isClientSide && level instanceof ServerLevel sl) {
            LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
               bolt.moveTo(hitPos.x, hitPos.y, hitPos.z);
               bolt.setVisualOnly(false);
               sl.addFreshEntity(bolt);
            }
         }

         player.getCooldowns().addCooldown(this, 10);
         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   @Nullable
   private static EntityHitResult getEntityHit(Player player, Vec3 start, Vec3 end) {
      AABB searchBox = player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0);
      Predicate<Entity> filter = e -> !e.isSpectator() && e.isPickable() && e.isAlive() && e != player;
      return ProjectileUtil.getEntityHitResult(player, start, end, searchBox, filter, 1024.0);
   }
}
