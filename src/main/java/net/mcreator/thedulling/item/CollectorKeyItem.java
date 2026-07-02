package net.mcreator.thedulling.item;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class CollectorKeyItem extends Item {
   private static final String TAG_LINKED = "thedulling_collector_linked";
   private static final String TAG_OWNER = "thedulling_collector_owner";
   private static final String TAG_DIM = "thedulling_collector_dim";
   private static final String TAG_X = "thedulling_collector_x";
   private static final String TAG_Y = "thedulling_collector_y";
   private static final String TAG_Z = "thedulling_collector_z";
   private static final String TAG_SESSION = "thedulling_collector_session";
   private static final String P_ACTIVE = "thedulling_collector_active";
   private static final String P_DIM = "thedulling_collector_dim";
   private static final String P_X = "thedulling_collector_x";
   private static final String P_Y = "thedulling_collector_y";
   private static final String P_Z = "thedulling_collector_z";
   private static final String P_SESSION = "thedulling_collector_session";
   private static final String TAG_EXEMPT_SESSION = "thedulling_collector_exempt";
   private static final int PARTICLE_INTERVAL_TICKS = 20;
   private static final int MOVE_INTERVAL_TICKS = 5;

   public CollectorKeyItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
      MinecraftForge.EVENT_BUS.register(CollectorKeyItem.ForgeHooks.class);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.pass(stack);
      } else if (player.isShiftKeyDown()) {
         return InteractionResultHolder.pass(stack);
      } else {
         boolean wasLinked = isThisKeyActiveForPlayer(stack, player) || stack.hasTag() && stack.getTag().getBoolean("thedulling_collector_linked");
         if (wasLinked) {
            unlink(level, player, stack, true);
            return InteractionResultHolder.success(stack);
         } else {
            return InteractionResultHolder.pass(stack);
         }
      }
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.PASS;
      } else {
         Player player = ctx.getPlayer();
         if (player == null) {
            return InteractionResult.PASS;
         } else {
            ItemStack key = ctx.getItemInHand();
            if (player.isShiftKeyDown()) {
               BlockPos pos = ctx.getClickedPos();
               BlockEntity be = level.getBlockEntity(pos);
               if (be == null) {
                  return InteractionResult.PASS;
               } else if (!be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent()) {
                  return InteractionResult.PASS;
               } else {
                  String ownerId = player.getUUID().toString();
                  String dimId = level.dimension().location().toString();
                  UUID session = UUID.randomUUID();
                  key.getOrCreateTag().putBoolean("thedulling_collector_linked", true);
                  key.getOrCreateTag().putString("thedulling_collector_owner", ownerId);
                  key.getOrCreateTag().putString("thedulling_collector_dim", dimId);
                  key.getOrCreateTag().putInt("thedulling_collector_x", pos.getX());
                  key.getOrCreateTag().putInt("thedulling_collector_y", pos.getY());
                  key.getOrCreateTag().putInt("thedulling_collector_z", pos.getZ());
                  key.getOrCreateTag().putString("thedulling_collector_session", session.toString());
                  player.getPersistentData().putBoolean("thedulling_collector_active", true);
                  player.getPersistentData().putString("thedulling_collector_dim", dimId);
                  player.getPersistentData().putInt("thedulling_collector_x", pos.getX());
                  player.getPersistentData().putInt("thedulling_collector_y", pos.getY());
                  player.getPersistentData().putInt("thedulling_collector_z", pos.getZ());
                  player.getPersistentData().putString("thedulling_collector_session", session.toString());
                  markInventoryBaseline(player.getInventory(), session.toString(), key);
                  player.displayClientMessage(
                     Component.literal("Collector linked to container at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(ChatFormatting.AQUA),
                     true
                  );
                  return InteractionResult.SUCCESS;
               }
            } else {
               boolean wasLinked = isThisKeyActiveForPlayer(key, player) || key.hasTag() && key.getTag().getBoolean("thedulling_collector_linked");
               if (wasLinked) {
                  unlink(level, player, key, true);
                  return InteractionResult.SUCCESS;
               } else {
                  return InteractionResult.PASS;
               }
            }
         }
      }
   }

   public boolean isFoil(ItemStack stack) {
      return stack.hasTag() && stack.getTag().getBoolean("thedulling_collector_linked");
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      if (!level.isClientSide && entity instanceof Player player) {
         if (isThisKeyActiveForPlayer(stack, player)) {
            long gameTime = level.getGameTime();
            if (gameTime % 20L == 0L) {
               GlobalPos gp = getLinkedGlobalPos(stack);
               if (gp != null) {
                  ServerLevel targetLevel = getServerLevel((ServerLevel)level, gp.dimension());
                  if (targetLevel != null && targetLevel.isLoaded(gp.pos())) {
                     RandomSource r = targetLevel.getRandom();
                     double x = (double)gp.pos().getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6;
                     double y = (double)gp.pos().getY() + 1.0 + r.nextDouble() * 0.6;
                     double z = (double)gp.pos().getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6;
                     targetLevel.sendParticles(ParticleTypes.ENCHANT, x, y, z, 6, 0.2, 0.2, 0.2, 0.0);
                  }
               }
            }

            if (gameTime % 5L == 0L) {
               String session = player.getPersistentData().getString("thedulling_collector_session");
               GlobalPos gp = getLinkedGlobalPos(stack);
               if (gp != null && session != null && !session.isEmpty()) {
                  ServerLevel targetLevel = getServerLevel((ServerLevel)level, gp.dimension());
                  if (targetLevel != null && targetLevel.isLoaded(gp.pos())) {
                     BlockEntity be = targetLevel.getBlockEntity(gp.pos());
                     if (be != null) {
                        be.getCapability(ForgeCapabilities.ITEM_HANDLER, null)
                           .ifPresent(handler -> pushNewItemsToContainer(player.getInventory(), handler, session, stack));
                     }
                  }
               }
            }
         }
      }
   }

   private static void markInventoryBaseline(Inventory inv, String session, ItemStack theKey) {
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty() && s != theKey) {
            s.getOrCreateTag().putString("thedulling_collector_exempt", session);
         }
      }
   }

   private static void pushNewItemsToContainer(Inventory inv, IItemHandler target, String session, ItemStack keyStack) {
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty() && s != keyStack && !session.equals(s.getOrCreateTag().getString("thedulling_collector_exempt"))) {
            ItemStack remainder = ItemHandlerHelper.insertItem(target, s.copy(), false);
            int moved = s.getCount() - remainder.getCount();
            if (moved > 0) {
               if (remainder.isEmpty()) {
                  inv.setItem(i, ItemStack.EMPTY);
               } else {
                  inv.setItem(i, remainder);
               }
            }
         }
      }
   }

   private static boolean isThisKeyActiveForPlayer(ItemStack stack, Player player) {
      if (!stack.hasTag()) {
         return false;
      } else if (!player.getPersistentData().getBoolean("thedulling_collector_active")) {
         return false;
      } else {
         String keyOwner = stack.getTag().getString("thedulling_collector_owner");
         String keySession = stack.getTag().getString("thedulling_collector_session");
         String pSession = player.getPersistentData().getString("thedulling_collector_session");
         return !keyOwner.isEmpty() && keyOwner.equals(player.getUUID().toString()) && !keySession.isEmpty() && keySession.equals(pSession);
      }
   }

   private static void unlink(Level level, Player player, ItemStack key, boolean notify) {
      if (isThisKeyActiveForPlayer(key, player)) {
         clearPlayerLink(player);
      }

      clearKeyLink(key);
      if (notify) {
         player.displayClientMessage(Component.literal("Collector link disabled.").withStyle(ChatFormatting.YELLOW), true);
      }
   }

   private static void clearKeyLink(ItemStack key) {
      if (key.hasTag()) {
         key.getTag().remove("thedulling_collector_linked");
         key.getTag().remove("thedulling_collector_owner");
         key.getTag().remove("thedulling_collector_dim");
         key.getTag().remove("thedulling_collector_x");
         key.getTag().remove("thedulling_collector_y");
         key.getTag().remove("thedulling_collector_z");
         key.getTag().remove("thedulling_collector_session");
      }
   }

   private static void clearPlayerLink(Player player) {
      player.getPersistentData().remove("thedulling_collector_active");
      player.getPersistentData().remove("thedulling_collector_dim");
      player.getPersistentData().remove("thedulling_collector_x");
      player.getPersistentData().remove("thedulling_collector_y");
      player.getPersistentData().remove("thedulling_collector_z");
      player.getPersistentData().remove("thedulling_collector_session");
   }

   @Nullable
   private static GlobalPos getLinkedGlobalPos(ItemStack stack) {
      if (stack.hasTag() && stack.getTag().getBoolean("thedulling_collector_linked")) {
         String dimId = stack.getTag().getString("thedulling_collector_dim");
         int x = stack.getTag().getInt("thedulling_collector_x");
         int y = stack.getTag().getInt("thedulling_collector_y");
         int z = stack.getTag().getInt("thedulling_collector_z");
         if (dimId != null && !dimId.isEmpty()) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(dimId));
            return GlobalPos.of(key, new BlockPos(x, y, z));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private static ServerLevel getServerLevel(ServerLevel contextLevel, ResourceKey<Level> dim) {
      MinecraftServer srv = contextLevel.getServer();
      return srv.getLevel(dim);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
      boolean linked = stack.hasTag() && stack.getTag().getBoolean("thedulling_collector_linked");
      lines.add(Component.literal("Shift + Right-click a container to LINK.").withStyle(ChatFormatting.GRAY));
      lines.add(Component.literal("Right-click (air or block) to UNLINK.").withStyle(ChatFormatting.DARK_GRAY));
      if (linked) {
         int x = stack.getTag().getInt("thedulling_collector_x");
         int y = stack.getTag().getInt("thedulling_collector_y");
         int z = stack.getTag().getInt("thedulling_collector_z");
         String dim = stack.getTag().getString("thedulling_collector_dim");
         lines.add(Component.literal("Linked to: " + dim + " @ " + x + " " + y + " " + z).withStyle(ChatFormatting.AQUA));
      } else {
         lines.add(Component.literal("Not linked").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   @EventBusSubscriber(
      bus = Bus.FORGE
   )
   public static class ForgeHooks {
      private static final int CHECK_INTERVAL = 20;

      @SubscribeEvent
      public static void onPlayerTick(PlayerTickEvent e) {
         if (e.phase == Phase.END) {
            Player player = e.player;
            Level level = player.level();
            if (!level.isClientSide) {
               if (level.getGameTime() % 20L == 0L) {
                  boolean active = player.getPersistentData().getBoolean("thedulling_collector_active");
                  if (active) {
                     String session = player.getPersistentData().getString("thedulling_collector_session");
                     if (session != null && !session.isEmpty()) {
                        boolean hasKey = false;

                        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                           ItemStack s = player.getInventory().getItem(i);
                           if (s.getItem() instanceof CollectorKeyItem && session.equals(s.getOrCreateTag().getString("thedulling_collector_session"))) {
                              hasKey = true;
                              break;
                           }
                        }

                        if (!hasKey) {
                           player.displayClientMessage(Component.literal("Collector link disabled (key not found).").withStyle(ChatFormatting.RED), true);
                           CollectorKeyItem.clearPlayerLink(player);
                        } else {
                           String dimId = player.getPersistentData().getString("thedulling_collector_dim");
                           int x = player.getPersistentData().getInt("thedulling_collector_x");
                           int y = player.getPersistentData().getInt("thedulling_collector_y");
                           int z = player.getPersistentData().getInt("thedulling_collector_z");
                           ServerLevel srvLevel = ((ServerLevel)level)
                              .getServer()
                              .getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(dimId)));
                           if (srvLevel != null && srvLevel.isLoaded(new BlockPos(x, y, z))) {
                              BlockEntity be = srvLevel.getBlockEntity(new BlockPos(x, y, z));
                              if (be == null || !be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent()) {
                                 player.displayClientMessage(
                                    Component.literal("Collector link disabled (container missing).").withStyle(ChatFormatting.RED), true
                                 );
                                 CollectorKeyItem.clearPlayerLink(player);
                              }
                           }
                        }
                     } else {
                        CollectorKeyItem.clearPlayerLink(player);
                     }
                  }
               }
            }
         }
      }
   }
}
