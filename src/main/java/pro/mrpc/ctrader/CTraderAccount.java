package pro.mrpc.ctrader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.stub.AbstractStub;
import io.grpc.stub.MetadataUtils;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.io.IOException;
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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * One CTrader account on the MetaRPC cloud: one method per API call. Every method blocks until the answer is there, and the class may be used
 * from several threads. Reads are retried when the service is briefly unavailable. Trading calls are sent exactly once
 * (see {@link TradeOutcomeUnknownException}).
 *
 * <p>An open connection costs money until {@link #disconnect()}, at least for the first hour. {@link #close()} and the end of the program do not
 * stop it. Call {@code disconnect()} in a {@code finally} block.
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
    private static final int REMEMBERED_TRADES = 10_000;
    private static final int MAX_MESSAGE_BYTES = 100 * 1024 * 1024;

    private final String grpcServer;
    private final String apiKey;
    private final String chosenId;
    private final ManagedChannel channel;
    private final AuthenticationGrpc.AuthenticationBlockingStub auth;
    private final ConnectionGrpc.ConnectionBlockingStub connection;
    private final AccountHelperGrpc.AccountHelperBlockingStub account;
    private final MarketInfoGrpc.MarketInfoBlockingStub market;
    private final TradingHelperGrpc.TradingHelperBlockingStub trading;
    private final QuoteHistoryGrpc.QuoteHistoryBlockingStub history;
    private final SubscriptionServiceGrpc.SubscriptionServiceBlockingStub streams;
    private final CapabilitiesGrpc.CapabilitiesBlockingStub capabilities;

    private volatile String id;
    private volatile String grantId = "";
    private volatile List<ProviderAccount> accounts = List.of();
    private volatile Duration callTimeout = Duration.ofSeconds(30);
    private volatile StreamListener streamReconnecting = (stream, reason) -> { };
    private volatile boolean closed;

    /** A stream without an event for this long is dropped and subscribed again. Changed by tests only. */
    volatile Duration streamSilence = Duration.ofSeconds(45);

    private final Set<String> connectionIds = Collections.synchronizedSet(new LinkedHashSet<>());
    /** Connection ids of Connect calls that lost their answer, by grant and account: repeating the call with the same id opens no second one. */
    private final Map<String, String> lostConnects = new ConcurrentHashMap<>();
    /** Where a trade was sent, so that a later question about it goes to the same connection. */
    private final Map<String, Sent> sent = Collections.synchronizedMap(new LinkedHashMap<>() {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Sent> eldest) {
            return size() > REMEMBERED_TRADES;
        }
    });

    /** A trade that was sent: on which connection, and whether it is an order that rests until the price is reached. */
    record Sent(String connectionId, boolean resting) {
    }

    /** Where the browser sign-in talks to, and how long it waits between two questions. Changed by tests only. */
    String restBase;
    Duration signInPoll = Duration.ofSeconds(2);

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
        this.id = id == null ? "" : id;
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
        this.streams = SubscriptionServiceGrpc.newBlockingStub(this.channel);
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
     * All connections this object opened and did not disconnect, oldest first. Connecting again does not close the earlier connection: each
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

    /** Sets the time limit of one ordinary call. */
    public void setCallTimeout(Duration callTimeout) {
        if (callTimeout.isNegative() || callTimeout.isZero()) {
            throw new IllegalArgumentException("The timeout must be positive.");
        }
        this.callTimeout = callTimeout;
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
        long until = System.nanoTime() + timeout.toNanos();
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
        HttpResponse<String> response;
        try {
            response = Http.CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new ApiException("UNAVAILABLE", "The sign-in request did not get an answer: " + e.getClass().getSimpleName(), Status.Code.UNAVAILABLE, e);
        } catch (InterruptedException e) {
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
        AuthenticationReply reply = once(auth, "", s -> s.authenticate(request));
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
        String grant = grantId != null ? grantId : this.grantId;
        String key = grant + "\n" + accountId;
        String earlier = chosenId.isEmpty() ? lostConnects.remove(key) : null;
        String wanted = !chosenId.isEmpty() ? chosenId : earlier != null ? earlier : UUID.randomUUID().toString();
        ConnectRequest request = ConnectRequest.newBuilder().setGrantId(grant).setAccountId(accountId).build();
        ServerAnswer answer = new ServerAnswer();
        ConnectionData data;
        try {
            data = timed(withHeaders(connection, wanted), callTimeout).withInterceptors(answer).connect(request).getData();
            if (data.getId().isEmpty()) {
                throw Status.UNKNOWN.withDescription("The answer was empty.").asRuntimeException();
            }
        } catch (StatusRuntimeException e) {
            connectSoon();
            if (answer.isRefusal(e.getStatus())) {
                if (earlier != null) {
                    connectionIds.remove(earlier);
                }
                throw ApiException.from(e);
            }
            // It may be open. A trial gets its id from the service, so there the wanted id says nothing.
            if (!isTrial()) {
                connectionIds.add(wanted);
                if (chosenId.isEmpty()) {
                    lostConnects.put(key, wanted);
                }
            }
            throw ApiException.from(e, null, isTrial() ? null : wanted);
        }
        if (!data.getId().equals(wanted)) {
            connectionIds.remove(wanted);
        }
        connectionIds.add(data.getId());
        this.grantId = grant;
        id = data.getId();
        return data;
    }

    /** Checks the connection named by {@link #getId()} without opening a new one. */
    public ConnectionReply connectByToken() {
        return read(connection, s -> s.connectByToken(NOTHING));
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
        return once(connection, id, s -> s.reconnect(request.build()));
    }

    /** Closes the current connection, which stops its cost. Open positions and orders stay at the broker. */
    public void disconnect() {
        disconnect(id);
    }

    /** Closes one connection of {@link #getConnectionIds()}. Open positions and orders stay at the broker. */
    public void disconnect(String connectionId) {
        needId(connectionId, "connection");
        try {
            once(connection, connectionId, s -> s.disconnect(NOTHING));
        } catch (ApiException e) {
            if (e.getCode().equals("TERMINAL_INSTANCE_NOT_FOUND")) {
                connectionIds.remove(connectionId);
            }
            throw e;
        }
        connectionIds.remove(connectionId);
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
        return openedOrders(id);
    }

    Snapshot openedOrders(String connectionId) {
        return read(account, connectionId, s -> s.openedOrders(NOTHING));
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
        return symbols(id);
    }

    InstrumentsReply symbols(String connectionId) {
        return read(market, connectionId, s -> s.symbols(NOTHING));
    }

    /** One instrument. */
    public Instrument symbolInfo(String symbolId) {
        SymbolRequest request = SymbolRequest.newBuilder().setSymbolId(symbolId).build();
        return read(market, s -> s.symbolInfo(request));
    }

    /** Current bid and ask. */
    public Quote quote(String symbolId) {
        return quote(symbolId, id);
    }

    Quote quote(String symbolId, String connectionId) {
        SymbolRequest request = SymbolRequest.newBuilder().setSymbolId(symbolId).build();
        return read(market, connectionId, s -> s.quote(request));
    }

    /** Margin an order would need (when the provider can tell). */
    public RequiredMarginReply requiredMargin(RequiredMarginRequest request) {
        return read(market, s -> s.requiredMargin(request));
    }

    /** Price bars. Periods: M1 M5 M15 M30 H1 H4 D1 W1 MN1. {@code limit} 1 to 1000 is required; at most 31 days per call. Check has_more. */
    public BarsReply bars(BarsRequest request) {
        return bars(request, id);
    }

    BarsReply bars(BarsRequest request, String connectionId) {
        return read(history, connectionId, s -> s.bars(request));
    }

    /** The stored state of a trading command on the current connection. Use it after {@link TradeOutcomeUnknownException}. */
    public Command getCommand(String operation, String clientRequestId) {
        return getCommand(operation, clientRequestId, id);
    }

    /** The stored state of a trading command on the connection it was sent on. The service keeps commands per connection. */
    public Command getCommand(String operation, String clientRequestId, String connectionId) {
        GetCommandRequest request = GetCommandRequest.newBuilder().setOperation(operation).setClientRequestId(clientRequestId).build();
        return read(trading, connectionId, s -> s.getCommand(request));
    }

    /** One question, not repeated, with its own time limit: the waiting helpers of the service layer repeat it themselves. */
    Command askCommand(String operation, String clientRequestId, String connectionId, Duration limit) {
        GetCommandRequest request = GetCommandRequest.newBuilder().setOperation(operation).setClientRequestId(clientRequestId).build();
        return once(trading, connectionId, limit, s -> s.getCommand(request));
    }

    /** Where this object sent a trade, or null when it did not. */
    Sent sent(String operation, String clientRequestId) {
        return sent.get(operation + ":" + clientRequestId);
    }

    // ---------------------------------------------------------------- trading: sent exactly once, never replayed

    /** Places an order. Quantities are UNITS, not lots. */
    public Command orderSend(PlaceOrderRequest request) {
        return orderSend(request, id);
    }

    Command orderSend(PlaceOrderRequest request, String connectionId) {
        PlaceOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderSend", r.getClientRequestId(), connectionId, !r.getType().equals("market"), s -> s.orderSend(r));
    }

    /** Cancels a pending order. */
    public Command orderCancel(CancelOrderRequest request) {
        needId(request.getOrderId(), "order");
        CancelOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderCancel", r.getClientRequestId(), id, false, s -> s.orderCancel(r));
    }

    /** Changes a pending order. */
    public Command orderModify(ModifyOrderRequest request) {
        needId(request.getOrderId(), "order");
        ModifyOrderRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("OrderModify", r.getClientRequestId(), id, false, s -> s.orderModify(r));
    }

    /** Closes a position or part of it. The service needs a quantity; {@link CTraderSugar#close(String)} fills in the whole one. */
    public Command positionClose(ClosePositionRequest request) {
        return positionClose(request, id);
    }

    Command positionClose(ClosePositionRequest request, String connectionId) {
        needId(request.getPositionId(), "position");
        ClosePositionRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("PositionClose", r.getClientRequestId(), connectionId, false, s -> s.positionClose(r));
    }

    /** Changes the stop loss or take profit of a position. */
    public Command positionModify(ModifyPositionRequest request) {
        needId(request.getPositionId(), "position");
        ModifyPositionRequest r = request.toBuilder().setClientRequestId(requestId(request.getClientRequestId())).build();
        return trade("PositionModify", r.getClientRequestId(), id, false, s -> s.positionModify(r));
    }

    // ---------------------------------------------------------------- streams

    /** Live quotes of 1 to 20 symbol ids. Subscribes again when the service goes away; sequence numbers then start again. */
    public EventStream onQuotes(Iterable<String> symbolIds) {
        SubscribeRequest request = SubscribeRequest.newBuilder().addAllSymbolIds(symbolIds).build();
        if (request.getSymbolIdsCount() < 1 || request.getSymbolIdsCount() > MAX_STREAM_SYMBOLS) {
            throw new IllegalArgumentException("Subscribe to 1 to " + MAX_STREAM_SYMBOLS + " symbols.");
        }
        request.getSymbolIdsList().forEach(s -> needId(s, "symbol"));
        return stream("OnQuotes", s -> s.onQuotes(request));
    }

    /** Positions and orders. Every event is the full list, and it is also repeated while nothing changes: compare it with the one before. */
    public EventStream onTrade() {
        return stream("OnTrade", s -> s.onTrade(NOTHING));
    }

    /** Account figures, at least once a second. */
    public EventStream onAccount() {
        return stream("OnAccount", s -> s.onAccount(NOTHING));
    }

    /** The id is fixed here: a stream must not move to another account when the object connects to one and the stream subscribes again. */
    private EventStream stream(String name, Function<SubscriptionServiceGrpc.SubscriptionServiceBlockingStub, Iterator<StreamEvent>> subscribe) {
        String streamId = id;
        return new EventStream(() -> subscribe.apply(withHeaders(streams, streamId)), new EventStream.Owner() {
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

    private <S extends AbstractStub<S>, T> T once(S stub, String connectionId, Function<S, T> call) {
        return once(stub, connectionId, callTimeout, call);
    }

    private <S extends AbstractStub<S>, T> T once(S stub, String connectionId, Duration limit, Function<S, T> call) {
        try {
            return call.apply(timed(withHeaders(stub, connectionId), limit));
        } catch (StatusRuntimeException e) {
            connectSoon();
            throw ApiException.from(e);
        }
    }

    private <S extends AbstractStub<S>, T> T read(S stub, Function<S, T> call) {
        return read(stub, id, call);
    }

    /** The connection id is fixed for all attempts. */
    private <S extends AbstractStub<S>, T> T read(S stub, String connectionId, Function<S, T> call) {
        for (int attempt = 1; ; attempt++) {
            try {
                return once(stub, connectionId, call);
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
    private Command trade(String operation, String clientRequestId, String connectionId, boolean resting,
                          Function<TradingHelperGrpc.TradingHelperBlockingStub, Command> call) {
        sent.put(operation + ":" + clientRequestId, new Sent(connectionId, resting));
        ServerAnswer answer = new ServerAnswer();
        Command command;
        try {
            command = call.apply(timed(withHeaders(trading, connectionId), callTimeout).withInterceptors(answer));
        } catch (StatusRuntimeException e) {
            connectSoon();
            if (answer.isRefusal(e.getStatus())) {
                throw ApiException.from(e, clientRequestId, connectionId);
            }
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, e);
        } catch (RuntimeException e) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, Status.UNKNOWN.withCause(e).asRuntimeException());
        }
        if (command.getOperation().isEmpty() && command.getState() == CommandState.COMMAND_STATE_UNSPECIFIED) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId,
                    Status.UNKNOWN.withDescription("The answer was empty.").asRuntimeException());
        }
        return command;
    }

    boolean isClosed() {
        return closed;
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
        channel.shutdownNow();
    }
}
