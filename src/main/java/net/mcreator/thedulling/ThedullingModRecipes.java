package net.mcreator.thedulling;

import net.mcreator.thedulling.recipe.RitualDuplicateRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModRecipes {
   public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, "thedulling");
   public static final RegistryObject<RecipeSerializer<RitualDuplicateRecipe>> RITUAL_DUPLICATE_SERIALIZER = SERIALIZERS.register(
      "ritual_duplicate", RitualDuplicateRecipe.Serializer::new
   );

   public static void register(IEventBus bus) {
      SERIALIZERS.register(bus);
   }
}
