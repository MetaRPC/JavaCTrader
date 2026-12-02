package pro.mrpc.ctrader;

import com.sun.net.httpserver.HttpServer;
import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.ManagedChannel;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(60)
class CTraderTest {

    static final Context.Key<Metadata> HEADERS = Context.key("headers");
    static final Metadata.Key<String> KEY = Metadata.Key.of("apikey", Metadata.ASCII_STRING_MARSHALLER);
    static final Metadata.Key<String> ID = Metadata.Key.of("id", Metadata.ASCII_STRING_MARSHALLER);

    /** What the fake service saw and how it should answer. */
    static final class State {
        final AtomicInteger symbolsCalls = new AtomicInteger(), tradeCalls = new AtomicInteger(), connectCalls = new AtomicInteger(),
                authCalls = new AtomicInteger(), streamCalls = new AtomicInteger(), getCommandCalls = new AtomicInteger();
        final AtomicInteger failReads = new AtomicInteger(), failStreams = new AtomicInteger();
        final CountDownLatch tradeArrived = new CountDownLatch(1);
        final List<String> idsOnConnect = new ArrayList<>(), idsOnStream = new ArrayList<>();
        volatile Status tradeFailure;
        volatile Status connectFailure;
        volatile boolean commandNotFound, emptyAnswer, noAnswer;
        volatile CommandState commandState = CommandState.COMPLETED;
        volatile AuthenticationRequest auth;
        volatile PlaceOrderRequest lastOrder;
        volatile ModifyPositionRequest lastModify;
        volatile ClosePositionRequest lastClose;
        volatile String lastRequestId, lastOperation;
        volatile String keyOnAuth, idOnAuth, keyOnSummary, idOnSummary, idOnTrade;
        final List<String> closed = new ArrayList<>(), opened = new ArrayList<>();
    }

    static <T> void answer(StreamObserver<T> observer, T value) {
        observer.onNext(value);
        observer.onCompleted();
    }

    static String header(Metadata.Key<String> key) {
        return HEADERS.get().get(key);
    }

    static final class FakeAuth extends AuthenticationGrpc.AuthenticationImplBase {
        private final State s;

        FakeAuth(State s) {
            this.s = s;
        }

        @Override
        public void authenticate(AuthenticationRequest r, StreamObserver<AuthenticationReply> o) {
            s.authCalls.incrementAndGet();
            s.auth = r;
            s.keyOnAuth = header(KEY);
            s.idOnAuth = header(ID);
            answer(o, AuthenticationReply.newBuilder().setGrantId("grant-1")
                    .addAccounts(ProviderAccount.newBuilder().setAccountId("42").setAccountNumber("1001").setCurrency("USD")).build());
        }
    }

    static final class FakeConnection extends ConnectionGrpc.ConnectionImplBase {
        private final State s;

        FakeConnection(State s) {
            this.s = s;
        }

        @Override
        public void connect(ConnectRequest r, StreamObserver<ConnectionReply> o) {
            s.connectCalls.incrementAndGet();
            s.idsOnConnect.add(header(ID));
            if (s.connectFailure != null) {
                o.onError(s.connectFailure.asRuntimeException());
            } else if (!r.getGrantId().equals("grant-1")) {
                o.onError(Status.NOT_FOUND.withDescription("GRANT_NOT_FOUND: sign in again").asRuntimeException());
            } else {
                s.opened.add(header(ID));
                answer(o, ConnectionReply.newBuilder().setData(ConnectionData.newBuilder().setId(header(ID))
                        .setAccountId(r.getAccountId()).setEnvironment("demo")).build());
            }
        }
    }

    static final class FakeAccount extends AccountHelperGrpc.AccountHelperImplBase {
        private final State s;

        FakeAccount(State s) {
            this.s = s;
        }

        @Override
        public void accountSummary(Empty r, StreamObserver<AccountSummaryReply> o) {
            s.idOnSummary = header(ID);
            s.keyOnSummary = header(KEY);
            answer(o, AccountSummaryReply.newBuilder().setBalance(DecimalValue.newBuilder().setValue("10000.12345678")).build());
        }

        @Override
        public void openedOrders(Empty r, StreamObserver<Snapshot> o) {
            answer(o, Snapshot.newBuilder().addPositions(Position.newBuilder().setId("p1").setSymbolId("7").setQuantity(DecimalValue.newBuilder().setValue("1000.50")))
                    .addPositions(Position.newBuilder().setId("p2").setSymbolId("8").setQuantity(DecimalValue.newBuilder().setValue("2000"))).build());
        }
    }

    static final class FakeMarket extends MarketInfoGrpc.MarketInfoImplBase {
        private final State s;

        FakeMarket(State s) {
            this.s = s;
        }

