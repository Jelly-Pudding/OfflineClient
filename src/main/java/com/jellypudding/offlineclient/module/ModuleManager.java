package com.jellypudding.offlineclient.module;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.ClientTickEvent;
import com.jellypudding.offlineclient.event.events.KeyPressEvent;
import com.jellypudding.offlineclient.modules.combat.AimAssist;
import com.jellypudding.offlineclient.modules.combat.AnchorAura;
import com.jellypudding.offlineclient.modules.combat.AntiAnchor;
import com.jellypudding.offlineclient.modules.combat.AntiAnvil;
import com.jellypudding.offlineclient.modules.combat.AntiBed;
import com.jellypudding.offlineclient.modules.combat.AntiBot;
import com.jellypudding.offlineclient.modules.combat.ArrowDodge;
import com.jellypudding.offlineclient.modules.combat.AttributeSwap;
import com.jellypudding.offlineclient.modules.combat.AutoAnvil;
import com.jellypudding.offlineclient.modules.combat.AutoArmor;
import com.jellypudding.offlineclient.modules.combat.AutoCity;
import com.jellypudding.offlineclient.modules.combat.AutoClicker;
import com.jellypudding.offlineclient.modules.combat.AutoPearl;
import com.jellypudding.offlineclient.modules.combat.AutoTotem;
import com.jellypudding.offlineclient.modules.combat.AutoTrap;
import com.jellypudding.offlineclient.modules.combat.AutoWeapon;
import com.jellypudding.offlineclient.modules.combat.AutoWeb;
import com.jellypudding.offlineclient.modules.combat.BedAura;
import com.jellypudding.offlineclient.modules.combat.Blocker;
import com.jellypudding.offlineclient.modules.combat.BowAimbot;
import com.jellypudding.offlineclient.modules.combat.BowSpam;
import com.jellypudding.offlineclient.modules.combat.Burrow;
import com.jellypudding.offlineclient.modules.combat.ChorusHold;
import com.jellypudding.offlineclient.modules.combat.Cocoon;
import com.jellypudding.offlineclient.modules.combat.Confuse;
import com.jellypudding.offlineclient.modules.combat.Criticals;
import com.jellypudding.offlineclient.modules.combat.CrystalAura;
import com.jellypudding.offlineclient.modules.combat.CubeRigger;
import com.jellypudding.offlineclient.modules.combat.Evade;
import com.jellypudding.offlineclient.modules.combat.FightBot;
import com.jellypudding.offlineclient.modules.combat.Hitboxes;
import com.jellypudding.offlineclient.modules.combat.HoleFiller;
import com.jellypudding.offlineclient.modules.combat.KillAura;
import com.jellypudding.offlineclient.modules.combat.KillMessage;
import com.jellypudding.offlineclient.modules.combat.Knockback;
import com.jellypudding.offlineclient.modules.combat.LavaAura;
import com.jellypudding.offlineclient.modules.combat.MaceCombo;
import com.jellypudding.offlineclient.modules.combat.NoMissCooldown;
import com.jellypudding.offlineclient.modules.combat.Offhand;
import com.jellypudding.offlineclient.modules.combat.PistonAura;
import com.jellypudding.offlineclient.modules.combat.PotionArrows;
import com.jellypudding.offlineclient.modules.combat.Protect;
import com.jellypudding.offlineclient.modules.combat.Quiver;
import com.jellypudding.offlineclient.modules.combat.SelfAnvil;
import com.jellypudding.offlineclient.modules.combat.SelfTrap;
import com.jellypudding.offlineclient.modules.combat.SelfWeb;
import com.jellypudding.offlineclient.modules.combat.SkyDrop;
import com.jellypudding.offlineclient.modules.combat.Slingshot;
import com.jellypudding.offlineclient.modules.combat.Surround;
import com.jellypudding.offlineclient.modules.combat.TntAura;
import com.jellypudding.offlineclient.modules.combat.TpAura;
import com.jellypudding.offlineclient.modules.combat.TriggerBot;
import com.jellypudding.offlineclient.modules.combat.Wrecker;
import com.jellypudding.offlineclient.modules.hunting.BaseFinder;
import com.jellypudding.offlineclient.modules.hunting.BookReader;
import com.jellypudding.offlineclient.modules.hunting.CaveTracks;
import com.jellypudding.offlineclient.modules.hunting.Collectibles;
import com.jellypudding.offlineclient.modules.hunting.Dossier;
import com.jellypudding.offlineclient.modules.hunting.Earshot;
import com.jellypudding.offlineclient.modules.hunting.Eavesdrop;
import com.jellypudding.offlineclient.modules.hunting.EyeTracker;
import com.jellypudding.offlineclient.modules.hunting.GearedMobs;
import com.jellypudding.offlineclient.modules.hunting.ItemCoords;
import com.jellypudding.offlineclient.modules.hunting.Locator;
import com.jellypudding.offlineclient.modules.hunting.MapArt;
import com.jellypudding.offlineclient.modules.hunting.NewChunks;
import com.jellypudding.offlineclient.modules.hunting.PotFinder;
import com.jellypudding.offlineclient.modules.hunting.SignReader;
import com.jellypudding.offlineclient.modules.hunting.SpawnerFinder;
import com.jellypudding.offlineclient.modules.hunting.StashFinder;
import com.jellypudding.offlineclient.modules.hunting.TunnelEsp;
import com.jellypudding.offlineclient.modules.misc.Announcer;
import com.jellypudding.offlineclient.modules.misc.AntiAfk;
import com.jellypudding.offlineclient.modules.misc.AntiCrash;
import com.jellypudding.offlineclient.modules.misc.AntiPacketKick;
import com.jellypudding.offlineclient.modules.misc.AntiSpam;
import com.jellypudding.offlineclient.modules.misc.AutoLog;
import com.jellypudding.offlineclient.modules.misc.AutoLogin;
import com.jellypudding.offlineclient.modules.misc.AutoReconnect;
import com.jellypudding.offlineclient.modules.misc.BetterBeacons;
import com.jellypudding.offlineclient.modules.misc.BetterChat;
import com.jellypudding.offlineclient.modules.misc.BetterTab;
import com.jellypudding.offlineclient.modules.misc.BookBot;
import com.jellypudding.offlineclient.modules.misc.ChatAlerts;
import com.jellypudding.offlineclient.modules.misc.ChatBot;
import com.jellypudding.offlineclient.modules.misc.ClickGuiModule;
import com.jellypudding.offlineclient.modules.misc.ColourCodes;
import com.jellypudding.offlineclient.modules.misc.Conceal;
import com.jellypudding.offlineclient.modules.misc.Derp;
import com.jellypudding.offlineclient.modules.misc.FakePlayer;
import com.jellypudding.offlineclient.modules.misc.Honker;
import com.jellypudding.offlineclient.modules.misc.HudModule;
import com.jellypudding.offlineclient.modules.misc.Inspector;
import com.jellypudding.offlineclient.modules.misc.Latency;
import com.jellypudding.offlineclient.modules.misc.Linger;
import com.jellypudding.offlineclient.modules.misc.MassTpa;
import com.jellypudding.offlineclient.modules.misc.MessageAura;
import com.jellypudding.offlineclient.modules.misc.ModuleLock;
import com.jellypudding.offlineclient.modules.misc.NameProtect;
import com.jellypudding.offlineclient.modules.misc.Notebot;
import com.jellypudding.offlineclient.modules.misc.Notifier;
import com.jellypudding.offlineclient.modules.misc.PacketCanceller;
import com.jellypudding.offlineclient.modules.misc.PacketLogger;
import com.jellypudding.offlineclient.modules.misc.Panic;
import com.jellypudding.offlineclient.modules.misc.Playlist;
import com.jellypudding.offlineclient.modules.misc.Privacy;
import com.jellypudding.offlineclient.modules.misc.Proxy;
import com.jellypudding.offlineclient.modules.misc.SecretChat;
import com.jellypudding.offlineclient.modules.misc.ServerSpoof;
import com.jellypudding.offlineclient.modules.misc.SkinDerp;
import com.jellypudding.offlineclient.modules.misc.SoundBlocker;
import com.jellypudding.offlineclient.modules.misc.Spam;
import com.jellypudding.offlineclient.modules.misc.Stasis;
import com.jellypudding.offlineclient.modules.misc.Streamers;
import com.jellypudding.offlineclient.modules.misc.TabGui;
import com.jellypudding.offlineclient.modules.misc.Timer;
import com.jellypudding.offlineclient.modules.misc.Triggers;
import com.jellypudding.offlineclient.modules.misc.Webhook;
import com.jellypudding.offlineclient.modules.movement.AirJump;
import com.jellypudding.offlineclient.modules.movement.AntiPush;
import com.jellypudding.offlineclient.modules.movement.AntiVoid;
import com.jellypudding.offlineclient.modules.movement.AutoJump;
import com.jellypudding.offlineclient.modules.movement.AutoWalk;
import com.jellypudding.offlineclient.modules.movement.AutoWasp;
import com.jellypudding.offlineclient.modules.movement.Autopilot;
import com.jellypudding.offlineclient.modules.movement.Blink;
import com.jellypudding.offlineclient.modules.movement.Boost;
import com.jellypudding.offlineclient.modules.movement.ClickTp;
import com.jellypudding.offlineclient.modules.movement.CushionHop;
import com.jellypudding.offlineclient.modules.movement.EdgeGuard;
import com.jellypudding.offlineclient.modules.movement.ElytraBoost;
import com.jellypudding.offlineclient.modules.movement.ElytraFly;
import com.jellypudding.offlineclient.modules.movement.FastFall;
import com.jellypudding.offlineclient.modules.movement.Fetch;
import com.jellypudding.offlineclient.modules.movement.Flight;
import com.jellypudding.offlineclient.modules.movement.Glide;
import com.jellypudding.offlineclient.modules.movement.HighJump;
import com.jellypudding.offlineclient.modules.movement.HoleSnap;
import com.jellypudding.offlineclient.modules.movement.Jesus;
import com.jellypudding.offlineclient.modules.movement.LevitationControl;
import com.jellypudding.offlineclient.modules.movement.LongJump;
import com.jellypudding.offlineclient.modules.movement.NoClip;
import com.jellypudding.offlineclient.modules.movement.NoFall;
import com.jellypudding.offlineclient.modules.movement.NoJumpDelay;
import com.jellypudding.offlineclient.modules.movement.NoKnockback;
import com.jellypudding.offlineclient.modules.movement.NoReturn;
import com.jellypudding.offlineclient.modules.movement.NoSlowdown;
import com.jellypudding.offlineclient.modules.movement.Parkour;
import com.jellypudding.offlineclient.modules.movement.PathfinderModule;
import com.jellypudding.offlineclient.modules.movement.QuickClimb;
import com.jellypudding.offlineclient.modules.movement.Slippy;
import com.jellypudding.offlineclient.modules.movement.SnapTap;
import com.jellypudding.offlineclient.modules.movement.Sneak;
import com.jellypudding.offlineclient.modules.movement.Speed;
import com.jellypudding.offlineclient.modules.movement.Spider;
import com.jellypudding.offlineclient.modules.movement.Sprint;
import com.jellypudding.offlineclient.modules.movement.Step;
import com.jellypudding.offlineclient.modules.movement.TridentBoost;
import com.jellypudding.offlineclient.modules.movement.VehicleFly;
import com.jellypudding.offlineclient.modules.movement.WindJump;
import com.jellypudding.offlineclient.modules.player.AntiCactus;
import com.jellypudding.offlineclient.modules.player.AntiHunger;
import com.jellypudding.offlineclient.modules.player.AutoDoors;
import com.jellypudding.offlineclient.modules.player.AutoDrop;
import com.jellypudding.offlineclient.modules.player.AutoEat;
import com.jellypudding.offlineclient.modules.player.AutoExtinguish;
import com.jellypudding.offlineclient.modules.player.AutoFish;
import com.jellypudding.offlineclient.modules.player.AutoGap;
import com.jellypudding.offlineclient.modules.player.AutoMend;
import com.jellypudding.offlineclient.modules.player.AutoPotion;
import com.jellypudding.offlineclient.modules.player.AutoReplenish;
import com.jellypudding.offlineclient.modules.player.AutoRespawn;
import com.jellypudding.offlineclient.modules.player.AutoSleep;
import com.jellypudding.offlineclient.modules.player.AutoSwitch;
import com.jellypudding.offlineclient.modules.player.AutoTool;
import com.jellypudding.offlineclient.modules.player.ChestAura;
import com.jellypudding.offlineclient.modules.player.ChestLink;
import com.jellypudding.offlineclient.modules.player.ChestMemory;
import com.jellypudding.offlineclient.modules.player.ChestStealer;
import com.jellypudding.offlineclient.modules.player.ChestSwap;
import com.jellypudding.offlineclient.modules.player.FastBreak;
import com.jellypudding.offlineclient.modules.player.FastPlace;
import com.jellypudding.offlineclient.modules.player.FastUse;
import com.jellypudding.offlineclient.modules.player.Follow;
import com.jellypudding.offlineclient.modules.player.FrameInput;
import com.jellypudding.offlineclient.modules.player.GUIMove;
import com.jellypudding.offlineclient.modules.player.Ghost;
import com.jellypudding.offlineclient.modules.player.GhostHand;
import com.jellypudding.offlineclient.modules.player.InvWalk;
import com.jellypudding.offlineclient.modules.player.InventoryTweaks;
import com.jellypudding.offlineclient.modules.player.LiquidInteract;
import com.jellypudding.offlineclient.modules.player.Loadouts;
import com.jellypudding.offlineclient.modules.player.LootList;
import com.jellypudding.offlineclient.modules.player.MenuClicker;
import com.jellypudding.offlineclient.modules.player.MenuTools;
import com.jellypudding.offlineclient.modules.player.MiddleClickExtra;
import com.jellypudding.offlineclient.modules.player.Multitask;
import com.jellypudding.offlineclient.modules.player.NoInteract;
import com.jellypudding.offlineclient.modules.player.NoMiningTrace;
import com.jellypudding.offlineclient.modules.player.NoRotate;
import com.jellypudding.offlineclient.modules.player.NoSlotSwitch;
import com.jellypudding.offlineclient.modules.player.NoStatusEffects;
import com.jellypudding.offlineclient.modules.player.PortalMenus;
import com.jellypudding.offlineclient.modules.player.Reach;
import com.jellypudding.offlineclient.modules.player.Rotation;
import com.jellypudding.offlineclient.modules.player.ShulkerPacker;
import com.jellypudding.offlineclient.modules.player.Throw;
import com.jellypudding.offlineclient.modules.render.Ambience;
import com.jellypudding.offlineclient.modules.render.AntiBlind;
import com.jellypudding.offlineclient.modules.render.AspectRatio;
import com.jellypudding.offlineclient.modules.render.BetterTooltips;
import com.jellypudding.offlineclient.modules.render.BlockEsp;
import com.jellypudding.offlineclient.modules.render.BlockSelection;
import com.jellypudding.offlineclient.modules.render.Blur;
import com.jellypudding.offlineclient.modules.render.BossStack;
import com.jellypudding.offlineclient.modules.render.Breadcrumbs;
import com.jellypudding.offlineclient.modules.render.BreakIndicators;
import com.jellypudding.offlineclient.modules.render.CameraTweaks;
import com.jellypudding.offlineclient.modules.render.Chams;
import com.jellypudding.offlineclient.modules.render.ChestEsp;
import com.jellypudding.offlineclient.modules.render.ChunkBorders;
import com.jellypudding.offlineclient.modules.render.CityEsp;
import com.jellypudding.offlineclient.modules.render.ClearView;
import com.jellypudding.offlineclient.modules.render.Confetti;
import com.jellypudding.offlineclient.modules.render.Crosshair;
import com.jellypudding.offlineclient.modules.render.DamageNumbers;
import com.jellypudding.offlineclient.modules.render.DebugDrawings;
import com.jellypudding.offlineclient.modules.render.EntityOwner;
import com.jellypudding.offlineclient.modules.render.Esp;
import com.jellypudding.offlineclient.modules.render.FarmRanges;
import com.jellypudding.offlineclient.modules.render.FeetEsp;
import com.jellypudding.offlineclient.modules.render.FreeLook;
import com.jellypudding.offlineclient.modules.render.Freecam;
import com.jellypudding.offlineclient.modules.render.Fullbright;
import com.jellypudding.offlineclient.modules.render.HandView;
import com.jellypudding.offlineclient.modules.render.Highways;
import com.jellypudding.offlineclient.modules.render.HoleEsp;
import com.jellypudding.offlineclient.modules.render.ItemEsp;
import com.jellypudding.offlineclient.modules.render.ItemHighlight;
import com.jellypudding.offlineclient.modules.render.ItemPhysics;
import com.jellypudding.offlineclient.modules.render.LogoutSpots;
import com.jellypudding.offlineclient.modules.render.Marker;
import com.jellypudding.offlineclient.modules.render.Minimap;
import com.jellypudding.offlineclient.modules.render.Nametags;
import com.jellypudding.offlineclient.modules.render.NoBackground;
import com.jellypudding.offlineclient.modules.render.NoHurtCam;
import com.jellypudding.offlineclient.modules.render.NoRender;
import com.jellypudding.offlineclient.modules.render.NoShieldOverlay;
import com.jellypudding.offlineclient.modules.render.OpenWaterEsp;
import com.jellypudding.offlineclient.modules.render.OreProbe;
import com.jellypudding.offlineclient.modules.render.OreSight;
import com.jellypudding.offlineclient.modules.render.PearlTracker;
import com.jellypudding.offlineclient.modules.render.PopChams;
import com.jellypudding.offlineclient.modules.render.Portals;
import com.jellypudding.offlineclient.modules.render.Radar;
import com.jellypudding.offlineclient.modules.render.RemoteView;
import com.jellypudding.offlineclient.modules.render.SculkRange;
import com.jellypudding.offlineclient.modules.render.Skeletons;
import com.jellypudding.offlineclient.modules.render.SpawnEsp;
import com.jellypudding.offlineclient.modules.render.SteadyFrames;
import com.jellypudding.offlineclient.modules.render.TimeChanger;
import com.jellypudding.offlineclient.modules.render.Tracers;
import com.jellypudding.offlineclient.modules.render.Trail;
import com.jellypudding.offlineclient.modules.render.Trajectories;
import com.jellypudding.offlineclient.modules.render.TrialEsp;
import com.jellypudding.offlineclient.modules.render.TrueSight;
import com.jellypudding.offlineclient.modules.render.VoidEsp;
import com.jellypudding.offlineclient.modules.render.WallHack;
import com.jellypudding.offlineclient.modules.render.Waypoints;
import com.jellypudding.offlineclient.modules.render.Weather;
import com.jellypudding.offlineclient.modules.render.WorldMap;
import com.jellypudding.offlineclient.modules.render.XRay;
import com.jellypudding.offlineclient.modules.render.Zoom;
import com.jellypudding.offlineclient.modules.world.AirPlace;
import com.jellypudding.offlineclient.modules.world.Arson;
import com.jellypudding.offlineclient.modules.world.AutoBooks;
import com.jellypudding.offlineclient.modules.world.AutoBreed;
import com.jellypudding.offlineclient.modules.world.AutoBrewer;
import com.jellypudding.offlineclient.modules.world.AutoBuild;
import com.jellypudding.offlineclient.modules.world.AutoCraft;
import com.jellypudding.offlineclient.modules.world.AutoEnchant;
import com.jellypudding.offlineclient.modules.world.AutoFarm;
import com.jellypudding.offlineclient.modules.world.AutoInteract;
import com.jellypudding.offlineclient.modules.world.AutoLibrarian;
import com.jellypudding.offlineclient.modules.world.AutoMason;
import com.jellypudding.offlineclient.modules.world.AutoMount;
import com.jellypudding.offlineclient.modules.world.AutoNametag;
import com.jellypudding.offlineclient.modules.world.AutoRename;
import com.jellypudding.offlineclient.modules.world.AutoShearer;
import com.jellypudding.offlineclient.modules.world.AutoSign;
import com.jellypudding.offlineclient.modules.world.AutoSmelter;
import com.jellypudding.offlineclient.modules.world.AutoSmith;
import com.jellypudding.offlineclient.modules.world.AutoTrade;
import com.jellypudding.offlineclient.modules.world.AutoWither;
import com.jellypudding.offlineclient.modules.world.AxolotlHunter;
import com.jellypudding.offlineclient.modules.world.BlockSwap;
import com.jellypudding.offlineclient.modules.world.BonemealAura;
import com.jellypudding.offlineclient.modules.world.BrushReader;
import com.jellypudding.offlineclient.modules.world.BuildRandom;
import com.jellypudding.offlineclient.modules.world.Collisions;
import com.jellypudding.offlineclient.modules.world.EChestFarmer;
import com.jellypudding.offlineclient.modules.world.EndermanLook;
import com.jellypudding.offlineclient.modules.world.Excavator;
import com.jellypudding.offlineclient.modules.world.Filler;
import com.jellypudding.offlineclient.modules.world.Flamethrower;
import com.jellypudding.offlineclient.modules.world.Grinder;
import com.jellypudding.offlineclient.modules.world.HighwayBuilder;
import com.jellypudding.offlineclient.modules.world.InfinityMiner;
import com.jellypudding.offlineclient.modules.world.InstantBunker;
import com.jellypudding.offlineclient.modules.world.Kaboom;
import com.jellypudding.offlineclient.modules.world.LavaCast;
import com.jellypudding.offlineclient.modules.world.LiquidFiller;
import com.jellypudding.offlineclient.modules.world.MapPrinter;
import com.jellypudding.offlineclient.modules.world.NoGhostBlocks;
import com.jellypudding.offlineclient.modules.world.Nuker;
import com.jellypudding.offlineclient.modules.world.PacketMine;
import com.jellypudding.offlineclient.modules.world.Painter;
import com.jellypudding.offlineclient.modules.world.Salvage;
import com.jellypudding.offlineclient.modules.world.Scaffold;
import com.jellypudding.offlineclient.modules.world.SpawnProofer;
import com.jellypudding.offlineclient.modules.world.Staircase;
import com.jellypudding.offlineclient.modules.world.TemplateTool;
import com.jellypudding.offlineclient.modules.world.TillAura;
import com.jellypudding.offlineclient.modules.world.ToolAura;
import com.jellypudding.offlineclient.modules.world.TrailMaker;
import com.jellypudding.offlineclient.modules.world.TreeAura;
import com.jellypudding.offlineclient.modules.world.Tunneller;
import com.jellypudding.offlineclient.modules.world.VeinMiner;
import com.jellypudding.offlineclient.modules.world.WaxAura;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.ChatUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ModuleManager {

    // Keyed by lower case name. Insertion order is the order modules were added.
    private final Map<String, Module> modules = new LinkedHashMap<>();

    private final Map<Class<? extends Module>, Module> byType = new ConcurrentHashMap<>();

    private final Set<Module> heldOn = new LinkedHashSet<>();

    public ModuleManager() {
        registerCombat();
        registerMovement();
        registerRender();
        registerPlayer();
        registerWorld();
        registerHunting();
        registerMisc();

        OfflineClient.INSTANCE.getEventBus().register(this);
    }

    // A saved config loaded afterwards wins.
    public void enableDefaults() {
        for (Module module : modules.values()) {
            if (module.enabledByDefault()) {
                module.setEnabled(true);
            }
        }
    }

    // Each category lists its modules in the order the panels show them.
    private void registerCombat() {
        add(new KillAura());
        add(new TriggerBot());
        add(new AimAssist());
        add(new Criticals());
        add(new Knockback());
        add(new NoMissCooldown());
        add(new AutoWeapon());
        add(new AttributeSwap());
        add(new Hitboxes());
        add(new AutoClicker());
        add(new MaceCombo());
        add(new Wrecker());
        add(new TpAura());
        add(new AntiBot());

        add(new AutoTotem());
        add(new Offhand());
        add(new AutoArmor());

        add(new CrystalAura());
        add(new AnchorAura());
        add(new BedAura());
        add(new TntAura());
        add(new CubeRigger());
        add(new AutoCity());
        add(new PistonAura());

        add(new Surround());
        add(new Blocker());
        add(new HoleFiller());
        add(new AutoTrap());
        add(new SelfTrap());
        add(new Cocoon());
        add(new Burrow());
        add(new AutoPearl());
        add(new ChorusHold());
        add(new AutoWeb());
        add(new SelfWeb());
        add(new AutoAnvil());
        add(new SelfAnvil());
        add(new LavaAura());

        add(new AntiAnvil());
        add(new AntiBed());
        add(new AntiAnchor());
        add(new ArrowDodge());
        add(new Evade());

        add(new BowAimbot());
        add(new BowSpam());
        add(new Quiver());
        add(new PotionArrows());
        add(new Slingshot());
        add(new SkyDrop());

        add(new FightBot());
        add(new Protect());
        add(new Confuse());

        add(new KillMessage());
    }

    private void registerMovement() {
        add(new Sprint());
        add(new Speed());
        add(new Flight());
        add(new NoFall());
        add(new Step());
        add(new NoSlowdown());
        add(new NoKnockback());
        add(new AntiPush());

        add(new ElytraFly());
        add(new ElytraBoost());
        add(new AutoWasp());
        add(new Glide());
        add(new LevitationControl());

        add(new AutoJump());
        add(new NoJumpDelay());
        add(new HighJump());
        add(new WindJump());
        add(new LongJump());
        add(new Boost());
        add(new AirJump());
        add(new Parkour());
        add(new FastFall());

        add(new Jesus());
        add(new Spider());
        add(new QuickClimb());
        add(new Slippy());

        add(new Sneak());
        add(new SnapTap());
        add(new EdgeGuard());
        add(new HoleSnap());
        add(new AntiVoid());
        add(new NoReturn());

        add(new AutoWalk());
        add(new PathfinderModule());
        add(new Autopilot());
        add(new VehicleFly());
        add(new TridentBoost());

        add(new Blink());
        add(new ClickTp());
        add(new CushionHop());
        add(new Fetch());
        add(new NoClip());
    }

    private void registerRender() {
        add(new Esp());
        add(new Chams());
        add(new Nametags());
        add(new Tracers());
        add(new Skeletons());
        add(new ItemEsp());
        add(new TrueSight());
        add(new PopChams());
        add(new Confetti());
        add(new DamageNumbers());
        add(new EntityOwner());
        add(new LogoutSpots());

        add(new ChestEsp());
        add(new BlockEsp());
        add(new TrialEsp());
        add(new XRay());
        add(new OreSight());
        add(new OreProbe());
        add(new WallHack());
        add(new HoleEsp());
        add(new FeetEsp());
        add(new CityEsp());
        add(new SpawnEsp());
        add(new FarmRanges());
        add(new SculkRange());

        add(new Fullbright());
        add(new NoRender());
        add(new AntiBlind());
        add(new ClearView());
        add(new Weather());
        add(new TimeChanger());
        add(new Ambience());
        add(new SteadyFrames());

        add(new Freecam());
        add(new FreeLook());
        add(new Zoom());
        add(new CameraTweaks());
        add(new AspectRatio());
        add(new NoHurtCam());
        add(new RemoteView());

        add(new Waypoints());
        add(new Marker());
        add(new Breadcrumbs());
        add(new Trail());
        add(new Radar());
        add(new Minimap());
        add(new WorldMap());
        add(new Highways());
        add(new ChunkBorders());
        add(new DebugDrawings());
        add(new VoidEsp());
        add(new Portals());

        add(new Trajectories());
        add(new PearlTracker());
        add(new BreakIndicators());
        add(new OpenWaterEsp());
        add(new BetterTooltips());
        add(new ItemHighlight());
        add(new ItemPhysics());

        add(new HandView());
        add(new NoShieldOverlay());
        add(new BlockSelection());
        add(new Crosshair());
        add(new NoBackground());
        add(new Blur());
        add(new BossStack());
    }

    private void registerPlayer() {
        add(new AutoEat());
        add(new AutoGap());
        add(new AutoPotion());
        add(new AutoExtinguish());
        add(new AutoMend());
        add(new AutoRespawn());
        add(new Ghost());
        add(new AutoSleep());
        add(new AntiHunger());
        add(new NoStatusEffects());
        add(new AntiCactus());

        add(new AutoTool());
        add(new FastBreak());
        add(new FastPlace());
        add(new FastUse());
        add(new Reach());
        add(new Multitask());
        add(new FrameInput());
        add(new NoMiningTrace());
        add(new LiquidInteract());
        add(new NoInteract());
        add(new GhostHand());
        add(new MiddleClickExtra());
        add(new Throw());

        add(new InventoryTweaks());
        add(new MenuTools());
        add(new MenuClicker());
        add(new AutoReplenish());
        add(new Loadouts());
        add(new ChestStealer());
        add(new ShulkerPacker());
        add(new LootList());
        add(new ChestAura());
        add(new ChestLink());
        add(new ChestMemory());
        add(new ChestSwap());
        add(new AutoDrop());
        add(new AutoSwitch());

        add(new InvWalk());
        add(new GUIMove());
        add(new PortalMenus());

        add(new Rotation());
        add(new NoRotate());
        add(new NoSlotSwitch());
        add(new Follow());
        add(new AutoDoors());
        add(new AutoFish());
    }

    private void registerWorld() {
        add(new Scaffold());
        add(new Staircase());
        add(new AirPlace());
        add(new NoGhostBlocks());
        add(new AutoBuild());
        add(new AutoWither());
        add(new TemplateTool());
        add(new MapPrinter());
        add(new BuildRandom());
        add(new TrailMaker());
        add(new InstantBunker());

        add(new Nuker());
        add(new VeinMiner());
        add(new PacketMine());
        add(new Excavator());
        add(new Filler());
        add(new Tunneller());
        add(new HighwayBuilder());
        add(new InfinityMiner());
        add(new Salvage());

        add(new LiquidFiller());
        add(new LavaCast());
        add(new SpawnProofer());
        add(new Painter());
        add(new BlockSwap());
        add(new Kaboom());
        add(new Arson());
        add(new Collisions());

        add(new AutoFarm());
        add(new BrushReader());
        add(new TillAura());
        add(new ToolAura());
        add(new BonemealAura());
        add(new TreeAura());
        add(new WaxAura());
        add(new AutoBreed());
        add(new AutoShearer());
        add(new AutoInteract());
        add(new AxolotlHunter());
        add(new Flamethrower());

        add(new AutoMount());
        add(new AutoNametag());
        add(new EndermanLook());

        add(new EChestFarmer());
        add(new AutoCraft());
        add(new AutoSmelter());
        add(new AutoBrewer());
        add(new AutoEnchant());
        add(new Grinder());
        add(new AutoSmith());
        add(new AutoMason());
        add(new AutoRename());
        add(new AutoBooks());
        add(new AutoTrade());
        add(new AutoLibrarian());
        add(new AutoSign());
    }

    private void registerHunting() {
        add(new NewChunks());
        add(new StashFinder());
        add(new BaseFinder());
        add(new SpawnerFinder());
        add(new PotFinder());
        add(new SignReader());
        add(new TunnelEsp());
        add(new CaveTracks());

        add(new Locator());
        add(new Dossier());
        add(new Eavesdrop());
        add(new EyeTracker());
        add(new Earshot());
        add(new GearedMobs());
        add(new Collectibles());
        add(new ItemCoords());
        add(new BookReader());
        add(new MapArt());
    }

    private void registerMisc() {
        add(new ClickGuiModule());
        add(new HudModule());
        add(new TabGui());
        add(new Panic());
        add(new Triggers());
        add(new ModuleLock());

        add(new AutoReconnect());
        add(new Linger());
        add(new AutoLogin());
        add(new AutoLog());
        add(new Stasis());
        add(new AntiAfk());
        add(new Timer());
        add(new FakePlayer());
        add(new Inspector());

        add(new BetterChat());
        add(new BetterTab());
        add(new AntiSpam());
        add(new NameProtect());
        add(new Conceal());
        add(new SecretChat());
        add(new Notifier());
        add(new ChatAlerts());
        add(new Webhook());
        add(new Streamers());
        add(new Spam());
        add(new Announcer());
        add(new ChatBot());
        add(new MessageAura());
        add(new MassTpa());

        add(new BetterBeacons());
        add(new SoundBlocker());
        add(new Playlist());
        add(new BookBot());
        add(new ColourCodes());
        add(new Notebot());
        add(new Honker());

        add(new SkinDerp());
        add(new Derp());

        add(new ServerSpoof());
        add(new Proxy());
        add(new Privacy());
        add(new AntiPacketKick());
        add(new AntiCrash());
        add(new PacketCanceller());
        add(new Latency());
        add(new PacketLogger());
    }

    private void add(Module module) {
        modules.put(Setting.idFor(module.getName()), module);
        byType.put(module.getClass(), module);
    }

    public Module get(String name) {
        return modules.get(Setting.idFor(name));
    }

    // A concrete class hits the index directly. A shared base class falls back to a walk that
    // caches the match.
    public <T extends Module> T get(Class<T> clazz) {
        Module module = byType.get(clazz);
        if (module == null) {
            module = findByType(clazz);
        }
        if (module == null) {
            throw new IllegalStateException("No module is registered for " + clazz.getSimpleName());
        }
        return clazz.cast(module);
    }

    private Module findByType(Class<? extends Module> clazz) {
        for (Module module : modules.values()) {
            if (clazz.isInstance(module)) {
                byType.put(clazz, module);
                return module;
            }
        }
        return null;
    }

    public List<Module> getAll() {
        return new ArrayList<>(modules.values());
    }

    public List<Module> getByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module module : modules.values()) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    public List<String> togglableNames(Module asking) {
        List<String> names = new ArrayList<>();
        for (Module module : modules.values()) {
            if (module.isTogglable() && module != asking) {
                names.add(module.getName());
            }
        }
        return names;
    }

    public List<Module> getEnabled() {
        List<Module> result = new ArrayList<>();
        for (Module module : modules.values()) {
            if (module.isEnabled()) {
                result.add(module);
            }
        }
        return result;
    }

    // One that is only on whilst its key is down is written as off. One a dormant Panic will bring
    // back is written as on.
    public boolean savesAsOn(Module module) {
        return module.savesEnabledState() && !heldOn.contains(module)
            && (module.isEnabled() || get(Panic.class).bringsBack(module));
    }

    // A held key switches a module that is off on until it is let go and says nothing in chat.
    @Subscribe
    private void onKeyPress(KeyPressEvent event) {
        if (OfflineClient.MC.gui.screen() != null) {
            return;
        }
        for (Module module : modules.values()) {
            if (!event.presses(module.getKeybind())) {
                continue;
            }
            if (module.holdsKey() && !module.isEnabled()) {
                hold(module);
                continue;
            }
            boolean was = module.isEnabled();
            module.onKeybind();
            if (module.isEnabled() != was) {
                ChatUtil.toggled(module);
            }
        }
    }

    // Listed before it is switched on. Whatever saves the config in between writes it as off.
    private void hold(Module module) {
        heldOn.add(module);
        module.setHeld(true);
        if (!module.isEnabled()) {
            heldOn.remove(module);
        }
    }

    // Asked every tick and not on the release. A key let go under a screen or outside the
    // window still ends the hold.
    @Subscribe
    private void onClientTick(ClientTickEvent event) {
        heldOn.removeIf(module -> {
            if (module.getKeybind().isHeld()) {
                return false;
            }
            module.setHeld(false);
            return true;
        });
    }
}
