package pro.mrpc.ctrader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.fasterxml.jackson.annotation.JsonValue;
import io.grpc.Context;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import io.grpc.stub.StreamObserver;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * One CTrader account on the MetaRPC cloud: one method per API call. Every method blocks until the answer is there, and the class may be used
 * from several threads. Reads are retried when the service is briefly unavailable. Trading calls are sent exactly once
 * (see {@link TradeOutcomeUnknownException}).
 *
 * <p>An open connection costs money until {@link #disconnect()}, at least for the first hour. {@link #close()} and the end of the program do not
 * stop it. Call {@link #disconnectAll()} in a {@code finally} block and in a shutdown hook (Java skips {@code finally} on Ctrl+C).
 *
 * <p>Every operation and every stream stays on the connection it started on, also when {@link #connect} opens another one meanwhile.
 */
public final class CTraderAccount implements AutoCloseable {

    /** Production gRPC endpoint. */
    public static final String DEFAULT_SERVER = "ct.mrpc.pro:443";

    private static final Metadata.Key<String> API_KEY_HEADER = Metadata.Key.of("apikey", Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> ID_HEADER = Metadata.Key.of("id", Metadata.ASCII_STRING_MARSHALLER);
    private static final Pattern GUID = Pattern.compile("[0-9a-fA-F]{8}(-?)[0-9a-fA-F]{4}\\1[0-9a-fA-F]{4}\\1[0-9a-fA-F]{4}\\1[0-9a-fA-F]{12}");
    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]{8,100}");
    private static final Pattern LOCAL = Pattern.compile("(?:localhost|127\\.0\\.0\\.1|\\[::1])(?::\\d+)?");
    private static final Empty NOTHING = Empty.getDefaultInstance();
    private static final int READ_ATTEMPTS = 3;
    private static final int MAX_STREAM_SYMBOLS = 20;
    static final int PING_SECONDS = 20;
    static final int PING_TIMEOUT_SECONDS = 10;
    private static final Duration LONGEST_CALL = Duration.ofHours(1);
    private static final Duration LONGEST_WAIT = Duration.ofHours(24);
    private static final Duration DISCONNECT_LIMIT = Duration.ofSeconds(10);
    private static final Duration LONGEST_CONNECT_WAIT = Duration.ofSeconds(35);
    private static final long NOT_FOUND_PAUSE_MS = 250;
    private static final int REMEMBERED_TRADES = 10_000;
    private static final int MAX_MESSAGE_BYTES = 100 * 1024 * 1024;

    private final transient String grpcServer;
    private final transient String apiKey;
    private final transient String chosenId;
    private final transient ManagedChannel channel;
    private final transient AuthenticationGrpc.AuthenticationBlockingStub auth;
    private final transient ConnectionGrpc.ConnectionBlockingStub connection;
    private final transient AccountHelperGrpc.AccountHelperBlockingStub account;
    private final transient MarketInfoGrpc.MarketInfoBlockingStub market;
    private final transient TradingHelperGrpc.TradingHelperBlockingStub trading;
    private final transient QuoteHistoryGrpc.QuoteHistoryBlockingStub history;
    private final transient SubscriptionServiceGrpc.SubscriptionServiceStub streams;
    private final transient CapabilitiesGrpc.CapabilitiesBlockingStub capabilities;

    private transient volatile String id;
    private transient volatile String grantId = "";
    private transient volatile List<ProviderAccount> accounts = List.of();
    private transient volatile Duration callTimeout = Duration.ofSeconds(30);
    private transient volatile StreamListener streamReconnecting = (stream, reason) -> { };
    /** The code of a call on a closed account object. Nothing was sent. */
    static final String CLIENT_CLOSED = "CLIENT_CLOSED";

    private transient volatile boolean closed;

    /** A stream without an event for this long is dropped and subscribed again. Changed by tests only. */
    transient volatile Duration streamSilence = Duration.ofSeconds(45);

    private final transient Set<String> connectionIds = Collections.synchronizedSet(new LinkedHashSet<>());
    /** Connection ids of Connect calls that lost their answer, by grant and account: repeating the call with the same id opens no second one. */
    private final transient Map<String, String> lostConnects = new ConcurrentHashMap<>();
    /** Where each trade was sent: operation and request id, then connection. The same request id may be used on several connections. */
    private final transient Map<String, Map<String, Sent>> sent = new LinkedHashMap<>() {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Map<String, Sent>> eldest) {
            return size() > REMEMBERED_TRADES;
        }
    };
    /** Which account each connection id belongs to right now. */
    private final transient Map<String, Binding> bindings = new HashMap<>();

    /** A trade that was sent: whether it is an order that rests until the price is reached (null: not known), and the answers it got. */
    private static final class Sent {
        Boolean resting;
        final List<WeakReference<Command>> answers = new ArrayList<>();
    }

    private static final class Binding {
        long serial;
        long connects;
        String account;
        String connecting;
        boolean doubt; // a Connect to another account got no clear answer
    }

    /** Connect calls that were sent and have no answer yet, by id. Guarded by bindings. */
    private final transient Set<String> connecting = new HashSet<>();
    /** Ids of Connect calls without a clear answer: they may still open, so "not found" is not believed at once. */
    private final transient Set<String> unclear = ConcurrentHashMap.newKeySet();
    /** How long "not found" must last after an unclear Connect. Changed by tests only. */
    transient volatile Duration notFoundWait = Duration.ofSeconds(5);

    /** One Connect under way. The caller may stop waiting for it; the call itself goes on. Guarded by bindings. */
    private static final class Attempt {
        boolean answered;
        boolean abandoned;
    }

    /** Where the browser sign-in talks to, and how long it waits between two questions. Changed by tests only. */
    transient String restBase;
    transient Duration signInPoll = Duration.ofSeconds(2);

    /** API key from MRPC_API_KEY (else TRIAL), production endpoint. No network call is made. */
    public CTraderAccount() {
        this(null, null, null);
    }

    /** Production endpoint. A null or blank key means MRPC_API_KEY, else TRIAL. No network call is made. */
    public CTraderAccount(String apiKey) {
        this(apiKey, null, null);
    }

    /** Another endpoint, see {@link #CTraderAccount(String, String, String)}. No network call is made. */
    public CTraderAccount(String apiKey, String grpcServer) {
        this(apiKey, grpcServer, null);
    }

    /**
     * Creates the client. No network call is made.
     *
     * @param apiKey     MetaRPC API key; null or blank means MRPC_API_KEY, else TRIAL
     * @param grpcServer {@code host:port}; null means {@link #DEFAULT_SERVER}. Always TLS, except {@code http://} to this computer for tests.
     * @param id         a connection id (GUID) to use the same connection on every run; null makes a new one for every Connect. A trial
     *                   ignores it: the service chooses the ids of trial connections.
     */
    public CTraderAccount(String apiKey, String grpcServer, String id) {
        this(apiKey, grpcServer, id, null);
    }

    /** On a given channel (tests: an in-process channel). Null builds the TLS channel. */
    CTraderAccount(String apiKey, String grpcServer, String id, ManagedChannel channel) {
        this.apiKey = resolveKey(apiKey, System.getenv("MRPC_API_KEY"));
        boolean plaintext = isPlaintext(grpcServer);
        this.grpcServer = resolveServer(grpcServer);
        if (id != null && !id.isEmpty() && !GUID.matcher(id).matches()) {
            throw new IllegalArgumentException("The connection id must be a GUID.");
        }
        this.id = id == null ? "" : canonical(id);
        this.chosenId = this.id;
        this.restBase = (plaintext ? "http://" : "https://") + this.grpcServer;
        NettyChannelBuilder builder = NettyChannelBuilder.forTarget(this.grpcServer);
        this.channel = channel != null ? channel : configure(plaintext ? builder.usePlaintext() : builder.useTransportSecurity()).build();
        this.auth = AuthenticationGrpc.newBlockingStub(this.channel);
        this.connection = ConnectionGrpc.newBlockingStub(this.channel);
        this.account = AccountHelperGrpc.newBlockingStub(this.channel);
        this.market = MarketInfoGrpc.newBlockingStub(this.channel);
        this.trading = TradingHelperGrpc.newBlockingStub(this.channel);
        this.history = QuoteHistoryGrpc.newBlockingStub(this.channel);
        this.streams = SubscriptionServiceGrpc.newStub(this.channel);
        this.capabilities = CapabilitiesGrpc.newBlockingStub(this.channel);
    }

    /**
     * Channel settings. gRPC for Java retries by itself unless told not to: it re-sends a call the server refused before handling it, and it
     * follows any retry policy in a service config, which can also arrive over DNS. A re-sent OrderSend is a second order, so both are off.
     * The only retries are the ones in this class, for reads, and trading calls never go through them. gRPC follows no redirects either.
     */
    static <B extends ManagedChannelBuilder<?>> B configure(B builder) {
        return configure(builder, PING_SECONDS, PING_TIMEOUT_SECONDS);
    }

    static <B extends ManagedChannelBuilder<?>> B configure(B builder, int pingSeconds, int pingTimeoutSeconds) {
        builder.disableRetry();
        builder.disableServiceConfigLookUp();
        builder.maxInboundMessageSize(MAX_MESSAGE_BYTES);
        // A dead network link sends no goodbye. The ping finds it, so that streams and calls do not wait for ever.
        builder.keepAliveTime(pingSeconds, TimeUnit.SECONDS);
        builder.keepAliveTimeout(pingTimeoutSeconds, TimeUnit.SECONDS);
        return builder;
    }

    /** Argument, else environment, else TRIAL; a blank value never reaches the service. */
    static String resolveKey(String given, String fromEnvironment) {
        String key = given != null && !given.isBlank() ? given : fromEnvironment != null && !fromEnvironment.isBlank() ? fromEnvironment : "TRIAL";
        key = key.trim();
        if (!key.chars().allMatch(c -> c >= 0x20 && c < 0x7f)) {
            throw new IllegalArgumentException("The API key may only hold printable ASCII characters.");
        }
        return key;
    }

    private static boolean isPlaintext(String given) {
        return given != null && given.trim().regionMatches(true, 0, "http://", 0, 7);
    }

    /** {@code host:port} without a scheme. Plaintext is for a test service on this computer only: elsewhere it would show the key to the network. */
    static String resolveServer(String given) {
        String server = given == null || given.isBlank() ? DEFAULT_SERVER : given.trim();
        boolean plaintext = isPlaintext(server);
        if (plaintext) {
            server = server.substring(7);
        } else if (server.regionMatches(true, 0, "https://", 0, 8)) {
            server = server.substring(8);
        }
        while (server.endsWith("/")) {
            server = server.substring(0, server.length() - 1);
        }
        if (plaintext && !LOCAL.matcher(server).matches()) {
            throw new IllegalArgumentException("http:// is only for this computer. Use host:port or https://host:port.");
        }
        return server;
    }

    /** The gRPC endpoint this account talks to, {@code host:port}. */
    public String getGrpcServer() {
        return grpcServer;
    }

    /** The MetaRPC API key in use. */
    public String getApiKey() {
        return apiKey;
    }

    /** True when no API key was given: a short trial on the shared TRIAL key. Never trade with it unattended. */
    public boolean isTrial() {
        return apiKey.equals("TRIAL");
    }

    /** The connection id of the newest {@link #connect}; empty before that unless one was given to the constructor. */
    public String getId() {
        return id;
    }

    /**
     * All connections this object opened, or sent anything on under the id you gave it, and did not disconnect, oldest first. Connecting again does not close the earlier connection: each
     * stays open, and costs money, until {@link #disconnect(String)}. A Connect that lost its answer is in the list too, because it may be open.
     */
    public List<String> getConnectionIds() {
        synchronized (connectionIds) {
            return List.copyOf(connectionIds);
        }
    }

    /** The grant from the last sign-in, or an empty string. */
    public String getGrantId() {
        return grantId;
    }

    /** The broker accounts the last sign-in returned. Let the user choose one. */
    public List<ProviderAccount> getAccounts() {
        return accounts;
    }

    /** Time limit of one ordinary call (30 seconds at first). */
    public Duration getCallTimeout() {
        return callTimeout;
    }

    /** Sets the time limit of one ordinary call: 1 millisecond to 1 hour. */
    public void setCallTimeout(Duration callTimeout) {
        if (callTimeout == null || callTimeout.compareTo(Duration.ofMillis(1)) < 0 || callTimeout.compareTo(LONGEST_CALL) > 0) {
            throw new IllegalArgumentException("The timeout must be 1 millisecond to 1 hour.");
        }
        this.callTimeout = callTimeout;
    }

    /** Refuses a waiting time that is missing, negative or more than a day. Zero means "ask once". */
    static Duration checkWait(Duration wait) {
        if (wait == null || wait.isNegative() || wait.compareTo(LONGEST_WAIT) > 0) {
            throw new IllegalArgumentException("The waiting time must be 0 to 24 hours.");
        }
        return wait;
    }

    /**
     * Called each time a stream lost the service and is about to subscribe again, on the thread that reads the stream. What it throws is
     * ignored. Null switches it off.
     */
    public void setStreamReconnecting(StreamListener listener) {
        this.streamReconnecting = listener == null ? (stream, reason) -> { } : listener;
    }

    // ---------------------------------------------------------------- sign-in

    /** Signs in with a Spotware Open API access token only. The service cannot renew it: sign in again when it has run out. */
    public AuthenticationReply authenticateWithTokens(String accessToken) {
        return authenticate(AuthenticationRequest.newBuilder().setAccessToken(accessToken).build());
    }

    /**
     * Signs in with Spotware Open API tokens. <b>This uses up the refresh token</b>: the service exchanges both for new ones at once and keeps
     * those, so your copies stop working. Keep {@link #getGrantId()} and use {@link #connect(String, String)} the next time.
     */
    public AuthenticationReply authenticateWithTokens(String accessToken, String refreshToken) {
        return authenticate(AuthenticationRequest.newBuilder().setAccessToken(accessToken).setRefreshToken(refreshToken).build());
    }

    /**
     * Starts a browser sign-in. Open {@link CTraderSignIn#authorizeUrl()} in the browser of the person who owns the account, then call
     * {@link #completeBrowserSignIn(CTraderSignIn)}. Never send the URL to somebody else.
     */
    public CTraderSignIn beginBrowserSignIn() {
        JsonObject json = rest("POST", "/OAuth/Begin", "{\"returnUrl\":\"https://mrpc.pro/my\"}", callTimeout);
        CTraderSignIn signIn = new CTraderSignIn(text(json, "authorizeUrl"), text(json, "state"));
        if (!signIn.authorizeUrl().startsWith("https://") || signIn.state().isEmpty()) {
            throw new ApiException("BAD_RESPONSE", "The sign-in answer has no usable address.", Status.Code.UNKNOWN, null);
        }
        return signIn;
    }

    /** {@link #completeBrowserSignIn(CTraderSignIn, Duration)} with ten minutes. */
    public List<ProviderAccount> completeBrowserSignIn(CTraderSignIn signIn) {
        return completeBrowserSignIn(signIn, Duration.ofMinutes(10));
    }

    /**
     * Waits until the person finished the browser sign-in. Show them the returned accounts and let them choose one before connecting.
     * Short network and service failures do not end the wait. When the time is over it throws the last answer, normally code OAUTH_PENDING;
     * it may then be called again with the same sign-in. A final OAUTH_ code, for example OAUTH_ACCESS_DENIED, ends it at once.
     */
    public List<ProviderAccount> completeBrowserSignIn(CTraderSignIn signIn, Duration timeout) {
        long until = System.nanoTime() + checkWait(timeout).toNanos();
        while (true) {
            long left = until - System.nanoTime();
            try {
                Duration wait = Duration.ofNanos(Math.max(Duration.ofSeconds(1).toNanos(), Math.min(left, callTimeout.toNanos())));
                return signedIn(rest("GET", "/OAuth/Result?state=" + URLEncoder.encode(signIn.state(), StandardCharsets.UTF_8), null, wait));
            } catch (ApiException e) {
                if (!keepWaitingForSignIn(e) || until - System.nanoTime() <= 0) {
                    throw e;
                }
            }
            pause(Math.max(1, Math.min(signInPoll.toMillis(), TimeUnit.NANOSECONDS.toMillis(until - System.nanoTime()))));
        }
    }

    private static boolean keepWaitingForSignIn(ApiException e) {
        if (e.getCode().startsWith("OAUTH_")) {
            return e.getCode().equals("OAUTH_PENDING");
        }
        Status.Code code = e.getStatusCode();
        return code == Status.Code.UNAVAILABLE || code == Status.Code.DEADLINE_EXCEEDED || code == Status.Code.RESOURCE_EXHAUSTED;
    }

    private List<ProviderAccount> signedIn(JsonObject json) {
        if (text(json, "grantId").isEmpty()) {
            throw new ApiException("BAD_RESPONSE", "The sign-in answer has no grant.", Status.Code.UNKNOWN, null);
        }
        List<ProviderAccount> found = new ArrayList<>();
        JsonElement list = json.get("accounts");
        if (list != null && list.isJsonArray()) {
            for (JsonElement element : list.getAsJsonArray()) {
                JsonObject a = element.getAsJsonObject();
                found.add(ProviderAccount.newBuilder().setAccountId(text(a, "accountId")).setAccountNumber(text(a, "accountNumber"))
                        .setName(text(a, "name")).setCurrency(text(a, "currency")).setLive(text(a, "live").equals("true")).build());
            }
        }
        grantId = text(json, "grantId");
        accounts = List.copyOf(found);
        return accounts;
    }

    private static String text(JsonObject json, String name) {
        JsonElement value = json.get(name);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    /** Created on first use: most programs never sign in through the browser. */
    private static final class Http {
        static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NEVER).build(); // the key must not follow a redirect to another host
    }

    private JsonObject rest(String method, String path, String body, Duration timeout) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(restBase + path)).timeout(timeout)
                .header("APIKey", apiKey).header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body)).build();
        // The timeout of a HttpRequest ends with the headers, so a stalled body would wait for ever. This limit covers everything.
        CompletableFuture<HttpResponse<String>> exchange = Http.CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> response;
        try {
            response = exchange.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            exchange.cancel(true);
            throw new ApiException("DEADLINE_EXCEEDED", "The sign-in request did not get an answer in time.", Status.Code.DEADLINE_EXCEEDED, e);
        } catch (ExecutionException e) {
            throw new ApiException("UNAVAILABLE", "The sign-in request did not get an answer: " + e.getCause().getClass().getSimpleName(), Status.Code.UNAVAILABLE, e.getCause());
        } catch (InterruptedException e) {
            exchange.cancel(true);
            throw interrupted(e);
        }
        JsonObject json = parse(response.body());
        if (response.statusCode() / 100 == 2) {
            if (json == null) {
                throw new ApiException("BAD_RESPONSE", "The sign-in answer is not JSON.", Status.Code.UNKNOWN, null);
            }
            return json;
        }
        JsonObject error = json != null && json.get("error") != null && json.get("error").isJsonObject() ? json.getAsJsonObject("error") : new JsonObject();
        String fallback = "HTTP_" + response.statusCode();
        String reason = text(error, "reason");
        String message = text(error, "message");
        throw new ApiException(reason.isEmpty() ? fallback : reason, message.isEmpty() ? fallback : message, restStatus(response.statusCode()), null);
    }

    private static Status.Code restStatus(int http) {
        switch (http) {
            case 400: return Status.Code.INVALID_ARGUMENT;
            case 401: return Status.Code.UNAUTHENTICATED;
            case 403: return Status.Code.PERMISSION_DENIED;
            case 404: return Status.Code.NOT_FOUND;
            case 409: return Status.Code.ALREADY_EXISTS;
            case 422: return Status.Code.FAILED_PRECONDITION;
            case 429: return Status.Code.RESOURCE_EXHAUSTED;
            case 501: return Status.Code.UNIMPLEMENTED;
            case 502:
            case 503: return Status.Code.UNAVAILABLE;
            case 504: return Status.Code.DEADLINE_EXCEEDED;
            default: return Status.Code.UNKNOWN;
        }
    }

    private static JsonObject parse(String body) {
        try {
            JsonElement json = JsonParser.parseString(body);
            return json.isJsonObject() ? json.getAsJsonObject() : null;
        } catch (JsonParseException e) {
            return null;
        }
    }

    /** The raw sign-in call. Fills {@link #getGrantId()} and {@link #getAccounts()}. Not retried. */
    public AuthenticationReply authenticate(AuthenticationRequest request) {
        refuseIfStopped(null);
        AuthenticationReply reply = once(auth, Link.unchecked(""), s -> s.authenticate(request));
        grantId = reply.getGrantId();
        accounts = List.copyOf(reply.getAccountsList());
        return reply;
    }

    /** {@link #connect(String, String)} with the last sign-in. */
    public ConnectionData connect(String accountId) {
        return connect(accountId, null);
    }

    /**
     * Opens one account of a grant (null: of the last sign-in) and makes it the current connection. Not retried.
     *
     * <p>The connection costs money until {@link #disconnect()}. An earlier connection stays open; see {@link #getConnectionIds()}. When the
     * answer is lost, calling this again with the same account and grant asks for the same connection and opens no second one.
     */
    public ConnectionData connect(String accountId, String grantId) {
        needId(accountId, "account");
        refuseIfStopped(null);
        String grant = grantId != null ? grantId : this.grantId;
        String key = grant + "\n" + accountId;
        String earlier = chosenId.isEmpty() ? lostConnects.remove(key) : null;
        String wanted = !chosenId.isEmpty() ? chosenId : earlier != null ? earlier : UUID.randomUUID().toString();
        synchronized (bindings) {
            try {
                while (connecting.contains(wanted)) { // an earlier one with this id that somebody stopped waiting for
                    bindings.wait();
                }
            } catch (InterruptedException e) {
                if (earlier != null) {
                    lostConnects.put(key, earlier);
                }
                throw interrupted(e);
            }
            connecting.add(wanted);
        }
        // On its own thread: a stop of the caller must not cancel a Connect that was sent. The service could finish it all the same, after a
        // Disconnect that came too early, and the connection would stay open and cost money.
        Attempt attempt = new Attempt();
        FutureTask<ConnectionData> call = new FutureTask<>(Context.ROOT.wrap(() -> {
            try {
                return connectNow(accountId, grant, key, earlier, wanted, attempt);
            } finally {
                synchronized (bindings) {
                    connecting.remove(wanted);
                    bindings.notifyAll();
                }
            }
        }));
        Thread worker = new Thread(call, "mrpc-ctrader-connect");
        worker.setDaemon(true);
        worker.start();
        try {
            return call.get();
        } catch (InterruptedException e) {
            synchronized (bindings) {
                attempt.abandoned = !attempt.answered;
                if (attempt.abandoned && chosenId.isEmpty() && !isTrial()) {
                    lostConnects.put(key, wanted);
                }
            }
            Thread.currentThread().interrupt();
            throw new ApiException("CANCELLED", "The thread was interrupted during Connect. The connection may be open and cost money: disconnect it.", Status.Code.CANCELLED, e,
                    null, isTrial() ? null : wanted);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof ApiException refused) {
                throw refused;
            }
            throw new ApiException("INTERNAL", "Connect failed: " + e.getCause(), Status.Code.INTERNAL, e.getCause(), null, isTrial() ? null : wanted);
        }
    }

    private ConnectionData connectNow(String accountId, String grant, String key, String earlier, String wanted, Attempt attempt) {
        // In the list before it is sent: from then on it may be open and cost money. A trial gets its id from the service.
        boolean added = !isTrial() && connectionIds.add(wanted);
        ConnectRequest request = ConnectRequest.newBuilder().setGrantId(grant).setAccountId(accountId).build();
        ServerAnswer answer = new ServerAnswer();
        ConnectionData data;
        bindConnecting(wanted, accountId);
        try {
            data = timed(withHeaders(connection, wanted), callTimeout).withInterceptors(answer).connect(request).getData();
            data = data.toBuilder().setId(canonical(data.getId())).build();
            if (data.getId().isEmpty()) {
                throw Status.UNKNOWN.withDescription("The answer was empty.").asRuntimeException();
            }
        } catch (RuntimeException error) {
            StatusRuntimeException e = error instanceof StatusRuntimeException s ? s : Status.UNKNOWN.withDescription("an error inside the SDK").withCause(error).asRuntimeException();
            connectSoon();
            ApiException failed = ApiException.from(e, null, isTrial() ? null : wanted);
            boolean refused = answer.isRefusal(e.getStatus());
            if (!refused && !isTrial()) {
                unclear.add(wanted);
            }
            bindFailed(wanted, accountId, refused);
            synchronized (bindings) {
                attempt.answered = true;
                if (refused) {
                    if (added && !unclear.contains(wanted)) {
                        connectionIds.remove(wanted); // only what this call put there: an earlier connection with this id may be open
                    }
                    if (attempt.abandoned) {
                        lostConnects.remove(key, wanted);
                    }
                    if (earlier != null && !failed.getCode().startsWith("CONNECTION_ID_")) {
                        lostConnects.put(key, earlier); // this refusal says nothing about the earlier call
                    }
                } else if (chosenId.isEmpty() && !isTrial()) {
                    lostConnects.put(key, wanted);
                }
            }
            throw failed;
        }
        connectionIds.add(data.getId());
        unclear.remove(data.getId());
        if (added && !data.getId().equals(wanted)) {
            connectionIds.remove(wanted);
        }
        synchronized (bindings) {
            bindings.get(wanted).connecting = null;
            bind(data.getId(), accountId);
            bindings.get(data.getId()).connects++;
            attempt.answered = true;
            if (!attempt.abandoned) { // else the caller was told that it did not work: the current connection stays as it is
                this.grantId = grant;
                id = data.getId();
            }
        }
        return data;
    }

    /** The service said which account this id belongs to. What was started when that was not so must not go on. Call it with the lock. */
    private void bind(String connectionId, String accountId) {
        Binding b = bindings.computeIfAbsent(connectionId, k -> new Binding());
        if (!accountId.equals(b.account)) {
            b.serial++;
            b.account = accountId;
        }
        b.doubt = false;
    }

    private void bindConnecting(String connectionId, String accountId) {
        synchronized (bindings) {
            bindings.computeIfAbsent(connectionId, k -> new Binding()).connecting = accountId;
        }
    }

    private void bindFailed(String connectionId, String accountId, boolean refused) {
        synchronized (bindings) {
            Binding b = bindings.get(connectionId);
            b.connecting = null;
            if (!refused && !accountId.equals(b.account)) {
                b.serial++; // it may belong to the other account now
                b.account = null;
                b.doubt = true;
            }
        }
    }

    private void unbind(String connectionId) {
        synchronized (bindings) {
            Binding b = bindings.computeIfAbsent(connectionId, k -> new Binding());
            b.serial++;
            b.account = null;
            b.doubt = false;
        }
    }

    /** The current connection, as it is now. */
    Link link() {
        synchronized (bindings) {
            Binding b = bindings.get(id);
            return b == null ? new Link(id, 0, 0) : new Link(id, b.serial, b.connects);
        }
    }

    /** Refuses to go on when the connection was closed, or its id went to another account, since the operation started. */
    private void check(Link link) {
        if (link.serial() < 0) {
            return;
        }
        synchronized (bindings) {
            Binding b = bindings.get(link.id());
            boolean changing = b != null && (b.doubt || b.connecting != null && !b.connecting.equals(b.account));
            if (changing || (b == null ? 0 : b.serial) != link.serial()) {
                throw new ApiException("CONNECTION_CHANGED", "CONNECTION_CHANGED: the connection this started on was closed, or belongs or may belong to another account now. Nothing was sent. Connect again.",
                        Status.Code.FAILED_PRECONDITION, null);
            }
        }
    }

    /** Nothing new is sent for a thread that was told to stop: gRPC would send the request first and cancel it then. */
    private void refuseIfStopped(String clientRequestId) {
        if (Thread.currentThread().isInterrupted()) {
            throw new ApiException("CANCELLED", "The thread was interrupted. Nothing was sent.", Status.Code.CANCELLED, null, clientRequestId, null);
        }
        refuseIfClosed(clientRequestId);
    }

    /** Nothing is sent after close(): gRPC would answer UNAVAILABLE, which looks like a lost answer. */
    private void refuseIfClosed(String clientRequestId) {
        if (closed) {
            throw new ApiException(CLIENT_CLOSED, "CLIENT_CLOSED: the account object was closed. Nothing was sent.", Status.Code.CANCELLED, null, clientRequestId, null);
        }
    }

    /** Checks the connection named by {@link #getId()} without opening a new one. {@link #disconnectAll()} closes it too. */
    public ConnectionReply connectByToken() {
        Link link = link();
        used(link.id());
        ConnectionReply reply = read(connection, Link.unchecked(link.id()), s -> s.connectByToken(NOTHING));
        ConnectionData data = reply.getData();
        connectionIds.add(link.id());
        if (!data.getAccountId().isEmpty() && data.getId().equals(link.id())) {
            synchronized (bindings) {
                Binding b = bindings.get(link.id());
                if (b == null) { // never known until now, and nothing happened to it: what runs on it may go on
                    b = new Binding();
                    b.account = data.getAccountId();
                    bindings.put(link.id(), b);
                } else {
                    bind(link.id(), data.getAccountId());
                }
            }
        }
        return reply;
    }

    /** Checks the broker link of the connection and repairs it when needed. Nothing is sent to the market. */
    public ReconnectReply reconnect() {
        return reconnect(false);
    }

    /** Repairs the broker link; {@code force} rebuilds it even when it is alive. Nothing is sent to the market. */
    public ReconnectReply reconnect(boolean force) {
        ReconnectRequest.Builder request = ReconnectRequest.newBuilder();
        if (force) {
            request.setForceReconnection(true);
        }
        Link link = link();
        used(link.id());
        ReconnectReply reply = once(connection, link, s -> s.reconnect(request.build()));
        connectionIds.add(link.id());
        return reply;
    }

    /** Closes the current connection, which stops its cost. Open positions and orders stay at the broker. */
    public void disconnect() {
        disconnect(id);
    }

    /**
     * Closes one connection of {@link #getConnectionIds()}. Open positions and orders stay at the broker. It works also when the
     * calling thread is interrupted. It waits for a Connect with this id that is under way, and after a Connect without a clear answer it
     * believes "not found" only when that lasts 5 seconds.
     */
    public void disconnect(String anyId) {
        String connectionId = needConnectionId(anyId);
        boolean interrupted = waitForConnects(connectionId);
        try {
            interrupted |= finish(start(() -> disconnectNow(connectionId)), disconnectUntil());
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Closes every connection of {@link #getConnectionIds()}, which stops their cost. It goes on after an error. Use it in a {@code finally}
     * block and in a shutdown hook: it works also when the calling thread is interrupted.
     *
     * @return the ids that could not be closed; empty when all are closed. They may still be open and cost money.
     */
    public List<String> disconnectAll() {
        boolean interrupted = waitForConnects(null);
        List<String> failed = new ArrayList<>();
        Map<String, FutureTask<Void>> all = new LinkedHashMap<>();
        for (String connectionId : getConnectionIds()) {
            all.put(connectionId, start(() -> disconnectNow(connectionId))); // all at once: one that hangs must not use up the time of the others
        }
        long until = disconnectUntil();
        for (Map.Entry<String, FutureTask<Void>> one : all.entrySet()) {
            try {
                interrupted |= finish(one.getValue(), until);
            } catch (ApiException e) {
                interrupted |= Thread.interrupted();
                if (!e.getCode().equals("TERMINAL_INSTANCE_NOT_FOUND")) {
                    failed.add(one.getKey());
                }
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
        return failed;
    }

    /**
     * A Disconnect must not overtake a Connect: it would find nothing, and the Connect would open the connection after it. So wait until the
     * Connect is answered, whoever stopped waiting for it. It ends by its own time limit.
     *
     * @param connectionId only this one, or null for all
     * @return true when the waiting thread was interrupted; the wait goes on all the same
     */
    private boolean waitForConnects(String connectionId) {
        boolean interrupted = false;
        long until = System.nanoTime() + LONGEST_CONNECT_WAIT.toNanos();
        synchronized (bindings) {
            while ((connectionId == null ? !connecting.isEmpty() : connecting.contains(connectionId)) && until - System.nanoTime() > 0) {
                try {
                    bindings.wait(Math.max(1, TimeUnit.NANOSECONDS.toMillis(until - System.nanoTime())));
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        return interrupted;
    }

    /** One call, the time "not found" must last, and a little more. */
    private long disconnectUntil() {
        return System.nanoTime() + DISCONNECT_LIMIT.plus(notFoundWait).plusSeconds(2).toNanos();
    }

    private void disconnectNow(String connectionId) {
        long notFoundSince = 0;
        while (true) {
            synchronized (bindings) {
                if (connecting.contains(connectionId)) {
                    throw new ApiException("DEADLINE_EXCEEDED", "A Connect with this id is still under way. Disconnect again later.", Status.Code.DEADLINE_EXCEEDED, null, null, connectionId);
                }
            }
            try {
                once(connection, Link.unchecked(connectionId), DISCONNECT_LIMIT, s -> s.disconnect(NOTHING));
                unclear.remove(connectionId);
                unbind(connectionId);
                connectionIds.remove(connectionId);
                return;
            } catch (ApiException e) {
                boolean gone = e.getCode().equals("TERMINAL_INSTANCE_NOT_FOUND");
                if (gone && unclear.contains(connectionId)) {
                    // A Connect without a clear answer may still open it. Closed only when it stays like this.
                    notFoundSince = notFoundSince == 0 ? System.nanoTime() : notFoundSince;
                    if (System.nanoTime() - notFoundSince < notFoundWait.toNanos()) {
                        pause(NOT_FOUND_PAUSE_MS);
                        continue;
                    }
                }
                if (gone) {
                    unclear.remove(connectionId);
                    connectionIds.remove(connectionId);
                }
                if (gone || !e.hasReason()) {
                    unbind(connectionId); // it is closed, or it may be
                }
                throw e;
            }
        }
    }

    /** Starts a call on its own thread, so that neither an interrupt nor a cancelled gRPC context of the caller can stop it. */
    private static FutureTask<Void> start(Runnable call) {
        FutureTask<Void> task = new FutureTask<>(Context.ROOT.wrap(call), null);
        Thread worker = new Thread(task, "mrpc-ctrader-disconnect");
        worker.setDaemon(true);
        worker.start();
        return task;
    }

    /** Waits for it. True when the waiting thread was interrupted; the wait goes on all the same. */
    private static boolean finish(FutureTask<Void> task, long until) {
        boolean interrupted = false;
        while (true) {
            try {
                task.get(Math.max(1, until - System.nanoTime()), TimeUnit.NANOSECONDS);
                return interrupted;
            } catch (InterruptedException e) {
                interrupted = true;
            } catch (ExecutionException | TimeoutException e) {
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
                if (e.getCause() instanceof ApiException refused) {
                    throw refused;
                }
                throw e instanceof TimeoutException ? new ApiException("DEADLINE_EXCEEDED", "Disconnect did not get an answer in time.", Status.Code.DEADLINE_EXCEEDED, e)
                        : new ApiException("INTERNAL", "Disconnect failed: " + e.getCause(), Status.Code.INTERNAL, e.getCause());
            }
        }
    }

    // ---------------------------------------------------------------- reads

    /** What this deployment supports. Needs no connection. */
    public CapabilitiesReply getCapabilities() {
        return read(capabilities, s -> s.getCapabilities(NOTHING));
    }

    /** Balance, equity, margin and profit. A missing value means "not available", never zero. */
    public AccountSummaryReply accountSummary() {
        return read(account, s -> s.accountSummary(NOTHING));
    }

    /** Open positions and pending orders. */
    public Snapshot openedOrders() {
        return openedOrders(link());
    }

    Snapshot openedOrders(Link link) {
        return read(account, link, s -> s.openedOrders(NOTHING));
    }

    /** One question, not repeated, with its own time limit. */
    Snapshot askOrders(Link link, Duration limit) {
        return once(account, link, limit, s -> s.openedOrders(NOTHING));
    }

    /**
     * Deals in a time range of at most 31 days; {@code limit} 1 to 1000 is required. Check has_more.
     */
    public HistoryReply history(HistoryRequest request) {
        return read(account, s -> s.history(request));
    }

    /** Deposits, withdrawals and other balance operations in a range of at most 31 days. */
    public BalanceOperationsReply balanceOperations(HistoryRequest request) {
        return read(account, s -> s.balanceOperations(request));
    }

    /** Recent events and commands of this connection. */
    public JournalReply journal() {
        return read(account, s -> s.journal(NOTHING));
    }

    /** All instruments. */
    public InstrumentsReply symbols() {
        return symbols(link());
    }

    InstrumentsReply symbols(Link link) {
        return read(market, link, s -> s.symbols(NOTHING));
    }

    /** One instrument. */
    public Instrument symbolInfo(String symbolId) {
        SymbolRequest request = SymbolRequest.newBuilder().setSymbolId(symbolId).build();
        return read(market, s -> s.symbolInfo(request));
    }

    /** Current bid and ask. */
    public Quote quote(String symbolId) {
        return quote(symbolId, link());
    }

    Quote quote(String symbolId, Link link) {
        SymbolRequest request = SymbolRequest.newBuilder().setSymbolId(symbolId).build();
        return read(market, link, s -> s.quote(request));
    }

    /** Margin an order would need (when the provider can tell). */
    public RequiredMarginReply requiredMargin(RequiredMarginRequest request) {
        return read(market, s -> s.requiredMargin(request));
    }

    /** Price bars. Periods: M1 M5 M15 M30 H1 H4 D1 W1 MN1. {@code limit} 1 to 1000 is required; at most 31 days per call. Check has_more. */
    public BarsReply bars(BarsRequest request) {
        return bars(request, link());
    }

    BarsReply bars(BarsRequest request, Link link) {
        return read(history, link, s -> s.bars(request));
    }

    /** The stored state of a trading command on the current connection. Use it after {@link TradeOutcomeUnknownException}. */
    public Command getCommand(String operation, String clientRequestId) {
        return getCommand(operation, clientRequestId, id);
    }

    /** The stored state of a trading command on the connection it was sent on. The service keeps commands per connection. */
    public Command getCommand(String operation, String clientRequestId, String anyId) {
        String connectionId = anyId.isEmpty() ? anyId : needConnectionId(anyId);
        GetCommandRequest request = GetCommandRequest.newBuilder().setOperation(operation).setClientRequestId(clientRequestId).build();
        Command answer = read(trading, Link.unchecked(connectionId), s -> s.getCommand(request));
        remember(operation, clientRequestId, connectionId, null, answer);
        return answer;
    }

    /** One question, not repeated, with its own time limit: the waiting helpers of the service layer repeat it themselves. */
    Command askCommand(String operation, String clientRequestId, String connectionId, Duration limit) {
        GetCommandRequest request = GetCommandRequest.newBuilder().setOperation(operation).setClientRequestId(clientRequestId).build();
        ServerAnswer server = new ServerAnswer();
        used(connectionId);
        Command answer;
        try {
            answer = timed(withHeaders(trading, connectionId), limit).withInterceptors(server).getCommand(request);
        } catch (StatusRuntimeException e) {
            connectSoon();
            if (!server.fromService(e.getStatus()) && e.getStatus().getCode() != Status.Code.DEADLINE_EXCEEDED && e.getStatus().getCode() != Status.Code.CANCELLED) {
                // The network made this status up. It says nothing about the trade, whatever its code: ask again.
                throw new ApiException("UNAVAILABLE", "The question got no answer: " + e.getStatus().getCode(), Status.Code.UNAVAILABLE, e);
            }
            throw ApiException.from(e);
        }
        remember(operation, clientRequestId, connectionId, null, answer);
        return answer;
    }

    private void remember(String operation, String clientRequestId, String connectionId, Boolean resting, Command answer) {
        synchronized (sent) {
            Sent s = sent.computeIfAbsent(operation + ":" + clientRequestId, k -> new LinkedHashMap<>()).computeIfAbsent(connectionId, k -> new Sent());
            if (resting != null) {
                s.resting = resting;
            }
            if (answer != null) {
                s.answers.removeIf(a -> a.get() == null);
                s.answers.add(new WeakReference<>(answer));
            }
        }
    }

    /** True when it rests until its price is reached, false when it does not, null when it is not known. */
    Boolean isResting(String operation, String clientRequestId, String connectionId) {
        synchronized (sent) {
            Sent s = sent.getOrDefault(operation + ":" + clientRequestId, Map.of()).get(connectionId);
            return s == null ? null : s.resting;
        }
    }

    /** The connection a trade was sent on. Never a guess: when the request id was used on several, only the command itself can tell which. */
    String connectionOf(String operation, String clientRequestId, Command command) {
        synchronized (sent) {
            Map<String, Sent> places = sent.getOrDefault(operation + ":" + clientRequestId, Map.of());
            for (Map.Entry<String, Sent> place : places.entrySet()) {
                if (command != null && place.getValue().answers.stream().anyMatch(a -> a.get() == command)) {
                    return place.getKey();
                }
            }
            if (places.size() > 1) {
                throw new ApiException("AMBIGUOUS_REQUEST_ID", "AMBIGUOUS_REQUEST_ID: " + operation + " " + clientRequestId
                        + " was used on several connections. Say which: give the connection id.", Status.Code.FAILED_PRECONDITION, null, clientRequestId, null);
            }
            return places.isEmpty() ? id : places.keySet().iterator().next();
        }
    }

    // ---------------------------------------------------------------- trading: sent exactly once, never replayed

    /** Places an order. Quantities are UNITS, not lots. */
    public Command orderSend(PlaceOrderRequest request) {
        return orderSend(request, link());
    }

    Command orderSend(PlaceOrderRequest request, Link link) {
        PlaceOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderSend", r.getClientRequestId(), link, !r.getType().equals("market"), s -> s.orderSend(r));
    }

    /** Cancels a pending order. */
    public Command orderCancel(CancelOrderRequest request) {
        needId(request.getOrderId(), "order");
        CancelOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderCancel", r.getClientRequestId(), link(), false, s -> s.orderCancel(r));
    }

    /** Changes a pending order. */
    public Command orderModify(ModifyOrderRequest request) {
        needId(request.getOrderId(), "order");
        ModifyOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderModify", r.getClientRequestId(), link(), false, s -> s.orderModify(r));
    }

    /** Closes a position or part of it. The service needs a quantity; {@link CTraderSugar#close(String)} fills in the whole one. */
    public Command positionClose(ClosePositionRequest request) {
        return positionClose(request, link());
    }

    Command positionClose(ClosePositionRequest request, Link link) {
        needId(request.getPositionId(), "position");
        ClosePositionRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("PositionClose", r.getClientRequestId(), link, false, s -> s.positionClose(r));
    }

    /** Changes the stop loss or take profit of a position. */
    public Command positionModify(ModifyPositionRequest request) {
        needId(request.getPositionId(), "position");
        ModifyPositionRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("PositionModify", r.getClientRequestId(), link(), false, s -> s.positionModify(r));
    }

    // ---------------------------------------------------------------- streams

    /** Live quotes of 1 to 20 symbol ids. Subscribes again when the service goes away; sequence numbers then start again. */
    public EventStream onQuotes(Iterable<String> symbolIds) {
        SubscribeRequest request = SubscribeRequest.newBuilder().addAllSymbolIds(symbolIds).build();
        if (request.getSymbolIdsCount() < 1 || request.getSymbolIdsCount() > MAX_STREAM_SYMBOLS) {
            throw new IllegalArgumentException("Subscribe to 1 to " + MAX_STREAM_SYMBOLS + " symbols.");
        }
        request.getSymbolIdsList().forEach(s -> needId(s, "symbol"));
        return stream("OnQuotes", (s, o) -> s.onQuotes(request, o));
    }

    /** Positions and orders. Every event is the full list, and it is also repeated while nothing changes: compare it with the one before. */
    public EventStream onTrade() {
        return stream("OnTrade", (s, o) -> s.onTrade(NOTHING, o));
    }

    /** Account figures, at least once a second. */
    public EventStream onAccount() {
        return stream("OnAccount", (s, o) -> s.onAccount(NOTHING, o));
    }

    /** The id is fixed here: a stream must not move to another account when the object connects to one and the stream subscribes again. */
    private EventStream stream(String name, BiConsumer<SubscriptionServiceGrpc.SubscriptionServiceStub, StreamObserver<StreamEvent>> subscribe) {
        Link link = link();
        return new EventStream(name, observer -> {
            check(link);
            used(link.id());
            subscribe.accept(withHeaders(streams, link.id()), observer);
        }, new EventStream.Owner() {
            @Override
            public boolean closed() {
                return closed;
            }

            @Override
            public Duration silence() {
                return streamSilence;
            }

            @Override
            public void subscribingAgain(ApiException reason) {
                if (reason.getCode().equals(EventStream.SILENT)) {
                    channel.enterIdle(); // the next call gets a new link; calls that are under way keep the old one
                }
                connectSoon();
                try {
                    streamReconnecting.reconnecting(name, reason);
                } catch (RuntimeException ignored) {
                    // a mistake in the listener must not end the stream
                }
            }
        });
    }

    // ---------------------------------------------------------------- plumbing

    /** Exact decimal text for the wire, never in scientific notation. */
    public static DecimalValue dec(BigDecimal value) {
        return DecimalValue.newBuilder().setValue(value.toPlainString()).build();
    }

    /** The decimal of a reply, or null when the provider did not send it. */
    public static BigDecimal dec(DecimalValue value) {
        return value == null || value.getValue().isEmpty() ? null : new BigDecimal(value.getValue());
    }

    private static String requestId(String given) {
        if (given.isEmpty()) {
            return UUID.randomUUID().toString().replace("-", "");
        }
        if (!REQUEST_ID.matcher(given).matches()) {
            throw new IllegalArgumentException("client_request_id must be 8 to 100 letters, digits, - or _.");
        }
        return given;
    }

    static void needId(String id, String what) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("The " + what + " id is empty.");
        }
    }

    /** The one spelling of a GUID, the one the service uses: lower case with dashes. Two spellings of one id must not look like two connections. */
    static String canonical(String connectionId) {
        if (!GUID.matcher(connectionId).matches()) {
            return connectionId;
        }
        String hex = connectionId.replace("-", "").toLowerCase(Locale.ROOT);
        return hex.substring(0, 8) + "-" + hex.substring(8, 12) + "-" + hex.substring(12, 16) + "-" + hex.substring(16, 20) + "-" + hex.substring(20);
    }

    /** A line break (an id read from a file) would make gRPC drop the id without a word, and the service would answer about nothing. */
    static String needConnectionId(String connectionId) {
        needId(connectionId, "connection");
        if (!connectionId.chars().allMatch(c -> c > 0x20 && c < 0x7f)) {
            throw new IllegalArgumentException("The connection id has a space, a line break or another character that cannot be sent.");
        }
        return canonical(connectionId);
    }

    private <S extends AbstractStub<S>> S withHeaders(S stub, String connectionId) {
        Metadata headers = new Metadata();
        headers.put(API_KEY_HEADER, apiKey);
        if (!connectionId.isEmpty()) {
            headers.put(ID_HEADER, connectionId);
        }
        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers));
    }

    private static <S extends AbstractStub<S>> S timed(S stub, Duration limit) {
        return stub.withDeadlineAfter(limit.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** After an outage gRPC waits up to two minutes before it connects again, and refuses every call until then. This ends that wait. It sends no call. */
    private void connectSoon() {
        channel.resetConnectBackoff();
    }

    private <S extends AbstractStub<S>, T> T once(S stub, Link link, Function<S, T> call) {
        return once(stub, link, callTimeout, call);
    }

    private <S extends AbstractStub<S>, T> T once(S stub, Link link, Duration limit, Function<S, T> call) {
        refuseIfClosed(null);
        check(link);
        if (stub != connection) {
            used(link.id());
        }
        try {
            return call.apply(timed(withHeaders(stub, link.id()), limit));
        } catch (StatusRuntimeException e) {
            connectSoon();
            ApiException failed = ApiException.from(e);
            notFound(failed, link.id());
            throw failed;
        }
    }

    /** A connection that you named may be open and cost money as soon as anything is sent with it: another run of the program may have opened it. */
    private void used(String connectionId) {
        if (!chosenId.isEmpty() && connectionId.equals(chosenId)) {
            connectionIds.add(connectionId);
        }
    }

    /** The service says that the connection you named does not exist. Not believed here while a Connect may still open it. */
    private void notFound(ApiException e, String connectionId) {
        if (!e.getCode().equals("TERMINAL_INSTANCE_NOT_FOUND") || !connectionId.equals(chosenId) || unclear.contains(connectionId)) {
            return;
        }
        synchronized (bindings) {
            if (!connecting.contains(connectionId)) {
                connectionIds.remove(connectionId);
            }
        }
    }

    private <S extends AbstractStub<S>, T> T read(S stub, Function<S, T> call) {
        return read(stub, link(), call);
    }

    /** The connection is fixed for all attempts. */
    private <S extends AbstractStub<S>, T> T read(S stub, Link link, Function<S, T> call) {
        for (int attempt = 1; ; attempt++) {
            try {
                return once(stub, link, call);
            } catch (ApiException e) {
                if (e.getStatusCode() != Status.Code.UNAVAILABLE || attempt >= READ_ATTEMPTS) {
                    throw e;
                }
            }
            pause(250L * attempt);
        }
    }

    /**
     * Sends a trade. One attempt only: a lost answer may mean an executed trade. Only a refusal that really came from the service is an
     * ordinary error (see {@link ServerAnswer}). Interrupting the thread or closing the account while the answer is on its way cancels the
     * wait, not the trade, so that is an unknown outcome too. The request id is never lost.
     */
    private Command trade(String operation, String clientRequestId, Link link, boolean resting,
                          Function<TradingHelperGrpc.TradingHelperBlockingStub, Command> call) {
        refuseIfStopped(clientRequestId);
        check(link);
        String connectionId = link.id();
        remember(operation, clientRequestId, connectionId, resting, null);
        used(connectionId);
        ServerAnswer answer = new ServerAnswer();
        Command command;
        try {
            command = call.apply(timed(withHeaders(trading, connectionId), callTimeout).withInterceptors(answer));
        } catch (StatusRuntimeException e) {
            connectSoon();
            if (answer.isRefusal(e.getStatus())) {
                ApiException refused = ApiException.from(e, clientRequestId, connectionId);
                notFound(refused, connectionId);
                throw refused;
            }
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, e);
        } catch (RuntimeException e) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, "an error inside the SDK", e, null);
        }
        if (command.getOperation().isEmpty() && command.getState() == CommandState.COMMAND_STATE_UNSPECIFIED) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId,
                    Status.UNKNOWN.withDescription("The answer was empty.").asRuntimeException());
        }
        remember(operation, clientRequestId, connectionId, null, command);
        return command;
    }

    boolean isClosed() {
        return closed;
    }

    /** Without the key; the connection id only in part. Jackson writes the same. */
    @JsonValue
    @Override
    public String toString() {
        return "CTraderAccount[" + grpcServer + ", connection " + Link.shortId(id) + (closed ? ", closed]" : "]");
    }

    static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw interrupted(e);
        }
    }

    static ApiException interrupted(InterruptedException e) {
        Thread.currentThread().interrupt();
        return new ApiException("CANCELLED", "The thread was interrupted while waiting.", Status.Code.CANCELLED, Objects.requireNonNull(e));
    }

    /** Closes the network channel and ends the streams. It does not disconnect the account, which goes on costing money: call {@link #disconnect()} first. */
    @Override
    public void close() {
        closed = true;
        synchronized (bindings) {
            if (connecting.isEmpty()) {
                channel.shutdownNow();
                return;
            }
        }
        // A Connect that was sent is not cancelled. Nothing new can start, and the channel goes when the Connect is answered.
        channel.shutdown();
        Thread last = new Thread(() -> {
            waitForConnects(null);
            channel.shutdownNow();
        }, "mrpc-ctrader-close");
        last.setDaemon(true);
        last.start();
    }
}
