package com.jellypudding.offlineclient.modules.misc;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.PacketReceiveEvent;
import com.jellypudding.offlineclient.event.events.PacketSendEvent;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.ChatUtil;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.telemetry.TelemetryEventSender;
import net.minecraft.client.telemetry.TelemetryEventType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

// ClientTelemetryManagerMixin hands every telemetry sender the game opens to gate. Each report
// asks at the moment it would go out and switching the module takes effect at once.
// ClientPacketListenerMixin asks holdsChatSession before the game starts a chat session. A line
// is only signed once there is one.
public final class Privacy extends Module {

    // What a server answers a line it turns down for want of a signature. The game's words for
    // it advise a reconnect that changes nothing.
    private static final String TURNED_DOWN = "chat.disabled.missingProfileKey";
    // A line the server has not refused within this long went through.
    private static final int ANSWER_TICKS = 100;
    // A line it refused waits this long for the chat to be signed.
    private static final int RESEND_TICKS = 600;
    // A server that never tells of a chat session has had this long to take it in.
    private static final int SESSION_TICKS = 40;
    private static final int MOST_LINES = 8;

    private record Line(String words, boolean command, int at) {
    }

    private final BoolSetting logBlocked = new BoolSetting("Log blocked",
        "Writes each blocked report to the game log.", false);
    private final BoolSetting unsignedChat = new BoolSetting("Unsigned chat",
        "Sends your chat unsigned where the server allows it to keep it out of chat reports."
            + " Going unsigned starts from your next join.", true);
    private final BoolSetting signIfForced = new BoolSetting("Sign if forced",
        "Signs your chat once a server refuses an unsigned line and sends that line again. Off keeps it"
            + " unsigned there. The server then refuses your chat lines and the game's own message commands"
            + " such as msg and me whilst plugin commands still run.", true)
        .visibleWhen(unsignedChat::isOn);

    private final AtomicInteger blocked = new AtomicInteger();

    // The visit the fields under it speak of. A server you left is never kept alive.
    private WeakReference<ClientPacketListener> visit = new WeakReference<>(null);
    // True once this server refused an unsigned line. What a server says of itself at the join
    // proves nothing. A plugin may say it only to keep the game's warning away.
    private boolean forced;
    private boolean unsignedWanted;
    // Read on the network thread.
    private volatile boolean held;
    // Unsigned lines the server may still refuse with the oldest first.
    private final Deque<Line> unanswered = new ArrayDeque<>();
    // Lines it did refuse. They go out again once the chat is signed.
    private final Deque<Line> owed = new ArrayDeque<>();
    // When the chat session went out and whether the server has told the players of it. Paper
    // reads a chat line off its main thread and refuses one that overtakes the session.
    private int sessionAt;
    private boolean sessionTaken;
    private int ticks;

    public Privacy() {
        super("Privacy", "Stops usage data reaching Mojang and keeps your chat out of reports where a server"
            + " takes unsigned chat.", Category.MISC);
        addSettings(logBlocked, unsignedChat, signIfForced);
        searchTags("telemetry", "block telemetry", "tracking", "analytics", "usage data", "mojang",
            "chat reports", "unsigned chat", "signed chat", "chat signing", "secure chat");
    }

    // The game sends its first report before the menu ever opens.
    @Override
    public boolean enabledByDefault() {
        return true;
    }

    @Override
    public String getSuffix() {
        return count(blocked.get());
    }

    @Override
    protected void onEnable() {
        settle();
    }

    @Override
    protected void onDisable() {
        settle();
    }

    // A report is stopped whilst the module is on and also before the module list exists. The
    // game sends one at the end of its own start up.
    public static TelemetryEventSender gate(TelemetryEventSender sender) {
        if (sender == TelemetryEventSender.DISABLED) {
            return sender;
        }
        return (type, properties) -> {
            Privacy privacy = Modules.get(Privacy.class);
            if (privacy == null) {
                return;
            }
            if (privacy.isEnabled()) {
                privacy.stopped(type);
            } else {
                sender.send(type, properties);
            }
        };
    }

    // Asked each time the game is about to start a chat session. It is once after a join and
    // again whenever settle asks the game for one. True holds the session back and every line
    // then goes out unsigned.
    public boolean holdsChatSession(ClientPacketListener connection) {
        boolean joined = connection != visit.get();
        if (joined) {
            visit = new WeakReference<>(connection);
            forced = false;
            sessionTaken = false;
            unanswered.clear();
            owed.clear();
        }
        unsignedWanted = wantsUnsigned();
        held = unsignedWanted;
        sessionAt = ticks;
        // A refusal has already said why the signing begins.
        if (!joined && !held && !forced) {
            tell("leaves your chat signed from here on.");
        }
        return held;
    }

    private boolean asksForUnsigned() {
        return isEnabled() && unsignedChat.isOn();
    }

    private boolean wantsUnsigned() {
        return asksForUnsigned() && !(forced && signIfForced.isOn());
    }

