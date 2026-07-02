package net.mcreator.thedulling.recipe;

import com.google.gson.JsonObject;
import net.mcreator.thedulling.ThedullingModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class RitualDuplicateRecipe implements CraftingRecipe {
   private final ResourceLocation id;
   private final Ingredient dust;
   private final Ingredient center;
   private final int outCount;
   private final ItemStack displayResult;

   public RitualDuplicateRecipe(ResourceLocation id, Ingredient dust, Ingredient center, int outCount, ItemStack displayResult) {
      this.id = id;
      this.dust = dust;
      this.center = center;
      this.outCount = outCount;
      this.displayResult = displayResult;
   }

   public boolean matches(CraftingContainer inv, Level level) {
      if (inv.getWidth() != 3 || inv.getHeight() != 3) {
         return false;
      } else if (!inv.getItem(0).isEmpty()) {
         return false;
      } else if (!inv.getItem(2).isEmpty()) {
         return false;
      } else if (!inv.getItem(6).isEmpty()) {
         return false;
      } else if (!inv.getItem(8).isEmpty()) {
         return false;
      } else if (!this.dust.test(inv.getItem(1))) {
         return false;
      } else if (!this.dust.test(inv.getItem(3))) {
         return false;
      } else if (!this.dust.test(inv.getItem(5))) {
         return false;
      } else if (!this.dust.test(inv.getItem(7))) {
         return false;
      } else {
         ItemStack mid = inv.getItem(4);
         return !mid.isEmpty() && this.center.test(mid);
      }
   }

   public CraftingBookCategory category() {
      return CraftingBookCategory.MISC;
   }

   public ItemStack assemble(CraftingContainer inv, RegistryAccess registryAccess) {
      ItemStack mid = inv.getItem(4);
      if (mid.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack out = mid.copy();
         out.setCount(this.outCount);
         return out;
      }
   }

   public boolean canCraftInDimensions(int w, int h) {
      return w == 3 && h == 3;
   }

   public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
      NonNullList<ItemStack> rem = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack stack = inv.getItem(i);
         if (stack.hasCraftingRemainingItem()) {
            rem.set(i, stack.getCraftingRemainingItem());
         }
      }

      return rem;
   }

   public NonNullList<Ingredient> getIngredients() {
      NonNullList<Ingredient> list = NonNullList.withSize(9, Ingredient.EMPTY);
      list.set(1, this.dust);
      list.set(3, this.dust);
      list.set(4, this.center);
      list.set(5, this.dust);
      list.set(7, this.dust);
      return list;
   }

   public ItemStack getResultItem(RegistryAccess registryAccess) {
      return this.displayResult.copy();
   }

   public boolean isSpecial() {
      return true;
   }

   public String getGroup() {
      return "";
   }

   public ItemStack getToastSymbol() {
      return this.displayResult.copy();
   }

   public ResourceLocation getId() {
      return this.id;
   }

   public RecipeSerializer<?> getSerializer() {
      return (RecipeSerializer<?>)ThedullingModRecipes.RITUAL_DUPLICATE_SERIALIZER.get();
   }

   public RecipeType<?> getType() {
      return RecipeType.CRAFTING;
   }

   public static class Serializer implements RecipeSerializer<RitualDuplicateRecipe> {
      public RitualDuplicateRecipe fromJson(ResourceLocation id, JsonObject json) {
         JsonObject keyObj = GsonHelper.getAsJsonObject(json, "key");
         Ingredient a = Ingredient.fromJson(GsonHelper.getAsJsonObject(keyObj, "a"));
         Ingredient b = Ingredient.fromJson(GsonHelper.getAsJsonObject(keyObj, "b"));
         int count = 2;
         ItemStack display = ItemStack.EMPTY;
         if (json.has("result")) {
            JsonObject res = GsonHelper.getAsJsonObject(json, "result");
            count = GsonHelper.getAsInt(res, "count", 2);
            String itemId = GsonHelper.getAsString(res, "item", "");
            if (!itemId.isEmpty()) {
               Item item = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(itemId));
               if (item != null) {
                  display = new ItemStack(item, count);
               }
            }
         }

         return new RitualDuplicateRecipe(id, a, b, count, display);
      }

      public RitualDuplicateRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
         Ingredient dust = Ingredient.fromNetwork(buf);
         Ingredient center = Ingredient.fromNetwork(buf);
         int outCount = buf.readVarInt();
         ItemStack display = buf.readItem();
         return new RitualDuplicateRecipe(id, dust, center, outCount, display);
      }

      public void toNetwork(FriendlyByteBuf buf, RitualDuplicateRecipe recipe) {
         recipe.dust.toNetwork(buf);
         recipe.center.toNetwork(buf);
         buf.writeVarInt(recipe.outCount);
         buf.writeItem(recipe.displayResult);
      }
   }
}
