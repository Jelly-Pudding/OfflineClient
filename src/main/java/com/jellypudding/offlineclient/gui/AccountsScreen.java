package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.LocalPreferences;
import com.jellypudding.offlineclient.config.NameStore;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.setting.Defaults;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.RenderUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.UUIDUtil;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class AccountsScreen extends ScaledScreen {
    private enum Sort { FAVOURITES, RECENT, MANUAL }
    private record Account(String name, String key, boolean launcher) {}
    private record Hit(int x, int y, int w, int h, Runnable run) {}

    private final Screen parent;
    private final LocalPreferences prefs = LocalPreferences.get();
    private final NameStore names = NameStore.get();
    private final SearchField search = new SearchField("Search or enter an offline name", this::filter);
    private final TextInput input = new TextInput(this);
    private final List<Hit> hits = new ArrayList<>();
    private final List<Account> rows = new ArrayList<>();
    private final List<String> profiles;
    private final Account launcher;
    private Account picked;
    private Sort sort = Sort.FAVOURITES;
    private boolean privacy = prefs.flag("view", "privacy");
    private boolean removing;
    private boolean labeling;
    private int offset;
    private int capacity = 1;
    private String status = "";
    private ProfilePreview preview;
    private Defaults.Change lastApply;

    public AccountsScreen(Screen parent) {
        super(Component.literal("Accounts"));
        this.parent = parent;
        profiles = OfflineClient.INSTANCE.getConfigManager().profiles().list();
        launcher = new Account(NameStore.accountName(), accountKey(NameStore.accountName()), true);
        refresh();
        picked = rows.stream().filter(this::current).findFirst().orElse(launcher);
        reveal();
    }

    static String accountKey(String name) {
        return name.equalsIgnoreCase(NameStore.accountName()) ? "launcher/" + OfflineClient.MC.getUser().getProfileId()
            : "offline/" + name.toLowerCase(Locale.ROOT);
    }

    private boolean current(Account account) {
        return account.name().equalsIgnoreCase(names.joinName());
    }

    private String get(Account account, String field) {
        return prefs.text("accounts", account.key() + "/" + field, "");
    }

    private boolean set(String field, String value) {
        boolean ok = prefs.put("accounts", picked.key() + "/" + field, value);
        if (!ok) {
            status = "Could not save preferences";
        }
        return ok;
    }

    private String label(Account account) {
        if (privacy) {
            return account.launcher() ? "Launcher" : "Offline alias";
        }
        String label = get(account, "label");
        return label.isBlank() ? account.name() : label + " / " + account.name();
    }

    private List<Account> ordered() {
        List<Account> all = new ArrayList<>();
        all.add(launcher);
        for (String name : names.saved()) {
            if (!name.equalsIgnoreCase(launcher.name())) {
                all.add(new Account(name, accountKey(name), false));
            }
        }
        all.sort(Comparator.comparingInt(a -> {
            try {
                return Integer.parseInt(get(a, "order"));
            } catch (NumberFormatException ignored) {
                return Integer.MAX_VALUE;
            }
        }));
        return all;
    }

    private void refresh() {
        rows.clear();
        for (Account account : ordered()) {
            if (labeling || privacy || GuiSources.matches(label(account), search.get())) {
                rows.add(account);
            }
        }
        if (sort == Sort.FAVOURITES) {
            rows.sort(Comparator.comparing(a -> get(a, "star").isEmpty()));
        } else if (sort == Sort.RECENT) {
            rows.sort(Comparator.comparing((Account a) -> get(a, "used")).reversed());
        }
        removing = false;
    }

    private void filter() {
        if (!labeling) {
            offset = 0;
            refresh();
            picked = rows.isEmpty() ? null : rows.getFirst();
        }
    }

    private void move(int delta) {
        List<Account> all = ordered();
        int at = all.indexOf(picked);
        if (at < 0 || at + delta < 0 || at + delta >= all.size()) {
            return;
        }
        Collections.swap(all, at, at + delta);
        if (!prefs.update("accounts", data -> {
            for (int i = 0; i < all.size(); i++) {
                data.addProperty(all.get(i).key() + "/order", i);
            }
        })) {
            status = "Could not save order";
            return;
        }
        sort = Sort.MANUAL;
        refresh();
        reveal();
    }

    private void reveal() {
        int index = rows.indexOf(picked);
        offset = Math.max(0, Math.clamp(offset, index - capacity + 1, index));
    }

    private void select(Account account) {
        picked = account;
        removing = false;
        status = "";
        reveal();
    }

    private void use() {
        if (picked == null || labeling) {
            return;
        }
        if (picked.launcher()) {
            names.reset();
        } else {
            names.use(picked.name());
        }
        status = "Next offline join updated. Launcher identity unchanged.";
        set("used", Long.toString(System.currentTimeMillis()));
        refresh();
        reveal();
    }

    private void finishInput() {
        if (privacy) {
            return;
        }
        String value = search.get().trim();
        if (labeling) {
            if (value.length() > 32) {
                status = "Use up to 32 characters";
                return;
            }
            if (!set("label", value)) {
                return;
            }
            labeling = false;
            Account saved = picked;
            search.clear();
            refresh();
            select(saved);
        } else {
            String name = NameStore.named(value);
            if (name == null) {
                status = NameStore.RULE;
                return;
            }
            boolean known = ordered().stream().anyMatch(a -> a.name().equalsIgnoreCase(name));
            if (!known && (names.isFull() || names.add(List.of(name)) == 0)) {
                status = "No space for another alias";
                return;
            }
            search.clear();
            refresh();
            rows.stream().filter(a -> a.name().equalsIgnoreCase(name)).findFirst().ifPresent(this::select);
            status = "Select Use to change your next offline join";
        }
        search.setFocused(false);
    }

    private void forget() {
        if (!removing) {
            removing = true;
            status = "Confirm removing this local alias";
            return;
        }
        String prefix = picked.key() + "/";
        if (!prefs.update("accounts", data -> data.keySet().removeIf(k -> k.startsWith(prefix)))) {
            status = "Could not update preferences";
            return;
        }
        names.remove(picked.name());
        search.clear();
        refresh();
        select(launcher);
    }

    private void cycleProfile() {
        int next = profiles.indexOf(get(picked, "profile")) + 1;
        if (set("profile", next >= profiles.size() ? "" : profiles.get(next))) {
            status = profiles.isEmpty() ? "Save a settings profile in Profiles first" : "Linked locally. Preview before applying.";
        }
    }

    private void preview() {
        try {
            preview = new ProfilePreview(get(picked, "profile"));
            offset = 0;
            status = "Settings and HUD only. Binds, text and enabled states stay.";
        } catch (RuntimeException failure) {
            status = "Profile is missing, incompatible or unreadable";
        }
    }

    private void apply() {
        try {
            lastApply = preview.apply();
            status = lastApply == null ? "No changes" : "Applied " + lastApply.size() + " settings";
        } catch (RuntimeException failure) {
            status = "Invalid profile. Previous settings restored.";
        }
        preview = null;
        reveal();
    }

    private void back() {
        if (preview != null) {
            preview = null;
            status = "";
            reveal();
        } else if (labeling) {
            labeling = false;
            search.clear();
            search.setFocused(false);
            refresh();
            status = "";
        } else {
            onClose();
        }
    }

    private void button(GuiGraphicsExtractor g, Font f, int x, int y, int w, String label, int mx, int my, Runnable action) {
        GuiTheme.button(g, f, x, y, w, 15, SettingWidget.trimEnd(f, label, w - 4),
            SettingWidget.isOver(mx, my, x, y, w, 15), action != null);
        if (action != null) {
            hits.add(new Hit(x, y, w, 15, action));
        }
    }

    @Override
    protected void renderScaled(GuiGraphicsExtractor g, double mouseX, double mouseY, float partialTicks) {
        hits.clear();
        input.set(isTyping());
        Font f = ClientFonts.gui();
        int mx = (int) mouseX;
        int my = (int) mouseY;
        int w = Math.min(440, viewWidth() - 20);
        int h = Math.min(320, viewHeight() - 12);
        int x = (viewWidth() - w) / 2;
        int y = (viewHeight() - h) / 2;
        int bottom = y + h;
        RenderUtil.roundedRect(g, x - 6, y, x + w + 6, bottom, GuiTheme.corner() + 2, GuiTheme.bgSolid());
        g.guiRenderState.up();
        button(g, f, x, y + 4, 42, "Back", mx, my, this::back);
        g.text(f, preview == null ? "Accounts" : "Profile preview", x + 49, y + 7, GuiTheme.accentText(), false);
        if (preview == null) {
            button(g, f, x + w - 142, y + 4, 70, privacy ? "Reveal" : "Privacy", mx, my, labeling ? null : () -> {
                privacy = !privacy;
                if (!prefs.put("view", "privacy", Boolean.toString(privacy))) {
                    status = "Privacy changed for this session only";
                }
                search.clear();
                search.setFocused(false);
                refresh();
            });
            button(g, f, x + w - 68, y + 4, 68, sort.name().toLowerCase(Locale.ROOT), mx, my, labeling ? null : () -> {
                sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
                refresh();
                reveal();
            });
            String info = privacy ? "Account names hidden" : "Launcher   " + launcher.name() + "     /     Next offline join   " + names.joinName();
            g.text(f, SettingWidget.trimEnd(f, info, w), x, y + 24, GuiTheme.textDim(), false);
            if (!privacy) {
                search.render(g, f, x, y + 37, w - 65, mx, my, null);
                button(g, f, x + w - 61, y + 37, 61, labeling ? "Save" : "Add alias", mx, my, this::finishInput);
            }
        } else {
            g.text(f, preview.lines().size() + " settings would change", x, y + 30, GuiTheme.textDim(), false);
        }
        int top = y + (privacy || preview != null ? 39 : 56);
        int count = preview == null ? rows.size() : preview.lines().size();
        capacity = Math.max(1, (bottom - 53 - top) / 17);
        offset = Math.clamp(offset, 0, Math.max(0, count - capacity));
        for (int i = offset; i < Math.min(offset + capacity, count); i++) {
            int ry = top + (i - offset) * 17;
            if (preview != null) {
                g.text(f, SettingWidget.trimEnd(f, preview.lines().get(i), w), x + 3, ry + 4, GuiTheme.text(), false);
                continue;
            }
            Account a = rows.get(i);
            boolean over = SettingWidget.isOver(mx, my, x, ry, w, 16);
            g.fill(x, ry, x + w, ry + 16, a.equals(picked) ? GuiTheme.accentOn(GuiTheme.bgRow(), 0.36f)
                : over ? GuiTheme.bgRowHover() : GuiTheme.bgRow());
            g.guiRenderState.up();
            String left = (get(a, "star").isEmpty() ? "" : "* ") + label(a);
            String right = (a.launcher() ? "Launcher" : "Offline") + (current(a) ? " / next" : "");
            int inset = privacy ? 4 : 21;
            if (!privacy) {
                var id = a.launcher() ? OfflineClient.MC.getUser().getProfileId() : UUIDUtil.createOfflinePlayerUUID(a.name());
                var skin = a.launcher() && OfflineClient.MC.player != null
                    && OfflineClient.MC.player.getUUID().equals(id) ? OfflineClient.MC.player.getSkin() : DefaultPlayerSkin.get(id);
                PlayerFaceExtractor.extractRenderState(g, skin, x + 4, ry + 2, 12, 0xFFFFFFFF);
            }
            g.text(f, SettingWidget.trimEnd(f, left, w - f.width(right) - inset - 8), x + inset, ry + 4, GuiTheme.text(), false);
            g.text(f, right, x + w - f.width(right) - 4, ry + 4, GuiTheme.textDim(), false);
            if (!labeling) {
                hits.add(new Hit(x, ry, w, 16, () -> select(a)));
            }
        }
        if (count == 0 && preview == null) {
            g.text(f, "No matches. Type an alias or random.", x + 3, top + 3, GuiTheme.textDim(), false);
        }
        if (preview != null) {
            button(g, f, x, bottom - 33, 68, "Cancel", mx, my, this::back);
            button(g, f, x + 72, bottom - 33, 68, "Apply", mx, my, count > 0 ? this::apply : null);
        } else if (picked != null && !labeling) {
            int u = w / 6;
            int by = bottom - 51;
            button(g, f, x, by, u - 2, "Use", mx, my, this::use);
            button(g, f, x + u, by, u - 2, get(picked, "star").isEmpty() ? "Star" : "Unstar", mx, my, () -> {
                set("star", get(picked, "star").isEmpty() ? "1" : "");
                refresh();
                reveal();
            });
            button(g, f, x + 2*u, by, u - 2, "Up", mx, my, () -> move(-1));
            button(g, f, x + 3*u, by, u - 2, "Down", mx, my, () -> move(1));
            button(g, f, x + 4*u, by, u - 2, "Label", mx, my, privacy ? null : () -> {
                labeling = true;
                search.set(get(picked, "label"));
                search.setFocused(true);
                status = "Edit display label. Leave empty to clear.";
            });
            button(g, f, x + 5*u, by, u - 2, removing ? "Confirm" : "Forget", mx, my, picked.launcher() ? null : this::forget);
            String profile = get(picked, "profile");
            String linked = profile.isEmpty() ? "None" : privacy ? "Linked" : profile;
            button(g, f, x, by + 18, w / 2 - 2, SettingWidget.trimEnd(f, "Profile: " + linked, w / 2 - 9),
                mx, my, this::cycleProfile);
            button(g, f, x + w / 2, by + 18, w / 4 - 2, "Preview", mx, my, profile.isEmpty() ? null : this::preview);
            button(g, f, x + w * 3 / 4, by + 18, w / 4, "Undo", mx, my,
                lastApply == null || !Defaults.canUndo(lastApply) ? null : () -> {
                    Defaults.undo(lastApply);
                    lastApply = null;
                    status = "Restored previous settings";
                });
        }
        String note = status.isEmpty() ? "Switch Microsoft accounts in the launcher, then restart Minecraft." : status;
        if (!prefs.writable()) {
            note = "Preferences unreadable. Original file protected.";
        }
        g.text(f, SettingWidget.trimEnd(f, note, w), x, bottom - 13, GuiTheme.textDim(), false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!InputUtil.isLeft(event.button())) {
            return false;
        }
        double mx = toView(event.x());
        double my = toView(event.y());
        if (preview == null && !privacy && search.click(mx, my) != SearchField.Click.MISSED) {
            return true;
        }
        for (Hit hit : hits) {
            if (SettingWidget.isOver(mx, my, hit.x(), hit.y(), hit.w(), hit.h())) {
                hit.run().run();
                hits.clear();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        offset = Math.max(0, offset - (int) Math.signum(dy) * 3);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            back();
        } else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            if (preview != null) {
                if (!preview.lines().isEmpty()) apply();
            } else if (isTyping()) {
                finishInput();
            } else {
                use();
            }
        } else if (isTyping()) {
            return search.keyPressed(event);
        } else if (labeling) {
            search.setFocused(true);
        } else if (event.hasShiftDown() && picked != null && preview == null
                && (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN)) {
            move(key == InputConstants.KEY_UP ? -1 : 1);
        } else if (key == InputConstants.KEY_DELETE && picked != null && !picked.launcher() && preview == null) {
            forget();
        } else if (key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN) {
            int delta = key == InputConstants.KEY_UP ? -1 : 1;
            if (preview != null) {
                offset = Math.max(0, offset + delta);
            } else if (!rows.isEmpty()) {
                select(rows.get(Math.clamp(rows.indexOf(picked) + delta, 0, rows.size() - 1)));
            }
        } else if (key == InputConstants.KEY_TAB && !privacy && preview == null) {
            search.setFocused(true);
        } else {
            return super.keyPressed(event);
        }
        hits.clear();
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return isTyping() && search.charTyped((char) event.codepoint());
    }

    @Override
    public boolean isTyping() {
        return search.isFocused() && !privacy && preview == null;
    }

    @Override
    public void removed() {
        input.set(false);
        super.removed();
    }

    @Override
    public void onClose() {
        OfflineClient.MC.gui.setScreen(parent);
    }
}