    @Subscribe
    private void onTick(TickEvent event) {
        ticks++;
        settle();
        unanswered.removeIf(line -> ticks - line.at() > ANSWER_TICKS);
        sendOwed();
    }

    // A line that goes out unsigned may come back refused.
    @Subscribe
    private void onPacketSend(PacketSendEvent event) {
        if (!held || !mc.isSameThread()) {
            return;
        }
        Line line = switch (event.getPacket()) {
            case ServerboundChatPacket chat -> new Line(chat.message(), false, ticks);
            case ServerboundChatCommandSignedPacket command -> new Line(command.command(), true, ticks);
            default -> null;
        };
        if (line == null) {
            return;
        }
        if (unanswered.size() == MOST_LINES) {
            unanswered.pollFirst();
        }
        unanswered.addLast(line);
    }

    // The refused lines go out again once the server has the chat session that signs them.
    private void sendOwed() {
        ClientPacketListener connection = visited();
        if (connection == null) {
            unanswered.clear();
            owed.clear();
            return;
        }
        owed.removeIf(line -> ticks - line.at() > RESEND_TICKS);
        if (held || !sessionTaken && ticks - sessionAt < SESSION_TICKS) {
            return;
        }
        for (Line line = owed.pollFirst(); line != null; line = owed.pollFirst()) {
            if (line.command()) {
                connection.sendCommand(line.words());
            } else {
                connection.sendChat(line.words());
            }
        }
    }

    private ClientPacketListener visited() {
        ClientPacketListener connection = mc.getConnection();
        return connection != null && connection == visit.get() ? connection : null;
    }

    // Signing can start at any moment. Going unsigned waits for the next join because a server that
    // has your key refuses every unsigned line.
    private void settle() {
        ClientPacketListener connection = visited();
        if (connection == null) {
            held = false;
            return;
        }
        boolean unsigned = wantsUnsigned();
        if (unsigned == unsignedWanted) {
            return;
        }
        unsignedWanted = unsigned;
        if (held && !unsigned) {
            connection.prepareKeyPair();
        } else if (!held && unsigned) {
            tell("sends your chat unsigned from your next join. Until you leave it stays signed because a"
                + " server that has your key refuses unsigned lines.");
        }
    }

    // Fired on the network thread. Only a line Privacy kept unsigned is answered for here.
    @Subscribe
    private void onPacketReceive(PacketReceiveEvent event) {
        if (held && event.getPacket() instanceof ClientboundSystemChatPacket packet && !packet.overlay()
            && packet.content().getContents() instanceof TranslatableContents words
            && TURNED_DOWN.equals(words.getKey())) {
            event.cancel();
            mc.schedule(this::onTurnedDown);
        } else if (event.getPacket() instanceof ClientboundPlayerInfoUpdatePacket info && tellsOfOwnSession(info)) {
            mc.schedule(() -> sessionTaken = true);
        }
    }

    private boolean tellsOfOwnSession(ClientboundPlayerInfoUpdatePacket info) {
        if (!info.actions().contains(ClientboundPlayerInfoUpdatePacket.Action.INITIALIZE_CHAT)) {
            return false;
        }
        for (ClientboundPlayerInfoUpdatePacket.Entry entry : info.entries()) {
            if (entry.chatSession() != null && mc.isLocalPlayer(entry.profileId())) {
                return true;
            }
        }
        return false;
    }

    // The oldest line still unanswered is the one the server refused.
    private void onTurnedDown() {
        if (visited() == null) {
            return;
        }
        Line refused = unanswered.pollFirst();
        boolean news = !forced;
        forced = true;
        settle();
        if (refused != null) {
            owed.addLast(new Line(refused.words(), refused.command(), ticks));
        }
        if (unsignedWanted) {
            ChatUtil.component(line("kept that line unsigned and this server refused it. ").append(signLink()));
        } else if (news) {
            tell("now signs your chat here because this server refused an unsigned line. Signed chat can be"
                + " reported. Sign if forced decides this." + (refused == null ? " Send your line again." : ""));
        } else if (refused == null) {
            tell("could not tell which line this server refused. Send it again.");
        }
    }

    private MutableComponent line(String words) {
        return Component.literal(ChatUtil.from(getName(), words));
    }

    private Component signLink() {
        return ChatUtil.commandLink("§b[Sign my chat]",
            "set " + Setting.idFor(getName()) + " " + signIfForced.id() + " true",
            "Click to switch Sign if forced on in Privacy. Your chat is then signed on servers that refuse"
                + " unsigned chat and that line goes out again. Signed chat can be reported.");
    }

    private void stopped(TelemetryEventType type) {
        // The game drops an optional report itself unless the player opted in to them.
        if (type.isOptIn() && !mc.telemetryOptInExtra()) {
            return;
        }
        blocked.incrementAndGet();
        if (logBlocked.isOn()) {
            OfflineClient.LOG.info("Privacy blocked a {} report", type.id());
        }
    }
}
