package com.jellypudding.offlineclient.rig.suite;

import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.rig.RigConfig;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigFailure;
import com.jellypudding.offlineclient.rig.duo.Duo;
import com.jellypudding.offlineclient.rig.duo.LocalServices;
import com.jellypudding.offlineclient.rig.duo.PaperServer;
import com.jellypudding.offlineclient.rig.duo.Partner;
import com.jellypudding.offlineclient.rig.mixin.ChatComponentAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// What only a server that checks who joins can show. The account services are played on this
// machine. Chat is signed for real and usage reports have somewhere to go. One server refuses
// unsigned chat. One only says it does. One takes unsigned chat and admits it. A second player
// with keys of its own is on the first and the last. Only an online run plays this suite.
public final class OnlineSuite implements Suite {

    private static final String NAME = "Online";
    private static final String PRIVACY = "Privacy";
    private static final String SIGN_IF_FORCED = "Sign if forced";
    private static final String UNSIGNED_CHAT = "Unsigned chat";
    private static final String BETTER_CHAT = "BetterChat";
    private static final String MARK_REPORTABLE = "Mark reportable";
    // The report the game posts for every world it joins.
    private static final String JOIN_REPORT = "WorldLoaded";
    private static final String NO_MARK = "no mark";
    private static final String UNSIGNED_MARK = "the mark of the game for unsigned chat";
    private static final String NO_LINE = "no such line";
    private static final String STRANGER = "RigStranger";
    private static final String CHATS = "chats";
    private static final String SIGNED = "chatsSigned";
    private static final int ANSWER_TICKS = 100;
    private static final int QUIET_TICKS = 40;
    private static final int SEEN_TICKS = 10;
    private static final int SPAM_TICKS = 400;
    private static final int STALL_MILLIS = 1500;
    private static final String NO_CLAIMER = "No plugin is named under claims in testing/local.properties";

    private interface Play {

        void run(Rig rig, Duo duo);
    }

