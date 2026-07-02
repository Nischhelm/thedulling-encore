package net.mcreator.thedulling.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModSounds {
   public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "thedulling");
   public static final RegistryObject<SoundEvent> DULLMOAN = REGISTRY.register(
      "dullmoan", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"))
   );
   public static final RegistryObject<SoundEvent> DULLSTOMP = REGISTRY.register(
      "dullstomp", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp"))
   );
   public static final RegistryObject<SoundEvent> DULLCRUMBLE = REGISTRY.register(
      "dullcrumble", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"))
   );
   public static final RegistryObject<SoundEvent> CHURCH = REGISTRY.register(
      "church", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "church"))
   );
   public static final RegistryObject<SoundEvent> DULLHIT = REGISTRY.register(
      "dullhit", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"))
   );
   public static final RegistryObject<SoundEvent> DULLAMBIENCE = REGISTRY.register(
      "dullambience", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullambience"))
   );
   public static final RegistryObject<SoundEvent> METEORSOUND = REGISTRY.register(
      "meteorsound", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "meteorsound"))
   );
   public static final RegistryObject<SoundEvent> GRUNT = REGISTRY.register(
      "grunt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grunt"))
   );
   public static final RegistryObject<SoundEvent> PILLAR = REGISTRY.register(
      "pillar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "pillar"))
   );
   public static final RegistryObject<SoundEvent> GOSPEL = REGISTRY.register(
      "gospel", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gospel"))
   );
   public static final RegistryObject<SoundEvent> YVXZ = REGISTRY.register(
      "yvxz", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "yvxz"))
   );
   public static final RegistryObject<SoundEvent> DULLSHOT = REGISTRY.register(
      "dullshot", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot"))
   );
   public static final RegistryObject<SoundEvent> SAVANT = REGISTRY.register(
      "savant", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "savant"))
   );
   public static final RegistryObject<SoundEvent> WIND___ = REGISTRY.register(
      "wind...", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "wind..."))
   );
   public static final RegistryObject<SoundEvent> FEDDY = REGISTRY.register(
      "feddy", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "feddy"))
   );
   public static final RegistryObject<SoundEvent> INCREDIDULL = REGISTRY.register(
      "incredidull", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "incredidull"))
   );
   public static final RegistryObject<SoundEvent> DARKBREATHERIDLE = REGISTRY.register(
      "darkbreatheridle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "darkbreatheridle"))
   );
   public static final RegistryObject<SoundEvent> DARKBREATHERSCREAM = REGISTRY.register(
      "darkbreatherscream", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "darkbreatherscream"))
   );
   public static final RegistryObject<SoundEvent> INTERFOLDAMBIENT = REGISTRY.register(
      "interfoldambient", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "interfoldambient"))
   );
   public static final RegistryObject<SoundEvent> WHISPERING = REGISTRY.register(
      "whispering", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "whispering"))
   );
   public static final RegistryObject<SoundEvent> WYRDCLAW = REGISTRY.register(
      "wyrdclaw", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "wyrdclaw"))
   );
   public static final RegistryObject<SoundEvent> ZEALOT = REGISTRY.register(
      "zealot", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "zealot"))
   );
   public static final RegistryObject<SoundEvent> RUMBLE = REGISTRY.register(
      "rumble", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rumble"))
   );
   public static final RegistryObject<SoundEvent> HEARTBEAT = REGISTRY.register(
      "heartbeat", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "heartbeat"))
   );
   public static final RegistryObject<SoundEvent> SKITTERING = REGISTRY.register(
      "skittering", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "skittering"))
   );
   public static final RegistryObject<SoundEvent> CAULDRON = REGISTRY.register(
      "cauldron", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "cauldron"))
   );
   public static final RegistryObject<SoundEvent> SPLAT = REGISTRY.register(
      "splat", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "splat"))
   );
   public static final RegistryObject<SoundEvent> EXHALE = REGISTRY.register(
      "exhale", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "exhale"))
   );
   public static final RegistryObject<SoundEvent> BLACK_HOLE_SCREAMS = REGISTRY.register(
      "black_hole_screams", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "black_hole_screams"))
   );
   public static final RegistryObject<SoundEvent> ECLIPSEAMBIENT = REGISTRY.register(
      "eclipseambient", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "eclipseambient"))
   );
   public static final RegistryObject<SoundEvent> DULLINGCHUNKAMBIENT = REGISTRY.register(
      "dullingchunkambient", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullingchunkambient"))
   );
   public static final RegistryObject<SoundEvent> PROSECUTORMOAN = REGISTRY.register(
      "prosecutormoan", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "prosecutormoan"))
   );
   public static final RegistryObject<SoundEvent> GRASPER = REGISTRY.register(
      "grasper", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grasper"))
   );
   public static final RegistryObject<SoundEvent> COLOSSUSROAR = REGISTRY.register(
      "colossusroar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "colossusroar"))
   );
   public static final RegistryObject<SoundEvent> COLOSSUSTEP = REGISTRY.register(
      "colossustep", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "colossustep"))
   );
   public static final RegistryObject<SoundEvent> SMACK = REGISTRY.register(
      "smack", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "smack"))
   );
   public static final RegistryObject<SoundEvent> BURRRRPP = REGISTRY.register(
      "burrrrpp", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "burrrrpp"))
   );
   public static final RegistryObject<SoundEvent> CONFORMIST = REGISTRY.register(
      "conformist", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "conformist"))
   );
   public static final RegistryObject<SoundEvent> CHURCH_BELL = REGISTRY.register(
      "church_bell", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "church_bell"))
   );
   public static final RegistryObject<SoundEvent> DULLINGCHUNKAMBIENCE = REGISTRY.register(
      "dullingchunkambience", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullingchunkambience"))
   );
   public static final RegistryObject<SoundEvent> CONFESS = REGISTRY.register(
      "confess", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "confess"))
   );
   public static final RegistryObject<SoundEvent> SYCOCAST = REGISTRY.register(
      "sycocast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "sycocast"))
   );
   public static final RegistryObject<SoundEvent> WATERYGRAVES = REGISTRY.register(
      "waterygraves", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "waterygraves"))
   );
   public static final RegistryObject<SoundEvent> ROLL = REGISTRY.register(
      "roll", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "roll"))
   );
   public static final RegistryObject<SoundEvent> LOONBOON = REGISTRY.register(
      "loonboon", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "loonboon"))
   );
   public static final RegistryObject<SoundEvent> MEGALITHROAR = REGISTRY.register(
      "megalithroar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "megalithroar"))
   );
   public static final RegistryObject<SoundEvent> GRASSWALK = REGISTRY.register(
      "grasswalk", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grasswalk"))
   );
   public static final RegistryObject<SoundEvent> MOONGRAINS = REGISTRY.register(
      "moongrains", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "moongrains"))
   );
   public static final RegistryObject<SoundEvent> RIGORMORMIST = REGISTRY.register(
      "rigormormist", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rigormormist"))
   );
   public static final RegistryObject<SoundEvent> GRAZETHEROOF = REGISTRY.register(
      "grazetheroof", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grazetheroof"))
   );
   public static final RegistryObject<SoundEvent> BONK = REGISTRY.register(
      "bonk", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "bonk"))
   );
   public static final RegistryObject<SoundEvent> COCK = REGISTRY.register(
      "cock", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "cock"))
   );
   public static final RegistryObject<SoundEvent> SEAGROWL = REGISTRY.register(
      "seagrowl", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "seagrowl"))
   );
   public static final RegistryObject<SoundEvent> IMPOSING = REGISTRY.register(
      "imposing", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "imposing"))
   );
   public static final RegistryObject<SoundEvent> PROPHETSPAWN = REGISTRY.register(
      "prophetspawn", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "prophetspawn"))
   );
   public static final RegistryObject<SoundEvent> GORELICK = REGISTRY.register(
      "gorelick", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick"))
   );
   public static final RegistryObject<SoundEvent> PRAETORDEFLECT = REGISTRY.register(
      "praetordeflect", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "praetordeflect"))
   );
   public static final RegistryObject<SoundEvent> OMEGAALTAR = REGISTRY.register(
      "omegaaltar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "omegaaltar"))
   );
   public static final RegistryObject<SoundEvent> SCREECH = REGISTRY.register(
      "screech", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "screech"))
   );
   public static final RegistryObject<SoundEvent> GARDENAMBIENT = REGISTRY.register(
      "gardenambient", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gardenambient"))
   );
   public static final RegistryObject<SoundEvent> GARDENAMBIENCE = REGISTRY.register(
      "gardenambience", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gardenambience"))
   );
   public static final RegistryObject<SoundEvent> BOING = REGISTRY.register(
      "boing", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "boing"))
   );
   public static final RegistryObject<SoundEvent> QUAKE = REGISTRY.register(
      "quake", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "quake"))
   );
   public static final RegistryObject<SoundEvent> DEMIGODROAR = REGISTRY.register(
      "demigodroar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "demigodroar"))
   );
   public static final RegistryObject<SoundEvent> AWAKENING = REGISTRY.register(
      "awakening", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "awakening"))
   );
   public static final RegistryObject<SoundEvent> IMPACT = REGISTRY.register(
      "impact", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "impact"))
   );
   public static final RegistryObject<SoundEvent> DEVASPIT = REGISTRY.register(
      "devaspit", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "devaspit"))
   );
   public static final RegistryObject<SoundEvent> CURSE = REGISTRY.register(
      "curse", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "curse"))
   );
   public static final RegistryObject<SoundEvent> ROOTSPIKE = REGISTRY.register(
      "rootspike", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rootspike"))
   );
   public static final RegistryObject<SoundEvent> ROOTATTACK = REGISTRY.register(
      "rootattack", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rootattack"))
   );
   public static final RegistryObject<SoundEvent> ROOTIDLE = REGISTRY.register(
      "rootidle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rootidle"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEXIDLE = REGISTRY.register(
      "mycofexidle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofexidle"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEX_EMERGE = REGISTRY.register(
      "mycofex_emerge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_emerge"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEX_SPIT = REGISTRY.register(
      "mycofex_spit", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "mycofex_spit"))
   );
   public static final RegistryObject<SoundEvent> MISSIONARYCAST = REGISTRY.register(
      "missionarycast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "missionarycast"))
   );
   public static final RegistryObject<SoundEvent> SKYCALLER = REGISTRY.register(
      "skycaller", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "skycaller"))
   );
   public static final RegistryObject<SoundEvent> ANGELIC_BEAM = REGISTRY.register(
      "angelic_beam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_beam"))
   );
   public static final RegistryObject<SoundEvent> QUASAR_CAST = REGISTRY.register(
      "quasar_cast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "quasar_cast"))
   );
   public static final RegistryObject<SoundEvent> JUDGEMENT = REGISTRY.register(
      "judgement", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "judgement"))
   );
   public static final RegistryObject<SoundEvent> DEVOURCRUNCH = REGISTRY.register(
      "devourcrunch", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "devourcrunch"))
   );
   public static final RegistryObject<SoundEvent> DEVOURGROWL = REGISTRY.register(
      "devourgrowl", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "devourgrowl"))
   );
   public static final RegistryObject<SoundEvent> CONSUMPTION = REGISTRY.register(
      "consumption", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "consumption"))
   );
   public static final RegistryObject<SoundEvent> SHING = REGISTRY.register(
      "shing", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "shing"))
   );
   public static final RegistryObject<SoundEvent> VILLAGEEATER = REGISTRY.register(
      "villageeater", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "villageeater"))
   );
   public static final RegistryObject<SoundEvent> LASER = REGISTRY.register(
      "laser", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "laser"))
   );
   public static final RegistryObject<SoundEvent> LASERPEW = REGISTRY.register(
      "laserpew", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"))
   );
   public static final RegistryObject<SoundEvent> ICESPIKE = REGISTRY.register(
      "icespike", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "icespike"))
   );
   public static final RegistryObject<SoundEvent> ENERGYBOOM = REGISTRY.register(
      "energyboom", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "energyboom"))
   );
   public static final RegistryObject<SoundEvent> ENERGYCHARGE = REGISTRY.register(
      "energycharge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge"))
   );
   public static final RegistryObject<SoundEvent> ACIDSPLASH = REGISTRY.register(
      "acidsplash", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "acidsplash"))
   );
   public static final RegistryObject<SoundEvent> FUSIONREACTION = REGISTRY.register(
      "fusionreaction", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "fusionreaction"))
   );
   public static final RegistryObject<SoundEvent> ADAPTICONSHRIEK = REGISTRY.register(
      "adapticonshriek", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "adapticonshriek"))
   );
   public static final RegistryObject<SoundEvent> HYPERNOVA = REGISTRY.register(
      "hypernova", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hypernova"))
   );
   public static final RegistryObject<SoundEvent> TORNADO = REGISTRY.register(
      "tornado", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "tornado"))
   );
   public static final RegistryObject<SoundEvent> NEBULABOOM = REGISTRY.register(
      "nebulaboom", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "nebulaboom"))
   );
   public static final RegistryObject<SoundEvent> DEFENSEWAVE = REGISTRY.register(
      "defensewave", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "defensewave"))
   );
   public static final RegistryObject<SoundEvent> SONAR = REGISTRY.register(
      "sonar", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "sonar"))
   );
   public static final RegistryObject<SoundEvent> MERGE = REGISTRY.register(
      "merge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "merge"))
   );
   public static final RegistryObject<SoundEvent> APOCALYPSE = REGISTRY.register(
      "apocalypse", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "apocalypse"))
   );
   public static final RegistryObject<SoundEvent> APOCALYPSENEW = REGISTRY.register(
      "apocalypsenew", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "apocalypsenew"))
   );
   public static final RegistryObject<SoundEvent> ELDRITCHAMBIENCE = REGISTRY.register(
      "eldritchambience", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "eldritchambience"))
   );
   public static final RegistryObject<SoundEvent> BURGEONINGHIT = REGISTRY.register(
      "burgeoninghit", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoninghit"))
   );
   public static final RegistryObject<SoundEvent> BURGEONINGDEATH = REGISTRY.register(
      "burgeoningdeath", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "burgeoningdeath"))
   );
   public static final RegistryObject<SoundEvent> GEIGERCOUNTER = REGISTRY.register(
      "geigercounter", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "geigercounter"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEAMBIENCE = REGISTRY.register(
      "gorescapeambience", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorescapeambience"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEADDITIONS = REGISTRY.register(
      "gorescapeadditions", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorescapeadditions"))
   );
   public static final RegistryObject<SoundEvent> RIFT = REGISTRY.register(
      "rift", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rift"))
   );
   public static final RegistryObject<SoundEvent> ADAPTICONSPEECH = REGISTRY.register(
      "adapticonspeech", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "adapticonspeech"))
   );
   public static final RegistryObject<SoundEvent> TORMENTCAST = REGISTRY.register(
      "tormentcast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "tormentcast"))
   );
   public static final RegistryObject<SoundEvent> HOLYBLADECAST = REGISTRY.register(
      "holybladecast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "holybladecast"))
   );
   public static final RegistryObject<SoundEvent> WEEPING = REGISTRY.register(
      "weeping", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "weeping"))
   );
   public static final RegistryObject<SoundEvent> GORELICKGRUMBLE = REGISTRY.register(
      "gorelickgrumble", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickgrumble"))
   );
   public static final RegistryObject<SoundEvent> GORELICKDEATH = REGISTRY.register(
      "gorelickdeath", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickdeath"))
   );
   public static final RegistryObject<SoundEvent> GORELICKHURT = REGISTRY.register(
      "gorelickhurt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickhurt"))
   );
   public static final RegistryObject<SoundEvent> SOLARBEAM = REGISTRY.register(
      "solarbeam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "solarbeam"))
   );
   public static final RegistryObject<SoundEvent> LASERWALL = REGISTRY.register(
      "laserwall", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "laserwall"))
   );
   public static final RegistryObject<SoundEvent> CROSSBEAM = REGISTRY.register(
      "crossbeam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "crossbeam"))
   );
   public static final RegistryObject<SoundEvent> DEATHSTORM = REGISTRY.register(
      "deathstorm", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "deathstorm"))
   );
   public static final RegistryObject<SoundEvent> DEMIGODSLAM = REGISTRY.register(
      "demigodslam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "demigodslam"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKER = REGISTRY.register(
      "hearthwalker", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hearthwalker"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERSTOMP = REGISTRY.register(
      "hearthwalkerstomp", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hearthwalkerstomp"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERDEATH = REGISTRY.register(
      "hearthwalkerdeath", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hearthwalkerdeath"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERHURT = REGISTRY.register(
      "hearthwalkerhurt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hearthwalkerhurt"))
   );
   public static final RegistryObject<SoundEvent> HARUSPEXSCREECH = REGISTRY.register(
      "haruspexscreech", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "haruspexscreech"))
   );
   public static final RegistryObject<SoundEvent> SPIRESTONEHIT = REGISTRY.register(
      "spirestonehit", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "spirestonehit"))
   );
   public static final RegistryObject<SoundEvent> CRUNCH = REGISTRY.register(
      "crunch", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "crunch"))
   );
   public static final RegistryObject<SoundEvent> LANCECAST = REGISTRY.register(
      "lancecast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "lancecast"))
   );
   public static final RegistryObject<SoundEvent> ABSORBING = REGISTRY.register(
      "absorbing", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbing"))
   );
   public static final RegistryObject<SoundEvent> ABSORBINGBEAM = REGISTRY.register(
      "absorbingbeam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbingbeam"))
   );
   public static final RegistryObject<SoundEvent> GRANDPUNCH = REGISTRY.register(
      "grandpunch", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grandpunch"))
   );
   public static final RegistryObject<SoundEvent> TAKEOFF = REGISTRY.register(
      "takeoff", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "takeoff"))
   );
   public static final RegistryObject<SoundEvent> FAHH = REGISTRY.register(
      "fahh", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "fahh"))
   );
   public static final RegistryObject<SoundEvent> CIRCLE = REGISTRY.register(
      "circle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "circle"))
   );
   public static final RegistryObject<SoundEvent> LEADERSPAWN = REGISTRY.register(
      "leaderspawn", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "leaderspawn"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEIDLE = REGISTRY.register(
      "savageidle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "savageidle"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEHURT = REGISTRY.register(
      "savagehurt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "savagehurt"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEDEATH = REGISTRY.register(
      "savagedeath", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "savagedeath"))
   );
   public static final RegistryObject<SoundEvent> DULLGROWL = REGISTRY.register(
      "dullgrowl", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrowl"))
   );
   public static final RegistryObject<SoundEvent> DULLGRUMBLE = REGISTRY.register(
      "dullgrumble", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrumble"))
   );
   public static final RegistryObject<SoundEvent> SHADOWCHARGE = REGISTRY.register(
      "shadowcharge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcharge"))
   );
   public static final RegistryObject<SoundEvent> SHADOWEXPLOSION = REGISTRY.register(
      "shadowexplosion", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowexplosion"))
   );
   public static final RegistryObject<SoundEvent> SHADOWFORM = REGISTRY.register(
      "shadowform", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowform"))
   );
   public static final RegistryObject<SoundEvent> SCYTHESLICE = REGISTRY.register(
      "scytheslice", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "scytheslice"))
   );
   public static final RegistryObject<SoundEvent> GELSPILL = REGISTRY.register(
      "gelspill", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gelspill"))
   );
   public static final RegistryObject<SoundEvent> TELEGRAPH = REGISTRY.register(
      "telegraph", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "telegraph"))
   );
   public static final RegistryObject<SoundEvent> WRAITHTELEPORT = REGISTRY.register(
      "wraithteleport", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "wraithteleport"))
   );
   public static final RegistryObject<SoundEvent> HOARDERGROWL = REGISTRY.register(
      "hoardergrowl", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hoardergrowl"))
   );
   public static final RegistryObject<SoundEvent> HOARDERIDLE = REGISTRY.register(
      "hoarderidle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderidle"))
   );
   public static final RegistryObject<SoundEvent> HOARDERBURROW = REGISTRY.register(
      "hoarderburrow", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderburrow"))
   );
   public static final RegistryObject<SoundEvent> HOARDEREMERGE = REGISTRY.register(
      "hoarderemerge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderemerge"))
   );
   public static final RegistryObject<SoundEvent> DRONE = REGISTRY.register(
      "drone", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "drone"))
   );
   public static final RegistryObject<SoundEvent> FLAMES = REGISTRY.register(
      "flames", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "flames"))
   );
   public static final RegistryObject<SoundEvent> CURSINGCHARGE = REGISTRY.register(
      "cursingcharge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "cursingcharge"))
   );
   public static final RegistryObject<SoundEvent> STOLEN = REGISTRY.register(
      "stolen", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "stolen"))
   );
   public static final RegistryObject<SoundEvent> MINDCONTROL = REGISTRY.register(
      "mindcontrol", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "mindcontrol"))
   );
   public static final RegistryObject<SoundEvent> HEXRING = REGISTRY.register(
      "hexring", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hexring"))
   );
   public static final RegistryObject<SoundEvent> POOF = REGISTRY.register(
      "poof", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "poof"))
   );
   public static final RegistryObject<SoundEvent> STOLEN1 = REGISTRY.register(
      "stolen1", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "stolen1"))
   );
   public static final RegistryObject<SoundEvent> CURSENEW = REGISTRY.register(
      "cursenew", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "cursenew"))
   );
   public static final RegistryObject<SoundEvent> SPELLCAST = REGISTRY.register(
      "spellcast", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "spellcast"))
   );
   public static final RegistryObject<SoundEvent> DESTROYERCHARGE = REGISTRY.register(
      "destroyercharge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "destroyercharge"))
   );
   public static final RegistryObject<SoundEvent> INTERFOLDMUSIC = REGISTRY.register(
      "interfoldmusic", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "interfoldmusic"))
   );
   public static final RegistryObject<SoundEvent> ANCHORITE = REGISTRY.register(
      "anchorite", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "anchorite"))
   );
   public static final RegistryObject<SoundEvent> ANCHORITE_CRUSH = REGISTRY.register(
      "anchorite_crush", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "anchorite_crush"))
   );
   public static final RegistryObject<SoundEvent> VIRTUESOUND = REGISTRY.register(
      "virtuesound", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "virtuesound"))
   );
   public static final RegistryObject<SoundEvent> DULL_GROWL_GUTTURAL = REGISTRY.register(
      "dull_growl_guttural", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dull_growl_guttural"))
   );
   public static final RegistryObject<SoundEvent> PORTAL = REGISTRY.register(
      "portal", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "portal"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKYKICK = REGISTRY.register(
      "kazotskykick", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "kazotskykick"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKY_KICK = REGISTRY.register(
      "kazotsky_kick", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "kazotsky_kick"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKY_KICK_MONO = REGISTRY.register(
      "kazotsky_kick_mono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "kazotsky_kick_mono"))
   );
   public static final RegistryObject<SoundEvent> ELECTRICITY = REGISTRY.register(
      "electricity", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"))
   );
   public static final RegistryObject<SoundEvent> BEAMLOOP = REGISTRY.register(
      "beamloop", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "beamloop"))
   );
   public static final RegistryObject<SoundEvent> BEAM_LOOP = REGISTRY.register(
      "beam_loop", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "beam_loop"))
   );
   public static final RegistryObject<SoundEvent> TIMESTART = REGISTRY.register(
      "timestart", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "timestart"))
   );
   public static final RegistryObject<SoundEvent> TIMEFINISH = REGISTRY.register(
      "timefinish", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "timefinish"))
   );
   public static final RegistryObject<SoundEvent> CHRONOLASER = REGISTRY.register(
      "chronolaser", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "chronolaser"))
   );
   public static final RegistryObject<SoundEvent> CHRONOMANCERLAUGH = REGISTRY.register(
      "chronomancerlaugh", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "chronomancerlaugh"))
   );
   public static final RegistryObject<SoundEvent> CLOCKTICK = REGISTRY.register(
      "clocktick", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "clocktick"))
   );
   public static final RegistryObject<SoundEvent> DULLINGSHOOT = REGISTRY.register(
      "dullingshoot", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "dullingshoot"))
   );
   public static final RegistryObject<SoundEvent> RAGE_GROWL = REGISTRY.register(
      "rage_growl", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rage_growl"))
   );
   public static final RegistryObject<SoundEvent> LAMENTATION = REGISTRY.register(
      "lamentation", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "lamentation"))
   );
   public static final RegistryObject<SoundEvent> DESOLATEWIND = REGISTRY.register(
      "desolatewind", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "desolatewind"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEWIND = REGISTRY.register(
      "gorescapewind", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "gorescapewind"))
   );
   public static final RegistryObject<SoundEvent> ARCANE_ABYSS_ADDITIONS = REGISTRY.register(
      "arcane_abyss_additions", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "arcane_abyss_additions"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERIDLE = REGISTRY.register(
      "drifteridle", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "drifteridle"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERHURT = REGISTRY.register(
      "drifterhurt", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "drifterhurt"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERDEATH = REGISTRY.register(
      "drifterdeath", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "drifterdeath"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERTELEPORT = REGISTRY.register(
      "drifterteleport", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "drifterteleport"))
   );
   public static final RegistryObject<SoundEvent> SHREDDING = REGISTRY.register(
      "shredding", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "shredding"))
   );
   public static final RegistryObject<SoundEvent> CRYSTALADDITIONS = REGISTRY.register(
      "crystaladditions", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "crystaladditions"))
   );
   public static final RegistryObject<SoundEvent> GRASSWALKMONO = REGISTRY.register(
      "grasswalkmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grasswalkmono"))
   );
   public static final RegistryObject<SoundEvent> MOONGRAINSMONO = REGISTRY.register(
      "moongrainsmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "moongrainsmono"))
   );
   public static final RegistryObject<SoundEvent> GRAZETHEROOFMONO = REGISTRY.register(
      "grazetheroofmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "grazetheroofmono"))
   );
   public static final RegistryObject<SoundEvent> RIGORMORMISTMONO = REGISTRY.register(
      "rigormormistmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "rigormormistmono"))
   );
   public static final RegistryObject<SoundEvent> WATERYGRAVESMONO = REGISTRY.register(
      "waterygravesmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "waterygravesmono"))
   );
   public static final RegistryObject<SoundEvent> SUN_DARKNESS = REGISTRY.register(
      "sun_darkness", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "sun_darkness"))
   );
   public static final RegistryObject<SoundEvent> SUN_BELL = REGISTRY.register(
      "sun_bell", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "sun_bell"))
   );
   public static final RegistryObject<SoundEvent> ARMAGEDDON = REGISTRY.register(
      "armageddon", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "armageddon"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNSPAWN = REGISTRY.register(
      "firstbornspawn", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornspawn"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNWIND = REGISTRY.register(
      "firstbornwind", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornwind"))
   );
   public static final RegistryObject<SoundEvent> HUNGRYFIRSTBORN = REGISTRY.register(
      "hungryfirstborn", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "hungryfirstborn"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNEMERGE = REGISTRY.register(
      "firstbornemerge", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornemerge"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNTENDRIL = REGISTRY.register(
      "firstborntendril", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstborntendril"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNTENDRILMONO = REGISTRY.register(
      "firstborntendrilmono", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstborntendrilmono"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNESCAPE = REGISTRY.register(
      "firstbornescape", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornescape"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNHYPER = REGISTRY.register(
      "firstbornhyper", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "firstbornhyper"))
   );
   public static final RegistryObject<SoundEvent> UNIVERSE_BEAM = REGISTRY.register(
      "universe_beam", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "universe_beam"))
   );
   public static final RegistryObject<SoundEvent> NODE_HEARTBEAT = REGISTRY.register(
      "node_heartbeat", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "node_heartbeat"))
   );
   public static final RegistryObject<SoundEvent> MOCKERY = REGISTRY.register(
      "mockery", () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thedulling", "mockery"))
   );
}