        @Override
        public void symbols(Empty r, StreamObserver<InstrumentsReply> o) {
            s.symbolsCalls.incrementAndGet();
            if (s.failReads.getAndDecrement() > 0) {
                o.onError(Status.UNAVAILABLE.withDescription("SERVICE_STARTING: wait").asRuntimeException());
            } else {
                answer(o, InstrumentsReply.newBuilder().addInstruments(Instrument.newBuilder().setId("7").setName("EURUSD")).build());
            }
        }

        @Override
        public void quote(SymbolRequest r, StreamObserver<Quote> o) {
            answer(o, Quote.newBuilder().setSymbolId(r.getSymbolId()).setBid(DecimalValue.newBuilder().setValue("1.10001")).build());
        }
    }

    static final class FakeTrading extends TradingHelperGrpc.TradingHelperImplBase {
        private final State s;

        FakeTrading(State s) {
            this.s = s;
        }

        private void trade(String operation, String requestId, StreamObserver<Command> o) {
            s.tradeCalls.incrementAndGet();
            s.lastOperation = operation;
            s.lastRequestId = requestId;
            s.idOnTrade = header(ID);
            s.tradeArrived.countDown();
            if (s.noAnswer) {
                return;
            }
            if (s.emptyAnswer) {
                answer(o, Command.getDefaultInstance());
            } else if (s.tradeFailure != null) {
                o.onError(s.tradeFailure.asRuntimeException());
            } else {
                answer(o, Command.newBuilder().setClientRequestId(requestId).setOperation(operation).setState(CommandState.SUBMITTED).build());
            }
        }

        @Override
        public void orderSend(PlaceOrderRequest r, StreamObserver<Command> o) {
            s.lastOrder = r;
            trade("OrderSend", r.getClientRequestId(), o);
        }

        @Override
        public void orderCancel(CancelOrderRequest r, StreamObserver<Command> o) {
            trade("OrderCancel", r.getClientRequestId(), o);
        }

        @Override
        public void orderModify(ModifyOrderRequest r, StreamObserver<Command> o) {
            trade("OrderModify", r.getClientRequestId(), o);
        }

        @Override
        public void positionClose(ClosePositionRequest r, StreamObserver<Command> o) {
            s.lastClose = r;
            s.closed.add(r.getPositionId());
            trade("PositionClose", r.getClientRequestId(), o);
        }

        @Override
        public void positionModify(ModifyPositionRequest r, StreamObserver<Command> o) {
            s.lastModify = r;
            trade("PositionModify", r.getClientRequestId(), o);
        }

        @Override
        public void getCommand(GetCommandRequest r, StreamObserver<Command> o) {
            s.getCommandCalls.incrementAndGet();
            if (s.commandNotFound) {
                o.onError(Status.NOT_FOUND.withDescription("Command not found.").asRuntimeException());
            } else {
                answer(o, Command.newBuilder().setClientRequestId(r.getClientRequestId()).setOperation(r.getOperation()).setState(s.commandState).build());
            }
        }
    }

    static final class FakeStreams extends SubscriptionServiceGrpc.SubscriptionServiceImplBase {
        private final State s;

        FakeStreams(State s) {
            this.s = s;
        }

        @Override
        public void onQuotes(SubscribeRequest r, StreamObserver<StreamEvent> o) {
            s.streamCalls.incrementAndGet();
            s.idsOnStream.add(header(ID));
            o.onNext(StreamEvent.newBuilder().setSequence(1).setKind("quote").setQuote(Quote.newBuilder().setSymbolId(r.getSymbolIds(0))).build());
            if (s.failStreams.getAndDecrement() > 0) {
                o.onError(Status.UNAVAILABLE.withDescription("SERVICE_STARTING: wait").asRuntimeException());
            } else {
                o.onCompleted();
            }
        }

        @Override
        public void onTrade(Empty r, StreamObserver<StreamEvent> o) {
            s.streamCalls.incrementAndGet();
            o.onError(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up").asRuntimeException());
        }

        /** Sends one event and then stays open. */
        @Override
        public void onAccount(Empty r, StreamObserver<StreamEvent> o) {
            s.streamCalls.incrementAndGet();
            o.onNext(StreamEvent.newBuilder().setSequence(1).setKind("account").build());
        }
    }

    static final ServerInterceptor KEEP_HEADERS = new ServerInterceptor() {
        @Override
        public <Q, A> ServerCall.Listener<Q> interceptCall(ServerCall<Q, A> call, Metadata headers, ServerCallHandler<Q, A> next) {
            return Contexts.interceptCall(Context.current().withValue(HEADERS, headers), call, headers, next);
        }
    };

    private final State state = new State();
    private Server server;
    private CTraderAccount account;

