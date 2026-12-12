package com.jellypudding.offlineclient.rig.suite;

import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.friend.FriendManager;
import com.jellypudding.offlineclient.gui.ClickGuiScreen;
import com.jellypudding.offlineclient.gui.Favourites;
import com.jellypudding.offlineclient.gui.GuiTheme;
import com.jellypudding.offlineclient.gui.HudEditorScreen;
import com.jellypudding.offlineclient.gui.LatchedScale;
import com.jellypudding.offlineclient.gui.ListPickerScreen;
import com.jellypudding.offlineclient.gui.Panel;
import com.jellypudding.offlineclient.gui.PanelFrame;
import com.jellypudding.offlineclient.gui.TabStrip;
import com.jellypudding.offlineclient.gui.WindowGuiScreen;
import com.jellypudding.offlineclient.hud.HudElement;
import com.jellypudding.offlineclient.hud.HudManager;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.modules.misc.ClickGuiModule;
import com.jellypudding.offlineclient.modules.misc.HudModule;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Drawn;
import com.jellypudding.offlineclient.rig.core.Frames;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigFailure;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.EnumSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.PickList;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.Modules;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;

// What a player does in the click GUI. The settings of a module open under its row inside its
// panel and every case reads the frame for what a player would see there. The game's own scale is
// held at the size of the GUI. One pixel of a frame is then one pixel of the layout.
final class GuiPlays {

    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;
    private static final int MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;
    private static final int SETTLE_TICKS = 4;
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final String GUI = "ClickGUI";
    private static final String SMOOTH_FONT = "Smooth font";
    // The smooth font and the game's own.
    private static final List<String> FONTS = List.of("on", "off");
    private static final String LISTED = "In module list";
    // The list of the editor of the overlay.
    private static final String PIECES = "panel";
    private static final String CUT_MARK = "…";
    private static final String SPACE = " ";
    private static final String CROSS = "×";
    private static final String FAVOURITES = "Favourites";
    // From the right edge of a panel in onto the star of a row.
    private static final int STAR_INSET = 20;
    private static final String PANELS = "panels";
    private static final int SCROLL_NOTCHES = -6;
    // The furthest one notch of the wheel moves a list.
    private static final int NOTCH_REACH = 32;
    // What two frames of a sweep share. No row is taller.
    private static final int SWEEP_LAP = 64;
    private static final int MOST_SWEEP_WHEELS = 600;
    private static final int TALL = 4000;
    private static final String OPEN_PIECES = "expanded";
    private static final String LONGEST_CHOICES = " and every choice at its longest";
    private static final int MOST_TOLD = 8;
    // A step of the wheel shorter than the shortest list is tall. No row is passed over.
    private static final int ROW_NOTCHES = -4;
    private static final int MOST_WHEELS = 40;
    private static final int LONGEST = 8;
    // From the bottom of a name down onto the track of its slider.
    private static final int TRACK_BELOW = 2;
    // From the edge of a panel in onto its scroll bar.
    private static final int BAR_INSET = 3;
    private static final int DRAG = 60;
    private static final int PULL = 40;
    private static final float SKY = -90;
    private static final double TYPED = 3.3;
    private static final double ROUNDING = 1e-6;
    private static final List<int[]> WINDOWS = List.of(new int[] {WIDTH, HEIGHT}, new int[] {2560, 1440},
        new int[] {1366, 768}, new int[] {854, 480});

    private GuiPlays() {
    }

    static List<Case> cases() {
        return List.of(
            play("a first open shows every category open and inside the window", GuiPlays::firstOpen),
            play("the click GUI keeps its size whatever the scale of the game", GuiPlays::sameSize),
            play("the panels show the name of every module in full in either font", GuiPlays::everyRow),
            play("a pointer over the longest names hides none of their letters", GuiPlays::hoverLong),
            play("the overlay list shows the name of every piece in full in either font", GuiPlays::everyPieceRow),
            play("a click on a module switches it on and a second click switches it off", GuiPlays::rowClick),
            play("the star of a row puts its module among the favourites", GuiPlays::star),
            play("a click on a tab opens it and a second click shuts it", GuiPlays::tabClick),
            play("a name typed into the Friends tab is a friend until its cross is clicked", GuiPlays::friendsTab),
            play("a click on a match of the search switches it and Escape empties the search",
                GuiPlays::searchClick),
            play("a pull at the edge of a panel widens it and a right click there puts it back",
                GuiPlays::panelResize),
            play("a right click on a module opens its settings under its row and a second one shuts them",
                GuiPlays::inline),
            play("a name too long for its row runs on to a second line and every line of it takes a click",
                GuiPlays::longNames),
            play("a changed switch goes back on a middle click and through the reset row", GuiPlays::resets),
            play("the chip of a key with a long name stays inside its row", GuiPlays::longBind),
            play("a press puts the help beside the pointer away until the pointer moves on", GuiPlays::helpGivesWay),
            play("the help of a piece of the overlay gives way to its settings", GuiPlays::helpGivesWayToPiece),
            play("no help shows whilst a slider is held", GuiPlays::helpWaits),
            play("the settings of every module show every word in full", GuiPlays::everyBlock),
            play("the settings of every piece of the overlay show every word in full", GuiPlays::everyPiece),
            play("a choice lists what it offers and takes the one that is clicked", GuiPlays::choice),
            play("a colour opens its bars and takes a typed code", GuiPlays::colour),
            play("the window style shows the settings of a module under its row", GuiPlays::windowStyle),
            play("the window style lists a category from its sidebar and switches a module by its row",
                GuiPlays::windowRows),
            play("the list picker moves an entry from one list to the other", GuiPlays::picker),
            play("a search opens the settings of a match under its row", GuiPlays::searchSettings),
            play("a slider goes where it is pressed and takes a typed number", GuiPlays::slider),
            play("a drag of the bar beside a panel scrolls its rows", GuiPlays::scrollBar),
            play("the wheel leaves the rows be whilst a slider is held", GuiPlays::wheelWaits),
            play("the wheel scrolls a GUI that opened with the left button down", GuiPlays::wheelAfterHeldOpen),
            play("a panel follows a drag of its band and a right click shuts it", GuiPlays::panelDrag),
            play("the settings of a piece of the overlay leave its name out of every row", GuiPlays::pieceRows),
            play("the overlay list grows by the options of an opened piece and gives the room back",
                GuiPlays::listGrows),
            play("a click on a piece of the overlay switches it on and a drag moves it", GuiPlays::pieceClick));
    }

    // The window and the scale go back however a case ends.
    private static Case play(String name, Consumer<Rig> body) {
        return Case.of(name, rig -> {
            int scale = rig.ask(mc -> mc.options.guiScale().get());
            try {
                body.accept(rig);
            } finally {
                rig.act(mc -> mc.gui.setScreen(null));
                rig.frames().drawAt(WIDTH, HEIGHT);
                rig.frames().guiScale(scale);
            }
        });
    }

