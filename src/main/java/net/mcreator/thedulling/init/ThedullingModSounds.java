package net.mcreator.thedulling.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ThedullingModSounds {
   public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "thedulling");
   public static final RegistryObject<SoundEvent> DULLMOAN = REGISTRY.register(
      "dullmoan", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullmoan"))
   );
   public static final RegistryObject<SoundEvent> DULLSTOMP = REGISTRY.register(
      "dullstomp", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullstomp"))
   );
   public static final RegistryObject<SoundEvent> DULLCRUMBLE = REGISTRY.register(
      "dullcrumble", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullcrumble"))
   );
   public static final RegistryObject<SoundEvent> CHURCH = REGISTRY.register(
      "church", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "church"))
   );
   public static final RegistryObject<SoundEvent> DULLHIT = REGISTRY.register(
      "dullhit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullhit"))
   );
   public static final RegistryObject<SoundEvent> DULLAMBIENCE = REGISTRY.register(
      "dullambience", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullambience"))
   );
   public static final RegistryObject<SoundEvent> METEORSOUND = REGISTRY.register(
      "meteorsound", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "meteorsound"))
   );
   public static final RegistryObject<SoundEvent> GRUNT = REGISTRY.register(
      "grunt", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grunt"))
   );
   public static final RegistryObject<SoundEvent> PILLAR = REGISTRY.register(
      "pillar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "pillar"))
   );
   public static final RegistryObject<SoundEvent> GOSPEL = REGISTRY.register(
      "gospel", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gospel"))
   );
   public static final RegistryObject<SoundEvent> YVXZ = REGISTRY.register(
      "yvxz", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "yvxz"))
   );
   public static final RegistryObject<SoundEvent> DULLSHOT = REGISTRY.register(
      "dullshot", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullshot"))
   );
   public static final RegistryObject<SoundEvent> SAVANT = REGISTRY.register(
      "savant", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "savant"))
   );
   public static final RegistryObject<SoundEvent> WIND___ = REGISTRY.register(
      "wind...", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "wind..."))
   );
   public static final RegistryObject<SoundEvent> FEDDY = REGISTRY.register(
      "feddy", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "feddy"))
   );
   public static final RegistryObject<SoundEvent> INCREDIDULL = REGISTRY.register(
      "incredidull", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "incredidull"))
   );
   public static final RegistryObject<SoundEvent> DARKBREATHERIDLE = REGISTRY.register(
      "darkbreatheridle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "darkbreatheridle"))
   );
   public static final RegistryObject<SoundEvent> DARKBREATHERSCREAM = REGISTRY.register(
      "darkbreatherscream", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "darkbreatherscream"))
   );
   public static final RegistryObject<SoundEvent> INTERFOLDAMBIENT = REGISTRY.register(
      "interfoldambient", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "interfoldambient"))
   );
   public static final RegistryObject<SoundEvent> WHISPERING = REGISTRY.register(
      "whispering", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "whispering"))
   );
   public static final RegistryObject<SoundEvent> WYRDCLAW = REGISTRY.register(
      "wyrdclaw", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "wyrdclaw"))
   );
   public static final RegistryObject<SoundEvent> ZEALOT = REGISTRY.register(
      "zealot", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "zealot"))
   );
   public static final RegistryObject<SoundEvent> RUMBLE = REGISTRY.register(
      "rumble", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rumble"))
   );
   public static final RegistryObject<SoundEvent> HEARTBEAT = REGISTRY.register(
      "heartbeat", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "heartbeat"))
   );
   public static final RegistryObject<SoundEvent> SKITTERING = REGISTRY.register(
      "skittering", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "skittering"))
   );
   public static final RegistryObject<SoundEvent> CAULDRON = REGISTRY.register(
      "cauldron", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "cauldron"))
   );
   public static final RegistryObject<SoundEvent> SPLAT = REGISTRY.register(
      "splat", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "splat"))
   );
   public static final RegistryObject<SoundEvent> EXHALE = REGISTRY.register(
      "exhale", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "exhale"))
   );
   public static final RegistryObject<SoundEvent> BLACK_HOLE_SCREAMS = REGISTRY.register(
      "black_hole_screams", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "black_hole_screams"))
   );
   public static final RegistryObject<SoundEvent> ECLIPSEAMBIENT = REGISTRY.register(
      "eclipseambient", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "eclipseambient"))
   );
   public static final RegistryObject<SoundEvent> DULLINGCHUNKAMBIENT = REGISTRY.register(
      "dullingchunkambient", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullingchunkambient"))
   );
   public static final RegistryObject<SoundEvent> PROSECUTORMOAN = REGISTRY.register(
      "prosecutormoan", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "prosecutormoan"))
   );
   public static final RegistryObject<SoundEvent> GRASPER = REGISTRY.register(
      "grasper", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grasper"))
   );
   public static final RegistryObject<SoundEvent> COLOSSUSROAR = REGISTRY.register(
      "colossusroar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "colossusroar"))
   );
   public static final RegistryObject<SoundEvent> COLOSSUSTEP = REGISTRY.register(
      "colossustep", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "colossustep"))
   );
   public static final RegistryObject<SoundEvent> SMACK = REGISTRY.register(
      "smack", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "smack"))
   );
   public static final RegistryObject<SoundEvent> BURRRRPP = REGISTRY.register(
      "burrrrpp", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "burrrrpp"))
   );
   public static final RegistryObject<SoundEvent> CONFORMIST = REGISTRY.register(
      "conformist", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "conformist"))
   );
   public static final RegistryObject<SoundEvent> CHURCH_BELL = REGISTRY.register(
      "church_bell", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "church_bell"))
   );
   public static final RegistryObject<SoundEvent> DULLINGCHUNKAMBIENCE = REGISTRY.register(
      "dullingchunkambience", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullingchunkambience"))
   );
   public static final RegistryObject<SoundEvent> CONFESS = REGISTRY.register(
      "confess", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "confess"))
   );
   public static final RegistryObject<SoundEvent> SYCOCAST = REGISTRY.register(
      "sycocast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "sycocast"))
   );
   public static final RegistryObject<SoundEvent> WATERYGRAVES = REGISTRY.register(
      "waterygraves", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "waterygraves"))
   );
   public static final RegistryObject<SoundEvent> ROLL = REGISTRY.register(
      "roll", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "roll"))
   );
   public static final RegistryObject<SoundEvent> LOONBOON = REGISTRY.register(
      "loonboon", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "loonboon"))
   );
   public static final RegistryObject<SoundEvent> MEGALITHROAR = REGISTRY.register(
      "megalithroar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "megalithroar"))
   );
   public static final RegistryObject<SoundEvent> GRASSWALK = REGISTRY.register(
      "grasswalk", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grasswalk"))
   );
   public static final RegistryObject<SoundEvent> MOONGRAINS = REGISTRY.register(
      "moongrains", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "moongrains"))
   );
   public static final RegistryObject<SoundEvent> RIGORMORMIST = REGISTRY.register(
      "rigormormist", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rigormormist"))
   );
   public static final RegistryObject<SoundEvent> GRAZETHEROOF = REGISTRY.register(
      "grazetheroof", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grazetheroof"))
   );
   public static final RegistryObject<SoundEvent> BONK = REGISTRY.register(
      "bonk", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "bonk"))
   );
   public static final RegistryObject<SoundEvent> COCK = REGISTRY.register(
      "cock", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "cock"))
   );
   public static final RegistryObject<SoundEvent> SEAGROWL = REGISTRY.register(
      "seagrowl", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "seagrowl"))
   );
   public static final RegistryObject<SoundEvent> IMPOSING = REGISTRY.register(
      "imposing", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "imposing"))
   );
   public static final RegistryObject<SoundEvent> PROPHETSPAWN = REGISTRY.register(
      "prophetspawn", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "prophetspawn"))
   );
   public static final RegistryObject<SoundEvent> GORELICK = REGISTRY.register(
      "gorelick", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorelick"))
   );
   public static final RegistryObject<SoundEvent> PRAETORDEFLECT = REGISTRY.register(
      "praetordeflect", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "praetordeflect"))
   );
   public static final RegistryObject<SoundEvent> OMEGAALTAR = REGISTRY.register(
      "omegaaltar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "omegaaltar"))
   );
   public static final RegistryObject<SoundEvent> SCREECH = REGISTRY.register(
      "screech", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "screech"))
   );
   public static final RegistryObject<SoundEvent> GARDENAMBIENT = REGISTRY.register(
      "gardenambient", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gardenambient"))
   );
   public static final RegistryObject<SoundEvent> GARDENAMBIENCE = REGISTRY.register(
      "gardenambience", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gardenambience"))
   );
   public static final RegistryObject<SoundEvent> BOING = REGISTRY.register(
      "boing", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "boing"))
   );
   public static final RegistryObject<SoundEvent> QUAKE = REGISTRY.register(
      "quake", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "quake"))
   );
   public static final RegistryObject<SoundEvent> DEMIGODROAR = REGISTRY.register(
      "demigodroar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "demigodroar"))
   );
   public static final RegistryObject<SoundEvent> AWAKENING = REGISTRY.register(
      "awakening", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "awakening"))
   );
   public static final RegistryObject<SoundEvent> IMPACT = REGISTRY.register(
      "impact", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "impact"))
   );
   public static final RegistryObject<SoundEvent> DEVASPIT = REGISTRY.register(
      "devaspit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "devaspit"))
   );
   public static final RegistryObject<SoundEvent> CURSE = REGISTRY.register(
      "curse", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "curse"))
   );
   public static final RegistryObject<SoundEvent> ROOTSPIKE = REGISTRY.register(
      "rootspike", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rootspike"))
   );
   public static final RegistryObject<SoundEvent> ROOTATTACK = REGISTRY.register(
      "rootattack", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rootattack"))
   );
   public static final RegistryObject<SoundEvent> ROOTIDLE = REGISTRY.register(
      "rootidle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rootidle"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEXIDLE = REGISTRY.register(
      "mycofexidle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "mycofexidle"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEX_EMERGE = REGISTRY.register(
      "mycofex_emerge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "mycofex_emerge"))
   );
   public static final RegistryObject<SoundEvent> MYCOFEX_SPIT = REGISTRY.register(
      "mycofex_spit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "mycofex_spit"))
   );
   public static final RegistryObject<SoundEvent> MISSIONARYCAST = REGISTRY.register(
      "missionarycast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "missionarycast"))
   );
   public static final RegistryObject<SoundEvent> SKYCALLER = REGISTRY.register(
      "skycaller", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "skycaller"))
   );
   public static final RegistryObject<SoundEvent> ANGELIC_BEAM = REGISTRY.register(
      "angelic_beam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "angelic_beam"))
   );
   public static final RegistryObject<SoundEvent> QUASAR_CAST = REGISTRY.register(
      "quasar_cast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "quasar_cast"))
   );
   public static final RegistryObject<SoundEvent> JUDGEMENT = REGISTRY.register(
      "judgement", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "judgement"))
   );
   public static final RegistryObject<SoundEvent> DEVOURCRUNCH = REGISTRY.register(
      "devourcrunch", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "devourcrunch"))
   );
   public static final RegistryObject<SoundEvent> DEVOURGROWL = REGISTRY.register(
      "devourgrowl", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "devourgrowl"))
   );
   public static final RegistryObject<SoundEvent> CONSUMPTION = REGISTRY.register(
      "consumption", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "consumption"))
   );
   public static final RegistryObject<SoundEvent> SHING = REGISTRY.register(
      "shing", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "shing"))
   );
   public static final RegistryObject<SoundEvent> VILLAGEEATER = REGISTRY.register(
      "villageeater", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "villageeater"))
   );
   public static final RegistryObject<SoundEvent> LASER = REGISTRY.register(
      "laser", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "laser"))
   );
   public static final RegistryObject<SoundEvent> LASERPEW = REGISTRY.register(
      "laserpew", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "laserpew"))
   );
   public static final RegistryObject<SoundEvent> ICESPIKE = REGISTRY.register(
      "icespike", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "icespike"))
   );
   public static final RegistryObject<SoundEvent> ENERGYBOOM = REGISTRY.register(
      "energyboom", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "energyboom"))
   );
   public static final RegistryObject<SoundEvent> ENERGYCHARGE = REGISTRY.register(
      "energycharge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "energycharge"))
   );
   public static final RegistryObject<SoundEvent> ACIDSPLASH = REGISTRY.register(
      "acidsplash", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "acidsplash"))
   );
   public static final RegistryObject<SoundEvent> FUSIONREACTION = REGISTRY.register(
      "fusionreaction", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "fusionreaction"))
   );
   public static final RegistryObject<SoundEvent> ADAPTICONSHRIEK = REGISTRY.register(
      "adapticonshriek", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "adapticonshriek"))
   );
   public static final RegistryObject<SoundEvent> HYPERNOVA = REGISTRY.register(
      "hypernova", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hypernova"))
   );
   public static final RegistryObject<SoundEvent> TORNADO = REGISTRY.register(
      "tornado", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "tornado"))
   );
   public static final RegistryObject<SoundEvent> NEBULABOOM = REGISTRY.register(
      "nebulaboom", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "nebulaboom"))
   );
   public static final RegistryObject<SoundEvent> DEFENSEWAVE = REGISTRY.register(
      "defensewave", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "defensewave"))
   );
   public static final RegistryObject<SoundEvent> SONAR = REGISTRY.register(
      "sonar", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "sonar"))
   );
   public static final RegistryObject<SoundEvent> MERGE = REGISTRY.register(
      "merge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "merge"))
   );
   public static final RegistryObject<SoundEvent> APOCALYPSE = REGISTRY.register(
      "apocalypse", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "apocalypse"))
   );
   public static final RegistryObject<SoundEvent> APOCALYPSENEW = REGISTRY.register(
      "apocalypsenew", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "apocalypsenew"))
   );
   public static final RegistryObject<SoundEvent> ELDRITCHAMBIENCE = REGISTRY.register(
      "eldritchambience", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "eldritchambience"))
   );
   public static final RegistryObject<SoundEvent> BURGEONINGHIT = REGISTRY.register(
      "burgeoninghit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "burgeoninghit"))
   );
   public static final RegistryObject<SoundEvent> BURGEONINGDEATH = REGISTRY.register(
      "burgeoningdeath", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "burgeoningdeath"))
   );
   public static final RegistryObject<SoundEvent> GEIGERCOUNTER = REGISTRY.register(
      "geigercounter", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "geigercounter"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEAMBIENCE = REGISTRY.register(
      "gorescapeambience", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorescapeambience"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEADDITIONS = REGISTRY.register(
      "gorescapeadditions", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorescapeadditions"))
   );
   public static final RegistryObject<SoundEvent> RIFT = REGISTRY.register(
      "rift", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rift"))
   );
   public static final RegistryObject<SoundEvent> ADAPTICONSPEECH = REGISTRY.register(
      "adapticonspeech", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "adapticonspeech"))
   );
   public static final RegistryObject<SoundEvent> TORMENTCAST = REGISTRY.register(
      "tormentcast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "tormentcast"))
   );
   public static final RegistryObject<SoundEvent> HOLYBLADECAST = REGISTRY.register(
      "holybladecast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "holybladecast"))
   );
   public static final RegistryObject<SoundEvent> WEEPING = REGISTRY.register(
      "weeping", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "weeping"))
   );
   public static final RegistryObject<SoundEvent> GORELICKGRUMBLE = REGISTRY.register(
      "gorelickgrumble", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorelickgrumble"))
   );
   public static final RegistryObject<SoundEvent> GORELICKDEATH = REGISTRY.register(
      "gorelickdeath", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorelickdeath"))
   );
   public static final RegistryObject<SoundEvent> GORELICKHURT = REGISTRY.register(
      "gorelickhurt", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorelickhurt"))
   );
   public static final RegistryObject<SoundEvent> SOLARBEAM = REGISTRY.register(
      "solarbeam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "solarbeam"))
   );
   public static final RegistryObject<SoundEvent> LASERWALL = REGISTRY.register(
      "laserwall", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "laserwall"))
   );
   public static final RegistryObject<SoundEvent> CROSSBEAM = REGISTRY.register(
      "crossbeam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "crossbeam"))
   );
   public static final RegistryObject<SoundEvent> DEATHSTORM = REGISTRY.register(
      "deathstorm", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "deathstorm"))
   );
   public static final RegistryObject<SoundEvent> DEMIGODSLAM = REGISTRY.register(
      "demigodslam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "demigodslam"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKER = REGISTRY.register(
      "hearthwalker", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hearthwalker"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERSTOMP = REGISTRY.register(
      "hearthwalkerstomp", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hearthwalkerstomp"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERDEATH = REGISTRY.register(
      "hearthwalkerdeath", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hearthwalkerdeath"))
   );
   public static final RegistryObject<SoundEvent> HEARTHWALKERHURT = REGISTRY.register(
      "hearthwalkerhurt", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hearthwalkerhurt"))
   );
   public static final RegistryObject<SoundEvent> HARUSPEXSCREECH = REGISTRY.register(
      "haruspexscreech", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "haruspexscreech"))
   );
   public static final RegistryObject<SoundEvent> SPIRESTONEHIT = REGISTRY.register(
      "spirestonehit", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "spirestonehit"))
   );
   public static final RegistryObject<SoundEvent> CRUNCH = REGISTRY.register(
      "crunch", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "crunch"))
   );
   public static final RegistryObject<SoundEvent> LANCECAST = REGISTRY.register(
      "lancecast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "lancecast"))
   );
   public static final RegistryObject<SoundEvent> ABSORBING = REGISTRY.register(
      "absorbing", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "absorbing"))
   );
   public static final RegistryObject<SoundEvent> ABSORBINGBEAM = REGISTRY.register(
      "absorbingbeam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "absorbingbeam"))
   );
   public static final RegistryObject<SoundEvent> GRANDPUNCH = REGISTRY.register(
      "grandpunch", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grandpunch"))
   );
   public static final RegistryObject<SoundEvent> TAKEOFF = REGISTRY.register(
      "takeoff", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "takeoff"))
   );
   public static final RegistryObject<SoundEvent> FAHH = REGISTRY.register(
      "fahh", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "fahh"))
   );
   public static final RegistryObject<SoundEvent> CIRCLE = REGISTRY.register(
      "circle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "circle"))
   );
   public static final RegistryObject<SoundEvent> LEADERSPAWN = REGISTRY.register(
      "leaderspawn", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "leaderspawn"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEIDLE = REGISTRY.register(
      "savageidle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "savageidle"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEHURT = REGISTRY.register(
      "savagehurt", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "savagehurt"))
   );
   public static final RegistryObject<SoundEvent> SAVAGEDEATH = REGISTRY.register(
      "savagedeath", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "savagedeath"))
   );
   public static final RegistryObject<SoundEvent> DULLGROWL = REGISTRY.register(
      "dullgrowl", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullgrowl"))
   );
   public static final RegistryObject<SoundEvent> DULLGRUMBLE = REGISTRY.register(
      "dullgrumble", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullgrumble"))
   );
   public static final RegistryObject<SoundEvent> SHADOWCHARGE = REGISTRY.register(
      "shadowcharge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "shadowcharge"))
   );
   public static final RegistryObject<SoundEvent> SHADOWEXPLOSION = REGISTRY.register(
      "shadowexplosion", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "shadowexplosion"))
   );
   public static final RegistryObject<SoundEvent> SHADOWFORM = REGISTRY.register(
      "shadowform", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "shadowform"))
   );
   public static final RegistryObject<SoundEvent> SCYTHESLICE = REGISTRY.register(
      "scytheslice", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "scytheslice"))
   );
   public static final RegistryObject<SoundEvent> GELSPILL = REGISTRY.register(
      "gelspill", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gelspill"))
   );
   public static final RegistryObject<SoundEvent> TELEGRAPH = REGISTRY.register(
      "telegraph", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "telegraph"))
   );
   public static final RegistryObject<SoundEvent> WRAITHTELEPORT = REGISTRY.register(
      "wraithteleport", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "wraithteleport"))
   );
   public static final RegistryObject<SoundEvent> HOARDERGROWL = REGISTRY.register(
      "hoardergrowl", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hoardergrowl"))
   );
   public static final RegistryObject<SoundEvent> HOARDERIDLE = REGISTRY.register(
      "hoarderidle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hoarderidle"))
   );
   public static final RegistryObject<SoundEvent> HOARDERBURROW = REGISTRY.register(
      "hoarderburrow", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hoarderburrow"))
   );
   public static final RegistryObject<SoundEvent> HOARDEREMERGE = REGISTRY.register(
      "hoarderemerge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hoarderemerge"))
   );
   public static final RegistryObject<SoundEvent> DRONE = REGISTRY.register(
      "drone", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "drone"))
   );
   public static final RegistryObject<SoundEvent> FLAMES = REGISTRY.register(
      "flames", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "flames"))
   );
   public static final RegistryObject<SoundEvent> CURSINGCHARGE = REGISTRY.register(
      "cursingcharge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "cursingcharge"))
   );
   public static final RegistryObject<SoundEvent> STOLEN = REGISTRY.register(
      "stolen", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "stolen"))
   );
   public static final RegistryObject<SoundEvent> MINDCONTROL = REGISTRY.register(
      "mindcontrol", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "mindcontrol"))
   );
   public static final RegistryObject<SoundEvent> HEXRING = REGISTRY.register(
      "hexring", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hexring"))
   );
   public static final RegistryObject<SoundEvent> POOF = REGISTRY.register(
      "poof", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "poof"))
   );
   public static final RegistryObject<SoundEvent> STOLEN1 = REGISTRY.register(
      "stolen1", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "stolen1"))
   );
   public static final RegistryObject<SoundEvent> CURSENEW = REGISTRY.register(
      "cursenew", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "cursenew"))
   );
   public static final RegistryObject<SoundEvent> SPELLCAST = REGISTRY.register(
      "spellcast", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "spellcast"))
   );
   public static final RegistryObject<SoundEvent> DESTROYERCHARGE = REGISTRY.register(
      "destroyercharge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "destroyercharge"))
   );
   public static final RegistryObject<SoundEvent> INTERFOLDMUSIC = REGISTRY.register(
      "interfoldmusic", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "interfoldmusic"))
   );
   public static final RegistryObject<SoundEvent> ANCHORITE = REGISTRY.register(
      "anchorite", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "anchorite"))
   );
   public static final RegistryObject<SoundEvent> ANCHORITE_CRUSH = REGISTRY.register(
      "anchorite_crush", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "anchorite_crush"))
   );
   public static final RegistryObject<SoundEvent> VIRTUESOUND = REGISTRY.register(
      "virtuesound", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "virtuesound"))
   );
   public static final RegistryObject<SoundEvent> DULL_GROWL_GUTTURAL = REGISTRY.register(
      "dull_growl_guttural", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dull_growl_guttural"))
   );
   public static final RegistryObject<SoundEvent> PORTAL = REGISTRY.register(
      "portal", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "portal"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKYKICK = REGISTRY.register(
      "kazotskykick", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "kazotskykick"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKY_KICK = REGISTRY.register(
      "kazotsky_kick", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "kazotsky_kick"))
   );
   public static final RegistryObject<SoundEvent> KAZOTSKY_KICK_MONO = REGISTRY.register(
      "kazotsky_kick_mono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "kazotsky_kick_mono"))
   );
   public static final RegistryObject<SoundEvent> ELECTRICITY = REGISTRY.register(
      "electricity", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "electricity"))
   );
   public static final RegistryObject<SoundEvent> BEAMLOOP = REGISTRY.register(
      "beamloop", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "beamloop"))
   );
   public static final RegistryObject<SoundEvent> BEAM_LOOP = REGISTRY.register(
      "beam_loop", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "beam_loop"))
   );
   public static final RegistryObject<SoundEvent> TIMESTART = REGISTRY.register(
      "timestart", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "timestart"))
   );
   public static final RegistryObject<SoundEvent> TIMEFINISH = REGISTRY.register(
      "timefinish", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "timefinish"))
   );
   public static final RegistryObject<SoundEvent> CHRONOLASER = REGISTRY.register(
      "chronolaser", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "chronolaser"))
   );
   public static final RegistryObject<SoundEvent> CHRONOMANCERLAUGH = REGISTRY.register(
      "chronomancerlaugh", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "chronomancerlaugh"))
   );
   public static final RegistryObject<SoundEvent> CLOCKTICK = REGISTRY.register(
      "clocktick", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "clocktick"))
   );
   public static final RegistryObject<SoundEvent> DULLINGSHOOT = REGISTRY.register(
      "dullingshoot", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "dullingshoot"))
   );
   public static final RegistryObject<SoundEvent> RAGE_GROWL = REGISTRY.register(
      "rage_growl", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rage_growl"))
   );
   public static final RegistryObject<SoundEvent> LAMENTATION = REGISTRY.register(
      "lamentation", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "lamentation"))
   );
   public static final RegistryObject<SoundEvent> DESOLATEWIND = REGISTRY.register(
      "desolatewind", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "desolatewind"))
   );
   public static final RegistryObject<SoundEvent> GORESCAPEWIND = REGISTRY.register(
      "gorescapewind", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "gorescapewind"))
   );
   public static final RegistryObject<SoundEvent> ARCANE_ABYSS_ADDITIONS = REGISTRY.register(
      "arcane_abyss_additions", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "arcane_abyss_additions"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERIDLE = REGISTRY.register(
      "drifteridle", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "drifteridle"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERHURT = REGISTRY.register(
      "drifterhurt", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "drifterhurt"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERDEATH = REGISTRY.register(
      "drifterdeath", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "drifterdeath"))
   );
   public static final RegistryObject<SoundEvent> DRIFTERTELEPORT = REGISTRY.register(
      "drifterteleport", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "drifterteleport"))
   );
   public static final RegistryObject<SoundEvent> SHREDDING = REGISTRY.register(
      "shredding", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "shredding"))
   );
   public static final RegistryObject<SoundEvent> CRYSTALADDITIONS = REGISTRY.register(
      "crystaladditions", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "crystaladditions"))
   );
   public static final RegistryObject<SoundEvent> GRASSWALKMONO = REGISTRY.register(
      "grasswalkmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grasswalkmono"))
   );
   public static final RegistryObject<SoundEvent> MOONGRAINSMONO = REGISTRY.register(
      "moongrainsmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "moongrainsmono"))
   );
   public static final RegistryObject<SoundEvent> GRAZETHEROOFMONO = REGISTRY.register(
      "grazetheroofmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "grazetheroofmono"))
   );
   public static final RegistryObject<SoundEvent> RIGORMORMISTMONO = REGISTRY.register(
      "rigormormistmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "rigormormistmono"))
   );
   public static final RegistryObject<SoundEvent> WATERYGRAVESMONO = REGISTRY.register(
      "waterygravesmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "waterygravesmono"))
   );
   public static final RegistryObject<SoundEvent> SUN_DARKNESS = REGISTRY.register(
      "sun_darkness", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "sun_darkness"))
   );
   public static final RegistryObject<SoundEvent> SUN_BELL = REGISTRY.register(
      "sun_bell", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "sun_bell"))
   );
   public static final RegistryObject<SoundEvent> ARMAGEDDON = REGISTRY.register(
      "armageddon", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "armageddon"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNSPAWN = REGISTRY.register(
      "firstbornspawn", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstbornspawn"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNWIND = REGISTRY.register(
      "firstbornwind", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstbornwind"))
   );
   public static final RegistryObject<SoundEvent> HUNGRYFIRSTBORN = REGISTRY.register(
      "hungryfirstborn", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "hungryfirstborn"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNEMERGE = REGISTRY.register(
      "firstbornemerge", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstbornemerge"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNTENDRIL = REGISTRY.register(
      "firstborntendril", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstborntendril"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNTENDRILMONO = REGISTRY.register(
      "firstborntendrilmono", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstborntendrilmono"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNESCAPE = REGISTRY.register(
      "firstbornescape", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstbornescape"))
   );
   public static final RegistryObject<SoundEvent> FIRSTBORNHYPER = REGISTRY.register(
      "firstbornhyper", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "firstbornhyper"))
   );
   public static final RegistryObject<SoundEvent> UNIVERSE_BEAM = REGISTRY.register(
      "universe_beam", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "universe_beam"))
   );
   public static final RegistryObject<SoundEvent> NODE_HEARTBEAT = REGISTRY.register(
      "node_heartbeat", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "node_heartbeat"))
   );
   public static final RegistryObject<SoundEvent> MOCKERY = REGISTRY.register(
      "mockery", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("thedulling", "mockery"))
   );
}
