package net.mcreator.thedulling.init;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.GameRules.Category;
import net.minecraft.world.level.GameRules.IntegerValue;
import net.minecraft.world.level.GameRules.Key;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.MOD
)
public class ThedullingModGameRules {
   public static final Key<BooleanValue> ROLLING_EVENT_ALLOWED = GameRules.register("rollingEventAllowed", Category.SPAWNING, BooleanValue.create(false));
   public static final Key<BooleanValue> MODDED_MISSIONARY_SPAWNS = GameRules.register("moddedMissionarySpawns", Category.SPAWNING, BooleanValue.create(true));
   public static final Key<BooleanValue> THROTTLED_DULLING_SPEED = GameRules.register("throttledDullingSpeed", Category.MISC, BooleanValue.create(true));
   public static final Key<BooleanValue> ANNOYING_BATS_RULE = GameRules.register("annoyingBatsRule", Category.SPAWNING, BooleanValue.create(false));
   public static final Key<IntegerValue> SPIRE_GROWTH_SPEED = GameRules.register("spireGrowthSpeed", Category.MISC, IntegerValue.create(1));
   public static final Key<BooleanValue> INFINITEMANA = GameRules.register("infinitemana", Category.PLAYER, BooleanValue.create(false));
   public static final Key<BooleanValue> DULLINGDARKNESS = GameRules.register("dullingdarkness", Category.MISC, BooleanValue.create(true));
   public static final Key<BooleanValue> ADAPTICONVIOLENCE = GameRules.register("adapticonviolence", Category.PLAYER, BooleanValue.create(false));
   public static final Key<BooleanValue> TRANSPARENTPORTALS = GameRules.register("transparentportals", Category.MISC, BooleanValue.create(true));
   public static final Key<BooleanValue> STREAMER_MODE = GameRules.register("streamerMode", Category.PLAYER, BooleanValue.create(false));
}
