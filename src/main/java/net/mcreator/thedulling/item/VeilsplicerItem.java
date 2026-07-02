package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class VeilsplicerItem extends SwordItem {
   private static final double RANGE = 16.0;

   public VeilsplicerItem() {
      super(new Tier() {
         public int getUses() {
            return 1779;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 3.0F;
         }

         public int getLevel() {
            return 3;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.BASIC_CORE.get())});
         }
      }, 3, -2.4F, new Properties());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.veilsplicer.description_0"));
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      Level level = player.level();
      if (!level.isClientSide && target instanceof Mob mob && tryCleanse(player, mob)) {
         return InteractionResult.SUCCESS;
      }

      return InteractionResult.PASS;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      EntityHitResult hit = getMobLookTarget(player, 16.0);
      if (hit == null || !(hit.getEntity() instanceof Mob mob)) {
         return InteractionResultHolder.pass(stack);
      } else if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else {
         return tryCleanse(player, mob) ? InteractionResultHolder.success(stack) : InteractionResultHolder.pass(stack);
      }
   }

   private static EntityHitResult getMobLookTarget(Player player, double range) {
      Vec3 start = player.getEyePosition();
      Vec3 look = player.getViewVector(1.0F);
      Vec3 end = start.add(look.scale(range));
      AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
      return ProjectileUtil.getEntityHitResult(player, start, end, box, entity -> {
         if (entity instanceof Mob mob && mob.isAlive() && !mob.isSpectator()) {
            return true;
         }

         return false;
      }, range * range);
   }

   private static boolean tryCleanse(Player player, Mob mob) {
      Level level = player.level();
      boolean cleansed = VeilMindControl.cleanseVeil(mob);
      if (!cleansed) {
         return false;
      } else {
         level.playSound(null, mob.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0F, 0.5F);
         if (level instanceof ServerLevel sl) {
            double cx = mob.getX();
            double cy = mob.getY() + (double)mob.getBbHeight() * 0.85;
            double cz = mob.getZ();
            int count = 14;
            double spread = 0.35;
            double speed = 0.02;
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, count, spread, 0.22, spread, speed);
         }

         player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true));
         return true;
      }
   }
}
