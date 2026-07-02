package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.event.entity.player.PlayerEvent.ItemCraftedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.ItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RecipeUnlockHandler {
   @SubscribeEvent
   public static void onItemPickup(ItemPickupEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         ItemStack var3 = event.getStack();
         unlockRecipesUsingItem(player, var3.getItem());
      }
   }

   @SubscribeEvent
   public static void onItemCrafted(ItemCraftedEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         ItemStack var3 = event.getCrafting();
         unlockRecipesUsingItem(player, var3.getItem());
      }
   }

   private static void unlockRecipesUsingItem(ServerPlayer player, Item item) {
      MinecraftServer server = player.getServer();
      if (server != null) {
         RecipeManager recipeManager = server.getRecipeManager();
         ItemStack probeStack = new ItemStack(item);
         List<ResourceLocation> recipesToUnlock = new ArrayList<>();

         for (CraftingRecipe recipe : recipeManager.getAllRecipesFor(RecipeType.CRAFTING)) {
            boolean usesItem = false;

            for (Ingredient ingredient : recipe.getIngredients()) {
               if (!ingredient.isEmpty() && ingredient.test(probeStack)) {
                  usesItem = true;
                  break;
               }
            }

            if (usesItem) {
               recipesToUnlock.add(recipe.getId());
            }
         }

         if (!recipesToUnlock.isEmpty()) {
            player.awardRecipesByKey(recipesToUnlock.toArray(new ResourceLocation[0]));
         }
      }
   }
}
