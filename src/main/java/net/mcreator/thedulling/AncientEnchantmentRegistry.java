package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

public final class AncientEnchantmentRegistry {
   private static final Map<Enchantment, AncientEnchantmentRegistry.AncientOutput> VANILLA_TO_ANCIENT = new HashMap<>();
   private static boolean initialized = false;

   private AncientEnchantmentRegistry() {
   }

   private static Enchantment v(String path) {
      Enchantment e = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", path));
      if (e == null) {
         throw new IllegalStateException("[TheDulling] Missing vanilla enchantment: minecraft:" + path);
      } else {
         return e;
      }
   }

   private static void blank(Enchantment vanilla) {
      VANILLA_TO_ANCIENT.put(vanilla, null);
   }

   private static void map(Enchantment vanilla, Enchantment ancient, int level) {
      VANILLA_TO_ANCIENT.put(vanilla, new AncientEnchantmentRegistry.AncientOutput(ancient, level));
   }

   private static void initIfNeeded() {
      if (!initialized) {
         initialized = true;
         map(v("protection"), (Enchantment)ThedullingModEnchantments.ADAPTIVE_PROTECTION.get(), 1);
         map(v("fire_protection"), (Enchantment)ThedullingModEnchantments.DRACONIC_PROTECTION.get(), 1);
         map(v("feather_falling"), (Enchantment)ThedullingModEnchantments.PHOENIX_FALLING.get(), 1);
         map(v("blast_protection"), (Enchantment)ThedullingModEnchantments.BLAST_ABSORPTION.get(), 1);
         map(v("projectile_protection"), (Enchantment)ThedullingModEnchantments.ARCANE_PROTECTION.get(), 1);
         map(v("respiration"), (Enchantment)ThedullingModEnchantments.HADAL_RESPIRATION.get(), 1);
         map(v("aqua_affinity"), (Enchantment)ThedullingModEnchantments.ABYSSAL_AFFINITY.get(), 1);
         map(v("thorns"), (Enchantment)ThedullingModEnchantments.DEMONIC_REFLECTION.get(), 1);
         map(v("depth_strider"), (Enchantment)ThedullingModEnchantments.SHARK_STRIDER.get(), 1);
         map(v("frost_walker"), (Enchantment)ThedullingModEnchantments.JOTUNHEIM_WALKER.get(), 1);
         map(v("soul_speed"), (Enchantment)ThedullingModEnchantments.WRAITH_SPEED.get(), 1);
         map(v("swift_sneak"), (Enchantment)ThedullingModEnchantments.SHADOW_SNEAK.get(), 1);
         map(v("sharpness"), (Enchantment)ThedullingModEnchantments.RAZOR_SHARPNESS.get(), 1);
         map(v("smite"), (Enchantment)ThedullingModEnchantments.RADIANT_SMITE.get(), 1);
         map(v("bane_of_arthropods"), (Enchantment)ThedullingModEnchantments.SCOURGE_OF_ARACHNE.get(), 1);
         map(v("knockback"), (Enchantment)ThedullingModEnchantments.TITANFIST.get(), 1);
         map(v("fire_aspect"), (Enchantment)ThedullingModEnchantments.INFERNAL_ASPECT.get(), 1);
         map(v("looting"), (Enchantment)ThedullingModEnchantments.MIDAS_TOUCH.get(), 1);
         map(v("sweeping"), (Enchantment)ThedullingModEnchantments.SWEEPING_STORM.get(), 1);
         map(v("efficiency"), (Enchantment)ThedullingModEnchantments.INDUSTRIAL_EFFICIENCY.get(), 1);
         map(v("silk_touch"), (Enchantment)ThedullingModEnchantments.VOID_TOUCH.get(), 1);
         map(v("unbreaking"), (Enchantment)ThedullingModEnchantments.EVERLASTING.get(), 1);
         map(v("fortune"), (Enchantment)ThedullingModEnchantments.GLORIOUS_FORTUNE.get(), 1);
         map(v("power"), (Enchantment)ThedullingModEnchantments.VOLANT_POWER.get(), 1);
         map(v("punch"), (Enchantment)ThedullingModEnchantments.DIVINE_PUNCH.get(), 1);
         map(v("flame"), (Enchantment)ThedullingModEnchantments.OLYMPIAN_FLAME.get(), 1);
         map(v("infinity"), (Enchantment)ThedullingModEnchantments.ARCANE_INFINITY.get(), 1);
         map(v("luck_of_the_sea"), (Enchantment)ThedullingModEnchantments.LUCK_OF_THE_SEVEN_SEAS.get(), 1);
         map(v("lure"), (Enchantment)ThedullingModEnchantments.IRRESISTIBLE_LURE.get(), 1);
         map(v("loyalty"), (Enchantment)ThedullingModEnchantments.WARP_LOYALTY.get(), 1);
         map(v("impaling"), (Enchantment)ThedullingModEnchantments.WHALING.get(), 1);
         map(v("riptide"), (Enchantment)ThedullingModEnchantments.MAELSTROM.get(), 1);
         map(v("channeling"), (Enchantment)ThedullingModEnchantments.TEMPEST.get(), 1);
         map(v("multishot"), (Enchantment)ThedullingModEnchantments.ARROW_STORM.get(), 1);
         map(v("quick_charge"), (Enchantment)ThedullingModEnchantments.TANTIVY.get(), 1);
         map(v("piercing"), (Enchantment)ThedullingModEnchantments.VITAL_PIERCING.get(), 1);
         map(v("mending"), (Enchantment)ThedullingModEnchantments.CONVALESCENCE.get(), 1);
         verifyVanillaCoverage();
      }
   }

   private static void verifyVanillaCoverage() {
      for (Enchantment e : ForgeRegistries.ENCHANTMENTS.getValues()) {
         ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(e);
         if (id != null && "minecraft".equals(id.getNamespace()) && !VANILLA_TO_ANCIENT.containsKey(e)) {
            System.err.println("[TheDulling] AncientEnchantmentRegistry missing explicit entry for: " + id);
         }
      }
   }

   public static AncientEnchantmentRegistry.AncientOutput getAncientOutput(Enchantment inputVanillaEnchant) {
      initIfNeeded();
      return VANILLA_TO_ANCIENT.get(inputVanillaEnchant);
   }

   public static final class AncientOutput {
      public final Enchantment enchantment;
      public final int level;

      public AncientOutput(Enchantment enchantment, int level) {
         this.enchantment = enchantment;
         this.level = level;
      }
   }
}
