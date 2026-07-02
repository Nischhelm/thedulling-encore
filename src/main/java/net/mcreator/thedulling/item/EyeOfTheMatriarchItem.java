package net.mcreator.thedulling.item;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

public class EyeOfTheMatriarchItem extends Item {
   private static final ResourceKey<Structure> BURGEONING_FORTRESS = ResourceKey.create(
      Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoning_fortress")
   );
   private static final int SEARCH_RADIUS_CHUNKS = 100;

   public EyeOfTheMatriarchItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.eye_of_the_matriarch.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      return InteractionResult.PASS;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else if (level instanceof ServerLevel serverLevel) {
         Optional<Reference<Structure>> structureHolderOpt = serverLevel.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(BURGEONING_FORTRESS);
         if (structureHolderOpt.isEmpty()) {
            if (player instanceof ServerPlayer sp) {
               sp.displayClientMessage(Component.literal("Burgeoning Fortress structure not registered."), true);
            }

            return InteractionResultHolder.fail(stack);
         } else {
            Pair<BlockPos, Holder<Structure>> found = serverLevel.getChunkSource()
               .getGenerator()
               .findNearestMapStructure(serverLevel, HolderSet.direct(new Holder[]{(Holder)structureHolderOpt.get()}), player.blockPosition(), 100, false);
            if (found != null && found.getFirst() != null) {
               BlockPos targetPos = (BlockPos)found.getFirst();
               EyeOfEnder eye = new EyeOfEnder(serverLevel, player.getX(), player.getY(0.5), player.getZ());
               ItemStack thrown = stack.copy();
               thrown.setCount(1);
               eye.setItem(thrown);
               eye.signalTo(targetPos);
               serverLevel.addFreshEntity(eye);
               serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 1.0F, 1.0F);
               player.awardStat(Stats.ITEM_USED.get(this));
               player.getCooldowns().addCooldown(this, 20);
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               return InteractionResultHolder.consume(stack);
            } else {
               if (player instanceof ServerPlayer sp) {
                  sp.displayClientMessage(Component.literal("Burgeoning Fortress not found."), true);
               }

               return InteractionResultHolder.fail(stack);
            }
         }
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }
}