    private static void firstOpen(Rig rig) {
        for (int[] window : WINDOWS) {
            String size = window[0] + " by " + window[1];
            fresh(rig, window[0], window[1]);
            open(rig, ClickGuiScreen::new);
            Frames.Frame frame = look(rig, "first open at " + size);
            List<int[]> boxes = rig.ask(mc -> panels(mc.gui.screen()).stream().map(Panel::bounds).toList());
            List<String> shut = rig.ask(mc -> panels(mc.gui.screen()).stream().filter(Panel::isCollapsed)
                .map(Panel::getTitle).toList());
            rig.expect(boxes.size() == Category.values().length, boxes.size() + " panels stood at " + size);
            rig.expect(shut.isEmpty(), "These panels were shut at " + size + " " + shut);
            for (int i = 0; i < boxes.size(); i++) {
                int[] box = boxes.get(i);
                rig.expect(box[0] >= 0 && box[1] >= 0 && box[2] <= frame.screenWidth()
                    && box[3] <= frame.screenHeight(), "A panel left the window at " + size);
                for (int j = 0; j < i; j++) {
                    rig.expect(apart(box, boxes.get(j)), "Two panels lie over each other at " + size);
                }
            }
            for (Category category : Category.values()) {
                rig.expect(frame.texts().contains(category.getDisplayName()), "No panel is headed "
                    + category.getDisplayName() + " at " + size);
            }
            sound(rig, frame, "the first open at " + size);
        }
    }

    private static void rowClick(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String name = "AutoEat";
        Drawn row = find(look(rig, "panels"), name);
        click(rig, row, LEFT);
        rig.expect(rig.client().isOn(name), "A click on " + name + " left it off");
        click(rig, row, LEFT);
        rig.expect(!rig.client().isOn(name), "A second click on " + name + " left it on");
    }

    // The first star brings the panel of favourites and every panel moves up for it.
    private static void star(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        Module module = rig.client().module("AutoEat");
        String name = module.getName();
        try {
            clickStar(rig, find(look(rig, "panels"), name));
            rig.expect(rig.ask(mc -> Favourites.has(module)), "A click on the star of " + name + " starred nothing");
            Frames.Frame starred = look(rig, "starred");
            rig.expect(starred.texts().contains(FAVOURITES), "No panel of favourites came with the first star");
            rig.expect(count(starred, name) == 2, name + " stands in " + count(starred, name)
                + " panels and not in its own and the favourites");
            clickStar(rig, find(starred, name));
            rig.expect(!rig.ask(mc -> Favourites.has(module)), "A second click on the star left " + name
                + " starred");
            rig.expect(!look(rig, "star taken away").texts().contains(FAVOURITES),
                "The panel of favourites stayed with nothing in it");
        } finally {
            rig.act(mc -> {
                if (Favourites.has(module)) {
                    Favourites.toggle(module);
                }
            });
        }
    }

    // The star stands before the arrow at the end of a row.
    private static void clickStar(Rig rig, Drawn row) {
        int left = row.shown().left();
        int top = row.shown().top();
        int right = rig.ask(mc -> panels(mc.gui.screen()).stream().map(Panel::bounds)
            .filter(box -> box[0] <= left && left < box[2] && box[1] <= top && top < box[3])
            .findFirst().orElseThrow()[2]);
        rig.controls().pointer(right - STAR_INSET, middle(row));
        rig.ticks(1);
        rig.controls().click(LEFT);
        rig.ticks(SETTLE_TICKS);
    }

    private static void tabClick(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String panel = Category.COMBAT.getDisplayName();
        Drawn tab = find(look(rig, "panels"), TabStrip.Tab.FRIENDS.getLabel());
        click(rig, tab, LEFT);
        rig.expect(!look(rig, "tab open").texts().contains(panel), "A click on a tab left the panels up");
        click(rig, tab, LEFT);
        rig.expect(look(rig, "tab shut").texts().contains(panel), "A second click on the tab brought no panels back");
    }

    private static void friendsTab(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String name = "Herobrine";
        FriendManager friends = OfflineClient.INSTANCE.getFriendManager();
        try {
            click(rig, find(look(rig, "panels"), TabStrip.Tab.FRIENDS.getLabel()), LEFT);
            click(rig, find(look(rig, "friends"), "type a name to add a friend"), LEFT);
            rig.controls().type(name);
            rig.controls().press(InputConstants.KEY_RETURN);
            rig.ticks(SETTLE_TICKS);
            rig.expect(rig.ask(mc -> friends.isFriend(name)), "A name typed into the Friends tab is no friend");
            Frames.Frame listed = look(rig, "friend listed");
            Drawn row = find(listed, name);
            // The cross at the end of the row is the last one the tab draws.
            Drawn cross = last(listed, CROSS);
            rig.expect(cross.shown().top() < row.shown().bottom() && cross.shown().bottom() > row.shown().top(),
                "The row of " + name + " ends in no cross");
            click(rig, cross, LEFT);
            rig.expect(!rig.ask(mc -> friends.isFriend(name)), "A click on the cross left " + name + " a friend");
        } finally {
            rig.act(mc -> friends.remove(name));
        }
    }

