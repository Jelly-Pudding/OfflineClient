package com.jellypudding.offlineclient.rig.suite;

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
import com.jellypudding.offlineclient.gui.SettingBlock;
import com.jellypudding.offlineclient.gui.SettingsCard;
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
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.PickList;
import com.jellypudding.offlineclient.util.Modules;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

// What a player does in the click GUI. The settings of a module open in a card beside its panel
// and every case reads the frame for what a player would see there. The game's own scale is held
// at the size of the GUI. One pixel of a frame is then one pixel of the layout.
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
    private static final String CROSS = "×";
    private static final String CARD = "card";
    private static final String FAVOURITES = "Favourites";
    // From the right edge of a panel in onto the star of a row.
    private static final int STAR_INSET = 20;
    private static final String PANELS = "panels";
    // The last row of every module's settings.
    private static final String BIND = "Bind";
    private static final int MOST_SCROLLS = 12;
    private static final int SCROLL_NOTCHES = -6;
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
            play("a right click on a module opens its settings beside the panel and Escape shuts them",
                GuiPlays::card),
            play("the settings follow a drag of their band and their cross shuts them", GuiPlays::cardDrag),
            play("a changed switch goes back on a middle click and through the reset row", GuiPlays::resets),
            play("a press puts the help beside the pointer away until the pointer moves on", GuiPlays::helpGivesWay),
            play("the help of a piece of the overlay gives way to its settings", GuiPlays::helpGivesWayToPiece),
            play("no help shows whilst a slider is held", GuiPlays::helpWaits),
            play("the settings of every module show every word in full", GuiPlays::everyCard),
            play("the settings of every piece of the overlay show every word in full", GuiPlays::everyPiece),
            play("a choice lists what it offers and takes the one that is clicked", GuiPlays::choice),
            play("a colour opens its bars and takes a typed code", GuiPlays::colour),
            play("the settings stay on the screen in every size of window", GuiPlays::cardFits),
            play("the window style shows the settings of a module under its row", GuiPlays::windowStyle),
            play("the window style lists a category from its sidebar and switches a module by its row",
                GuiPlays::windowRows),
            play("the list picker moves an entry from one list to the other", GuiPlays::picker),
            play("a search opens the settings of a match", GuiPlays::searchCard),
            play("a slider goes where it is pressed and takes a typed number", GuiPlays::slider),
            play("a drag of the bar beside a panel scrolls its rows", GuiPlays::scrollBar),
            play("the wheel leaves the rows be whilst a slider is held", GuiPlays::wheelWaits),
            play("the wheel scrolls a GUI that opened with the left button down", GuiPlays::wheelAfterHeldOpen),
            play("a panel follows a drag of its band and a right click shuts it", GuiPlays::panelDrag),
            play("the settings of a piece of the overlay leave its name out of every row", GuiPlays::pieceRows),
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

    private static void cardDrag(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String name = "TriggerBot";
        click(rig, find(look(rig, "panels"), name), RIGHT);
        Drawn title = last(look(rig, "card"), name);
        aim(rig, title);
        rig.controls().holdMouse(LEFT);
        rig.ticks(1);
        rig.controls().pointer(title.shown().left() + 2 + DRAG, middle(title) + DRAG);
        rig.ticks(2);
        rig.controls().releaseMouse(LEFT);
        Drawn moved = last(look(rig, "card moved"), name);
        rig.expect(moved.shown().left() == title.shown().left() + DRAG
            && moved.shown().top() == title.shown().top() + DRAG, "The card went from " + title.shown() + " to "
            + moved.shown());
        // The band let go of the pointer.
        rig.controls().pointer(title.shown().left() + 2, middle(title));
        rig.ticks(2);
        Frames.Frame left = look(rig, "card let go");
        rig.expect(last(left, name).shown().equals(moved.shown()), "The card still followed the pointer after"
            + " the button was let go");
        click(rig, last(left, CROSS), LEFT);
        rig.expect(!cardOf(look(rig, "card shut by its cross"), name), "A click on the cross left the settings open");
    }

    // The reset row asks for a second click. Ctrl Z brings back what it took.
    private static void resets(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String module = "LevitationControl";
        String row = "Hover";
        click(rig, find(look(rig, "panels"), module), RIGHT);
        String start = rig.client().valueOf(module, row);
        click(rig, last(look(rig, "card"), row), LEFT);
        String flipped = rig.client().valueOf(module, row);
        rig.expect(!flipped.equals(start), "A click on a switch left it " + start);
        click(rig, last(look(rig, "switch flipped"), row), MIDDLE);
        rig.expect(rig.client().valueOf(module, row).equals(start), "A middle click left the switch " + flipped);

        click(rig, last(look(rig, "switch back"), row), LEFT);
        click(rig, find(look(rig, "switch flipped again"), "Reset settings"), LEFT);
        rig.expect(rig.client().valueOf(module, row).equals(flipped), "One click on the reset row was enough");
        click(rig, find(look(rig, "reset asked for"), "Click again"), LEFT);
        rig.expect(rig.client().valueOf(module, row).equals(start), "The reset row left the switch " + flipped);
        rig.controls().press(InputConstants.KEY_Z, 'z', InputConstants.MOD_CONTROL);
        rig.ticks(SETTLE_TICKS);
        rig.expect(rig.client().valueOf(module, row).equals(flipped), "Ctrl Z did not bring back what the reset"
            + " took");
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
            Drawn row = bring(rig, module.getCategory().getDisplayName(), name);
            rig.controls().pointer(row.shown().left() + 2, middle(row));
            rig.ticks(SETTLE_TICKS);
            Drawn hovered = find(rig.frames().glance(), name);
            rig.expect(hovered.shown().right() == hovered.box().right(), "A pointer over " + name + " hides "
                + (hovered.box().right() - hovered.shown().right()) + " pixels of the name");
        }
    }

    // Wheels a panel down until one of its rows shows.
    private static Drawn bring(Rig rig, String title, String name) {
        int[] box = rig.ask(mc -> panel(mc.gui.screen(), title).bounds());
        for (int wheel = 0; wheel <= MOST_WHEELS; wheel++) {
            rig.controls().parkPointer();
            rig.ticks(1);
            List<Drawn> rows = rig.frames().glance().drawn().stream()
                .filter(each -> each.isText() && each.text().equals(name) && !each.shown().isEmpty()).toList();
            if (!rows.isEmpty()) {
                return rows.getFirst();
            }
            rig.controls().pointer(box[0] + BAR_INSET, box[1] + GuiTheme.HEADER_HEIGHT + BAR_INSET);
            rig.controls().scroll(ROW_NOTCHES);
        }
        throw new RigFailure("No row of " + title + " shows " + name);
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

    private static void card(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        String first = "TriggerBot";
        String second = "KillAura";
        click(rig, find(look(rig, "panels"), first), RIGHT);
        Frames.Frame opened = look(rig, "card of the first");
        rig.expect(cardOf(opened, first), "A right click on " + first + " showed no settings");
        int[] panel = rig.ask(mc -> panel(mc.gui.screen(), Category.COMBAT.getDisplayName()).bounds());
        rig.expect(last(opened, first).box().left() >= panel[2], "The settings lie over the panel they came from");

        // The arrow at the end of a row.
        rig.controls().pointer(panel[2] - 12, middle(find(opened, second)));
        rig.ticks(1);
        rig.controls().click(LEFT);
        Frames.Frame moved = look(rig, "card of the second");
        rig.expect(cardOf(moved, second), "The arrow of " + second + " showed no settings");
        rig.expect(!cardOf(moved, first), "The settings of " + first + " stayed open");

        // The switch sits left of the cross.
        Drawn cross = last(moved, CROSS);
        rig.controls().pointer(cross.box().left() - 12, middle(cross));
        rig.ticks(1);
        rig.controls().click(LEFT);
        rig.ticks(SETTLE_TICKS);
        rig.expect(rig.client().isOn(second), "The switch on the card left " + second + " off");

        rig.controls().press(InputConstants.KEY_ESCAPE);
        rig.expect(!look(rig, "card shut").texts().contains(CROSS), "Escape left the settings open");
        rig.expect(rig.ask(mc -> mc.gui.screen() instanceof ClickGuiScreen), "Escape shut the whole GUI at once");
        rig.controls().press(InputConstants.KEY_ESCAPE);
        rig.ticks(SETTLE_TICKS);
        rig.expect(rig.ask(mc -> mc.gui.screen() == null), "A second Escape left the GUI open");
    }

    // A card is headed by its cross and the name of its module. The row in the panel holds the
    // name a second time.
    private static boolean cardOf(Frames.Frame frame, String module) {
        return count(frame, CROSS) > 0 && count(frame, module) >= 2;
    }

    private static long count(Frames.Frame frame, String words) {
        return frame.drawn().stream().filter(each -> each.isText() && each.text().equals(words)).count();
    }

    // A click that opens something leaves the pointer where it was. The help of the row under it
    // would lie over what has just opened.
    private static void helpGivesWay(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        Module first = rig.client().module("KillAura");
        Module second = rig.client().module("TriggerBot");
        aim(rig, find(look(rig, "panels"), first.getName()));
        rig.expect(written(look(rig, "help of a row"), first.getDescription()) == 1,
            "A row under the pointer shows no help");
        rig.controls().click(RIGHT);
        // The card says what its module does in a line of its own.
        Frames.Frame opened = look(rig, "card with no help over it");
        rig.expect(written(opened, first.getDescription()) == 1,
            "The help of a row lies over the card it has just opened");
        aim(rig, find(opened, second.getName()));
        rig.expect(written(look(rig, "help of the next row"), second.getDescription()) == 1,
            "The help stayed away once the pointer had moved on");
        opensClear(rig, opened, first, "Rotate");

        Module gui = rig.client().module(GUI);
        click(rig, find(look(rig, "card of a choice"), GUI), RIGHT);
        opensClear(rig, look(rig, "card of a colour"), gui, "Accent");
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
        rig.expect(written(look(rig, "card of a piece with no help over it"), piece.getDescription()) == 1,
            "The help of a piece lies over the card it has just opened");
    }

    // Rests on a row of the open card and clicks it. The help shows before the click and not after.
    private static void opensClear(Rig rig, Frames.Frame card, Module module, String row) {
        String help = rig.ask(mc -> module.getSetting(row).getDescription());
        aim(rig, find(card, row));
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
        Drawn name = find(look(rig, "card"), "Range");
        rig.controls().pointer(name.shown().left() + 1, name.shown().bottom() + TRACK_BELOW);
        rig.ticks(1);
        rig.controls().holdMouse(LEFT);
        try {
            rig.expect(written(look(rig, "slider held"), help) == 0, "The help of a slider shows whilst it is held");
        } finally {
            rig.controls().releaseMouse(LEFT);
        }
    }

    // How often a frame writes these words out in full over one line or more. The card of a module
    // writes what the module does once. The help beside the pointer writes it once more.
    private static int written(Frames.Frame frame, String words) {
        List<String> texts = frame.drawn().stream().filter(each -> each.isText() && !each.shown().isEmpty())
            .map(Drawn::text).toList();
        int count = 0;
        for (int from = 0; from < texts.size(); from++) {
            StringBuilder joined = new StringBuilder(texts.get(from));
            for (int next = from + 1; next < texts.size() && joined.length() < words.length(); next++) {
                joined.append(' ').append(texts.get(next));
            }
            if (joined.toString().equals(words)) {
                count++;
            }
        }
        return count;
    }

    private static void everyCard(Rig rig) {
        readCards(rig, ClickGuiScreen::new, rig.client().modules(), Module::getName, SettingBlock::of, true);
    }

    private static void everyPiece(Rig rig) {
        List<HudElement> pieces = rig.ask(mc -> Modules.get(HudModule.class).getManager().all());
        readCards(rig, HudEditorScreen::open, pieces, HudElement::getName, SettingBlock::of, false);
    }

    // A window twice as tall shows nearly every card whole. The few that still scroll are wheeled
    // down to their last row.
    private static <T> void readCards(Rig rig, Supplier<Screen> screen, List<T> owners, Function<T, String> name,
                                      Function<T, SettingBlock> block, boolean endsWithBind) {
        rig.client().set(GUI, "Auto size", "off");
        fresh(rig, WIDTH, HEIGHT * 2);
        List<String> faults = new ArrayList<>();
        int frames = 0;
        for (String smooth : FONTS) {
            rig.client().set(GUI, SMOOTH_FONT, smooth);
            open(rig, screen);
            for (T owner : owners) {
                rig.act(mc -> card(mc.gui.screen()).toggle(block.apply(owner), 0, 0, 0));
                frames += sweep(rig, name.apply(owner) + " with the smooth font " + smooth, endsWithBind, faults);
            }
            rig.act(mc -> mc.gui.setScreen(null));
        }
        rig.note(owners.size() + " cards were read in either font in " + frames + " frames");
        rig.expect(faults.isEmpty(), faults.size() + " faults. " + told(faults));
    }

    // Reads the open card from its first row to its last and writes down every cut word. The card
    // of a module ends with its bind. Any other has ended once the wheel brings nothing new.
    private static int sweep(Rig rig, String owner, boolean endsWithBind, List<String> faults) {
        rig.ticks(1);
        Set<String> cut = new HashSet<>();
        Set<String> seen = new HashSet<>();
        int frames = 0;
        for (int scroll = 0; scroll <= MOST_SCROLLS; scroll++) {
            Frames.Frame frame = rig.frames().glance();
            frames++;
            List<String> texts = frame.texts();
            texts.stream().filter(text -> text.endsWith(CUT_MARK)).forEach(cut::add);
            if (scroll == 0) {
                frame.problems().stream().limit(2).forEach(problem -> faults.add(owner + " " + problem));
            }
            boolean fresh = seen.addAll(texts);
            if (endsWithBind ? texts.contains(BIND) : !fresh) {
                break;
            }
            Drawn cross = last(frame, CROSS);
            rig.controls().pointer(cross.box().left() - 40, cross.box().bottom() + 60);
            rig.controls().scroll(SCROLL_NOTCHES);
            rig.ticks(1);
        }
        cut.forEach(text -> faults.add(owner + " cuts " + text));
        return frames;
    }

    private static String told(List<String> faults) {
        return String.join(" | ", faults.subList(0, Math.min(MOST_TOLD, faults.size())));
    }

    private static void choice(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "KillAura"), RIGHT);
        click(rig, find(look(rig, "card"), "Rotate"), LEFT);
        Frames.Frame listed = look(rig, "choices");
        for (String option : List.of("None", "On hit", "Always", "Camera")) {
            rig.expect(listed.texts().contains(option), "The open choice does not list " + option);
        }
        click(rig, last(listed, "Camera"), LEFT);
        rig.expect(rig.client().valueOf("KillAura", "Rotate").equals("Camera"), "A click on Camera left "
            + rig.client().valueOf("KillAura", "Rotate"));
        Frames.Frame taken = look(rig, "choice taken");
        rig.expect(!taken.texts().contains("On hit"), "The list stayed open after a choice was taken");
        click(rig, find(taken, "Rotate"), RIGHT);
        rig.expect(rig.client().valueOf("KillAura", "Rotate").equals("None"), "A right click stepped to "
            + rig.client().valueOf("KillAura", "Rotate"));
        rig.expect(!look(rig, "choice stepped").texts().contains("On hit"), "A right click opened the list");
    }

    private static void colour(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), GUI), RIGHT);
        Frames.Frame card = look(rig, "card");
        rig.expect(!card.texts().contains("Hex"), "A colour showed its code before it was opened");
        click(rig, find(card, "Accent"), LEFT);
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

    // Asked for at the far corners. The card has to come back inside the window from both.
    private static void cardFits(Rig rig) {
        Module tall = rig.client().module("KillAura");
        for (int[] window : WINDOWS) {
            String size = window[0] + " by " + window[1];
            fresh(rig, window[0], window[1]);
            open(rig, ClickGuiScreen::new);
            for (int corner : List.of(0, 100_000)) {
                rig.act(mc -> {
                    SettingsCard card = card(mc.gui.screen());
                    card.close();
                    card.toggle(SettingBlock.of(tall), corner, corner, corner);
                });
                Frames.Frame frame = look(rig, "card at " + size);
                Drawn title = last(frame, tall.getName());
                Drawn cross = last(frame, CROSS);
                rig.expect(title.box().left() >= 0 && cross.box().right() <= frame.screenWidth(),
                    "The card left the sides of the window at " + size);
                rig.expect(title.box().top() >= find(frame, "Friends").box().bottom(),
                    "The card lies over the tabs at " + size);
                List<String> low = frame.drawn().stream().filter(Drawn::isText)
                    .filter(text -> !text.shown().isEmpty() && text.shown().bottom() > frame.screenHeight())
                    .map(Drawn::text).toList();
                rig.expect(low.isEmpty(), "These words hang below the window at " + size + " " + low);
            }
        }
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
        click(rig, find(look(rig, "card"), "Blocks"), LEFT);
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

    private static void searchCard(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "click here to search"), LEFT);
        String match = "LevitationControl";
        rig.controls().type(match);
        Frames.Frame found = look(rig, "matches");
        click(rig, last(found, match), RIGHT);
        Frames.Frame opened = look(rig, "card of the match");
        // The bar has a cross of its own and names the match itself. The card adds one of each.
        rig.expect(count(opened, CROSS) == count(found, CROSS) + 1 && count(opened, match) == count(found, match) + 1,
            "A right click on a match showed no settings");
        sound(rig, opened, "the card of a match");
        rig.controls().press(InputConstants.KEY_ESCAPE);
        Frames.Frame shut = look(rig, "card shut over the search");
        rig.expect(count(shut, CROSS) == count(found, CROSS), "Escape left the settings of the match open");
        rig.expect(count(shut, match) == count(found, match), "Escape took the search away with the settings");
    }

    private static void slider(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, ClickGuiScreen::new);
        click(rig, find(look(rig, "panels"), "KillAura"), RIGHT);
        NumberSetting range = (NumberSetting) rig.client().module("KillAura").getSetting("Range");
        double before = rig.ask(mc -> range.getValue());
        Drawn name = find(look(rig, "card"), "Range");
        // The track runs under the name. Its left end is the least the slider gives.
        rig.controls().pointer(name.shown().left() + 1, name.shown().bottom() + TRACK_BELOW);
        rig.ticks(1);
        rig.controls().click(LEFT);
        rig.ticks(SETTLE_TICKS);
        double least = rig.ask(mc -> range.getValue());
        rig.expect(least < before, "A press at the left end of the slider left Range at " + least);
        String shown = rig.ask(mc -> range.getValueString());
        click(rig, find(look(rig, "slider pressed"), shown), LEFT);
        rig.controls().type(String.valueOf(TYPED));
        rig.controls().press(InputConstants.KEY_RETURN);
        rig.ticks(SETTLE_TICKS);
        double typed = rig.ask(mc -> range.getValue());
        rig.expect(Math.abs(typed - TYPED) < ROUNDING, "The typed number left Range at " + typed);
        sound(rig, look(rig, "number typed"), "the card after a typed number");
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
        Drawn name = find(look(rig, "card"), "Walls range");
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

    // An option of the overlay carries the name of its piece for commands. Under that name in the
    // card of the piece it would only take room.
    private static void pieceRows(Rig rig) {
        fresh(rig, WIDTH, HEIGHT);
        open(rig, HudEditorScreen::open);
        String piece = "Minimap";
        HudElement minimap = rig.ask(mc -> Modules.get(HudModule.class).getManager().all().stream()
            .filter(each -> each.getName().equals(piece)).findFirst().orElseThrow());
        rig.act(mc -> card(mc.gui.screen()).toggle(SettingBlock.of(minimap), 0, 0, 0));
        Frames.Frame frame = look(rig, "card of a piece");
        for (String row : List.of("X", "Width scale", "Background")) {
            rig.expect(frame.texts().contains(row), "The card of " + piece + " has no row called " + row);
        }
        List<String> named = frame.texts().stream().filter(text -> text.startsWith(piece + " ")).toList();
        rig.expect(named.isEmpty(), "These rows repeat the name of their piece " + named);
        rig.client().set("HUD", piece + " x", "30");
        rig.expect(rig.client().valueOf("HUD", piece + " x").startsWith("30"), "The full name no longer sets the"
            + " option. It is at " + rig.client().valueOf("HUD", piece + " x"));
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

    // The click GUI and the editor of the overlay each keep one.
    private static SettingsCard card(Screen screen) {
        return field(screen, screen.getClass(), CARD);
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
