package com.jellypudding.offlineclient.rig.duo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Plays the account services a game and a server in online mode ask on this machine alone. It
// lets in whoever asks and hands out chat keys it signs itself. A server pointed at it checks
// those keys the way a real server checks real ones. It allows usage reports and keeps the name
// of each one a game posts. No account is involved and nothing leaves this machine.
public final class LocalServices {

    // The game and the server both read where to ask from this property as they start.
    public static final String ADDRESS_PROPERTY = "minecraft.api.discovery.host";

    private static final String HOST = "127.0.0.1";
    private static final String DISCOVERY = "/discovery";
    private static final String KEYS = "/publickeys";
    private static final String JOIN = "/session/join";
    private static final String VERIFY = "/session/hasJoined";
    private static final String PROFILE = "/session/profile/";
    private static final String CERTIFICATES = "/player/certificates";
    private static final String ATTRIBUTES = "/player/attributes";
    private static final String BLOCK_LIST = "/privacy/blocklist";
    private static final String FRIENDS = "/friends";
    private static final String PRESENCE = "/presence";
    private static final String REPORT = "/player/report";
    private static final String EVENTS = "/events";
    private static final String NAMES = "/profiles/minecraft";
    private static final String NAME = "/users/profiles/minecraft/";
    private static final String BEARER = "Bearer ";
    private static final int KEY_BITS = 2048;
    private static final int OK = 200;
    private static final int NOTHING = 204;
    private static final int REFUSED = 401;
    private static final int NOT_FOUND = 404;
    private static final Duration KEY_LIFE = Duration.ofDays(2);
    private static final Duration KEY_FRESH = Duration.ofDays(1);
    private static final int LINE_LENGTH = 76;

    // What is asked at one address. Null stands for an answer with nothing in it.
    private interface Answer {

        JsonElement to(HttpExchange exchange, String body) throws GeneralSecurityException;
    }

    private static LocalServices running;

    private final HttpServer server;
    private final KeyPair signer;
    private final Map<String, UUID> joins = new ConcurrentHashMap<>();
    private final Map<String, UUID> tokens = new ConcurrentHashMap<>();
    private final Map<String, UUID> names = new ConcurrentHashMap<>();
    private final List<String> strangers = Collections.synchronizedList(new ArrayList<>());
    private final List<String> reports = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Answer> answers = answers();

