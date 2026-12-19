package com.jellypudding.offlineclient;

import com.jellypudding.offlineclient.command.CommandManager;
import com.jellypudding.offlineclient.config.ConfigManager;
import com.jellypudding.offlineclient.config.MacroStore;
import com.jellypudding.offlineclient.event.EventBus;
import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.ClientTickEvent;
import com.jellypudding.offlineclient.friend.FriendManager;
import com.jellypudding.offlineclient.module.ModuleManager;
import com.jellypudding.offlineclient.modules.misc.ClickGuiModule;
import com.jellypudding.offlineclient.util.AntiCheatGuess;
import com.jellypudding.offlineclient.util.BookPace;
import com.jellypudding.offlineclient.util.BreakSlots;
import com.jellypudding.offlineclient.util.ChatPace;
import com.jellypudding.offlineclient.util.ChatUtil;
import com.jellypudding.offlineclient.util.EnderChest;
import com.jellypudding.offlineclient.util.HitsTaken;
import com.jellypudding.offlineclient.util.Hop;
import com.jellypudding.offlineclient.util.IdleTime;
import com.jellypudding.offlineclient.util.KillTracker;
import com.jellypudding.offlineclient.util.Lagback;
import com.jellypudding.offlineclient.util.MoveGate;
import com.jellypudding.offlineclient.util.OwnDigs;
import com.jellypudding.offlineclient.util.OwnId;
import com.jellypudding.offlineclient.util.OwnSimulation;
import com.jellypudding.offlineclient.util.PearlOwners;
import com.jellypudding.offlineclient.util.PlayerStats;
import com.jellypudding.offlineclient.util.PullBacks;
import com.jellypudding.offlineclient.util.Ridden;
import com.jellypudding.offlineclient.util.RotationManager;
import com.jellypudding.offlineclient.util.SpawnBed;
import com.jellypudding.offlineclient.util.TickRate;
import com.jellypudding.offlineclient.util.Totems;
import com.jellypudding.offlineclient.util.UseBudget;
import com.jellypudding.offlineclient.util.UseClick;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum OfflineClient {
    INSTANCE;

    public static final String NAME = "OfflineClient";
    private static final String ID = "offlineclient";
    // The build writes the version of gradle.properties into the mod file.
    public static final String VERSION = FabricLoader.getInstance().getModContainer(ID).orElseThrow()
        .getMetadata().getVersion().getFriendlyString();
    public static final String SERVER_NAME = "minecraftoffline.net";

    // Read again in init. A class that loads before the game is built would keep a null.
    public static Minecraft MC = Minecraft.getInstance();

    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    private EventBus eventBus;
    private FriendManager friendManager;
    private CommandManager commandManager;
    private ModuleManager moduleManager;
    private ConfigManager configManager;

    private boolean wasInWorld;

    public void init() {
        MC = Minecraft.getInstance();
        LOG.info("Starting {} v{} for {}", NAME, VERSION, SERVER_NAME);

        eventBus = new EventBus();
        friendManager = new FriendManager();
        commandManager = new CommandManager();
        configManager = new ConfigManager();
        moduleManager = new ModuleManager();
        moduleManager.enableDefaults();
        configManager.load();

        eventBus.register(this);
        eventBus.register(RotationManager.INSTANCE);
        eventBus.register(MoveGate.INSTANCE);
        eventBus.register(Hop.INSTANCE);
        eventBus.register(TickRate.INSTANCE);
        eventBus.register(BookPace.INSTANCE);
        eventBus.register(Lagback.INSTANCE);
        eventBus.register(SpawnBed.INSTANCE);
        eventBus.register(KillTracker.INSTANCE);
        eventBus.register(Totems.INSTANCE);
        eventBus.register(PearlOwners.INSTANCE);
        eventBus.register(EnderChest.INSTANCE);
        eventBus.register(PlayerStats.INSTANCE);
        eventBus.register(Ridden.INSTANCE);
        eventBus.register(UseBudget.INSTANCE);
        eventBus.register(BreakSlots.INSTANCE);
        eventBus.register(OwnDigs.INSTANCE);
        eventBus.register(OwnId.INSTANCE);
        eventBus.register(OwnSimulation.INSTANCE);
        eventBus.register(UseClick.INSTANCE);
        eventBus.register(AntiCheatGuess.INSTANCE);
        eventBus.register(PullBacks.INSTANCE);
        eventBus.register(HitsTaken.INSTANCE);
        eventBus.register(IdleTime.INSTANCE);
        eventBus.register(ChatPace.MIRROR);
        // Loading the macros puts their key handler on the bus.
        MacroStore.get();
    }

    // Not TickEvent because settings also change from the menus.
    @Subscribe
    private void onTick(ClientTickEvent event) {
        configManager.tick();
        greetOnFirstJoin();
    }

    private void greetOnFirstJoin() {
        boolean inWorld = MC.player != null;
        if (inWorld && !wasInWorld && configManager.needsGreeting()) {
            String key = moduleManager.get(ClickGuiModule.class).getKeybind().getValueString();
            ChatUtil.message("§7Welcome to §b" + NAME + "§7. Press §b" + key
                + "§7 for the menu.");
            ChatUtil.message("§7Type §f" + commandManager.getPrefix()
                + "help§7 for everything it can do.");
        }
        wasInWorld = inWorld;
    }

    public EventBus getEventBus() {
        return eventBus;
    }

    public FriendManager getFriendManager() {
        return friendManager;
    }

    public CommandManager getCommandManager() {
        return commandManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }
}
