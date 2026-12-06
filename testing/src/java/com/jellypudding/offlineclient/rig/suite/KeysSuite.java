package com.jellypudding.offlineclient.rig.suite;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.gui.ClickGuiScreen;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.mixin.ChatComponentAccessor;
import com.jellypudding.offlineclient.setting.Setting;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// A player's own keys. A module is bound with the bind command and switched by a real press of
// the key or the mouse button. Commands are typed into the real chat box.
public final class KeysSuite implements Suite {

    private static final String NAME = "Keys";
    // It only changes how bright the world is drawn.
    private static final String MODULE = "Fullbright";
    private static final char KEY_LETTER = 'k';
    private static final String KEY_NAME = String.valueOf(KEY_LETTER);
    private static final int KEY = InputConstants.KEY_K;
    private static final int HEARD_TICKS = 3;
    private static final int HELD_TICKS = 20;
    // The game works out what Tab may offer off the main thread.
    private static final int OFFER_TICKS = 6;
    // The chat key of a first run.
    private static final int CHAT_KEY = InputConstants.KEY_T;
    private static final String PLAIN_LINE = "a plain line of chat";
    private static final float SKY = -90;

    // What the bind command calls each button and the number the game gives it.
    private static final Map<String, Integer> BUTTONS = buttons();

