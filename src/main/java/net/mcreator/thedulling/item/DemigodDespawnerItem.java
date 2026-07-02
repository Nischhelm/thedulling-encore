package net.mcreator.thedulling.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class DemigodDespawnerItem extends Item {
   private static final ResourceLocation DEMIGOD_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "demigod");

   public DemigodDespawnerItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.COMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.demigod_despawner.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else {
         this.runDespawner(level, player);
         return InteractionResultHolder.consume(stack);
      }
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      Player player = context.getPlayer();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player == null) {
         return InteractionResult.PASS;
      } else {
         this.runDespawner(level, player);
         return InteractionResult.CONSUME;
      }
   }

   private void runDespawner(Level level, Player player) {
      if (level instanceof ServerLevel server) {
         if (!player.getAbilities().instabuild) {
            player.displayClientMessage(Component.literal("Creative mode only."), true);
         } else {
            EntityType<?> demigodType = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(DEMIGOD_ID);
            if (demigodType == null) {
               player.displayClientMessage(Component.literal("Demigod entity type was not found."), true);
            } else {
               List<Entity> toRemove = new ArrayList<>();

               for (Entity entity : server.getAllEntities()) {
                  if (entity != null && !entity.isRemoved() && entity.getType() == demigodType) {
                     toRemove.add(entity);
                  }
               }

               for (Entity entityx : toRemove) {
                  entityx.discard();
               }

               player.displayClientMessage(Component.literal("Despawned " + toRemove.size() + " Demigod entities."), true);
            }
         }
      }
   }
}
