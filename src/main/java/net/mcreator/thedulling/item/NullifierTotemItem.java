package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.entity.NullifierHeartEntity;
import net.mcreator.thedulling.entity.NullifierTetherVfxEntity;
import net.mcreator.thedulling.event.NullifierTotemEvents;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class NullifierTotemItem extends Item {
   public NullifierTotemItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
         NullifierTotemEvents.discardActiveTotemHeart(serverPlayer);
         BlockPos spawnPos = findHeartSpawnPosition(serverLevel, serverPlayer);
         NullifierHeartEntity heart = new NullifierHeartEntity((EntityType<NullifierHeartEntity>)ThedullingModEntities.NULLIFIER_HEART.get(), serverLevel);
         heart.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, serverPlayer.getYRot(), 0.0F);
         heart.configureAsTotemHeart(serverPlayer);
         serverLevel.addFreshEntity(heart);
         serverPlayer.getPersistentData().putUUID("TheDullingActiveNullifierTotemHeart", heart.getUUID());
         NullifierTetherVfxEntity tether = new NullifierTetherVfxEntity(
            (EntityType<NullifierTetherVfxEntity>)ThedullingModEntities.NULLIFIER_TETHER_VFX.get(), serverLevel
         );
         tether.setLinks(serverPlayer.getUUID(), heart.getUUID());
         tether.moveTo(
            serverPlayer.getX(),
            serverPlayer.getY() + (double)serverPlayer.getBbHeight() * 0.5,
            serverPlayer.getZ(),
            serverPlayer.getYRot(),
            serverPlayer.getXRot()
         );
         serverLevel.addFreshEntity(tether);
         serverPlayer.getCooldowns().addCooldown(this, 20);
         return InteractionResultHolder.sidedSuccess(stack, false);
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   private static BlockPos findHeartSpawnPosition(ServerLevel level, ServerPlayer player) {
      Vec3 look = player.getLookAngle();
      BlockPos origin = player.blockPosition();

      for (int distance = 4; distance <= 10; distance++) {
         int x = Mth.floor(player.getX() + look.x * (double)distance);
         int z = Mth.floor(player.getZ() + look.z * (double)distance);

         for (int dy = 4; dy >= -6; dy--) {
            BlockPos feet = new BlockPos(x, origin.getY() + dy, z);
            if (isStandable(level, feet)) {
               return feet;
            }
         }
      }

      for (int attempt = 0; attempt < 32; attempt++) {
         double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
         double distance = 3.0 + player.getRandom().nextDouble() * 5.0;
         int x = origin.getX() + Mth.floor(Math.cos(angle) * distance);
         int z = origin.getZ() + Mth.floor(Math.sin(angle) * distance);

         for (int dyx = 4; dyx >= -6; dyx--) {
            BlockPos feet = new BlockPos(x, origin.getY() + dyx, z);
            if (isStandable(level, feet)) {
               return feet;
            }
         }
      }

      return origin;
   }

   private static boolean isStandable(ServerLevel level, BlockPos feet) {
      BlockPos below = feet.below();
      return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
         && level.getBlockState(feet).isAir()
         && level.getBlockState(feet.above()).isAir();
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.nullifier_totem.description_0"));
   }
}