    private LocalServices() throws IOException, GeneralSecurityException {
        signer = newKeys();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName(HOST), 0), 0);
        server.createContext("/", this::answer);
        server.start();
    }

    // Starts it once. Anything that asks later gets the one that runs.
    public static synchronized LocalServices start() {
        if (running == null) {
            try {
                running = new LocalServices();
            } catch (IOException | GeneralSecurityException e) {
                throw new IllegalStateException("The stand in for the account services did not start", e);
            }
        }
        return running;
    }

    // Null in a run that plays no server in online mode.
    public static synchronized LocalServices running() {
        return running;
    }

    public String address() {
        return base() + DISCOVERY;
    }

    // What was asked that it has no answer for. A case tells these when it fails.
    public List<String> strangers() {
        return List.copyOf(strangers);
    }

    // The names of the usage reports posted since they were last forgotten.
    public List<String> reports() {
        return List.copyOf(reports);
    }

    public void forgetReports() {
        reports.clear();
    }

    private String base() {
        return "http://" + HOST + ":" + server.getAddress().getPort();
    }

    private static KeyPair newKeys() throws GeneralSecurityException {
        KeyPairGenerator maker = KeyPairGenerator.getInstance("RSA");
        maker.initialize(KEY_BITS);
        return maker.generateKeyPair();
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        try {
            JsonElement reply = reply(exchange, path, body);
            if (reply == null) {
                exchange.sendResponseHeaders(NOTHING, -1);
            } else {
                send(exchange, OK, reply.toString());
            }
        } catch (Refusal refusal) {
            send(exchange, refusal.status, "{}");
        } catch (RuntimeException | GeneralSecurityException e) {
            strangers.add(path + " failed with " + e);
            send(exchange, NOT_FOUND, "{}");
        } finally {
            exchange.close();
        }
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private static final class Refusal extends RuntimeException {

        private final int status;

        private Refusal(int status) {
            this.status = status;
        }
    }

    private Map<String, Answer> answers() {
        Map<String, Answer> answers = new HashMap<>();
        answers.put(DISCOVERY, (exchange, body) -> discovery());
        answers.put(KEYS, (exchange, body) -> keys());
        answers.put(JOIN, (exchange, body) -> join(JsonParser.parseString(body).getAsJsonObject()));
        answers.put(VERIFY, (exchange, body) -> verify(query(exchange)));
        answers.put(CERTIFICATES, (exchange, body) -> certificates(
            exchange.getRequestHeaders().getFirst("Authorization")));
        answers.put(ATTRIBUTES, (exchange, body) -> attributes());
        answers.put(BLOCK_LIST, (exchange, body) -> list("blockedProfiles"));
        answers.put(FRIENDS, (exchange, body) -> list("friends", "incomingRequests", "outgoingRequests"));
        answers.put(PRESENCE, (exchange, body) -> list("presence"));
        answers.put(REPORT, (exchange, body) -> new JsonObject());
        answers.put(EVENTS, (exchange, body) -> reported(JsonParser.parseString(body).getAsJsonObject()));
        answers.put(NAMES, (exchange, body) -> known(JsonParser.parseString(body).getAsJsonArray()));
        return answers;
    }

    private JsonElement reply(HttpExchange exchange, String path, String body) throws GeneralSecurityException {
        Answer answer = answers.get(path);
        if (answer != null) {
            return answer.to(exchange, body);
        }
        if (path.startsWith(PROFILE)) {
            return profile(UUID.fromString(dashed(path.substring(PROFILE.length()))));
        }
        if (path.startsWith(NAME)) {
            return known(path.substring(NAME.length()));
        }
        strangers.add(exchange.getRequestMethod() + " " + path);
        throw new Refusal(NOT_FOUND);
    }

    private JsonElement reported(JsonObject posted) {
        for (JsonElement event : posted.getAsJsonArray("events")) {
            reports.add(event.getAsJsonObject().get("name").getAsString());
        }
        return new JsonObject();
    }

    // A name only has an id once a server has asked after the player who joined under it.
    private JsonElement known(JsonArray asked) {
        JsonArray found = new JsonArray();
        for (JsonElement name : asked) {
            UUID id = names.get(name.getAsString().toLowerCase(Locale.ROOT));
            if (id != null) {
                found.add(named(id, name.getAsString()));
            }
        }
        return found;
    }

    private JsonElement known(String name) {
        UUID id = names.get(name.toLowerCase(Locale.ROOT));
        if (id == null) {
            throw new Refusal(NOT_FOUND);
        }
        return named(id, name);
    }

    // The same shape as the real list with every address turned to this machine.
    private JsonObject discovery() {
        JsonObject services = new JsonObject();
        services.add("authentication", endpoints(Map.of("getPublicKeys", KEYS)));
        services.add("session", endpoints(Map.of("join", JOIN, "verify", VERIFY, "getProfileById",
            PROFILE + "{profileId}")));
        services.add("player", endpoints(Map.of("getCertificates", CERTIFICATES, "getAttributes", ATTRIBUTES,
            "updateAttributes", ATTRIBUTES, "getBlocklist", BLOCK_LIST, "getFriends", FRIENDS, "updateFriends",
            FRIENDS, "updatePresence", PRESENCE, "sendReport", REPORT)));
        services.add("profiles", endpoints(Map.of("getManyByName", NAMES, "getByName", NAME + "{name}")));
        services.add("telemetry", endpoints(Map.of("sendEvents", EVENTS)));
        JsonObject whole = new JsonObject();
        whole.addProperty("environment", "rig");
        whole.addProperty("product", "minecraft");
        whole.add("discovery", services);
        return whole;
    }

    private JsonObject endpoints(Map<String, String> paths) {
        JsonObject endpoints = new JsonObject();
        paths.forEach((name, path) -> {
            JsonObject endpoint = new JsonObject();
            endpoint.addProperty("uri", base() + path);
            endpoints.add(name, endpoint);
        });
        JsonObject held = new JsonObject();
        held.add("endpoints", endpoints);
        return held;
    }

    private JsonObject keys() {
        JsonObject key = new JsonObject();
        key.addProperty("publicKey", Base64.getEncoder().encodeToString(signer.getPublic().getEncoded()));
        JsonObject keys = new JsonObject();
        for (String kind : List.of("profilePropertyKeys", "playerCertificateKeys")) {
            JsonArray held = new JsonArray();
            held.add(key);
            keys.add(kind, held);
        }
        return keys;
    }

    // The game tells who it is and which server it is about to join.
    private JsonElement join(JsonObject asked) {
        UUID id = UUID.fromString(dashed(asked.get("selectedProfile").getAsString()));
        joins.put(asked.get("serverId").getAsString(), id);
        tokens.put(asked.get("accessToken").getAsString(), id);
        return null;
    }

    // The server asks whether the player who knocks told the services first. A name only passes
    // for the account it belongs to.
    private JsonElement verify(Map<String, String> asked) {
        UUID id = joins.remove(asked.get("serverId"));
        String name = asked.get("username");
        if (id == null || !id.equals(accountOf(name))) {
            return null;
        }
        names.put(name.toLowerCase(Locale.ROOT), id);
        return named(id, name);
    }

    // A game started with a name and no account takes the id an offline server gives that name.
    // That name is the name of its account here.
    private static UUID accountOf(String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }

    private JsonElement profile(UUID id) {
        for (Map.Entry<String, UUID> known : names.entrySet()) {
            if (known.getValue().equals(id)) {
                return named(id, known.getKey());
            }
        }
        return null;
    }

    private static JsonObject named(UUID id, String name) {
        JsonObject profile = new JsonObject();
        profile.addProperty("id", id.toString().replace("-", ""));
        profile.addProperty("name", name);
        profile.add("properties", new JsonArray());
        profile.add("profileActions", new JsonArray());
        return profile;
    }

    // A fresh pair of chat keys. The signature covers who the keys are for and until when and
    // the public key itself.
    private JsonElement certificates(String authorisation) throws GeneralSecurityException {
        UUID id = authorisation == null || !authorisation.startsWith(BEARER) ? null
            : tokens.get(authorisation.substring(BEARER.length()));
        if (id == null) {
            throw new Refusal(REFUSED);
        }
        KeyPair pair = newKeys();
        Instant now = Instant.ofEpochMilli(System.currentTimeMillis());
        Instant expires = now.plus(KEY_LIFE);
        byte[] key = pair.getPublic().getEncoded();
        byte[] signed = ByteBuffer.allocate(Long.BYTES * 3 + key.length).putLong(id.getMostSignificantBits())
            .putLong(id.getLeastSignificantBits()).putLong(expires.toEpochMilli()).put(key).array();
        Signature signature = Signature.getInstance("SHA1withRSA");
        signature.initSign(signer.getPrivate());
        signature.update(signed);
        JsonObject keys = new JsonObject();
        keys.addProperty("privateKey", pem("RSA PRIVATE KEY", pair.getPrivate().getEncoded()));
        keys.addProperty("publicKey", pem("RSA PUBLIC KEY", key));
        JsonObject reply = new JsonObject();
        reply.add("keyPair", keys);
        reply.addProperty("publicKeySignatureV2", Base64.getEncoder().encodeToString(signature.sign()));
        reply.addProperty("expiresAt", expires.toString());
        reply.addProperty("refreshedAfter", now.plus(KEY_FRESH).toString());
        return reply;
    }

    private static String pem(String kind, byte[] key) {
        String lines = Base64.getMimeEncoder(LINE_LENGTH, "\n".getBytes(StandardCharsets.UTF_8)).encodeToString(key);
        return "-----BEGIN " + kind + "-----\n" + lines + "\n-----END " + kind + "-----\n";
    }

    // A player who may chat and may join servers and is banned from nothing. The game sends its
    // usage reports as it does for any account that has not been told otherwise.
    private static JsonObject attributes() {
        JsonObject privileges = new JsonObject();
        privileges.add("onlineChat", enabled(true));
        privileges.add("multiplayerServer", enabled(true));
        privileges.add("multiplayerRealms", enabled(false));
        privileges.add("telemetry", enabled(true));
        privileges.add("optionalTelemetry", enabled(false));
        JsonObject banned = new JsonObject();
        banned.add("bannedScopes", new JsonObject());
        JsonObject attributes = new JsonObject();
        attributes.add("privileges", privileges);
        attributes.add("profanityFilterPreferences", enabled(false));
        attributes.add("banStatus", banned);
        return attributes;
    }

    private static JsonObject enabled(boolean on) {
        JsonObject toggle = new JsonObject();
        toggle.addProperty("enabled", on);
        return toggle;
    }

    private static JsonObject list(String... kinds) {
        JsonObject lists = new JsonObject();
        for (String kind : kinds) {
            lists.add(kind, new JsonArray());
        }
        return lists;
    }

    private static Map<String, String> query(HttpExchange exchange) {
        Map<String, String> asked = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null) {
            for (String pair : query.split("&")) {
                int split = pair.indexOf('=');
                if (split > 0) {
                    asked.put(pair.substring(0, split), URLDecoder.decode(pair.substring(split + 1),
                        StandardCharsets.UTF_8));
                }
            }
        }
        return asked;
    }

    // The services write an id without its dashes.
    private static String dashed(String id) {
        return id.contains("-") ? id : id.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5");
    }
}
