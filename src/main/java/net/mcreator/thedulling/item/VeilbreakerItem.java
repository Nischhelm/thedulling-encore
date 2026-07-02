package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.VeilMindControl;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class VeilbreakerItem extends Item {
   public VeilbreakerItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.veilbreaker.description_0"));
      list.add(Component.translatable("item.thedulling.veilbreaker.description_1"));
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      Level level = player.level();
      if (!level.isClientSide && target instanceof Mob mob) {
         boolean cleansed = VeilMindControl.cleanseVeil(mob);
         if (cleansed) {
            level.playSound(null, target.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1.0F, 0.5F);
            if (level instanceof ServerLevel sl) {
               double cx = target.getX();
               double cy = target.getY() + (double)target.getBbHeight() * 0.85;
               double cz = target.getZ();
               int count = 14;
               double spread = 0.35;
               double speed = 0.02;
               sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, cx, cy, cz, count, spread, 0.22, spread, speed);
            }

            return InteractionResult.SUCCESS;
         }
      }

      return InteractionResult.PASS;
   }
}
