package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;

public class RodOfHoardingItem extends Item {
   public RodOfHoardingItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack itemstack) {
      return true;
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_hoarding.description_0"));
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide()) {
         if (entity instanceof LivingEntity le) {
            if (ItemStack.isSameItemSameTags(le.getOffhandItem(), stack)) {
               double R = 7.0;
               AABB box = new AABB(entity.getX() - 7.0, entity.getY() - 1.5, entity.getZ() - 7.0, entity.getX() + 7.0, entity.getY() + 2.5, entity.getZ() + 7.0);
               List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box, Entity::isAlive);
               if (!items.isEmpty()) {
                  Vec3 attractCenter = entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);

                  for (ItemEntity it : items) {
                     it.setExtendedLifetime();
                     if (it.isOnFire()) {
                        it.clearFire();
                     }

                     if (it.isInLava()) {
                        it.setDeltaMovement(it.getDeltaMovement().add(0.0, 0.08, 0.0));
                     }

                     BlockPos ipos = it.blockPosition();
                     if (level.getBlockState(ipos).is(Blocks.CACTUS)) {
                        Vec3 away = it.position().subtract(Vec3.atCenterOf(ipos)).normalize();
                        if (away.lengthSqr() > 1.0E-4) {
                           it.setDeltaMovement(it.getDeltaMovement().add(away.scale(0.15)));
                        } else {
                           it.setDeltaMovement(it.getDeltaMovement().add(0.15, 0.0, 0.0));
                        }
                     }

                     Vec3 toHolder = attractCenter.subtract(it.position());
                     double dist = toHolder.length();
                     if (!(dist < 0.1)) {
                        Vec3 pull = toHolder.normalize().scale(0.2);
                        Vec3 damped = it.getDeltaMovement().scale(0.8).add(pull);
                        double max = 0.6;
                        if (damped.lengthSqr() > max * max) {
                           damped = damped.normalize().scale(max);
                        }

                        it.setDeltaMovement(damped);
                        if (level.getGameTime() % 8L == 0L) {
                           ((ServerLevel)level).sendParticles(ParticleTypes.SMOKE, it.getX(), it.getY() + 0.05, it.getZ(), 1, 0.02, 0.01, 0.02, 0.0);
                        }

                        if (dist < 0.75 && level.getGameTime() % 10L == 0L) {
                           SoundEvent s = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.item.pickup"));
                           if (s != null) {
                              level.playSound(null, it.blockPosition(), s, SoundSource.PLAYERS, 0.2F, 1.1F);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