    // A server and the cases that need it. A pair has the second player on it. A reason stands
    // for a server this machine cannot give.
    private record Ground(String where, Supplier<PaperServer.Setup> setup, boolean pair, String missing,
                          Map<String, Play> plays) {
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(Rig rig) {
        for (Ground ground : grounds()) {
            List<Case> cases = new ArrayList<>();
            Duo[] stage = new Duo[1];
            ground.plays().forEach((name, play) -> cases.add(Case.of(name + ground.where(),
                each -> play.run(each, stage[0]))));
            List<Case> wanted = rig.wanted(NAME, cases);
            if (wanted.isEmpty()) {
                continue;
            }
            String missing = !Duo.available() ? Duo.NO_SERVER : ground.missing();
            if (missing != null) {
                wanted.forEach(each -> rig.skip(NAME, each.name(), missing));
                continue;
            }
            PaperServer.Setup setup = ground.setup().get();
            stage[0] = ground.pair() ? Duo.open(rig, setup) : Duo.alone(rig, setup);
            try {
                for (Case each : wanted) {
                    rig.client().restoreDefaults();
                    rig.run(NAME, each);
                }
            } finally {
                stage[0].close();
            }
        }
    }

    private static List<Ground> grounds() {
        Map<String, Play> strict = new LinkedHashMap<>();
        strict.put("Privacy keeps a first line unsigned and signs it once the server refuses it",
            OnlineSuite::signsOnceRefused);
        strict.put("A refused line goes out once you let Privacy sign with Sign if forced off",
            OnlineSuite::signsOnceAllowed);
        strict.put("A message command the server refuses unsigned goes out again signed", OnlineSuite::signsCommand);
        strict.put("Chat is signed from the first line with Unsigned chat off", OnlineSuite::signsFromTheStart);
        strict.put("Spam gets its lines through signed", OnlineSuite::signsSpam);
        strict.put("A refused line waits until the server has the chat session before it goes out again",
            OnlineSuite::waitsForSession);
        strict.put("Privacy starts to sign in the middle of the signed chat of another player",
            OnlineSuite::signsAmongSigned);
        Map<String, Play> quiet = new LinkedHashMap<>();
        quiet.put("Privacy keeps chat unsigned and says nothing", OnlineSuite::staysUnsigned);
        Map<String, Play> open = new LinkedHashMap<>(quiet);
        open.put("Another player reads a line Privacy kept unsigned", OnlineSuite::readByAnother);
        open.put("BetterChat marks the signed line of another player and leaves an unsigned one be",
            OnlineSuite::marksReportable);
        open.put("Privacy keeps the usage report of a join from the account services and lets it go once"
            + " switched off", OnlineSuite::keepsReports);
        open.put("A join under a saved name is turned away and the screen says why", OnlineSuite::turnsNameAway);
        String claimer = RigConfig.claims();
        return List.of(
            new Ground(" on a server that refuses unsigned chat", () -> PaperServer.Setup.online(true), true, null,
                strict),
            new Ground(" on a server that only says it refuses unsigned chat",
                () -> PaperServer.Setup.online(false, claimer), false,
                claimer.isEmpty() ? NO_CLAIMER : PaperServer.has(claimer) ? null : "No plugin called " + claimer
                    + " was found", quiet),
            new Ground(" on a server that takes unsigned chat", () -> PaperServer.Setup.online(false), true, null,
                open));
    }

    // What Privacy does about a server is settled as the game joins. Whatever it says from the
    // join on counts. A change of a setting before it has had its say by then.
    private static int join(Rig rig, Duo duo) {
        rig.ticks(QUIET_TICKS);
        int said = rig.client().chatMark();
        duo.rejoin();
        duo.server().resetTallies();
        return said;
    }

    private static void signsOnceRefused(Rig rig, Duo duo) {
        int said = join(rig, duo);
        int heard = duo.server().logMark();
        sayAndHear(rig, duo, heard, "first line");
        sayAndHear(rig, duo, heard, "second line");
        rig.ticks(QUIET_TICKS);
        List<String> lines = privacy(rig, said);
        expectChats(rig, duo, 2, 2);
        rig.expect(lines.size() == 1 && lines.getFirst().contains("now signs your chat here"),
            "Privacy said " + lines + " and one line on why it signs was due");
    }

    private static void signsOnceAllowed(Rig rig, Duo duo) {
        rig.client().set(PRIVACY, SIGN_IF_FORCED, "off");
        int said = join(rig, duo);
        int heard = duo.server().logMark();
        rig.client().say("held back");
        rig.ticks(QUIET_TICKS);
        List<String> refused = privacy(rig, said);
        rig.expect(duo.server().allHeard("chat", heard).isEmpty(), "The server took a line it was meant to refuse");
        rig.expect(refused.size() == 1 && refused.getFirst().contains("this server refused it"),
            "Privacy said " + refused + " and one line on the refusal was due");
        rig.client().set(PRIVACY, SIGN_IF_FORCED, "on");
        rig.expect(hears(rig, duo, heard, "held back"), "The refused line did not go out once signing was allowed");
        expectChats(rig, duo, 1, 1);
    }

    private static void signsCommand(Rig rig, Duo duo) {
        join(rig, duo);
        int heard = duo.server().logMark();
        String waves = "* " + rig.world().player() + " waves at the rig";
        rig.client().say("/me waves at the rig");
        rig.until("the server to write down the wave", ANSWER_TICKS,
            mc -> duo.server().since(heard).stream().anyMatch(line -> line.contains(waves)));
        rig.ticks(QUIET_TICKS);
        long written = duo.server().since(heard).stream().filter(line -> line.contains(waves)).count();
        rig.expect(written == 1, "The server wrote the wave down " + written + " times");
    }

    private static void signsFromTheStart(Rig rig, Duo duo) {
        rig.client().set(PRIVACY, UNSIGNED_CHAT, "off");
        int said = join(rig, duo);
        int heard = duo.server().logMark();
        sayAndHear(rig, duo, heard, "signed line");
        rig.ticks(QUIET_TICKS);
        expectChats(rig, duo, 1, 1);
        rig.expect(privacy(rig, said).isEmpty(), "Privacy said " + privacy(rig, said) + " with nothing to say");
    }

    // The first line of a module is refused like any other and has to arrive all the same.
    private static void signsSpam(Rig rig, Duo duo) {
        join(rig, duo);
        String line = rig.client().valueOf("Spam", "Line 1");
        int heard = duo.server().logMark();
        rig.client().enable("Spam");
        boolean took = hears(rig, duo, heard, line, SPAM_TICKS);
        rig.client().disable("Spam");
        rig.ticks(QUIET_TICKS);
        Map<String, Double> tally = duo.leadTally();
        double lines = tally.getOrDefault(CHATS, 0.0);
        rig.note("The server took " + (int) lines + " lines of Spam and " + tally.getOrDefault(SIGNED, 0.0).intValue()
            + " were signed");
        rig.expect(took, "The server never took the first line of Spam");
        rig.expect(lines == tally.getOrDefault(SIGNED, 0.0), "A line of Spam went through unsigned");
    }

    // Paper reads a chat line off its main thread and a chat session on it. A line sent right
    // behind the session overtakes it whilst that thread is busy and is refused once more.
    private static void waitsForSession(Rig rig, Duo duo) {
        int said = join(rig, duo);
        int heard = duo.server().logMark();
        duo.server().stall(STALL_MILLIS);
        sayAndHear(rig, duo, heard, "late line");
        rig.ticks(QUIET_TICKS);
        expectChats(rig, duo, 1, 1);
        List<String> lines = privacy(rig, said);
        rig.expect(lines.size() == 1, "Privacy said " + lines + " and one line on why it signs was due");
    }

    // Every signed line a game is sent has to be answered for in the next line it sends. The
    // lines of the second player reach the game before it has a chat session of its own. A
    // server that finds the answers wrong throws the player out.
    private static void signsAmongSigned(Rig rig, Duo duo) {
        join(rig, duo);
        int heard = duo.server().logMark();
        partnerSays(rig, duo, heard, "a line from the second player");
        partnerSays(rig, duo, heard, "and one more");
        sayAndHear(rig, duo, heard, "refused at first");
        partnerSays(rig, duo, heard, "one in between");
        sayAndHear(rig, duo, heard, "signed from the start");
        rig.ticks(QUIET_TICKS);
        expectChats(rig, duo, 2, 2);
        rig.expect(rig.ask(mc -> mc.player != null), "The server threw the player out over its signed chat");
    }

    private static void readByAnother(Rig rig, Duo duo) {
        String line = "kept from the reports";
        join(rig, duo);
        int heard = duo.server().logMark();
        sayAndHear(rig, duo, heard, line);
        rig.ticks(SEEN_TICKS);
        String shown = duo.partner().ask("texts", "unsigned");
        expectChats(rig, duo, 1, 0);
        rig.expect(shown.contains(line), "The chat of the second player shows no unsigned line");
    }

    // The game gives a signed line it trusts no mark and an unsigned one a grey mark of its own.
    private static void marksReportable(Rig rig, Duo duo) {
        int heard = duo.server().logMark();
        rig.client().set(BETTER_CHAT, MARK_REPORTABLE, "on");
        rig.client().enable(BETTER_CHAT);
        try {
            partnerSays(rig, duo, heard, "left unsigned");
            duo.partner().ask("set", PRIVACY, UNSIGNED_CHAT, "off");
            partnerSays(rig, duo, heard, "signed and marked");
            rig.client().set(BETTER_CHAT, MARK_REPORTABLE, "off");
            partnerSays(rig, duo, heard, "signed and plain");
        } finally {
            duo.partnerRejoin();
        }
        String unsigned = markOf(rig, "left unsigned");
        String marked = markOf(rig, "signed and marked");
        String plain = markOf(rig, "signed and plain");
        rig.note("The unsigned line has " + unsigned + ". The signed line has " + plain + " from the game and "
            + marked + " from BetterChat");
        rig.expect(plain.equals(NO_MARK), "A signed line has " + plain + " with Mark reportable off. That proves"
            + " nothing");
        rig.expect(unsigned.equals(UNSIGNED_MARK), "The unsigned line has " + unsigned);
        rig.expect(marked.contains("signed"), "The signed line has " + marked + " with Mark reportable on");
    }

    // What stands beside a line of the chat. A mark of the client is told by its own words.
    private static String markOf(Rig rig, String line) {
        return rig.ask(mc -> {
            GuiMessage message = shown(mc, line);
            if (message == null) {
                return NO_LINE;
            }
            GuiMessageTag tag = message.tag();
            return tag == null ? NO_MARK : tag.equals(GuiMessageTag.chatNotSecure()) ? UNSIGNED_MARK
                : tag.text().getString();
        });
    }

    // Null until the chat of the test player holds the line.
    private static GuiMessage shown(Minecraft mc, String line) {
        for (GuiMessage message : ((ChatComponentAccessor) mc.gui.hud.getChat()).rigMessages()) {
            if (message.content().getString().contains(line)) {
                return message;
            }
        }
        return null;
    }

    // The stand in allows usage reports. The game posts one for every world it joins.
    private static void keepsReports(Rig rig, Duo duo) {
        LocalServices services = LocalServices.running();
        Module privacy = rig.client().module(PRIVACY);
        rig.ticks(QUIET_TICKS);
        services.forgetReports();
        int before = Props.tally(privacy);
        duo.rejoin();
        rig.ticks(QUIET_TICKS);
        int stopped = Props.tally(privacy) - before;
        List<String> leaked = services.reports();
        rig.client().disable(PRIVACY);
        duo.rejoin();
        for (int waited = 0; waited <= ANSWER_TICKS && !services.reports().contains(JOIN_REPORT); waited++) {
            rig.ticks(1);
        }
        List<String> sent = services.reports();
        rig.note("Privacy stopped " + stopped + " reports across a join. With Privacy off the reports " + sent
            + " reached the stand in");
        rig.expect(sent.contains(JOIN_REPORT), "No report of a join went out with Privacy off. That proves nothing");
        rig.expect(leaked.isEmpty(), "The reports " + leaked + " reached the account services with Privacy on");
        rig.expect(stopped > 0, "Privacy counted no report it stopped across a join");
    }

    // The account passes and the name does not. The server only says the name could not be
    // checked and the client adds what to do about it.
    private static void turnsNameAway(Rig rig, Duo duo) {
        rig.client().command("name " + STRANGER);
        String shown;
        try {
            shown = turnedAway(rig, duo);
        } finally {
            rig.client().command("name reset");
            duo.rejoin();
        }
        rig.note(shown == null ? "The join went through" : "The join was refused");
        rig.expect(shown != null, "The server let the name " + STRANGER + " in. That proves nothing");
        rig.expect(shown.contains("turns away the name " + STRANGER), "The screen does not say why the join"
            + " failed. It shows " + shown);
    }

    // What the screen shows once a join was refused. Null for a join that went through.
    private static String turnedAway(Rig rig, Duo duo) {
        try {
            duo.rejoin();
            return null;
        } catch (RigFailure refused) {
            return String.join(" ", rig.frames().capture("turned away").texts());
        }
    }

    private static void staysUnsigned(Rig rig, Duo duo) {
        int said = join(rig, duo);
        int heard = duo.server().logMark();
        sayAndHear(rig, duo, heard, "plain line");
        sayAndHear(rig, duo, heard, "another line");
        rig.ticks(QUIET_TICKS);
        expectChats(rig, duo, 2, 0);
        rig.expect(privacy(rig, said).isEmpty(), "Privacy said " + privacy(rig, said) + " with nothing to say");
    }

    private static void sayAndHear(Rig rig, Duo duo, int heard, String line) {
        rig.client().say(line);
        rig.expect(hears(rig, duo, heard, line), "The server never heard " + line + ". The stand in was asked for "
            + strangers());
    }

    // The server hears a line before the test player is shown it. A case that went straight on
    // would act on a chat the line has not reached yet.
    private static void partnerSays(Rig rig, Duo duo, int heard, String line) {
        duo.partner().ask("chat", line);
        rig.expect(hearsFrom(rig, duo, heard, Partner.NAME, line, ANSWER_TICKS), "The server never heard " + line
            + " from the second player. The stand in was asked for " + strangers());
        rig.until("the test player to be shown " + line, ANSWER_TICKS, mc -> shown(mc, line) != null);
    }

    private static boolean hears(Rig rig, Duo duo, int from, String line) {
        return hears(rig, duo, from, line, ANSWER_TICKS);
    }

    private static boolean hears(Rig rig, Duo duo, int from, String line, int limitTicks) {
        return hearsFrom(rig, duo, from, rig.world().player(), line, limitTicks);
    }

    // The probe writes every chat line the server took with the name of who said it.
    private static boolean hearsFrom(Rig rig, Duo duo, int from, String who, String line, int limitTicks) {
        String wanted = who + " " + line;
        for (int waited = 0; waited <= limitTicks; waited++) {
            if (duo.server().allHeard("chat", from).contains(wanted)) {
                return true;
            }
            rig.ticks(1);
        }
        return false;
    }

    private static void expectChats(Rig rig, Duo duo, int chats, int signed) {
        Map<String, Double> tally = duo.leadTally();
        double heard = tally.getOrDefault(CHATS, 0.0);
        double withSignature = tally.getOrDefault(SIGNED, 0.0);
        rig.note("The server heard " + (int) heard + " chat lines and " + (int) withSignature + " were signed");
        rig.expect(heard == chats, "The server heard " + (int) heard + " chat lines and " + chats + " were sent");
        rig.expect(withSignature == signed, (int) withSignature + " lines were signed and " + signed
            + " were meant to be");
    }

    private static List<String> privacy(Rig rig, int mark) {
        return rig.client().saidSince(mark).stream().filter(line -> line.contains(PRIVACY)).toList();
    }

    private static List<String> strangers() {
        LocalServices services = LocalServices.running();
        return services == null ? List.of() : services.strangers();
    }
}
