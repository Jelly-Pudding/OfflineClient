package com.jellypudding.offlineclient.modules.misc;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.BlockPlaceEvent;
import com.jellypudding.offlineclient.event.events.PacketSendEvent;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.TextSetting;
import com.jellypudding.offlineclient.util.BlockUtil;
import com.jellypudding.offlineclient.util.BoundedMap;
import com.jellypudding.offlineclient.util.ChatPace;
import com.jellypudding.offlineclient.util.LiveText;
import com.jellypudding.offlineclient.util.LoadedChunks;
import com.jellypudding.offlineclient.util.OwnDigs;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public final class Announcer extends Module {

    private static final String NUMBER = "{n}";
    // A longer step in one tick is a teleport and nobody walked it.
    private static final double LONGEST_STEP = 10;
    private static final int MOST_DUG = 256;
    // One of anything is not worth a line.
    private static final int WORTH_A_LINE = 2;

    // Something the player does with how much of it was done since the last line.
    private static final class Deed {

        private final BoolSetting told;
        private final TextSetting line;
        private double done;

        private Deed(String name, String what, String words) {
            told = new BoolSetting(name, "Tells the server " + what + ".", true);
            line = new TextSetting(name + " line", "What is said. " + NUMBER + " turns into the number."
                + " You can use " + LiveText.WORDS + ".", words).under(told);
        }

        private int whole() {
            return told.isOn() ? (int) done : 0;
        }
    }

    private final NumberSetting interval = new NumberSetting("Interval",
        "Seconds between one line and the next.", 60, 10, 600, 5, "s").min(1);
    private final Deed walked = new Deed("Walking", "how far you walked", "I just walked " + NUMBER + " blocks");
    private final Deed mined = new Deed("Mining", "how many blocks you mined", "I just mined " + NUMBER + " blocks");
    private final Deed placed = new Deed("Placing", "how many blocks you placed",
        "I just placed " + NUMBER + " blocks");
    private final List<Deed> deeds = List.of(walked, mined, placed);

    private int ticks;
    private ClientLevel world;
    private Vec3 stoodAt;
    // Blocks a dig packet went out for. One that is gone was mined. One that never breaks is
    // pushed out by later digs.
    private final Set<BlockPos> dug = Collections.newSetFromMap(new BoundedMap<>(MOST_DUG));

    public Announcer() {
        super("Announcer", "Tells the server now and then what you have been up to.", Category.MISC);
        addSettings(interval);
        for (Deed deed : deeds) {
            addSettings(deed.told, deed.line);
        }
        searchTags("announce", "chat", "walked", "mined", "placed");
    }

    @Override
    protected void onEnable() {
        ticks = 0;
        world = null;
        deeds.forEach(deed -> deed.done = 0);
    }

    // A module that mines sends the same packets as a hand does.
    @Subscribe
    private void onPacketSend(PacketSendEvent event) {
        BlockPos pos = mc.isSameThread() ? OwnDigs.dugBy(event.getPacket()) : null;
        if (pos != null) {
            dug.add(pos.immutable());
        }
    }

    @Subscribe
    private void onBlockPlace(BlockPlaceEvent event) {
        placed.done++;
    }

    @Subscribe
    private void onTick(TickEvent event) {
        // Another world has other blocks at the same places.
        if (mc.level != world) {
            world = mc.level;
            stoodAt = null;
            dug.clear();
        }
        countWalk();
        countMined();
        if (++ticks >= interval.getValue() * SharedConstants.TICKS_PER_SECOND) {
            ticks = 0;
            announce();
        }
    }

    private void countWalk() {
        Vec3 here = mc.player.position();
        if (stoodAt != null && onFoot()) {
            double step = here.subtract(stoodAt).horizontalDistance();
            if (step < LONGEST_STEP) {
                walked.done += step;
            }
        }
        stoodAt = here;
    }

    // Land the game has let go of reads as air and tells nothing.
    private void countMined() {
        for (Iterator<BlockPos> each = dug.iterator(); each.hasNext(); ) {
            BlockPos pos = each.next();
            if (!LoadedChunks.has(pos.getX(), pos.getZ())) {
                each.remove();
            } else if (BlockUtil.state(pos).isAir()) {
                mined.done++;
                each.remove();
            }
        }
    }

    // A jump is part of a walk. A ride and a flight are not.
    private boolean onFoot() {
        return !mc.player.isPassenger() && !mc.player.isFallFlying() && !mc.player.getAbilities().flying;
    }

    // The deed there was most of gets the line. A quiet spell gets none.
    private void announce() {
        Deed most = deeds.stream().max(Comparator.comparingInt(Deed::whole)).orElseThrow();
        if (most.whole() >= WORTH_A_LINE && ChatPace.RULE.say(LiveText.fill(most.line.getValue().replace(NUMBER,
            String.valueOf(most.whole()))))) {
            deeds.forEach(deed -> deed.done = 0);
        }
    }
}
