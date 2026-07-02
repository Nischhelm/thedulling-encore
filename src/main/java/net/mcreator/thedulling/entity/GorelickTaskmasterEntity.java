package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.GorelickTrust;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class GorelickTaskmasterEntity extends GorelickEntity {
   public GorelickTaskmasterEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends GorelickTaskmasterEntity>)ThedullingModEntities.GORELICK_TASKMASTER.get(), world);
   }

   public GorelickTaskmasterEntity(EntityType<? extends GorelickTaskmasterEntity> type, Level world) {
      super(type, world);
      this.setCustomName(Component.literal("Gorelick Taskmaster"));
      this.setCustomNameVisible(true);
   }

   @Override
   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
         return super.mobInteract(player, hand);
      } else if (hand == InteractionHand.MAIN_HAND) {
         if (!this.level().isClientSide) {
            int trust = GorelickTrust.getTrust(player);
            player.displayClientMessage(Component.literal("Gorelick Trust: " + trust).withStyle(ChatFormatting.RED), true);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return super.mobInteract(player, hand);
      }
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return GorelickEntity.createAttributes();
   }
}
