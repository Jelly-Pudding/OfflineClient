package com.jellypudding.offlineclient.rig.duo;

import com.jellypudding.offlineclient.rig.RigConfig;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// The stage of the two player suites. One Paper server with both players on it. Neither player
// is an operator. An anti cheat lets operators off and a test must not be let off.
public final class Duo {

    public static final String NO_SERVER = "No server folder is named in testing/local.properties";

    private static final double HOME_X = 0.5;
    private static final double HOME_Y = -60;
    private static final double HOME_Z = 0.5;
    private static final float HOME_YAW = 180;
    // The second player stands four blocks east of it out of the way of a run north and looks at it.
    private static final String PARTNER_SPOT = "4.5 -60 0.5 90 0";
    private static final String IN_REACH_SPOT = "2.5 -60 0.5 90 0";
    private static final String WALL_BEHIND = "fill 3 -60 0 3 -59 0 stone";
    // Further off than a server shows one player to another.
    private static final String FAR_SPOT = "300.5 -60 0.5";
    private static final int SEEN_TICKS = 5;
    private static final String BY_COMMAND = "teleports.COMMAND";
    private static final String ONLINE = "online";
    private static final String LOST = " lost connection";
    private static final List<String> STEADY_WORLD = List.of("time set noon", "weather clear",
        "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false");

    private final Rig rig;
    private final PaperServer server;
    private final Partner partner;

    private Duo(Rig rig, PaperServer server, Partner partner) {
        this.rig = rig;
        this.server = server;
        this.partner = partner;
    }

    // False when the local settings name no server to borrow.
    public static boolean available() {
        return RigConfig.server() != null;
    }

    public static Duo open(Rig rig, PaperServer.Setup setup) {
        return open(rig, setup, true);
    }

    public static Duo alone(Rig rig, PaperServer.Setup setup) {
        return open(rig, setup, false);
    }

    private static Duo open(Rig rig, PaperServer.Setup setup, boolean both) {
        PaperServer server = PaperServer.start(rig, setup);
        try {
            rig.enter(PaperWorld.join(rig, server, PaperServer.address()));
            rig.world().quietly(STEADY_WORLD);
            Partner partner = both ? Partner.get(rig) : null;
            Duo duo = new Duo(rig, server, partner);
            duo.leadHome();
            if (both) {
                partner.ask("join", PaperServer.address());
                duo.partnerHome();
            }
            return duo;
        } catch (RuntimeException | Error failed) {
            rig.closeWorld();
            server.stop();
            throw failed;
        }
    }

    public PaperServer server() {
        return server;
    }

    public Partner partner() {
        return partner;
    }

    public World world() {
        return rig.world();
    }

    public void leadHome() {
        rig.world().teleport(HOME_X, HOME_Y, HOME_Z, HOME_YAW, 0);
    }

    // The game of the second player says nothing of a server it lost. Every case after that would
    // play beside nobody.
    public void partnerBack() {
        if (!partnerOnline()) {
            partner.ask("leave");
            partner.ask("join", PaperServer.address());
        }
    }

    // The same case with one more look as it ends. A second player that is off the server by
    // then fails it.
    public Case beside(Case each) {
        return new Case(each.name(), playing -> {
            int mark = server.logMark();
            each.body().run(playing);
            playing.expect(partnerOnline(), "The second player lost the server. The server said "
                + server.since(mark).stream().filter(line -> line.startsWith(Partner.NAME + LOST)).toList());
        }, each.knownFault());
    }

    private boolean partnerOnline() {
        return Boolean.parseBoolean(server.player(Partner.NAME).get(ONLINE));
    }

    // Puts the second player back on its spot in survival with a full life and empty hands and
    // its client the way a first run starts.
    public void partnerHome() {
        rig.world().quietly(List.of("gamemode survival " + Partner.NAME, "clear " + Partner.NAME,
            "effect clear " + Partner.NAME, "effect give " + Partner.NAME + " instant_health 1 20 true",
            "tp " + Partner.NAME + " " + PARTNER_SPOT, PaperWorld.landed(Partner.NAME)));
        partner.ask("defaults");
        partner.ask("ticks", Integer.toString(SEEN_TICKS));
    }

    // Stands the second player two blocks east of the first with a wall at its back. No hit knocks
    // it out of reach. A hardy one loses no life to a hit either.
    public void partnerInReach(boolean hardy) {
        List<String> lines = new ArrayList<>(List.of(WALL_BEHIND, "tp " + Partner.NAME + " " + IN_REACH_SPOT));
        if (hardy) {
            lines.add(World.hardy(Partner.NAME));
        }
        rig.world().quietly(lines);
        partner.ask("ticks", Integer.toString(SEEN_TICKS));
    }

    public void partnerAt(double x, double y, double z, float yaw) {
        rig.world().quietly(String.format(Locale.ROOT, "tp %s %.2f %.2f %.2f %.1f 0", Partner.NAME, x, y, z, yaw));
        partner.ask("ticks", Integer.toString(SEEN_TICKS));
    }

    public void partnerAway() {
        rig.world().quietly("tp " + Partner.NAME + " " + FAR_SPOT);
        partner.ask("ticks", Integer.toString(SEEN_TICKS));
    }

    // The first player leaves and joins again. What a client tells a server about itself is
    // said once as it joins. A player the server threw out joins again the same way.
    public void rejoin() {
        rig.closeWorld();
        rig.enter(PaperWorld.join(rig, server, PaperServer.address()));
        leadHome();
    }

    // The second player leaves and joins again with its client the way a first run starts. A
    // setting that only counts from the next join is put back before it leaves.
    public void partnerRejoin() {
        partner.ask("defaults");
        partner.ask("leave");
        partner.ask("join", PaperServer.address());
        partnerHome();
    }

    public Map<String, String> lead() {
        return server.player(rig.world().player());
    }

    public Map<String, Double> leadTally() {
        return server.tally(rig.world().player());
    }

    // How often the server moved the first player with no command of the rig asking for it. The
    // game counts every time it was moved and the server counts the commands. The count of the
    // game from before and tallies reset at the same moment go in. An anti cheat that sets a
    // player back shows here whichever way it does it.
    public int setBacks(int movedBefore) {
        double byCommand = leadTally().getOrDefault(BY_COMMAND, 0.0);
        return Math.max(0, rig.setbacks() - movedBefore - (int) byCommand);
    }

    public void close() {
        try {
            if (partner != null) {
                partner.ask("leave");
            }
        } finally {
            rig.closeWorld();
            server.stop();
        }
    }
}