    private static Map<String, Integer> buttons() {
        Map<String, Integer> buttons = new LinkedHashMap<>();
        buttons.put("lmb", InputConstants.MOUSE_BUTTON_LEFT);
        buttons.put("rmb", InputConstants.MOUSE_BUTTON_RIGHT);
        buttons.put("mmb", InputConstants.MOUSE_BUTTON_MIDDLE);
        buttons.put("mouse4", InputConstants.MOUSE_BUTTON_4);
        buttons.put("mouse5", InputConstants.MOUSE_BUTTON_5);
        return buttons;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(Rig rig) {
        List<Case> cases = new ArrayList<>();
        cases.add(Case.of("a bound key switches its module on and off again", KeysSuite::toggles));
        cases.add(Case.of("a held key keeps its module on only whilst it is down", KeysSuite::holds));
        BUTTONS.forEach((name, button) -> {
            cases.add(Case.of("the button " + name + " switches its module on and off again",
                each -> buttonToggles(each, name, button)));
            cases.add(Case.of("the button " + name + " keeps its module on only whilst it is down",
                each -> buttonHolds(each, name, button)));
        });
        cases.add(Case.of("a key bound with Ctrl waits for Ctrl", KeysSuite::modifier));
        cases.add(Case.of("a key bound bare answers with Ctrl down as well", KeysSuite::anyModifier));
        cases.add(Case.of("no bind answers under a screen", KeysSuite::underScreen));
        cases.add(Case.of("a hold ends when its key is let go under a screen", KeysSuite::letGoUnderScreen));
        cases.add(Case.of("a key that was unbound switches nothing", KeysSuite::unbound));
        cases.add(Case.of("the binds command lists a bound key beside its module", KeysSuite::listed));
        cases.add(Case.of("Right Shift opens the click GUI and shuts it again", KeysSuite::guiKey));
        cases.add(Case.of("a command typed into the chat box runs and never goes out as chat",
            KeysSuite::chatCommand));
        cases.add(Case.of("the command key opens the chat box with the prefix typed", KeysSuite::commandKey));
        cases.add(Case.of("Tab finishes the name of a module in the chat box", KeysSuite::tabFinishes));
        List<Case> wanted = rig.wanted(NAME, cases);
        if (wanted.isEmpty()) {
            return;
        }
        rig.openWorld(WorldCreationUiState.SelectedGameMode.CREATIVE);
        // A click at the sky breaks and places nothing.
        rig.controls().look(0, SKY);
        for (Case each : wanted) {
            rig.client().restoreDefaults();
            rig.act(mc -> mc.gui.setScreen(null));
            rig.run(NAME, each);
        }
    }

    private static void bind(Rig rig, String words) {
        rig.client().command("bind " + Setting.idFor(MODULE) + " " + words);
    }

    private static void expectOn(Rig rig, boolean on, String seen) {
        rig.ticks(HEARD_TICKS);
        rig.expect(rig.client().isOn(MODULE) == on, seen);
    }

    private static void toggles(Rig rig) {
        bind(rig, KEY_NAME);
        rig.controls().press(KEY);
        expectOn(rig, true, "A press of the bound key left " + MODULE + " off");
        rig.ticks(HELD_TICKS);
        rig.expect(rig.client().isOn(MODULE), MODULE + " went off by itself with its key long let go");
        rig.controls().press(KEY);
        expectOn(rig, false, "A second press left " + MODULE + " on");
    }

    private static void holds(Rig rig) {
        bind(rig, KEY_NAME + " hold");
        rig.controls().hold(KEY);
        expectOn(rig, true, "The held key left " + MODULE + " off");
        rig.ticks(HELD_TICKS);
        rig.expect(rig.client().isOn(MODULE), MODULE + " went off whilst its key was still down");
        rig.controls().release(KEY);
        expectOn(rig, false, MODULE + " stayed on once its key was let go");
    }

    private static void buttonToggles(Rig rig, String name, int button) {
        bind(rig, name);
        rig.controls().click(button);
        expectOn(rig, true, "A click of " + name + " left " + MODULE + " off");
        rig.controls().click(button);
        expectOn(rig, false, "A second click of " + name + " left " + MODULE + " on");
    }

    private static void buttonHolds(Rig rig, String name, int button) {
        bind(rig, name + " hold");
        rig.controls().holdMouse(button);
        expectOn(rig, true, "The held button " + name + " left " + MODULE + " off");
        rig.ticks(HELD_TICKS);
        rig.expect(rig.client().isOn(MODULE), MODULE + " went off whilst " + name + " was still down");
        rig.controls().releaseMouse(button);
        expectOn(rig, false, MODULE + " stayed on once " + name + " was let go");
    }

    private static void modifier(Rig rig) {
        bind(rig, "ctrl+" + KEY_NAME);
        rig.controls().press(KEY);
        expectOn(rig, false, "The key alone switched " + MODULE + " on");
        rig.controls().press(KEY, KEY_LETTER, InputConstants.MOD_SHIFT);
        expectOn(rig, false, "The key with Shift down switched " + MODULE + " on");
        rig.controls().press(KEY, KEY_LETTER, InputConstants.MOD_CONTROL);
        expectOn(rig, true, "The key with Ctrl down left " + MODULE + " off");
    }

    private static void anyModifier(Rig rig) {
        bind(rig, KEY_NAME);
        rig.controls().press(KEY, KEY_LETTER, InputConstants.MOD_CONTROL);
        expectOn(rig, true, "The bound key with Ctrl down left " + MODULE + " off");
    }

    private static void underScreen(Rig rig) {
        bind(rig, KEY_NAME);
        rig.act(mc -> mc.gui.setScreen(new ChatScreen("", false)));
        rig.controls().press(KEY);
        expectOn(rig, false, "A key typed into the chat box switched " + MODULE + " on");
        rig.act(mc -> mc.gui.setScreen(null));
        bind(rig, KEY_NAME + " hold");
        rig.act(mc -> mc.gui.setScreen(new ChatScreen("", false)));
        rig.controls().hold(KEY);
        expectOn(rig, false, "A key held in the chat box switched " + MODULE + " on");
        rig.controls().release(KEY);
    }

    private static void letGoUnderScreen(Rig rig) {
        bind(rig, KEY_NAME + " hold");
        rig.controls().hold(KEY);
        expectOn(rig, true, "The held key left " + MODULE + " off");
        rig.act(mc -> mc.gui.setScreen(new ChatScreen("", false)));
        rig.ticks(HELD_TICKS);
        rig.expect(rig.client().isOn(MODULE), MODULE + " went off under a screen whilst its key was still down");
        rig.controls().release(KEY);
        expectOn(rig, false, MODULE + " stayed on once its key was let go under a screen");
    }

    private static void unbound(Rig rig) {
        bind(rig, KEY_NAME);
        bind(rig, "none");
        rig.controls().press(KEY);
        expectOn(rig, false, "A key that was unbound switched " + MODULE + " on");
    }

    private static void listed(Rig rig) {
        bind(rig, KEY_NAME);
        List<String> said = rig.client().command("binds");
        String key = KEY_NAME.toUpperCase(Locale.ROOT) + " ";
        rig.expect(said.stream().anyMatch(line -> line.startsWith(key) && line.contains(MODULE)),
            "The binds command names no key for " + MODULE + ". It said " + said);
    }

    private static String command() {
        return OfflineClient.INSTANCE.getCommandManager().getPrefix() + Setting.idFor(MODULE);
    }

    private static void openChat(Rig rig, int key) {
        rig.controls().press(key);
        rig.ticks(HEARD_TICKS);
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ChatScreen), "The key opened no chat box");
    }

    // A line that went out would come back as a chat line of the player in a world of one.
    private static void chatCommand(Rig rig) {
        String line = command();
        rig.client().clearChat();
        openChat(rig, CHAT_KEY);
        rig.controls().type(line);
        rig.controls().press(InputConstants.KEY_RETURN);
        expectOn(rig, true, "The typed line " + line + " left " + MODULE + " off");
        rig.expect(!rig.ask(mc -> chatHolds(mc, line)), "The typed command went out as chat");
        // A plain line does come back. Without that the check above would prove nothing.
        openChat(rig, CHAT_KEY);
        rig.controls().type(PLAIN_LINE);
        rig.controls().press(InputConstants.KEY_RETURN);
        rig.until("the plain line to come back as chat", HELD_TICKS, mc -> chatHolds(mc, PLAIN_LINE));
    }

    private static boolean chatHolds(Minecraft mc, String words) {
        return ((ChatComponentAccessor) mc.gui.hud.getChat()).rigMessages().stream()
            .anyMatch(message -> message.content().getString().contains(words));
    }

    // Without the prefix the name alone would go out as chat and switch nothing.
    private static void commandKey(Rig rig) {
        openChat(rig, InputConstants.KEY_PERIOD);
        rig.controls().type(Setting.idFor(MODULE));
        rig.controls().press(InputConstants.KEY_RETURN);
        expectOn(rig, true, "The command key put no prefix before the typed name. " + MODULE + " is off");
    }

    // A name short of its last letter is no module. Only the finished name switches one.
    private static void tabFinishes(Rig rig) {
        String line = command();
        openChat(rig, CHAT_KEY);
        rig.controls().type(line.substring(0, line.length() - 1));
        rig.ticks(OFFER_TICKS);
        rig.controls().press(InputConstants.KEY_TAB);
        rig.ticks(OFFER_TICKS);
        rig.controls().press(InputConstants.KEY_RETURN);
        expectOn(rig, true, "Tab did not finish the name of " + MODULE);
    }

    private static void guiKey(Rig rig) {
        rig.controls().press(InputConstants.KEY_RSHIFT);
        rig.ticks(HEARD_TICKS);
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ClickGuiScreen), "Right Shift opened no click GUI");
        rig.controls().press(InputConstants.KEY_RSHIFT);
        rig.ticks(HEARD_TICKS);
        rig.expect(rig.ask(mc -> mc.gui.screen() == null), "A second Right Shift left the click GUI open");
    }
}