    @BeforeEach
    void start() throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).intercept(KEEP_HEADERS).addService(new FakeAuth(state)).addService(new FakeConnection(state))
                .addService(new FakeAccount(state)).addService(new FakeMarket(state)).addService(new FakeTrading(state)).addService(new FakeStreams(state))
                .build().start();
        account = new CTraderAccount("key-1", null, null, CTraderAccount.configure(InProcessChannelBuilder.forName(name)).build());
    }

    @AfterEach
    void stop() throws Exception {
        account.close();
        server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    private void signIn() {
        account.authenticateWithTokens("access", "refresh");
        account.connect(account.getAccounts().get(0).getAccountId());
    }

    private static BigDecimal d(String value) {
        return new BigDecimal(value);
    }

    @Test
    void signInSendsTheKeyWithoutAnIdAndConnectSetsTheId() {
        signIn();
        assertEquals("key-1", state.keyOnAuth);
        assertNull(state.idOnAuth);
        assertEquals("access", state.auth.getAccessToken());
        assertEquals("refresh", state.auth.getRefreshToken());
        assertEquals("grant-1", account.getGrantId());
        assertEquals(d("10000.12345678"), new CTraderService(account).balance());
        assertTrue(account.getId().matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}"), account.getId());
        assertEquals(List.of(account.getId()), state.idsOnConnect);
        assertEquals(account.getId(), state.idOnSummary);
        assertEquals("key-1", state.keyOnSummary);
    }

    @Test
    void theIdGoesWithTradesAndStreamsButNeverWithASignIn() {
        signIn();
        new CTraderSugar(account).buyMarket("EURUSD", d("1000"));
        assertEquals(account.getId(), state.idOnTrade);
        try (EventStream events = account.onQuotes(List.of("7"))) {
            events.next();
        }
        assertEquals(List.of(account.getId()), state.idsOnStream);
        account.authenticate(AuthenticationRequest.getDefaultInstance());
        assertNull(state.idOnAuth);
    }

    @Test
    void aRefusedConnectKeepsTheReasonAndIsNotRetried() {
        ApiException e = assertThrows(ApiException.class, () -> account.connect("42", "wrong"));
        assertEquals("GRANT_NOT_FOUND", e.getCode());
        assertEquals(Status.Code.NOT_FOUND, e.getStatusCode());
        assertEquals(1, state.connectCalls.get());
        assertEquals("", account.getId());
        assertEquals("", account.getGrantId());
        state.connectFailure = Status.UNAVAILABLE;
        e = assertThrows(ApiException.class, () -> account.connect("42", "grant-1"));
        assertEquals("UNAVAILABLE", e.getCode());
        assertEquals(2, state.connectCalls.get());
    }

    @Test
    void everyConnectMakesANewId() {
        signIn();
        String first = account.getId();
        account.connect("42");
        assertEquals(2, state.idsOnConnect.size());
        assertNotEquals(state.idsOnConnect.get(0), state.idsOnConnect.get(1));
        assertEquals(state.idsOnConnect.get(1), account.getId());
        assertEquals(List.of(first, account.getId()), account.getConnectionIds());
        new CTraderService(account).balance();
        assertEquals(account.getId(), state.idOnSummary);
    }

    @Test
    void anIdTheUserChoseIsSentOnEveryConnect() throws Exception {
        String mine = "11111111-2222-3333-4444-555555555555";
        String name = InProcessServerBuilder.generateName();
        Server other = InProcessServerBuilder.forName(name).intercept(KEEP_HEADERS).addService(new FakeConnection(state)).build().start();
        try (CTraderAccount a = new CTraderAccount("key-1", null, mine, CTraderAccount.configure(InProcessChannelBuilder.forName(name)).build())) {
            a.connect("42", "grant-1");
            a.connect("42");
            assertEquals(List.of(mine, mine), state.idsOnConnect);
            assertEquals(mine, a.getId());
        } finally {
            other.shutdownNow();
        }
    }

    @Test
    void readsAreRetriedTwiceAtMost() {
        state.failReads.set(2);
        assertEquals(1, account.symbols().getInstrumentsCount());
        assertEquals(3, state.symbolsCalls.get());
        state.failReads.set(5);
        state.symbolsCalls.set(0);
        ApiException e = assertThrows(ApiException.class, () -> account.symbols());
        assertEquals("SERVICE_STARTING", e.getCode());
        assertEquals(3, state.symbolsCalls.get());
    }

    /** Every trading call, with every status that leaves the outcome open. */
    static Stream<Arguments> lostTrades() {
        return Stream.of("OrderSend", "OrderCancel", "OrderModify", "PositionClose", "PositionModify").flatMap(operation ->
                Stream.of(Status.Code.UNAVAILABLE, Status.Code.DEADLINE_EXCEEDED, Status.Code.UNKNOWN, Status.Code.INTERNAL, Status.Code.CANCELLED)
                        .map(code -> Arguments.of(operation, code)));
    }

    private void trade(CTraderAccount on, String operation) {
        switch (operation) {
            case "OrderSend" -> new CTraderSugar(on).buyMarket("EURUSD", d("1000"));
            case "OrderCancel" -> on.orderCancel(CancelOrderRequest.newBuilder().setOrderId("o1").build());
            case "OrderModify" -> on.orderModify(ModifyOrderRequest.newBuilder().setOrderId("o1").build());
            case "PositionClose" -> new CTraderSugar(on).close("p1");
            case "PositionModify" -> new CTraderSugar(on).protect("p1", d("1.1"), null);
            default -> throw new IllegalArgumentException(operation);
        }
    }

    @ParameterizedTest
    @MethodSource("lostTrades")
    void aTradeThatLostItsAnswerIsNeverSentAgain(String operation, Status.Code code) {
        state.tradeFailure = code.toStatus();
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> trade(account, operation));
        assertEquals(1, state.tradeCalls.get());
        assertEquals(operation, e.getOperation());
        assertEquals("TRADE_OUTCOME_UNKNOWN", e.getCode());
        assertEquals(code, e.getStatusCode());
        assertNotNull(e.getCause());
        assertEquals(operation, state.lastOperation);
        assertEquals(state.lastRequestId, e.getClientRequestId());
        assertEquals(32, e.getClientRequestId().length());
        Command command = new CTraderService(account).resolveOutcome(e);
        assertEquals(CommandState.COMPLETED, command.getState());
        assertEquals(e.getClientRequestId(), command.getClientRequestId());
        assertEquals(1, state.tradeCalls.get());
    }

    /** gRPC's own retries: a policy that retries everything must not replay a trade, over a real network channel. */
    @ParameterizedTest
    @MethodSource("tradeNames")
    void theChannelItselfNeverReplaysATrade(String operation) throws Exception {
        state.tradeFailure = Status.UNAVAILABLE;
        Server network = NettyServerBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0)).intercept(KEEP_HEADERS)
                .addService(new FakeTrading(state)).addService(new FakeMarket(state)).addService(new FakeAccount(state)).build().start();
        Map<String, Object> retryEverything = Map.of("methodConfig", List.of(Map.of("name", List.of(Map.of()), "retryPolicy", Map.of(
                "maxAttempts", 4.0, "initialBackoff", "0.01s", "maxBackoff", "0.01s", "backoffMultiplier", 1.0,
                "retryableStatusCodes", List.of("UNAVAILABLE")))));
        ManagedChannel channel = CTraderAccount.configure(NettyChannelBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), network.getPort()))
                .usePlaintext().defaultServiceConfig(retryEverything)).build();
        try (CTraderAccount onNetwork = new CTraderAccount("key-1", null, null, channel)) {
            assertThrows(TradeOutcomeUnknownException.class, () -> trade(onNetwork, operation));
            assertEquals(1, state.tradeCalls.get());
        } finally {
            network.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    static Stream<String> tradeNames() {
        return Stream.of("OrderSend", "OrderCancel", "OrderModify", "PositionClose", "PositionModify");
    }

    @Test
    void aTradeTheCallerInterruptsKeepsItsRequestId() throws Exception {
        state.noAnswer = true;
        Thread caller = Thread.currentThread();
        Thread interrupter = new Thread(() -> {
            try {
                state.tradeArrived.await();
            } catch (InterruptedException ignored) {
                return;
            }
            caller.interrupt();
        });
        interrupter.start();
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class,
                () -> account.positionModify(ModifyPositionRequest.newBuilder().setPositionId("p1").setClientRequestId("cancel-me-1").build()));
        assertTrue(Thread.interrupted(), "the interrupt must stay visible to the caller");
        interrupter.join();
        assertEquals("cancel-me-1", e.getClientRequestId());
        assertEquals(Status.Code.CANCELLED, e.getStatusCode());
        assertEquals(1, state.tradeCalls.get());
    }

    @Test
    void closingTheAccountDuringATradeKeepsItsRequestId() {
        state.noAnswer = true;
        new Thread(() -> {
            try {
                state.tradeArrived.await();
            } catch (InterruptedException ignored) {
                return;
            }
            account.close();
        }).start();
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> trade(account, "OrderCancel"));
        assertEquals(state.lastRequestId, e.getClientRequestId());
        assertEquals(1, state.tradeCalls.get());
    }

    @ParameterizedTest
    @MethodSource("tradeNames")
    void aTradeThatTimesOutIsUnknown(String operation) {
        state.noAnswer = true;
        account.setCallTimeout(Duration.ofMillis(300));
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> trade(account, operation));
        assertEquals(Status.Code.DEADLINE_EXCEEDED, e.getStatusCode());
        assertEquals(1, state.tradeCalls.get());
    }

    @ParameterizedTest
    @MethodSource("tradeNames")
    void anEmptyAnswerIsUnknownToo(String operation) {
        state.emptyAnswer = true;
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> trade(account, operation));
        assertEquals(operation, e.getOperation());
        assertEquals(state.lastRequestId, e.getClientRequestId());
        assertEquals(1, state.tradeCalls.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "has space", "dots.are.bad", "ümlaut-12", "line-break-1\n"})
    void aBadRequestIdIsRefusedBeforeAnythingIsSent(String id) {
        assertThrows(IllegalArgumentException.class, () -> account.orderSend(PlaceOrderRequest.newBuilder().setClientRequestId(id).build()));
        assertThrows(IllegalArgumentException.class, () -> account.orderCancel(CancelOrderRequest.newBuilder().setOrderId("1").setClientRequestId(id).build()));
        assertThrows(IllegalArgumentException.class, () -> account.orderModify(ModifyOrderRequest.newBuilder().setOrderId("1").setClientRequestId(id).build()));
        assertThrows(IllegalArgumentException.class, () -> account.positionClose(ClosePositionRequest.newBuilder().setPositionId("1").setClientRequestId(id).build()));
        assertThrows(IllegalArgumentException.class, () -> account.positionModify(ModifyPositionRequest.newBuilder().setPositionId("1").setClientRequestId(id).build()));
        assertThrows(IllegalArgumentException.class, () -> account.orderSend(PlaceOrderRequest.newBuilder().setClientRequestId("x".repeat(101)).build()));
        assertEquals(0, state.tradeCalls.get());
    }

    @Test
    void anUnknownExecutionIsNotReportedAsFinished() {
        state.tradeFailure = Status.UNAVAILABLE;
        state.commandState = CommandState.EXECUTION_UNKNOWN;
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> new CTraderSugar(account).buyMarket("EURUSD", d("1")));
        Command command = new CTraderService(account).resolveOutcome(e, Duration.ofMillis(700));
        assertEquals(CommandState.EXECUTION_UNKNOWN, command.getState());
        assertTrue(state.getCommandCalls.get() >= 2);
        assertEquals(1, state.tradeCalls.get());
    }

    @Test
    void aCommandWithoutARecordIsNullAndNothingIsSentAgain() {
        state.tradeFailure = Status.UNAVAILABLE;
        state.commandNotFound = true;
        TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> new CTraderSugar(account).buyMarket("EURUSD", d("1")));
        CTraderService service = new CTraderService(account);
        service.noRecordWait = Duration.ofMillis(300);
        assertNull(service.resolveOutcome(e));
        assertTrue(state.getCommandCalls.get() >= 2);
        assertEquals(1, state.tradeCalls.get());
    }

    @Test
    void aRefusedTradeIsAnOrdinaryError() {
        state.tradeFailure = Status.PERMISSION_DENIED.withDescription("API_KEY_READ_ONLY: no trading");
        ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(account).sellMarket("EURUSD", d("1")));
        assertFalse(e instanceof TradeOutcomeUnknownException);
        assertEquals("API_KEY_READ_ONLY", e.getCode());
        assertEquals(state.lastRequestId, e.getClientRequestId());
        assertEquals(1, state.tradeCalls.get());
    }

    @Test
    void ordersCarryExactDecimalsAndTheCallersRequestId() {
        new CTraderService(account).order("eurusd", "buy", "limit", d("1000.5"), d("1.00001"), d("0.00001"), null, "my-request-1");
        PlaceOrderRequest o = state.lastOrder;
        assertEquals(List.of("7", "buy", "limit", "1000.5", "1.00001", "0.00001", "my-request-1"),
                List.of(o.getSymbolId(), o.getSide(), o.getType(), o.getQuantity().getValue(), o.getPrice().getValue(), o.getStopLoss().getValue(), o.getClientRequestId()));
        assertFalse(o.hasTakeProfit());
        new CTraderSugar(account).sellMarket("EURUSD", new BigDecimal("1E+5"));
        assertEquals("100000", state.lastOrder.getQuantity().getValue());
        assertEquals("0.00000001", CTraderAccount.dec(new BigDecimal("1E-8")).getValue());
    }

    @Test
    void badOrdersAreRefusedBeforeAnythingIsSent() {
        CTraderService service = new CTraderService(account);
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "long", d("1")));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "fok", d("1"), null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "limit", d("1"), null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", d("0")));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", d("-1")));
        assertThrows(IllegalArgumentException.class, () -> service.order("", "buy", d("1")));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "market", d("1"), d("1"), null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "limit", d("1"), d("0"), null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "limit", d("1"), d("1"), d("-1"), null, null));
        assertThrows(IllegalArgumentException.class, () -> service.order("EURUSD", "buy", "limit", d("1"), d("1"), null, d("0"), null));
        CTraderSugar sugar = new CTraderSugar(service);
        assertThrows(IllegalArgumentException.class, () -> sugar.close("p1", d("0")));
        assertThrows(IllegalArgumentException.class, () -> sugar.close(""));
        assertThrows(IllegalArgumentException.class, () -> sugar.close(" ", d("1")));
        assertThrows(IllegalArgumentException.class, () -> sugar.protect("p1", null, null));
        assertThrows(IllegalArgumentException.class, () -> sugar.protect("p1", d("-1"), null));
        assertThrows(IllegalArgumentException.class, () -> sugar.protect("", d("1"), null));
        assertThrows(IllegalArgumentException.class, () -> sugar.clearProtection("p1", false, false));
        assertThrows(IllegalArgumentException.class, () -> sugar.clearProtection(""));
        assertThrows(IllegalArgumentException.class, () -> account.orderCancel(CancelOrderRequest.getDefaultInstance()));
        assertThrows(IllegalArgumentException.class, () -> account.orderModify(ModifyOrderRequest.getDefaultInstance()));
        assertEquals("SYMBOL_NOT_FOUND", assertThrows(ApiException.class, () -> service.order("NOPE", "buy", d("1"))).getCode());
        assertEquals(0, state.tradeCalls.get());
    }

    @Test
    void protectAndCloseSendOnlyWhatWasGiven() {
        CTraderSugar sugar = new CTraderSugar(account);
        sugar.protect("p1", null, d("1.25"));
        assertFalse(state.lastModify.hasStopLoss());
        assertEquals("1.25", state.lastModify.getTakeProfit().getValue().getValue());
        sugar.close("p1", d("500"));
        assertEquals("500", state.lastClose.getQuantity().getValue());
    }

    @Test
    void closingAWholePositionSendsItsOwnSize() {
        CTraderSugar sugar = new CTraderSugar(account);
        sugar.close("p1");
        assertEquals("p1", state.lastClose.getPositionId());
        assertEquals("1000.50", state.lastClose.getQuantity().getValue());
        assertThrows(IllegalArgumentException.class, () -> sugar.close("p2", null), "an unknown size must not mean all of it");
        sugar.close("p2");
        assertEquals("2000", state.lastClose.getQuantity().getValue());
        assertEquals("POSITION_NOT_FOUND", assertThrows(ApiException.class, () -> sugar.close("p3")).getCode());
        assertEquals(2, state.tradeCalls.get());
        sugar.closeAll();
        assertEquals("2000", state.lastClose.getQuantity().getValue());
        assertEquals(4, state.tradeCalls.get());
    }

    @Test
    void clearProtectionSendsClear() {
        CTraderSugar sugar = new CTraderSugar(account);
        sugar.clearProtection("p1", true, false);
        assertTrue(state.lastModify.getStopLoss().getClear());
        assertFalse(state.lastModify.hasTakeProfit());
        sugar.clearProtection("p1");
        assertTrue(state.lastModify.getStopLoss().getClear());
        assertTrue(state.lastModify.getTakeProfit().getClear());
    }

    @Test
    void positionsCanBeFilteredBySymbol() {
        CTraderService service = new CTraderService(account);
        assertEquals(2, service.positions().size());
        assertEquals(1, service.positions("EURUSD").size());
        assertEquals("p1", service.positions("EURUSD").get(0).getId());
    }

    @Test
    void aMissingValueIsNullNotZero() {
        CTraderService service = new CTraderService(account);
        assertNull(service.equity());
        assertEquals(new CTraderService.BidAsk(d("1.10001"), null), service.quote("EURUSD"));
    }

    @Test
    void aStreamSubscribesAgainAfterAFailureAndAfterANormalEnd() {
        state.failStreams.set(1);
        List<String> told = new ArrayList<>();
        account.setStreamReconnecting((stream, reason) -> told.add(stream + " " + reason.getCode()));
        int seen = 0;
        try (EventStream events = account.onQuotes(List.of("7"))) {
            for (StreamEvent e : events) {
                assertEquals("7", e.getQuote().getSymbolId());
                assertEquals(1, e.getSequence());
                if (++seen == 3) {
                    break;
                }
            }
            assertEquals(2, events.getReconnects());
        }
        assertEquals(List.of("OnQuotes SERVICE_STARTING", "OnQuotes STREAM_ENDED"), told);
        assertEquals(3, state.streamCalls.get());
    }

    @Test
    void aStreamStaysWithItsConnection() {
        signIn();
        String first = account.getId();
        try (EventStream events = account.onQuotes(List.of("7"))) {
            events.next();
            account.connect("42");
            events.next();
        }
        assertNotEquals(first, account.getId());
        assertEquals(List.of(first, first), state.idsOnStream);
    }

    @Test
    void aListenerThatThrowsDoesNotEndTheStream() {
        account.setStreamReconnecting((stream, reason) -> {
            throw new IllegalStateException("mine");
        });
        try (EventStream events = account.onQuotes(List.of("7"))) {
            events.next();
            events.next();
        }
        account.setStreamReconnecting(null);
        try (EventStream events = account.onQuotes(List.of("7"))) {
            events.next();
            events.next();
        }
    }

    @Test
    void aQuoteStreamNeedsOneToTwentySymbols() {
        assertThrows(IllegalArgumentException.class, () -> account.onQuotes(List.of()));
        assertThrows(IllegalArgumentException.class, () -> account.onQuotes(Collections.nCopies(21, "7")));
        assertThrows(IllegalArgumentException.class, () -> account.onQuotes(List.of("7", "")));
        account.onQuotes(Collections.nCopies(20, "7")).close();
        assertEquals(0, state.streamCalls.get());
    }

    @Test
    void aStreamStopsOnARealError() {
        try (EventStream events = account.onTrade()) {
            ApiException e = assertThrows(ApiException.class, events::hasNext);
            assertEquals("INSUFFICIENT_FUNDS", e.getCode());
            assertFalse(events.hasNext());
        }
        assertEquals(1, state.streamCalls.get());
    }

    @Test
    void closingAStreamFromAnotherThreadEndsTheLoop() throws Exception {
        try (EventStream events = account.onAccount()) {
            assertEquals("account", events.next().getKind());
            Thread closer = new Thread(() -> {
                CTraderAccount.pause(100);
                events.close();
            });
            closer.start();
            assertFalse(events.hasNext());
            closer.join();
        }
        assertEquals(1, state.streamCalls.get());
    }

    @Test
    void closingTheAccountEndsItsStreams() {
        EventStream events = account.onAccount();
        events.next();
        account.close();
        assertFalse(events.hasNext());
        assertFalse(account.onAccount().hasNext());
        assertEquals(1, state.streamCalls.get());
    }

    @Test
    void aBlankKeyNeverReachesTheService() {
        assertEquals("TRIAL", CTraderAccount.resolveKey("  ", null));
        assertEquals("TRIAL", CTraderAccount.resolveKey(null, " "));
        assertEquals("from-env", CTraderAccount.resolveKey("", " from-env "));
        assertEquals("given", CTraderAccount.resolveKey("given", "from-env"));
        assertThrows(IllegalArgumentException.class, () -> CTraderAccount.resolveKey("a\nb", null));
        try (CTraderAccount a = new CTraderAccount("  ")) {
            assertEquals(CTraderAccount.resolveKey(null, System.getenv("MRPC_API_KEY")), a.getApiKey());
            assertEquals("ct.mrpc.pro:443", a.getGrpcServer());
        }
        assertThrows(IllegalArgumentException.class, () -> new CTraderAccount("k", null, "not-a-guid"));
        assertEquals("host:1", CTraderAccount.resolveServer("https://host:1/"));
        assertThrows(IllegalArgumentException.class, () -> CTraderAccount.resolveServer("http://host:1"));
        assertThrows(IllegalArgumentException.class, () -> CTraderAccount.resolveServer("http://127.0.0.1.example.com:1"));
        assertThrows(IllegalArgumentException.class, () -> CTraderAccount.resolveServer("http://localhost@example.com:1"));
        assertEquals("127.0.0.1:5000", CTraderAccount.resolveServer("http://127.0.0.1:5000"));
        assertEquals("localhost:5000", CTraderAccount.resolveServer("HTTP://localhost:5000/"));
    }

    private static final class Rest implements AutoCloseable {
        final List<String> seen = new ArrayList<>(), keys = new ArrayList<>();
        private final HttpServer http;

        /** Each answer is a status code and a body, in order. */
        Rest(Object... answers) throws Exception {
            http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            http.createContext("/", exchange -> {
                int next = seen.size() * 2;
                exchange.getResponseHeaders().set("Location", "/elsewhere");
                seen.add(exchange.getRequestMethod() + " " + exchange.getRequestURI());
                keys.add(exchange.getRequestHeaders().getFirst("APIKey"));
                exchange.getRequestBody().readAllBytes();
                if ((Integer) answers[next] < 0) {
                    exchange.close(); // a cut connection
                    return;
                }
                byte[] body = ((String) answers[next + 1]).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders((Integer) answers[next], body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            http.start();
        }

        String base() {
            return "http://127.0.0.1:" + http.getAddress().getPort();
        }

        @Override
        public void close() {
            http.stop(0);
        }
    }

    @Test
    void browserSignInWaitsForThePersonAndReturnsTheAccounts() throws Exception {
        try (Rest rest = new Rest(200, "{\"authorizeUrl\":\"https://id.example/x\",\"state\":\"s1\"}",
                422, "{\"error\":{\"reason\":\"OAUTH_PENDING\",\"message\":\"wait\"}}",
                200, "{\"grantId\":\"g9\",\"accounts\":[{\"accountId\":\"5\",\"accountNumber\":\"77\",\"name\":\"B\",\"currency\":\"EUR\",\"live\":false}]}")) {
            account.restBase = rest.base();
            account.signInPoll = Duration.ofMillis(5);
            CTraderSignIn signIn = account.beginBrowserSignIn();
            assertEquals("https://id.example/x", signIn.authorizeUrl());
            assertFalse(signIn.toString().contains("s1"));
            List<ProviderAccount> found = account.completeBrowserSignIn(signIn);
            assertEquals(1, found.size());
            assertEquals(ProviderAccount.newBuilder().setAccountId("5").setAccountNumber("77").setName("B").setCurrency("EUR").build(), found.get(0));
            assertEquals("g9", account.getGrantId());
            assertEquals(List.of("POST /OAuth/Begin", "GET /OAuth/Result?state=s1", "GET /OAuth/Result?state=s1"), rest.seen);
            assertEquals(List.of("key-1", "key-1", "key-1"), rest.keys);
        }
    }

    @Test
    void browserSignInWaitsThroughShortFailures() throws Exception {
        try (Rest rest = new Rest(502, "<html>", 503, "{\"error\":{\"reason\":\"SERVICE_STARTING\",\"message\":\"wait\"}}", 504, "", 429, "", -1, "",
                200, "{\"grantId\":\"g9\",\"accounts\":[]}")) {
            account.restBase = rest.base();
            account.signInPoll = Duration.ofMillis(5);
            assertEquals(List.of(), account.completeBrowserSignIn(new CTraderSignIn("", "s")));
            assertEquals("g9", account.getGrantId());
            assertEquals(6, rest.seen.size());
        }
        // Nobody answers at all: an ApiException at the end of the time, not a bare network error.
        account.restBase = "http://127.0.0.1:1";
        assertEquals("UNAVAILABLE", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(new CTraderSignIn("", "s"), Duration.ofMillis(50))).getCode());
    }

    @Test
    void aStalledAnswerDoesNotHangTheSignIn() throws Exception {
        try (java.net.ServerSocket stalled = new java.net.ServerSocket(0, 50, InetAddress.getLoopbackAddress())) {
            Thread server = new Thread(() -> {
                try {
                    while (true) {
                        java.net.Socket s = stalled.accept();
                        s.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 100\r\n\r\n{".getBytes(StandardCharsets.US_ASCII));
                        s.getOutputStream().flush();
                    }
                } catch (java.io.IOException e) {
                    // closed
                }
            });
            server.setDaemon(true);
            server.start();
            account.restBase = "http://127.0.0.1:" + stalled.getLocalPort();
            account.setCallTimeout(Duration.ofMillis(500));
            account.signInPoll = Duration.ofMillis(5);
            long start = System.nanoTime();
            assertEquals("DEADLINE_EXCEEDED", assertThrows(ApiException.class, account::beginBrowserSignIn).getCode());
            assertEquals("DEADLINE_EXCEEDED", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(new CTraderSignIn("", "s"), Duration.ofSeconds(2))).getCode());
            assertTrue(System.nanoTime() - start < 8_000_000_000L);
        }
    }

    @Test
    void aRefusedBrowserSignInKeepsTheReason() throws Exception {
        try (Rest rest = new Rest(400, "{\"error\":{\"reason\":\"OAUTH_ACCESS_DENIED\",\"message\":\"no\"}}", 200, "<html>", 200, "{\"accounts\":[]}",
                422, "{\"error\":{\"reason\":\"OAUTH_PENDING\",\"message\":\"wait\"}}", 302, "", 307, "", 200, "{\"authorizeUrl\":\"http://plain\",\"state\":\"s\"}")) {
            account.restBase = rest.base();
            CTraderSignIn signIn = new CTraderSignIn("", "s");
            assertEquals("OAUTH_ACCESS_DENIED", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(signIn)).getCode());
            assertEquals("BAD_RESPONSE", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(signIn)).getCode());
            assertEquals("BAD_RESPONSE", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(signIn)).getCode());
            assertEquals("OAUTH_PENDING", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(signIn, Duration.ZERO)).getCode());
            // A redirect is an error: following it would hand the key to another host.
            assertEquals("HTTP_302", assertThrows(ApiException.class, () -> account.completeBrowserSignIn(signIn)).getCode());
            assertEquals("HTTP_307", assertThrows(ApiException.class, account::beginBrowserSignIn).getCode());
            assertFalse(rest.seen.stream().anyMatch(s -> s.contains("elsewhere")));
            assertEquals("BAD_RESPONSE", assertThrows(ApiException.class, account::beginBrowserSignIn).getCode(), "only an https address is shown to the person");
            assertEquals("", account.getGrantId());
        }
    }
}