    private static void searchClick(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String hint = "click here to search";
        click(rig, find(look(rig, "panels"), hint), LEFT);
        String match = "LevitationControl";
        rig.controls().type(match);
        Drawn row = last(look(rig, "matches"), match);
        click(rig, row, LEFT);
        rig.expect(rig.client().isOn(match), "A click on a match left " + match + " off");
        click(rig, row, LEFT);
        rig.expect(!rig.client().isOn(match), "A second click on the match left " + match + " on");
        rig.controls().press(InputConstants.KEY_ESCAPE);
        rig.expect(look(rig, "search emptied").texts().contains(hint), "Escape left the search full");
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ClickGuiScreen), "Escape shut the GUI with the search");
    }

    // The edge follows the pointer. A right click on it gives the panel the width it began with.
    private static void panelResize(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String title = Category.HUNTING.getDisplayName();
        int[] before = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        double row = (before[1] + before[3]) / 2.0;
        rig.controls().pointer(before[2], row);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(before[2] + PULL, row);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        rig.ticks(SETTLE_TICKS);
        int[] wide = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.expect(wide[0] == before[0] && wide[2] - 1 == before[2] + PULL, "A pull of " + PULL
            + " took the panel from " + before[0] + " to " + before[2] + " and left it from " + wide[0] + " to "
            + wide[2]);
        sound(rig, look(rig, "panel widened"), "the click GUI with a panel widened");
        rig.controls().pointer(wide[2], row);
        rig.ticks(1);
        rig.controls().click(RIGHT);
        rig.ticks(SETTLE_TICKS);
        int[] back = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.expect(back[2] - back[0] == before[2] - before[0], "A right click on the edge left the panel "
            + (back[2] - back[0]) + " wide and not " + (before[2] - before[0]));
    }

    // The reset row asks for a second click. Ctrl Z brings back what it took.
    private static void resets(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String module = "LevitationControl";
        String row = "Hover";
        click(rig, find(look(rig, "panels"), module), RIGHT);
        String start = rig.client().valueOf(module, row);
        click(rig, last(look(rig, "settings"), row), LEFT);
        String flipped = rig.client().valueOf(module, row);
        rig.expect(!flipped.equals(start), "A click on a switch left it " + start);
        click(rig, last(look(rig, "switch flipped"), row), MIDDLE);
        rig.expect(rig.client().valueOf(module, row).equals(start), "A middle click left the switch " + flipped);

        click(rig, last(look(rig, "switch back"), row), LEFT);
        // A narrow panel leaves the second word out.
        Frames.Frame changed = look(rig, "switch flipped again");
        click(rig, find(changed, changed.texts().contains("Reset settings") ? "Reset settings" : "Reset"), LEFT);
        rig.expect(rig.client().valueOf(module, row).equals(flipped), "One click on the reset row was enough");
        click(rig, find(look(rig, "reset asked for"), "Click again"), LEFT);
        rig.expect(rig.client().valueOf(module, row).equals(start), "The reset row left the switch " + flipped);
        rig.controls().press(InputConstants.KEY_Z, 'z', InputConstants.MOD_CONTROL);
        rig.ticks(SETTLE_TICKS);
        rig.expect(rig.client().valueOf(module, row).equals(flipped), "Ctrl Z did not bring back what the reset"
            + " took");
    }

    // A key held with every modifier has a name longer than a panel is wide.
    private static void longBind(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        String module = "TriggerBot";
        String title = Category.COMBAT.getDisplayName();
        rig.client().command("bind " + Setting.idFor(module) + " ctrl+alt+shift+k");
        try {
            String key = rig.ask(mc -> rig.client().module(module).getKeybind().getValueString());
            open(rig, ClickGuiScreen::new);
            click(rig, find(look(rig, "panels"), module), RIGHT);
            Drawn name = bring(rig, screen -> panel(screen, title), "Bind").getFirst();
            // The chip breaks the name after a plus.
            List<List<Drawn>> chips = everyLinesOf(look(rig, "a long bind"), key, "");
            rig.expect(!chips.isEmpty(), "No chip shows every part of the key " + key);
            for (Drawn line : chips.getLast()) {
                rig.expect(line.box().left() >= name.box().left(), "The chip of " + key + " writes " + line.text()
                    + " from " + line.box().left() + " and its row begins at " + name.box().left());
            }
        } finally {
            rig.client().command("bind " + Setting.idFor(module) + " none");
        }
    }

    private static boolean apart(int[] one, int[] other) {
        return one[2] <= other[0] || other[2] <= one[0] || one[3] <= other[1] || other[3] <= one[1];
    }

    private static void sameSize(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        int wanted = (int) pixels(rig);
        int largest = rig.ask(mc -> mc.getWindow().calculateScale(0, false));
        Set<Float> sizes = new HashSet<>();
        for (int scale = 1; scale <= largest; scale++) {
            rig.frames().guiScale(scale);
            sizes.add(pixels(rig));
        }
        rig.note("The GUI drew at " + sizes + " screen pixels to one of its own at every scale up to " + largest);
        rig.expect(sizes.equals(Set.of((float) wanted)), "The size of the GUI went with the scale of the game "
            + sizes);
        rig.client().set(GUI, "Auto size", "off");
        rig.client().set(GUI, "Size", "3");
        rig.expect(pixels(rig) == 3, "A size of 3 drew at " + pixels(rig));
        rig.client().set(GUI, "Size", "40");
        rig.expect(pixels(rig) == largest, "A size too large for the window drew at " + pixels(rig) + " and not at "
            + largest);
    }

    // The panels stand as a first open leaves them and the long ones scroll. In the font the GUI
    // starts with a star and the mark of a change stand beside every name. A name has the least
    // room then.
    private static void everyRow(Rig rig) {
        List<Module> modules = rig.client().modules();
        List<String> names = modules.stream().map(Module::getName).toList();
        rig.client().set(GUI, SMOOTH_FONT, "off");
        List<String> faults = new ArrayList<>(cutRows(rig, names, "in the game's own font"));
        rig.client().set(GUI, SMOOTH_FONT, "on");
        rig.act(mc -> modules.forEach(module -> {
            Favourites.toggle(module);
            if (module.getSetting(LISTED) instanceof BoolSetting listed) {
                listed.toggle();
            }
        }));
        try {
            faults.addAll(cutRows(rig, names, "beside a star and the mark of a change"));
        } finally {
            rig.act(mc -> modules.forEach(Favourites::toggle));
        }
        rig.expect(faults.isEmpty(), faults.size() + " faults. " + told(faults));
    }

    private static List<String> cutRows(Rig rig, List<String> names, String state) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        Set<String> seen = new HashSet<>();
        for (Category category : Category.values()) {
            wheelDown(rig, screen -> panel(screen, category.getDisplayName()), seen);
        }
        rig.act(mc -> mc.gui.setScreen(null));
        return unread(names, seen, state);
    }

    // Every name that no frame showed whole and every word a frame showed cut short.
    private static List<String> unread(List<String> names, Set<String> seen, String state) {
        List<String> faults = new ArrayList<>();
        names.stream().filter(name -> !seen.contains(name)).forEach(name -> faults.add("No row shows " + name
            + " " + state));
        seen.stream().filter(text -> text.endsWith(CUT_MARK)).forEach(text -> faults.add(text + " " + state));
        return faults;
    }

    // Wheels a list from its first row down to its last and writes down every word on the way.
    private static void wheelDown(Rig rig, Function<Screen, PanelFrame> list, Set<String> seen) {
        int[] box = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        int offset = -1;
        for (int wheel = 0; wheel <= MOST_WHEELS; wheel++) {
            // A pointer over a row would lay the tip of that row over its neighbours.
            rig.controls().parkPointer();
            rig.ticks(1);
            seen.addAll(rig.frames().glance().texts());
            int now = rig.ask(mc -> list.apply(mc.gui.screen()).getScrollOffset());
            if (now == offset) {
                return;
            }
            offset = now;
            rig.controls().pointer(box[0] + BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
            rig.controls().scroll(ROW_NOTCHES);
        }
    }

    // The star a pointer brings stands behind the name. In the font the GUI starts with it has to
    // leave every letter of the longest names alone.
    private static void hoverLong(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        // The smooth font is only there once a frame of the GUI has been drawn.
        look(rig, "panels");
        List<Module> longest = rig.ask(mc -> {
            Font font = ClientFonts.gui();
            return rig.client().modules().stream()
                .sorted(Comparator.comparingInt((Module module) -> font.width(module.getName())).reversed())
                .limit(LONGEST).toList();
        });
        for (Module module : longest) {
            String name = module.getName();
            String title = module.getCategory().getDisplayName();
            Drawn row = bring(rig, screen -> panel(screen, title), name).getFirst();
            rig.controls().pointer(row.shown().left() + 2, middle(row));
            rig.ticks(SETTLE_TICKS);
            Drawn hovered = find(rig.frames().glance(), name);
            rig.expect(hovered.shown().right() == hovered.box().right(), "A pointer over " + name + " hides "
                + (hovered.box().right() - hovered.shown().right()) + " pixels of the name");
        }
    }

    // Wheels a list down until it shows a name whole. A name that runs on comes back line by line.
    // The overlay behind a list can hold the same words and the list is drawn after it.
    private static List<Drawn> bring(Rig rig, Function<Screen, PanelFrame> list, String name) {
        int[] box = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        for (int wheel = 0; wheel <= MOST_WHEELS; wheel++) {
            rig.controls().parkPointer();
            rig.ticks(1);
            List<List<Drawn>> written = everyLinesOf(rig.frames().glance(), name, SPACE);
            if (!written.isEmpty() && written.getLast().stream().allMatch(line -> line.shown().equals(line.box()))) {
                return written.getLast();
            }
            rig.controls().pointer(box[0] + BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
            rig.controls().scroll(ROW_NOTCHES);
        }
        throw new RigFailure("No row of the list shows " + name);
    }

    // The texts a frame draws one after the other that read as these words once they are joined.
    // Empty where the frame does not write them.
    private static List<Drawn> linesOf(Frames.Frame frame, String words) {
        List<List<Drawn>> written = everyLinesOf(frame, words, SPACE);
        return written.isEmpty() ? List.of() : written.getFirst();
    }

    // Every run of texts drawn one after the other that reads as these words with the glue between
    // them.
    private static List<List<Drawn>> everyLinesOf(Frames.Frame frame, String words, String glue) {
        List<Drawn> texts = frame.drawn().stream().filter(each -> each.isText() && !each.shown().isEmpty()).toList();
        List<List<Drawn>> written = new ArrayList<>();
        for (int from = 0; from < texts.size(); from++) {
            StringBuilder joined = new StringBuilder(texts.get(from).text());
            int next = from + 1;
            while (next < texts.size() && joined.length() < words.length()) {
                joined.append(glue).append(texts.get(next++).text());
            }
            if (joined.toString().equals(words)) {
                written.add(texts.subList(from, next));
            }
        }
        return written;
    }

    private static void everyPieceRow(Rig rig) {
        List<String> names = rig.ask(mc -> Modules.get(HudModule.class).getManager().all().stream()
            .map(HudElement::getName).toList());
        List<String> faults = new ArrayList<>();
        for (String smooth : FONTS) {
            rig.client().set(GUI, SMOOTH_FONT, smooth);
            fresh(rig, WIDTH, HEIGHT);
            open(rig, HudEditorScreen::open);
            Set<String> seen = new HashSet<>();
            wheelDown(rig, screen -> field(screen, HudEditorScreen.class, PIECES), seen);
            rig.act(mc -> mc.gui.setScreen(null));
            faults.addAll(unread(names, seen, "with the smooth font " + smooth));
        }
        rig.expect(faults.isEmpty(), faults.size() + " faults. " + told(faults));
    }

    // Screen pixels to one pixel of the GUI.
    private static float pixels(Rig rig) {
        return rig.ask(mc -> LatchedScale.guiScale() * mc.getWindow().getGuiScale());
    }

    // The settings of a module are part of its panel. They open under its row and stay clear of
    // the scroll bar. Several can lie open at once and what lay open comes back with the GUI.
    private static void inline(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String title = Category.COMBAT.getDisplayName();
        String first = "TriggerBot";
        String second = "KillAura";
        String top = "Range";
        Frames.Frame shut = look(rig, "panels");
        rig.expect(!shut.texts().contains(top), "Settings show before any module was opened");
        Drawn row = find(shut, first);
        click(rig, row, RIGHT);
        Frames.Frame opened = look(rig, "settings of the first");
        int[] box = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        Drawn setting = find(opened, top);
        rig.expect(setting.box().left() > box[0] && setting.box().right() < box[2]
            && setting.box().top() >= row.box().bottom(), "The settings of " + first
            + " do not lie under its row in its panel. " + top + " stands at " + setting.box());
        List<String> wide = opened.drawn().stream().filter(Drawn::isText)
            .filter(text -> !text.shown().isEmpty() && text.box().left() >= box[0] && text.box().left() < box[2]
                && text.box().top() >= box[1] && text.box().top() < box[3]
                && text.box().right() > box[2] - 1 - GuiTheme.SCROLL_GUTTER)
            .map(Drawn::text).toList();
        rig.expect(wide.isEmpty(), "These words of the panel run under its scroll bar " + wide);
        sound(rig, opened, "a panel with the settings of a module open");

        // The arrow at the end of a row.
        rig.controls().pointer(box[2] - 12, middle(find(opened, second)));
        rig.ticks(1);
        rig.controls().click(LEFT);
        rig.ticks(SETTLE_TICKS);
        look(rig, "settings of both");
        rig.expect(Set.copyOf(openIn(rig, title)).equals(Set.of(first, second)), "The arrow of " + second
            + " left open " + openIn(rig, title));

        click(rig, find(look(rig, "both open"), second), RIGHT);
        rig.expect(openIn(rig, title).equals(List.of(first)), "A second right click on " + second + " left open "
            + openIn(rig, title));

        rig.controls().press(InputConstants.KEY_ESCAPE);
        rig.ticks(SETTLE_TICKS);
        rig.expect(rig.ask(mc -> mc.gui.screen() == null), "Escape left the GUI open");
        open(rig, ClickGuiScreen::new);
        rig.expect(openIn(rig, title).equals(List.of(first)), "The GUI came back with " + openIn(rig, title)
            + " open and not with " + first);
        rig.expect(look(rig, "settings come back").texts().contains(top), "No settings show after the GUI came back");
    }

    private static List<String> openIn(Rig rig, String title) {
        return rig.ask(mc -> panel(mc.gui.screen(), title).openModules());
    }

    // A panel is too narrow for many a name. Every word of it still shows and a click on any of
    // its lines is a click on the setting.
    private static void longNames(Rig rig) {
        String module = "TriggerBot";
        String row = "Attack whilst blocking";
        String title = Category.COMBAT.getDisplayName();
        for (String smooth : FONTS) {
            rig.client().set(GUI, SMOOTH_FONT, smooth);
            fresh(rig, WIDTH, HEIGHT);
            open(rig, ClickGuiScreen::new);
            click(rig, find(look(rig, "panels"), module), RIGHT);
            List<Drawn> lines = bring(rig, screen -> panel(screen, title), row);
            look(rig, "a long name with the smooth font " + smooth);
            rig.expect(lines.size() > 1, row + " stands on one line with the smooth font " + smooth
                + ". This case needs a longer name");
            String before = rig.client().valueOf(module, row);
            click(rig, lines.getFirst(), LEFT);
            String flipped = rig.client().valueOf(module, row);
            rig.expect(!flipped.equals(before), "A click on the first line of " + row + " left it " + before
                + " with the smooth font " + smooth);
            click(rig, lines.getLast(), LEFT);
            rig.expect(rig.client().valueOf(module, row).equals(before), "A click on the last line of " + row
                + " left it " + flipped + " with the smooth font " + smooth);
            rig.act(mc -> mc.gui.setScreen(null));
        }
    }

    private static long count(Frames.Frame frame, String words) {
        return frame.drawn().stream().filter(each -> each.isText() && each.text().equals(words)).count();
    }

    // A click that opens something leaves the pointer where it was. The help of the row under it
    // would lie over what has just opened.
    private static void helpGivesWay(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        Module first = rig.client().module("TriggerBot");
        Module above = rig.client().module("KillAura");
        aim(rig, find(look(rig, "panels"), first.getName()));
        rig.expect(written(look(rig, "help of a row"), first.getDescription()) == 1,
            "A row under the pointer shows no help");
        rig.controls().click(RIGHT);
        Frames.Frame opened = look(rig, "settings with no help over them");
        rig.expect(opened.texts().contains("Range"), "A right click on a row opened no settings");
        rig.expect(written(opened, first.getDescription()) == 0,
            "The help of a row lies over the settings it has just opened");
        aim(rig, find(opened, above.getName()));
        rig.expect(written(look(rig, "help of the next row"), above.getDescription()) == 1,
            "The help stayed away once the pointer had moved on");
        opensClear(rig, opened, first, "Priority");

        Module gui = rig.client().module(GUI);
        click(rig, find(look(rig, "settings of a choice"), GUI), RIGHT);
        opensClear(rig, look(rig, "settings of a colour"), gui, "Accent");
    }

    // The editor of the overlay draws its own help and has to keep the same rule.
    private static void helpGivesWayToPiece(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, HudEditorScreen::open);
        HudElement piece = rig.ask(mc -> Modules.get(HudModule.class).getManager().all().getFirst());
        aim(rig, find(look(rig, "pieces"), piece.getName()));
        rig.expect(written(look(rig, "help of a piece"), piece.getDescription()) == 1,
            "A piece under the pointer shows no help");
        rig.controls().click(RIGHT);
        rig.expect(written(look(rig, "options of a piece with no help over them"), piece.getDescription()) == 0,
            "The help of a piece lies over the options it has just opened");
    }

    // Rests on a row of the open settings and clicks it. The help shows before the click and not
    // after.
    private static void opensClear(Rig rig, Frames.Frame settings, Module module, String row) {
        String help = rig.ask(mc -> module.getSetting(row).getDescription());
        aim(rig, find(settings, row));
        rig.expect(written(look(rig, "help of " + row), help) == 1, "The row " + row
            + " under the pointer shows no help");
        rig.controls().click(LEFT);
        rig.expect(written(look(rig, row + " open"), help) == 0, "The help of " + row
            + " lies over what the click has just opened");
    }

    // A slider follows the pointer whilst the button is down. Its help would hide the row below.
    private static void helpWaits(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        Module module = rig.client().module("KillAura");
        click(rig, find(look(rig, "panels"), module.getName()), RIGHT);
        String help = module.getSetting("Range").getDescription();
        Drawn name = find(look(rig, "settings"), "Range");
        rig.controls().pointer(name.shown().left() + 1, name.shown().bottom() + TRACK_BELOW);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        try {
            rig.expect(written(look(rig, "slider held"), help) == 0, "The help of a slider shows whilst it is held");
        } finally {
            rig.controls().releaseMouse(LEFT);
        }
    }

    // How often a frame writes these words out in full over one line or more. The help beside the
    // pointer does that with what a row is for.
    private static int written(Frames.Frame frame, String words) {
        return everyLinesOf(frame, words, SPACE).size();
    }

    // Every module of a panel lies open at once and the panel is wheeled from its first row to
    // its last. A window twice as tall shows more of it in a frame. The second reading has every
    // choice at its longest word.
    private static void everyBlock(Rig rig) {
        rig.client().set(GUI, "Auto size", "off");
        List<Module> modules = rig.client().modules();
        Set<String> faults = new LinkedHashSet<>();
        int frames = readPanels(rig, modules, "", faults);
        // The style of the ClickGUI stays. It would put another screen in place of this one.
        Map<EnumSetting<?>, Integer> chosen = lengthen(rig, modules.stream()
            .filter(module -> !module.getName().equals(GUI)).flatMap(module -> module.allSettings().stream()).toList());
        try {
            frames += readPanels(rig, modules, LONGEST_CHOICES, faults);
        } finally {
            rig.act(mc -> chosen.forEach(EnumSetting::choose));
        }
        rig.note("The settings of " + modules.size() + " modules were read in either font in " + frames + " frames");
        faults.forEach(rig::note);
        rig.expect(faults.isEmpty(), faults.size() + " faults. " + told(List.copyOf(faults)));
    }

    private static int readPanels(Rig rig, List<Module> modules, String state, Set<String> faults) {
        int frames = 0;
        for (String smooth : FONTS) {
            rig.client().set(GUI, SMOOTH_FONT, smooth);
            fresh(rig, WIDTH, HEIGHT * 2);
            open(rig, ClickGuiScreen::new);
            for (Category category : Category.values()) {
                String title = category.getDisplayName();
                List<String> names = modules.stream().filter(module -> module.getCategory() == category)
                    .map(Module::getName).toList();
                rig.act(mc -> panel(mc.gui.screen(), title).open(names));
                frames += readList(rig, screen -> panel(screen, title),
                    title + " with the smooth font " + smooth + state, faults);
                rig.act(mc -> panel(mc.gui.screen(), title).setCollapsed(true));
            }
            rig.act(mc -> mc.gui.setScreen(null));
        }
        return frames;
    }

    private static void everyPiece(Rig rig) {
        rig.client().set(GUI, "Auto size", "off");
        List<HudElement> pieces = rig.ask(mc -> Modules.get(HudModule.class).getManager().all());
        Set<String> faults = new LinkedHashSet<>();
        int frames = readPieces(rig, pieces, "", faults);
        Map<EnumSetting<?>, Integer> chosen = lengthen(rig,
            pieces.stream().flatMap(piece -> piece.getOptions().stream()).toList());
        try {
            frames += readPieces(rig, pieces, LONGEST_CHOICES, faults);
        } finally {
            rig.act(mc -> chosen.forEach(EnumSetting::choose));
        }
        rig.note("The options of " + pieces.size() + " pieces were read in either font in " + frames + " frames");
        faults.forEach(rig::note);
        rig.expect(faults.isEmpty(), faults.size() + " faults. " + told(List.copyOf(faults)));
    }

    private static int readPieces(Rig rig, List<HudElement> pieces, String state, Set<String> faults) {
        List<String> names = pieces.stream().map(HudElement::getName).toList();
        int frames = 0;
        for (String smooth : FONTS) {
            rig.client().set(GUI, SMOOTH_FONT, smooth);
            fresh(rig, WIDTH, HEIGHT * 2);
            open(rig, HudEditorScreen::open);
            rig.act(mc -> {
                PanelFrame list = field(mc.gui.screen(), HudEditorScreen.class, PIECES);
                Set<String> open = field(list, list.getClass(), OPEN_PIECES);
                open.addAll(names);
                JsonObject tall = new JsonObject();
                tall.addProperty("height", TALL);
                list.readFrame(tall);
            });
            frames += readList(rig, screen -> field(screen, HudEditorScreen.class, PIECES),
                "The overlay with the smooth font " + smooth + state, faults);
            rig.act(mc -> mc.gui.setScreen(null));
        }
        return frames;
    }

    // Sets every choice among these settings to its longest word. What each stood at comes back
    // for the caller to put back.
    private static Map<EnumSetting<?>, Integer> lengthen(Rig rig, List<Setting<?>> settings) {
        return rig.ask(mc -> {
            Map<EnumSetting<?>, Integer> before = new IdentityHashMap<>();
            for (Setting<?> setting : settings) {
                if (setting instanceof EnumSetting<?> choice) {
                    int longest = 0;
                    for (int i = 0; i < choice.count(); i++) {
                        if (choice.isChosen(i)) {
                            before.put(choice, i);
                        }
                        if (choice.labelOf(i).length() > choice.labelOf(longest).length()) {
                            longest = i;
                        }
                    }
                    choice.choose(longest);
                }
            }
            return before;
        });
    }

    // Wheels a list whose rows lie open from its top to its end. Every cut word and every text
    // that breaks a rule of the frame is written down once.
    private static int readList(Rig rig, Function<Screen, PanelFrame> list, String owner, Set<String> faults) {
        rig.ticks(SETTLE_TICKS);
        int[] box = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        int notches = Math.max(1, (box[3] - box[1] - GuiTheme.HEADER_HEIGHT - SWEEP_LAP) / NOTCH_REACH);
        int offset = -1;
        int frames = 0;
        for (int wheel = 0; wheel <= MOST_SWEEP_WHEELS; wheel++) {
            rig.controls().parkPointer();
            rig.ticks(1);
            Frames.Frame frame = rig.frames().glance();
            frames++;
            frame.texts().stream().filter(text -> text.endsWith(CUT_MARK))
                .forEach(text -> faults.add(owner + " cuts " + text));
            frame.problems().forEach(problem -> faults.add(owner + " " + problem));
            int now = rig.ask(mc -> list.apply(mc.gui.screen()).getScrollOffset());
            if (now == offset) {
                return frames;
            }
            offset = now;
            rig.controls().pointer(box[0] + BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
            rig.controls().scroll(-notches);
        }
        throw new RigFailure(owner + " did not come to its end in " + MOST_SWEEP_WHEELS + " turns of the wheel");
    }

    private static String told(List<String> faults) {
        return String.join(" | ", faults.subList(0, Math.min(MOST_TOLD, faults.size())));
    }

    private static void choice(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String module = "TriggerBot";
        String row = "Priority";
        EnumSetting<?> priority = (EnumSetting<?>) rig.client().module(module).getSetting(row);
        List<String> options = rig.ask(mc -> IntStream.range(0, priority.count()).mapToObj(priority::labelOf).toList());
        click(rig, find(look(rig, "panels"), module), RIGHT);
        click(rig, find(look(rig, "settings"), row), LEFT);
        Frames.Frame listed = look(rig, "choices");
        // A choice too long for the panel runs on to a second line.
        for (String option : options) {
            rig.expect(!linesOf(listed, option).isEmpty(), "The open choice does not list " + option);
        }
        // Neither the first of the choices nor the last. It only shows whilst the list is open.
        String between = options.get(1);
        // The value of the row may read the same. The list is drawn after it.
        click(rig, everyLinesOf(listed, options.getLast(), SPACE).getLast().getFirst(), LEFT);
        rig.expect(rig.client().valueOf(module, row).equals(options.getLast()), "A click on " + options.getLast()
            + " left " + rig.client().valueOf(module, row));
        Frames.Frame taken = look(rig, "choice taken");
        rig.expect(linesOf(taken, between).isEmpty(), "The list stayed open after a choice was taken");
        click(rig, find(taken, row), RIGHT);
        rig.expect(rig.client().valueOf(module, row).equals(options.getFirst()), "A right click stepped to "
            + rig.client().valueOf(module, row));
        rig.expect(linesOf(look(rig, "choice stepped"), between).isEmpty(), "A right click opened the list");
    }

    private static void colour(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), GUI), RIGHT);
        Frames.Frame settings = look(rig, "settings");
        rig.expect(!settings.texts().contains("Hex"), "A colour showed its code before it was opened");
        click(rig, find(settings, "Accent"), LEFT);
        Frames.Frame opened = look(rig, "colour open");
        rig.expect(opened.texts().contains("Hex"), "A click on a colour did not open it");
        click(rig, find(opened, accent(rig)), LEFT);
        rig.controls().type("#FF8000");
        rig.controls().press(InputConstants.KEY_RETURN);
        rig.ticks(SETTLE_TICKS);
        String typed = accent(rig);
        rig.expect(typed.equalsIgnoreCase("#FF8000"), "The typed code left the colour at " + typed);
        click(rig, find(look(rig, "colour typed"), "RGB"), LEFT);
        rig.expect(rig.ask(mc -> Modules.get(ClickGuiModule.class).getAccent().isRainbow()),
            "The RGB switch left the colour still");
        rig.expect(!look(rig, "colour rainbow").texts().contains(typed),
            "A colour that goes round the wheel still shows one code");
    }

    private static String accent(Rig rig) {
        return rig.ask(mc -> Modules.get(ClickGuiModule.class).getAccent().hex());
    }

    private static void windowStyle(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        rig.client().set(GUI, "Style", "window");
        open(rig, WindowGuiScreen::new);
        Frames.Frame plain = look(rig, "window");
        sound(rig, plain, "the window");
        click(rig, find(plain, "KillAura"), RIGHT);
        Frames.Frame opened = look(rig, "window with settings");
        rig.expect(opened.texts().contains("Ignore team mates"), "A right click on a row showed no settings");
        sound(rig, opened, "the window with settings open");
        click(rig, find(opened, "Rotate"), LEFT);
        rig.expect(look(rig, "window choices").texts().contains("On hit"), "A choice did not open in the window");
    }

    private static void windowRows(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        rig.client().set(GUI, "Style", "window");
        open(rig, WindowGuiScreen::new);
        String name = "AutoEat";
        Frames.Frame first = look(rig, "window");
        rig.expect(!first.texts().contains(name), name + " is listed before its category is chosen");
        click(rig, find(first, Category.PLAYER.getDisplayName()), LEFT);
        Drawn row = find(look(rig, "window on another category"), name);
        click(rig, row, LEFT);
        rig.expect(rig.client().isOn(name), "A click on a row of the window left " + name + " off");
        click(rig, row, LEFT);
        rig.expect(!rig.client().isOn(name), "A second click on the row left " + name + " on");
    }

    // The search narrows both lists to the one entry wherever it stands in them.
    private static void picker(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "XRay"), RIGHT);
        click(rig, find(look(rig, "settings"), "Blocks"), LEFT);
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ListPickerScreen), "A click on a list opened no picker");
        sound(rig, look(rig, "picker"), "the picker");
        String entry = "Acacia Button";
        int before = chosen(rig);
        rig.controls().type(entry);
        // The search box holds the same words. The row of the list is drawn after it.
        Drawn offered = last(look(rig, "picker searched"), entry);
        click(rig, offered, LEFT);
        rig.expect(chosen(rig) == before + 1, "A click on " + entry + " left " + chosen(rig) + " chosen");
        Drawn picked = last(look(rig, "picker with one more"), entry);
        rig.expect(picked.box().left() > offered.box().left(), entry + " did not cross to the chosen list");
        click(rig, picked, LEFT);
        rig.expect(chosen(rig) == before, "A click on the chosen " + entry + " left " + chosen(rig) + " chosen");
        // A button that changed the list offers to take that back.
        click(rig, find(look(rig, "picker as before"), "add shown"), LEFT);
        rig.expect(chosen(rig) == before + 1, "Add shown left " + chosen(rig) + " chosen");
        click(rig, find(look(rig, "picker with the shown added"), "undo"), LEFT);
        rig.expect(chosen(rig) == before, "Undo left " + chosen(rig) + " chosen");
        click(rig, find(look(rig, "picker undone"), "done"), LEFT);
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ClickGuiScreen), "Done did not go back to the GUI");
    }

    private static int chosen(Rig rig) {
        Module xray = rig.client().module("XRay");
        return rig.ask(mc -> ((PickList<?>) xray.getSetting("Blocks")).size());
    }

    private static void searchSettings(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "click here to search"), LEFT);
        String match = "LevitationControl";
        String row = "Hover";
        rig.controls().type(match);
        Frames.Frame found = look(rig, "matches");
        rig.expect(!found.texts().contains(row), "The settings of a match show before it was opened");
        Drawn name = last(found, match);
        click(rig, name, RIGHT);
        Frames.Frame opened = look(rig, "settings of the match");
        rig.expect(opened.texts().contains(row) && last(opened, row).box().top() >= name.box().bottom(),
            "A right click on a match showed no settings under it");
        sound(rig, opened, "the settings of a match");
        String before = rig.client().valueOf(match, row);
        click(rig, last(opened, row), LEFT);
        rig.expect(!rig.client().valueOf(match, row).equals(before), "A click on a setting of the match left it "
            + before);
        click(rig, last(look(rig, "setting of the match flipped"), row), LEFT);
        click(rig, last(look(rig, "setting of the match back"), match), RIGHT);
        rig.expect(!look(rig, "settings of the match shut").texts().contains(row),
            "A second right click left the settings of the match open");
    }

    private static void slider(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "KillAura"), RIGHT);
        NumberSetting range = (NumberSetting) rig.client().module("KillAura").getSetting("Range");
        double before = rig.ask(mc -> range.getValue());
        Drawn name = find(look(rig, "settings"), "Range");
        // The track runs under the name. Its left end is the least the slider gives.
        rig.controls().pointer(name.shown().left() + 1, name.shown().bottom() + TRACK_BELOW);
        rig.ticks(1);
        rig.controls().click(LEFT);
        rig.ticks(SETTLE_TICKS);
        double least = rig.ask(mc -> range.getValue());
        rig.expect(least < before, "A press at the left end of the slider left Range at " + least);
        // A narrow row writes the number without its unit.
        List<String> ways = rig.ask(mc -> List.of(range.getValueString(), range.write(range.getValue())));
        Drawn value = look(rig, "slider pressed").drawn().stream()
            .filter(each -> each.isText() && !each.shown().isEmpty() && ways.contains(each.text())
                && each.box().left() > name.box().right() && each.box().top() < name.box().bottom()
                && each.box().bottom() > name.box().top())
            .findFirst().orElseThrow(() -> new RigFailure("No " + ways + " stands beside Range"));
        click(rig, value, LEFT);
        rig.controls().type(String.valueOf(TYPED));
        rig.controls().press(InputConstants.KEY_RETURN);
        rig.ticks(SETTLE_TICKS);
        double typed = rig.ask(mc -> range.getValue());
        rig.expect(Math.abs(typed - TYPED) < ROUNDING, "The typed number left Range at " + typed);
        sound(rig, look(rig, "number typed"), "the settings after a typed number");
    }

    private static void scrollBar(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String title = Category.COMBAT.getDisplayName();
        int[] box = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.expect(look(rig, "panels").texts().contains("KillAura"), "The first row does not show before the drag");
        rig.controls().pointer(box[2] - BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(box[2] - BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + DRAG);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        int offset = rig.ask(mc -> panel(mc.gui.screen(), title).getScrollOffset());
        rig.expect(offset > 0, "A drag of the bar left the rows where they were");
        rig.expect(!look(rig, "panel scrolled").texts().contains("KillAura"), "The first row still shows");
        // The bar let go of the pointer.
        rig.controls().pointer(box[2] - BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + 2 * DRAG);
        rig.ticks(2);
        int after = rig.ask(mc -> panel(mc.gui.screen(), title).getScrollOffset());
        rig.expect(after == offset, "The bar still followed the pointer after the button was let go");
    }

    // Rows that slid out from under a held slider would leave it holding nothing.
    private static void wheelWaits(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "KillAura"), RIGHT);
        String top = "Range";
        Drawn name = find(look(rig, "settings"), "Walls range");
        rig.controls().pointer(name.shown().left() + 1, name.shown().bottom() + TRACK_BELOW);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        try {
            rig.ticks(1);
            rig.controls().scroll(SCROLL_NOTCHES);
            rig.expect(look(rig, "wheel whilst held").texts().contains(top),
                "The wheel moved the rows from under a held slider");
        } finally {
            rig.controls().releaseMouse(LEFT);
        }
        rig.ticks(1);
        rig.controls().scroll(SCROLL_NOTCHES);
        rig.expect(!look(rig, "wheel once let go").texts().contains(top),
            "The wheel moved no rows once the slider was let go");
    }

    // The game only keeps track of the left button whilst no screen is open. A GUI that opened
    // with the button down must not take it for held ever after.
    private static void wheelAfterHeldOpen(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        float[] view = rig.ask(mc -> new float[] {mc.player.getYRot(), mc.player.getXRot()});
        // A click at the sky breaks nothing.
        rig.controls().look(view[0], SKY);
        rig.controls().holdMouse(LEFT);
        rig.ticks(2);
        open(rig, ClickGuiScreen::new);
        rig.controls().releaseMouse(LEFT);
        rig.controls().look(view[0], view[1]);
        String title = Category.COMBAT.getDisplayName();
        int[] box = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.controls().pointer(box[0] + BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
        rig.ticks(1);
        rig.controls().scroll(ROW_NOTCHES);
        rig.ticks(SETTLE_TICKS);
        int offset = rig.ask(mc -> panel(mc.gui.screen(), title).getScrollOffset());
        rig.expect(offset > 0, "The wheel moves no rows in a GUI that opened with the left button down");
    }

    private static void panelDrag(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String title = Category.MISC.getDisplayName();
        Drawn heading = find(look(rig, "panels"), title);
        int[] before = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.controls().pointer(heading.shown().left() + 2, middle(heading));
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(heading.shown().left() + 2 - DRAG, middle(heading) + DRAG);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        rig.ticks(SETTLE_TICKS);
        int[] after = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        rig.expect(after[0] == before[0] - DRAG && after[1] == before[1] + DRAG, "The panel went from "
            + before[0] + " " + before[1] + " to " + after[0] + " " + after[1]);
        Frames.Frame moved = look(rig, "panel moved");
        sound(rig, moved, "the click GUI with a panel moved");
        click(rig, find(moved, title), RIGHT);
        rig.expect(rig.ask(mc -> panel(mc.gui.screen(), title).isCollapsed()), "A right click on the band left "
            + title + " open");
        rig.expect(!look(rig, "panel shut").texts().contains("TabGUI"), "A shut panel still shows its rows");
    }

    // An option of the overlay carries the name of its piece for commands. Under its piece in the
    // list that name would only take room.
    private static void pieceRows(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, HudEditorScreen::open);
        String piece = "Minimap";
        Function<Screen, PanelFrame> list = screen -> field(screen, HudEditorScreen.class, PIECES);
        click(rig, bring(rig, list, piece).getFirst(), RIGHT);
        look(rig, "options of a piece");
        Set<String> seen = new HashSet<>();
        wheelDown(rig, list, seen);
        for (String row : List.of("X", "Width scale", "Background")) {
            rig.expect(seen.contains(row), "The options of " + piece + " have no row called " + row);
        }
        List<String> named = seen.stream().filter(text -> text.startsWith(piece + " ")).toList();
        rig.expect(named.isEmpty(), "These rows repeat the name of their piece " + named);
        rig.client().set("HUD", piece + " x", "30");
        rig.expect(rig.client().valueOf("HUD", piece + " x").startsWith("30"), "The full name no longer sets the"
            + " option. It is at " + rig.client().valueOf("HUD", piece + " x"));
    }

    // The list is short to leave the overlay in sight. The options of a piece come on top of the
    // height it gives its rows and a pull at its bottom edge still ends under the pointer.
    private static void listGrows(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, HudEditorScreen::open);
        Function<Screen, PanelFrame> list = screen -> field(screen, HudEditorScreen.class, PIECES);
        List<String> names = rig.ask(mc -> Modules.get(HudModule.class).getManager().all().stream()
            .map(HudElement::getName).toList());
        // A piece on show is labelled with its name as well. The list is drawn after it.
        Frames.Frame shut = look(rig, "pieces");
        int[] before = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        int second = last(shut, names.get(1)).box().top();
        click(rig, last(shut, names.getFirst()), RIGHT);
        Frames.Frame opened = look(rig, "options of the first piece");
        int[] grown = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        int options = last(opened, names.get(1)).box().top() - second;
        rig.expect(options > 0, "A right click on " + names.getFirst() + " opened no options");
        rig.expect(grown[3] + PULL < opened.screenHeight(), "The options of " + names.getFirst()
            + " leave no room under the list. This case needs a piece with fewer of them");
        rig.expect(grown[3] - before[3] == options, "The options took " + options + " and the list grew by "
            + (grown[3] - before[3]));

        double middle = (grown[0] + grown[2]) / 2.0;
        rig.controls().pointer(middle, grown[3]);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(middle, grown[3] + PULL);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        rig.ticks(SETTLE_TICKS);
        int[] pulled = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        rig.expect(pulled[3] - 1 == grown[3] + PULL, "A pull of " + PULL + " at the bottom edge took it from "
            + grown[3] + " to " + pulled[3]);

        click(rig, last(look(rig, "list pulled taller"), names.getFirst()), RIGHT);
        int[] back = rig.ask(mc -> list.apply(mc.gui.screen()).bounds());
        rig.expect(back[3] == pulled[3] - options, "The list kept " + (back[3] - pulled[3] + options)
            + " of the room once the options were shut");
    }

    // The Module list stands clear of the list of pieces and shows a sample of itself in the editor.
    private static void pieceClick(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, HudEditorScreen::open);
        List<HudElement> pieces = rig.ask(mc -> Modules.get(HudModule.class).getManager().all());
        HudElement off = pieces.stream().filter(piece -> !piece.isActive()).findFirst().orElseThrow();
        click(rig, find(look(rig, "pieces"), off.getName()), LEFT);
        rig.expect(rig.ask(mc -> off.isActive()), "A click on " + off.getName() + " left it off");

        HudElement list = pieces.stream().filter(piece -> piece.getName().equals("Module list")).findFirst()
            .orElseThrow();
        HudManager.Placement before = placed(rig, list);
        double x = before.left() + before.width() / 2.0;
        double y = before.top() + before.height() / 2.0;
        rig.controls().pointer(x, y);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(x - DRAG, y + DRAG);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        rig.ticks(SETTLE_TICKS);
        HudManager.Placement after = placed(rig, list);
        look(rig, "piece moved");
        rig.expect(before.left() - after.left() > DRAG / 2 && after.top() - before.top() > DRAG / 2,
            "A drag left the Module list at " + after.left() + " " + after.top() + " from " + before.left() + " "
                + before.top());

        rig.controls().press(InputConstants.KEY_RIGHT);
        rig.ticks(SETTLE_TICKS);
        HudManager.Placement nudged = placed(rig, list);
        rig.expect(nudged.left() == after.left() + 1 && nudged.top() == after.top(), "The right arrow took the piece"
            + " from " + after.left() + " " + after.top() + " to " + nudged.left() + " " + nudged.top());
        rig.controls().pointer(nudged.left() + nudged.width() / 2.0, nudged.top() + nudged.height() / 2.0);
        rig.ticks(1);
        rig.controls().click(RIGHT);
        rig.ticks(SETTLE_TICKS);
        HudManager.Placement home = placed(rig, list);
        rig.expect(home.left() == before.left() && home.top() == before.top(), "A right click left the piece at "
            + home.left() + " " + home.top() + " and not back at " + before.left() + " " + before.top());
    }

    private static HudManager.Placement placed(Rig rig, HudElement piece) {
        return rig.ask(mc -> HudManager.placement(piece, ClientFonts.hud(), mc.gui.screen().width,
            mc.gui.screen().height));
    }

    private static Panel panel(Screen screen, String title) {
        return panels(screen).stream().filter(each -> each.getTitle().equals(title)).findFirst().orElseThrow();
    }

    // The layout of a first run in a window of this size. The game's scale is set to the size the
    // GUI picks for that window.
    private static void fresh(Rig rig, int width, int height) {
        rig.act(mc -> {
            mc.gui.setScreen(null);
            OfflineClient.INSTANCE.getConfigManager().resetGuiLayout();
        });
        rig.frames().drawAt(width, height);
        rig.frames().guiScale(0);
        rig.frames().guiScale((int) pixels(rig));
    }

    private static void open(Rig rig, Supplier<Screen> screen) {
        rig.act(mc -> mc.gui.setScreen(screen.get()));
        rig.ticks(SETTLE_TICKS);
    }

    private static Frames.Frame look(Rig rig, String name) {
        rig.ticks(SETTLE_TICKS);
        return rig.frames().capture(name);
    }

    private static void sound(Rig rig, Frames.Frame frame, String where) {
        List<String> problems = frame.problems();
        rig.expect(problems.isEmpty(), problems.size() + " texts break a rule in " + where + ". "
            + told(problems));
        List<String> cut = frame.texts().stream().filter(text -> text.endsWith(CUT_MARK)).toList();
        rig.expect(cut.isEmpty(), "These words are cut short in " + where + " " + cut);
    }

    private static Drawn find(Frames.Frame frame, String words) {
        return shown(frame, words).getFirst();
    }

    // The one drawn last lies on top.
    private static Drawn last(Frames.Frame frame, String words) {
        return shown(frame, words).getLast();
    }

    private static List<Drawn> shown(Frames.Frame frame, String words) {
        List<Drawn> found = frame.drawn().stream()
            .filter(each -> each.isText() && each.text().equals(words) && !each.shown().isEmpty()).toList();
        if (found.isEmpty()) {
            throw new RigFailure("The frame shows no " + words);
        }
        return found;
    }

    private static double middle(Drawn text) {
        return (text.shown().top() + text.shown().bottom()) / 2.0;
    }

    private static void aim(Rig rig, Drawn text) {
        rig.controls().pointer(text.shown().left() + 2, middle(text));
        rig.ticks(1);
    }

    private static void click(Rig rig, Drawn text, int button) {
        aim(rig, text);
        rig.controls().click(button);
        rig.ticks(SETTLE_TICKS);
    }

    private static List<Panel> panels(Screen screen) {
        return field(screen, ClickGuiScreen.class, PANELS);
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Object target, Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner.getSimpleName() + " has no " + name + " any more", e);
        }
    }
}
