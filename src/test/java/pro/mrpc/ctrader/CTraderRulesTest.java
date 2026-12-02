package pro.mrpc.ctrader;

import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static pro.mrpc.ctrader.CTraderTest.ID;
import static pro.mrpc.ctrader.CTraderTest.answer;
import static pro.mrpc.ctrader.CTraderTest.header;

/** The rules that keep a trade on its account and tell the truth about what became of it. */
@Timeout(60)
class CTraderRulesTest {

    /** A service with a script: what each connection sees and what each question is answered. */
    private static final class Script {
        final Map<String, String> accountOf = Collections.synchronizedMap(new HashMap<>());
        final Map<String, List<Instrument>> symbols = new HashMap<>();
        final List<String> symbolReads = Collections.synchronizedList(new ArrayList<>());
        final List<String> summaryReads = Collections.synchronizedList(new ArrayList<>());
        final List<String> connects = Collections.synchronizedList(new ArrayList<>());
        final List<String> disconnects = Collections.synchronizedList(new ArrayList<>());
        final List<String> trades = Collections.synchronizedList(new ArrayList<>());
        final List<String> asked = Collections.synchronizedList(new ArrayList<>());
        final Deque<Object> tradeAnswers = new ArrayDeque<>();      // Status or Command.Builder
        final Deque<Object> commandAnswers = new ArrayDeque<>();    // Status or Command.Builder; the last one stays
        final Deque<List<Position>> positions = new ArrayDeque<>(); // the last one stays
        final List<Order> orders = new ArrayList<>();
        final Deque<Status> connectFailures = new ArrayDeque<>();
        final Deque<Status> positionFailures = new ArrayDeque<>();
        final AtomicInteger failSummary = new AtomicInteger();
        volatile Runnable onSymbols = () -> { }, onPositions = () -> { }, onSummary = () -> { }, onTrade = () -> { }, onConnect = () -> { };
        volatile java.util.function.Consumer<String> onDisconnect = id -> { };
        final Map<String, Status> disconnectFailures = new HashMap<>();
        volatile PlaceOrderRequest order;
        volatile HistoryRequest history;
        volatile BarsRequest bars;
        volatile Function<StreamObserver<StreamEvent>, Boolean> stream;
        final AtomicInteger subscriptions = new AtomicInteger();

        private void trade(String operation, String requestId, StreamObserver<Command> o) {
            trades.add(operation + " " + accountOf.getOrDefault(header(ID), "none") + " " + requestId);
            onTrade.run();
            Object next = tradeAnswers.isEmpty() ? Command.newBuilder().setState(CommandState.COMPLETED) : tradeAnswers.poll();
            if (next instanceof Status s) {
                o.onError(s.asRuntimeException());
            } else {
                answer(o, ((Command.Builder) next).setOperation(operation).setClientRequestId(requestId).build());
            }
        }

        Server start(String name) throws Exception {
            return InProcessServerBuilder.forName(name).intercept(CTraderTest.KEEP_HEADERS)
                    .addService(new ConnectionGrpc.ConnectionImplBase() {
                        @Override
                        public void connect(ConnectRequest r, StreamObserver<ConnectionReply> o) {
                            connects.add(header(ID));
                            onConnect.run();
                            if (!connectFailures.isEmpty()) {
                                Status s = connectFailures.poll();
                                if (s.getCode() == Status.Code.UNAVAILABLE) {
                                    accountOf.put(header(ID), r.getAccountId()); // opened, but the answer is lost
                                }
                                o.onError(s.asRuntimeException());
                                return;
                            }
                            accountOf.put(header(ID), r.getAccountId());
                            answer(o, ConnectionReply.newBuilder().setData(ConnectionData.newBuilder().setId(header(ID)).setAccountId(r.getAccountId())).build());
                        }

                        @Override
                        public void connectByToken(Empty r, StreamObserver<ConnectionReply> o) {
                            answer(o, ConnectionReply.newBuilder().setData(ConnectionData.newBuilder().setId(header(ID)).setAccountId(accountOf.get(header(ID)))).build());
                        }

                        @Override
                        public void disconnect(Empty r, StreamObserver<Empty> o) {
                            disconnects.add(header(ID));
                            onDisconnect.accept(header(ID));
                            if (disconnectFailures.containsKey(header(ID))) {
                                o.onError(disconnectFailures.get(header(ID)).asRuntimeException());
                            } else if (accountOf.remove(header(ID)) == null) {
                                o.onError(Status.NOT_FOUND.withDescription("TERMINAL_INSTANCE_NOT_FOUND: gone").asRuntimeException());
                            } else {
                                answer(o, Empty.getDefaultInstance());
                            }
                        }
                    })
                    .addService(new AccountHelperGrpc.AccountHelperImplBase() {
                        @Override
                        public void accountSummary(Empty r, StreamObserver<AccountSummaryReply> o) {
                            summaryReads.add(accountOf.get(header(ID)));
                            onSummary.run();
                            if (failSummary.getAndDecrement() > 0) {
                                o.onError(Status.UNAVAILABLE.asRuntimeException());
                            } else {
                                answer(o, AccountSummaryReply.newBuilder().setAccountId(accountOf.get(header(ID))).build());
                            }
                        }

                        @Override
                        public void openedOrders(Empty r, StreamObserver<Snapshot> o) {
                            onPositions.run();
                            if (!positionFailures.isEmpty()) {
                                o.onError(positionFailures.poll().asRuntimeException());
                                return;
                            }
                            List<Position> now = positions.size() > 1 ? positions.poll() : positions.isEmpty() ? List.of() : positions.peek();
                            answer(o, Snapshot.newBuilder().addAllPositions(now).addAllOrders(orders).build());
                        }

                        @Override
                        public void history(HistoryRequest r, StreamObserver<HistoryReply> o) {
                            history = r;
                            answer(o, HistoryReply.getDefaultInstance());
                        }
                    })
                    .addService(new QuoteHistoryGrpc.QuoteHistoryImplBase() {
                        @Override
                        public void bars(BarsRequest r, StreamObserver<BarsReply> o) {
                            bars = r;
                            answer(o, BarsReply.getDefaultInstance());
                        }
                    })
                    .addService(new MarketInfoGrpc.MarketInfoImplBase() {
                        @Override
                        public void symbols(Empty r, StreamObserver<InstrumentsReply> o) {
                            String account = accountOf.getOrDefault(header(ID), "none");
                            symbolReads.add(account);
                            onSymbols.run();
                            answer(o, InstrumentsReply.newBuilder().addAllInstruments(symbols.getOrDefault(account, List.of())).build());
                        }
                    })
                    .addService(new TradingHelperGrpc.TradingHelperImplBase() {
                        @Override
                        public void orderSend(PlaceOrderRequest r, StreamObserver<Command> o) {
                            order = r;
                            trade("OrderSend", r.getClientRequestId(), o);
                        }

                        @Override
                        public void positionClose(ClosePositionRequest r, StreamObserver<Command> o) {
                            trade("PositionClose " + r.getPositionId(), r.getClientRequestId(), o);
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
                        public void positionModify(ModifyPositionRequest r, StreamObserver<Command> o) {
                            trade("PositionModify", r.getClientRequestId(), o);
                        }

                        @Override
                        public void getCommand(GetCommandRequest r, StreamObserver<Command> o) {
                            asked.add(accountOf.getOrDefault(header(ID), "none") + " " + r.getOperation() + " " + r.getClientRequestId());
                            Object next = commandAnswers.size() > 1 ? commandAnswers.poll() : commandAnswers.peek();
                            if (next instanceof Status s) {
                                o.onError(s.asRuntimeException());
                            } else {
                                answer(o, ((Command.Builder) next).clone().setOperation(r.getOperation()).setClientRequestId(r.getClientRequestId()).build());
                            }
                        }
                    })
                    .addService(new SubscriptionServiceGrpc.SubscriptionServiceImplBase() {
                        @Override
                        public void onAccount(Empty r, StreamObserver<StreamEvent> o) {
                            subscriptions.incrementAndGet();
                            stream.apply(o);
                        }
                    }).build().start();
        }
    }

    private final Script script = new Script();
    private String serverName;
    private Server server;
    private CTraderAccount account;
    private CTraderService service;
    private CTraderSugar sugar;

    @BeforeEach
    void start() throws Exception {
        String name = InProcessServerBuilder.generateName();
        serverName = name;
        server = script.start(name);
        account = open(name, "key-1");
        service = new CTraderService(account);
        service.noRecordWait = Duration.ofMillis(300);
        service.positionWait = Duration.ofMillis(400);
        sugar = new CTraderSugar(service);
        script.symbols.put("A", List.of(symbol("12", "EURUSD"), symbol("16", "Dup"), symbol("17", "DUP"), symbol("99", "12")));
        script.symbols.put("B", List.of(symbol("41", "EURUSD"), symbol("12", "XAUUSD")));
    }

    private CTraderAccount openWithId(String id) {
        return new CTraderAccount("key-1", null, id, CTraderAccount.configure(InProcessChannelBuilder.forName(serverName)).build());
    }

    private static CTraderAccount open(String server, String key) {
        return new CTraderAccount(key, null, null, CTraderAccount.configure(InProcessChannelBuilder.forName(server)).build());
    }

    @AfterEach
    void stop() throws Exception {
        account.close();
        server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS);
    }

    private static Instrument symbol(String id, String name) {
        return Instrument.newBuilder().setId(id).setName(name).build();
    }

    private static Position position(String id, String symbol, String side, String quantity) {
        return Position.newBuilder().setId(id).setSymbolId(symbol).setSide(side).setQuantity(DecimalValue.newBuilder().setValue(quantity)).build();
    }

    private static Command.Builder state(CommandState state) {
        return Command.newBuilder().setState(state);
    }

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    private TradeOutcomeUnknownException lost(org.junit.jupiter.api.function.Executable f) {
        Throwable e = assertThrows(Throwable.class, f, () -> received());
        if (e instanceof TradeOutcomeUnknownException unknown) {
            return unknown;
        }
        Thread.interrupted();
        throw new AssertionError("not an unknown outcome: " + describe(e), e);
    }

    /** Everything that is needed to see from the log of a failed test what happened. */
    private String describe(Throwable e) {
        return e + (e instanceof ApiException a ? " code=" + a.getCode() + " results=" + a.getResults() : "") + received();
    }

    private String received() {
        return " the service received=" + script.trades;
    }

    // ---------------------------------------------------------------- one operation, one connection

    @Test
    void symbolsBelongToAConnection() {
        account.connect("A", "g");
        sugar.buyMarket("EURUSD", d("1"));
        assertEquals("12", script.order.getSymbolId());
        account.connect("B", "g");
        sugar.buyMarket("EURUSD", d("1"));
        assertEquals("41", script.order.getSymbolId());
        assertTrue(script.trades.get(0).startsWith("OrderSend A") && script.trades.get(1).startsWith("OrderSend B"), script.trades.toString());
        script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "41", "buy", "1")));
        assertEquals("p2", service.positions("EURUSD").get(0).getId());
        sugar.buyMarket("EURUSD", d("1"));
        assertEquals(List.of("A", "B"), script.symbolReads, "each list is read once");
    }

    @Test
    void anEmptySymbolListIsNotKeptAndAMissIsReadOnceMore() {
        List<Instrument> real = script.symbols.remove("A");
        account.connect("A", "g");
        assertEquals("SYMBOL_NOT_FOUND", assertThrows(ApiException.class, () -> service.symbol("EURUSD")).getCode());
        assertEquals(1, script.symbolReads.size());
        script.symbols.put("A", real);
        assertEquals("12", service.symbol("EURUSD").getId());
        assertEquals(2, script.symbolReads.size());
        script.symbols.put("A", List.of(symbol("5", "NEW")));
        assertEquals("5", service.symbol("NEW").getId());
        assertEquals(3, script.symbolReads.size());
        assertThrows(ApiException.class, () -> service.symbol("NOPE"));
        assertEquals(4, script.symbolReads.size());
    }

    @Test
    void aNameIsFoundExactlyThenInAnyCaseThenById() {
        account.connect("A", "g");
        assertEquals("12", service.symbol("eurusd").getId());
        assertEquals("16", service.symbol("Dup").getId());
        assertEquals("17", service.symbol("DUP").getId());
        ApiException e = assertThrows(ApiException.class, () -> sugar.buyMarket("dup", d("1")));
        assertEquals("SYMBOL_AMBIGUOUS", e.getCode());
        assertTrue(e.getMessage().contains("16") && e.getMessage().contains("17"), e.getMessage());
        assertEquals(0, script.trades.size());
        assertEquals("99", service.symbol("12").getId(), "a name wins over an id");
        assertEquals("12", service.symbolById("12").getId());
        assertEquals("16", service.symbol("16").getId());
        assertThrows(ApiException.class, () -> service.symbolById("EURUSD"));
    }

    @Test
    void anOrderStaysOnTheAccountItStartedOn() {
        account.connect("A", "g");
        script.onSymbols = () -> {
            script.onSymbols = () -> { };
            account.connect("B", "g");
        };
        sugar.buyMarket("EURUSD", d("1"));
        assertEquals("12", script.order.getSymbolId());
        assertTrue(script.trades.get(0).startsWith("OrderSend A"), script.trades.toString());
        assertEquals("B", script.accountOf.get(account.getId()));
    }

    @Test
    void aCloseAndEveryCloseOfCloseAllStayOnTheAccountTheyStartedOn() {
        script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "12", "buy", "1")));
        account.connect("A", "g");
        Runnable toB = () -> {
            script.onPositions = () -> { };
            account.connect("B", "g");
        };
        script.onPositions = toB;
        sugar.close("p1");
        assertTrue(script.trades.get(0).startsWith("PositionClose p1 A"), script.trades.toString());
        account.connect("A", "g");
        script.onPositions = toB;
        assertEquals(2, sugar.closeAll().size());
        assertTrue(script.trades.get(1).startsWith("PositionClose p1 A") && script.trades.get(2).startsWith("PositionClose p2 A"), script.trades.toString());
    }

    @Test
    void aRetriedReadStaysOnItsConnection() {
        account.connect("A", "g");
        script.failSummary.set(1);
        script.onSummary = () -> {
            script.onSummary = () -> { };
            account.connect("B", "g");
        };
        assertEquals("A", account.accountSummary().getAccountId());
        assertEquals(List.of("A", "A"), script.summaryReads);
    }

    // ---------------------------------------------------------------- connections

    @Test
    void aLostConnectCanBeRepeatedWithTheSameId() {
        script.connectFailures.add(Status.UNAVAILABLE);
        ApiException e = assertThrows(ApiException.class, () -> account.connect("A", "g"));
        assertEquals(script.connects.get(0), e.getConnectionId());
        assertEquals(script.connects, account.getConnectionIds(), "it may be open and cost money");
        assertEquals("", account.getId());
        account.connect("A", "g");
        assertEquals(script.connects.get(0), script.connects.get(1));
        assertEquals(1, script.accountOf.size());
        assertEquals(List.of(account.getId()), account.getConnectionIds());
        account.connect("A", "g");
        assertNotEquals(script.connects.get(1), script.connects.get(2));
    }

    @Test
    void aLostConnectIsNotMixedUpWithAnotherAccount() {
        script.connectFailures.add(Status.UNAVAILABLE);
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        account.connect("B", "g");
        assertNotEquals(script.connects.get(0), script.connects.get(1));
        script.connectFailures.add(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up"));
        ApiException e = assertThrows(ApiException.class, () -> account.connect("A", "g"));
        assertEquals("INSUFFICIENT_FUNDS", e.getCode());
        assertEquals(List.of(script.connects.get(0), account.getId()), account.getConnectionIds(), "the lost one may still be open");
    }

    @Test
    void disconnectClosesTheConnectionThatIsNamed() {
        account.connect("A", "g");
        String first = account.getId();
        account.connect("B", "g");
        String second = account.getId();
        assertEquals(List.of(first, second), account.getConnectionIds());
        account.disconnect(first);
        assertEquals(List.of(second), account.getConnectionIds());
        account.disconnect();
        assertEquals(List.of(first, second), script.disconnects);
        assertEquals(List.of(), account.getConnectionIds());
        assertEquals("TERMINAL_INSTANCE_NOT_FOUND", assertThrows(ApiException.class, () -> account.disconnect(first)).getCode());
    }

    @Test
    void trialIsVisible() {
        assertFalse(account.isTrial());
        try (CTraderAccount trial = new CTraderAccount("TRIAL")) {
            assertTrue(trial.isTrial());
        }
    }

    // ---------------------------------------------------------------- what became of a trade

    @Test
    void waitForResultGoesThroughEveryStateAndShortFailures() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.ACCEPTED));
        Command first = sugar.buyMarket("EURUSD", d("1"));
        script.commandAnswers.add(state(CommandState.ACCEPTED));
        script.commandAnswers.add(Status.UNAVAILABLE);
        script.commandAnswers.add(state(CommandState.DISPATCHING));
        script.commandAnswers.add(Status.FAILED_PRECONDITION.withDescription("RATE_LIMITED"));
        script.commandAnswers.add(state(CommandState.SUBMITTED).setOrderId("o1"));
        script.commandAnswers.add(Status.DEADLINE_EXCEEDED);
        script.commandAnswers.add(state(CommandState.EXECUTION_UNKNOWN));
        script.commandAnswers.add(state(CommandState.COMPLETED).setPositionId("p1"));
        account.connect("B", "g"); // the question goes to the connection the trade was sent on
        Command last = service.waitForResult(first);
        assertEquals(CommandState.COMPLETED, last.getState());
        assertEquals("p1", last.getPositionId());
        assertEquals(8, script.asked.size());
        assertTrue(script.asked.stream().allMatch(s -> s.equals("A OrderSend " + first.getClientRequestId())), script.asked.toString());
        assertEquals(1, script.trades.size());
        assertSame(last, service.waitForResult(last), "a final state is not asked again");
        assertEquals(8, script.asked.size());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACCEPTED", "DISPATCHING", "SUBMITTED", "EXECUTION_UNKNOWN"})
    void waitForResultReturnsTheLastStateWhenTheTimeIsOver(CommandState state) {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.ACCEPTED));
        script.commandAnswers.add(state(state));
        Command last = service.waitForResult(sugar.buyMarket("EURUSD", d("1")), Duration.ofMillis(700));
        assertEquals(state, last.getState());
        assertFalse(CTraderService.isFinal(last));
    }

    @Test
    void aRestingOrderIsNotWaitedForButAMarketOrderIs() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED).setOrderId("o1"));
        script.commandAnswers.add(state(CommandState.SUBMITTED).setOrderId("o1"));
        Command limit = service.waitForResult(sugar.buyLimit("EURUSD", d("1"), d("1")));
        assertEquals(CommandState.SUBMITTED, limit.getState());
        assertEquals(1, script.asked.size());
        script.asked.clear();
        script.tradeAnswers.add(state(CommandState.SUBMITTED).setOrderId("o2"));
        service.waitForResult(sugar.buyMarket("EURUSD", d("1")), Duration.ofMillis(700));
        assertTrue(script.asked.size() >= 2);
        // An order of another run of the program: its own type is looked up.
        script.asked.clear();
        script.orders.add(Order.newBuilder().setId("o1").setType("stop").build());
        assertEquals(CommandState.SUBMITTED, service.waitForResult("OrderSend", "other-run-1", Duration.ofSeconds(30)).getState());
        assertEquals(1, script.asked.size());
    }

    @Test
    void waitForResultNeverLosesTheRequestId() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        Command sent = sugar.buyMarket("EURUSD", d("1"));
        script.commandAnswers.add(Status.UNAUTHENTICATED.withDescription("API_KEY_INVALID: no"));
        for (org.junit.jupiter.api.function.Executable question : List.<org.junit.jupiter.api.function.Executable>of(() -> service.waitForResult(sent), () -> service.resolveOutcome(sent),
                () -> service.waitForResult("OrderSend", sent.getClientRequestId(), Duration.ofSeconds(5)))) {
            TradeOutcomeUnknownException e = lost(question); // the question was refused, not the order
            assertEquals("API_KEY_INVALID", ((ApiException) e.getCause()).getCode());
            assertEquals(sent.getClientRequestId(), e.getClientRequestId());
        }
        script.commandAnswers.clear();
        script.commandAnswers.add(Status.UNAVAILABLE);
        assertEquals(CommandState.SUBMITTED, service.waitForResult(sent, Duration.ofMillis(300)).getState());
        assertEquals("my-id-123", assertThrows(ApiException.class, () -> service.waitForResult("OrderSend", "my-id-123", Duration.ofMillis(300))).getClientRequestId());
    }

    @Test
    void resolveAsksTheOldConnection() {
        account.connect("A", "g");
        String first = account.getId();
        script.tradeAnswers.add(Status.UNAVAILABLE);
        TradeOutcomeUnknownException e = lost(() -> sugar.buyMarket("EURUSD", d("1")));
        assertEquals(first, e.getConnectionId());
        assertTrue(!e.getMessage().contains(first) && e.getMessage().contains(e.getClientRequestId()), e.getMessage());
        account.connect("A", "g");
        script.accountOf.put(account.getId(), "A again");
        script.commandAnswers.add(state(CommandState.COMPLETED));
        assertEquals(CommandState.COMPLETED, service.resolveOutcome(e).getState());
        assertEquals(List.of("A OrderSend " + e.getClientRequestId()), script.asked);
        assertEquals(CommandState.COMPLETED, account.getCommand("OrderSend", e.getClientRequestId(), first).getState());
        assertTrue(script.asked.get(1).startsWith("A OrderSend"));
        account.getCommand("OrderSend", e.getClientRequestId());
        assertTrue(script.asked.get(2).startsWith("A again"));
    }

    @Test
    void resolveTakesACommandToo() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.EXECUTION_UNKNOWN));
        script.commandAnswers.add(state(CommandState.EXECUTION_UNKNOWN));
        script.commandAnswers.add(state(CommandState.REJECTED));
        assertEquals(CommandState.REJECTED, service.resolveOutcome(sugar.buyMarket("EURUSD", d("1"))).getState());
    }

    @Test
    void resolveRethrowsTheOriginalWhenItCannotFindOut() {
        account.connect("A", "g");
        for (Status answer : List.of(Status.UNAVAILABLE, Status.UNAUTHENTICATED.withDescription("API_KEY_INVALID: no"),
                Status.NOT_FOUND.withDescription("TERMINAL_INSTANCE_NOT_FOUND: gone"))) {
            script.tradeAnswers.add(Status.UNAVAILABLE);
            TradeOutcomeUnknownException e = lost(() -> sugar.buyMarket("EURUSD", d("1")));
            script.commandAnswers.clear();
            script.commandAnswers.add(answer);
            assertSame(e, lost(() -> service.resolveOutcome(e, Duration.ofMillis(400))), answer.toString());
            assertEquals(1, e.getSuppressed().length);
        }
        assertEquals(3, script.trades.size());
    }

    @Test
    void aRecordThatComesLateIsFound() {
        account.connect("A", "g");
        script.tradeAnswers.add(Status.UNAVAILABLE);
        TradeOutcomeUnknownException e = lost(() -> sugar.buyMarket("EURUSD", d("1")));
        script.commandAnswers.add(Status.NOT_FOUND.withDescription("Command not found."));
        script.commandAnswers.add(state(CommandState.COMPLETED));
        assertEquals(CommandState.COMPLETED, service.resolveOutcome(e).getState());
    }

    @Test
    void anInterruptDuringResolveKeepsTheRequestId() {
        account.connect("A", "g");
        script.tradeAnswers.add(Status.UNAVAILABLE);
        TradeOutcomeUnknownException e = lost(() -> sugar.buyMarket("EURUSD", d("1")));
        script.commandAnswers.add(Status.UNAVAILABLE); // no state is known, whichever comes first: the answer or the interrupt
        Thread.currentThread().interrupt();
        assertSame(e, lost(() -> service.resolveOutcome(e)));
        assertTrue(Thread.interrupted());
    }

    // ---------------------------------------------------------------- market order and its position

    @Test
    void theRealSizeOfThePositionIsReported() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED).setOrderId("o1"));
        script.commandAnswers.add(state(CommandState.SUBMITTED).setOrderId("o1"));
        script.commandAnswers.add(state(CommandState.COMPLETED).setPositionId("p9"));
        script.positions.add(List.of(position("p1", "12", "buy", "70")));
        script.positions.add(List.of(position("p1", "12", "buy", "70")));
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p9", "12", "buy", "500")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("1000"));
        assertEquals(CommandState.COMPLETED, r.command().getState());
        assertEquals("p9", r.position().getId());
        assertEquals(d("500"), r.opened());
        assertTrue(r.hasPosition() && r.positionsRead());
    }

    @Test
    void withoutAPositionIdEverythingThatChangedIsOnlyACandidate() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "sell", "5")));
        script.positions.add(List.of(position("p1", "12", "buy", "100"), position("p2", "12", "sell", "9"), position("p3", "13", "buy", "1")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(r.hasPosition()); // p1 grew by exactly 30, and still: another trade can have done that
        assertNull(r.opened());
        assertEquals(List.of("p1", "p2"), r.candidates().stream().map(Position::getId).toList());
        assertFalse(r.nothingChanged());
    }

    @Test
    void anotherTradesPositionIsNeverTaken() {
        account.connect("A", "g");
        // The order is killed (COMPLETED, no position id), while another program buys exactly the same size
        for (String size : List.of("1000", "5000")) {
            script.positions.clear();
            script.positions.add(List.of());
            script.positions.add(List.of(position("stranger", "12", "buy", size)));
            script.tradeAnswers.add(state(CommandState.COMPLETED));
            MarketResult r = sugar.buyMarketAndWait("EURUSD", d("1000"));
            assertNull(r.position());
            assertNull(r.opened());
            assertEquals("stranger", r.candidates().get(0).getId());
        }
        script.tradeAnswers.add(state(CommandState.REJECTED).setPositionId("stranger"));
        assertNull(sugar.buyMarketAndWait("EURUSD", d("1000")).position(), "a refused order never has a position");
    }

    @Test
    void moreThanWasOrderedIsNotCountedAsOurs() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "2000")));
        script.positions.add(List.of(position("p1", "12", "buy", "8000")));
        script.tradeAnswers.add(state(CommandState.COMPLETED).setPositionId("p1"));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("1000"));
        assertEquals("p1", r.position().getId());
        assertNull(r.opened(), "6000 more than before, but only 1000 were ordered");
        script.positions.clear();
        script.positions.add(List.of());
        script.positions.add(List.of(position("p9", "12", "buy", "6000")));
        script.tradeAnswers.add(state(CommandState.COMPLETED).setPositionId("p9"));
        assertNull(sugar.buyMarketAndWait("EURUSD", d("1000")).opened());
    }

    @Test
    void theConfirmedPositionCountsToo() {
        account.connect("A", "g");
        script.positions.add(List.of());
        script.positions.add(List.of(position("p9", "12", "buy", "1000")));
        script.tradeAnswers.add(state(CommandState.COMPLETED).setConfirmedPosition(position("p9", "12", "buy", "1000")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("1000"));
        assertEquals("p9", r.position().getId());
        assertEquals(d("1000"), r.opened());
    }

    @ParameterizedTest
    @CsvSource({"gone,true", "buy 400,true", "sell 400,true", "buy 1000,false", "buy 1200,false"})
    void anOlderPositionThatIsGoneOrSmallerIsReported(String after, boolean reported) {
        account.connect("A", "g");
        script.positions.add(List.of(position("old", "12", "buy", "1000"), position("other", "13", "buy", "5")));
        script.positions.add(after.equals("gone") ? List.of() : List.of(position("old", "12", after.split(" ")[0], after.split(" ")[1])));
        script.tradeAnswers.add(state(CommandState.COMPLETED));
        MarketResult r = sugar.sellMarketAndWait("EURUSD", d("1000"));
        assertEquals(reported, r.olderChanged());
        assertEquals(after.equals("buy 1000"), r.nothingChanged(), "a position of another symbol does not matter");
    }

    @Test
    void aPositionThatWasThereBeforeIsNotTaken() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "buy", "90")));
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "buy", "40")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(r.hasPosition());
        assertEquals(List.of("p2"), r.candidates().stream().map(Position::getId).toList(), "only what changed");
        assertTrue(r.olderChanged());
    }

    @Test
    void severalNewPositionsAreNotGuessed() {
        account.connect("A", "g");
        script.positions.add(List.of());
        script.positions.add(List.of(position("p1", "12", "buy", "30"), position("p2", "12", "buy", "30")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(r.hasPosition());
        assertEquals(2, r.candidates().size());
    }

    @Test
    void noPositionAndUnreadablePositionsAreDifferent() {
        account.connect("A", "g");
        MarketResult none = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(none.hasPosition());
        assertTrue(none.positionsRead());
        script.positionFailures.addAll(Collections.nCopies(1, Status.UNAUTHENTICATED.withDescription("API_KEY_INVALID: no")));
        assertEquals("API_KEY_INVALID", assertThrows(ApiException.class, () -> sugar.buyMarketAndWait("EURUSD", d("30"))).getCode());
        assertEquals(1, script.trades.size(), "nothing is sent when the positions before cannot be read");
        AtomicInteger reads = new AtomicInteger();
        script.onPositions = () -> {
            if (reads.incrementAndGet() == 2) {
                script.positionFailures.add(Status.UNAUTHENTICATED.withDescription("API_KEY_INVALID: no"));
            }
        };
        MarketResult unread = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(unread.hasPosition());
        assertFalse(unread.positionsRead());
        assertFalse(unread.command().getClientRequestId().isEmpty());
    }

    @Test
    void aLostMarketOrderIsResolvedAndNeverSentAgain() {
        account.connect("A", "g");
        script.positions.add(List.of());
        script.positions.add(List.of(position("p1", "12", "sell", "30")));
        script.tradeAnswers.add(Status.UNAVAILABLE);
        script.commandAnswers.add(state(CommandState.DISPATCHING));
        script.commandAnswers.add(state(CommandState.COMPLETED).setPositionId("p1"));
        assertEquals("p1", sugar.sellMarketAndWait("EURUSD", d("30")).position().getId());
        assertEquals(1, script.trades.size());
        script.commandAnswers.clear();
        script.commandAnswers.add(Status.NOT_FOUND.withDescription("Command not found."));
        script.tradeAnswers.add(Status.UNAVAILABLE);
        lost(() -> sugar.sellMarketAndWait("EURUSD", d("30")));
        assertEquals(2, script.trades.size());
    }

    @Test
    void aRefusedMarketOrderHasNoPosition() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.REJECTED).setErrorCode("NOT_ENOUGH_MONEY"));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertEquals("NOT_ENOUGH_MONEY", r.command().getErrorCode());
        assertFalse(r.hasPosition());
    }

    // ---------------------------------------------------------------- close all

    @Test
    void closeAllGoesOnAfterARefusalAndStopsAfterAnUnknown() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "12", "buy", "2"), position("p3", "12", "buy", "3"), position("p4", "12", "buy", "4")));
        script.tradeAnswers.add(state(CommandState.COMPLETED));
        script.tradeAnswers.add(state(CommandState.REJECTED));
        script.tradeAnswers.add(Status.UNAVAILABLE);
        List<CloseResult> all = sugar.closeAll();
        assertEquals(List.of("p1", "p2", "p3", "p4"), all.stream().map(CloseResult::positionId).toList());
        assertEquals(CommandState.COMPLETED, all.get(0).command().getState());
        assertEquals(CommandState.REJECTED, all.get(1).command().getState());
        assertTrue(all.get(2).error() instanceof TradeOutcomeUnknownException && all.get(2).isUnknown());
        assertFalse(all.get(3).attempted());
        assertNull(all.get(3).clientRequestId());
        assertEquals(3, script.trades.size());
        for (int i = 0; i < 3; i++) {
            assertTrue(script.trades.get(i).endsWith(" " + all.get(i).clientRequestId()) && all.get(i).clientRequestId().length() == 32);
        }
        assertEquals(all.get(2).clientRequestId(), all.get(2).error().getClientRequestId());
    }

    @Test
    void closeAllKeepsEarlierResultsWhenALaterOneThrows() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "1"), Position.newBuilder().setId("p2").setSymbolId("12").build(), position("p3", "12", "buy", "3"), position("p4", "12", "buy", "3")));
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        script.tradeAnswers.add(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up"));
        script.tradeAnswers.add(state(CommandState.EXECUTION_UNKNOWN));
        List<CloseResult> all = sugar.closeAll();
        assertEquals(CommandState.SUBMITTED, all.get(0).command().getState());
        assertEquals("QUANTITY_NOT_AVAILABLE", all.get(1).error().getCode());
        assertFalse(all.get(1).attempted());
        assertEquals("INSUFFICIENT_FUNDS", all.get(2).error().getCode());
        assertFalse(all.get(2).isUnknown());
        assertTrue(all.get(3).isUnknown());
        assertEquals(3, script.trades.size());
    }

    // ---------------------------------------------------------------- errors and helpers

    @ParameterizedTest
    @CsvSource({"REAUTHENTICATION_REQUIRED,REAUTHENTICATION_REQUIRED", "RATE_LIMITED,RATE_LIMITED", "HTTP_401,HTTP_401", "CODE_X: text,CODE_X",
            "Two WORDS,FAILED_PRECONDITION", "AB,FAILED_PRECONDITION", "lower_case,FAILED_PRECONDITION", "OK_TOKEN and more,FAILED_PRECONDITION"})
    void aBareTokenIsTheCode(String detail, String code) {
        assertEquals(code, ApiException.from(Status.FAILED_PRECONDITION.withDescription(detail).asRuntimeException()).getCode());
    }

    @Test
    void helpersAskForTheLargestPageAndRefuseALongRange() {
        account.connect("A", "g");
        long now = System.currentTimeMillis(), day = 86_400_000L;
        service.history(now - 31 * day, now);
        assertEquals(1000, script.history.getLimit());
        service.bars("EURUSD", "H1", now - day, now);
        assertEquals(1000, script.bars.getLimit());
        assertEquals("12", script.bars.getSymbolId());
        assertThrows(IllegalArgumentException.class, () -> service.history(now - 32 * day, now));
        assertThrows(IllegalArgumentException.class, () -> service.bars("EURUSD", "H1", now, now - day));
    }

    // ---------------------------------------------------------------- version 3: money

    @Test
    void aReusedIdDoesNotKeepTheOldSymbols() throws Exception {
        String mine = "11111111-2222-3333-4444-555555555555";
        try (CTraderAccount a = openWithId(mine)) {
            CTraderService s = new CTraderService(a);
            a.connect("A", "g");
            assertEquals("12", s.symbol("EURUSD").getId());
            a.disconnect();
            a.connect("B", "g");
            s.order("EURUSD", "buy", d("1"));
            assertEquals("41", script.order.getSymbolId());
            assertEquals(List.of("A", "B"), script.symbolReads);
            script.symbols.put("B", List.of(symbol("42", "EURUSD")));
            a.connect("B", "g"); // a new Connect, the same account: the list is read again
            assertEquals("42", s.symbol("EURUSD").getId());
        }
    }

    @Test
    void aHelperDoesNotGoOnOnAReusedId() throws Exception {
        try (CTraderAccount a = openWithId("11111111-2222-3333-4444-555555555555")) {
            CTraderService s = new CTraderService(a);
            script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "12", "buy", "1")));
            Runnable swap = () -> {
                script.onSymbols = script.onPositions = () -> { };
                a.disconnect();
                a.connect("B", "g");
            };
            a.connect("A", "g");
            script.onSymbols = swap;
            assertEquals("CONNECTION_CHANGED", assertThrows(ApiException.class, () -> s.order("EURUSD", "buy", d("1"))).getCode());
            a.disconnect();
            a.connect("A", "g");
            script.onPositions = swap;
            assertEquals("CONNECTION_CHANGED", assertThrows(ApiException.class, () -> new CTraderSugar(s).close("p1")).getCode());
            a.disconnect();
            a.connect("A", "g");
            script.onPositions = swap;
            for (CloseResult r : new CTraderSugar(s).closeAll()) {
                assertEquals("CONNECTION_CHANGED", r.error().getCode());
                assertFalse(r.attempted());
            }
            assertEquals(0, script.trades.size());
        }
    }

    @Test
    void aStreamEndsWhenItsConnectionIsGone() throws Exception {
        try (CTraderAccount a = openWithId("11111111-2222-3333-4444-555555555555")) {
            script.stream = o -> {
                o.onNext(event());
                o.onCompleted();
                return true;
            };
            a.connect("A", "g");
            try (EventStream events = a.onAccount()) {
                events.next();
                a.connect("A", "g"); // the same account again: the stream may go on
                events.next();
                a.disconnect();
                a.connect("B", "g");
                assertEquals("CONNECTION_CHANGED", assertThrows(ApiException.class, () -> {
                    while (events.hasNext()) {
                        events.next();
                    }
                }).getCode());
            }
            assertEquals(2, script.subscriptions.get());
        }
    }

    @Test
    void oneRequestIdOnTwoConnectionsIsNeverMixedUp() {
        account.connect("A", "g");
        String first = account.getId();
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        Command onA = service.order("EURUSD", "buy", "market", d("1"), null, null, null, "signal-0001");
        account.connect("B", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        Command onB = service.order("EURUSD", "buy", "market", d("1"), null, null, null, "signal-0001");
        script.commandAnswers.add(state(CommandState.COMPLETED));
        service.waitForResult(onA);
        service.waitForResult(onB);
        service.waitForResult(onA, first, Duration.ofSeconds(1));
        assertEquals(List.of("A", "B", "A"), script.asked.stream().map(s -> s.substring(0, 1)).toList());
        Command copy = onA.toBuilder().build();
        for (org.junit.jupiter.api.function.Executable guess : List.<org.junit.jupiter.api.function.Executable>of(() -> service.waitForResult(copy),
                () -> service.resolveOutcome(copy), () -> service.waitForResult("OrderSend", "signal-0001", Duration.ofSeconds(1)))) {
            ApiException e = assertThrows(ApiException.class, guess);
            assertEquals("AMBIGUOUS_REQUEST_ID", e.getCode());
            assertEquals("signal-0001", e.getClientRequestId());
        }
        assertEquals(3, script.asked.size());
        assertEquals(CommandState.COMPLETED, service.waitForResult("OrderSend", "signal-0001", first, Duration.ofSeconds(1)).getState());
    }

    @Test
    void nothingIsSentOnAnInterruptedThread() {
        account.connect("A", "g");
        service.symbol("EURUSD");
        script.positions.add(List.of(position("p1", "12", "buy", "1")));
        Thread.currentThread().interrupt();
        ApiException e = assertThrows(ApiException.class, () -> sugar.buyMarket("EURUSD", d("1")));
        assertEquals("CANCELLED", e.getCode());
        assertFalse(e instanceof TradeOutcomeUnknownException);
        assertThrows(ApiException.class, () -> account.connect("B", "g"));
        assertThrows(ApiException.class, () -> account.authenticate(AuthenticationRequest.getDefaultInstance()));
        assertTrue(Thread.interrupted());
        assertEquals(0, script.trades.size());
        assertEquals(1, script.connects.size());
    }

    /** Interrupts this thread a moment after the trade has reached the service. */
    private void interruptSoon(int trades) {
        Thread me = Thread.currentThread();
        new Thread(() -> {
            while (script.trades.size() < trades) {
                CTraderAccount.pause(5);
            }
            CTraderAccount.pause(150);
            me.interrupt();
        }).start();
    }

    @Test
    void stoppingAWaitIsNotSwallowed() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        script.commandAnswers.add(state(CommandState.DISPATCHING));
        Command c = sugar.buyMarket("EURUSD", d("1"));
        interruptSoon(1);
        TradeOutcomeUnknownException e = lost(() -> service.waitForResult(c));
        assertTrue(Thread.interrupted());
        assertEquals(c.getClientRequestId(), e.getClientRequestId());
        assertEquals(account.getId(), e.getConnectionId());
        assertEquals(CommandState.DISPATCHING, e.getLastCommand().getState());
        interruptSoon(1);
        assertEquals("other-run-1", lost(() -> service.waitForResult("OrderSend", "other-run-1", Duration.ofSeconds(30))).getClientRequestId());
        assertTrue(Thread.interrupted());
        assertEquals(1, script.trades.size());
    }

    @Test
    void stoppingBuyMarketAndWaitKeepsTheRequestId() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        script.commandAnswers.add(state(CommandState.SUBMITTED));
        interruptSoon(1);
        TradeOutcomeUnknownException waiting = lost(() -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(Thread.interrupted());
        assertTrue(script.trades.get(0).endsWith(waiting.getClientRequestId()));
        service.positionWait = Duration.ofSeconds(20);
        interruptSoon(2);
        TradeOutcomeUnknownException searching = lost(() -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(Thread.interrupted());
        assertTrue(script.trades.get(1).endsWith(searching.getClientRequestId()));
        assertEquals(CommandState.COMPLETED, searching.getLastCommand().getState());
        assertEquals(2, script.trades.size());
    }

    @Test
    void closingTheAccountDuringAHelperKeepsTheRequestId() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        script.commandAnswers.add(state(CommandState.SUBMITTED));
        new Thread(() -> {
            while (script.asked.isEmpty()) {
                CTraderAccount.pause(5);
            }
            account.close();
        }).start();
        TradeOutcomeUnknownException e = lost(() -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(script.trades.get(0).endsWith(e.getClientRequestId()));
    }

    @Test
    void anErrorInsideTheSdkAfterTheTradeKeepsTheRequestId() {
        account.connect("A", "g");
        script.positions.add(List.of());
        script.positions.add(List.of(position("p1", "12", "buy", "not a number")));
        script.tradeAnswers.add(state(CommandState.COMPLETED).setPositionId("p1"));
        TradeOutcomeUnknownException e = lost(() -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(script.trades.get(0).endsWith(e.getClientRequestId()));
        assertEquals(CommandState.COMPLETED, e.getLastCommand().getState());
        // The same for a refusal of a read after the trade
        script.positions.clear();
        script.tradeAnswers.add(state(CommandState.SUBMITTED));
        script.commandAnswers.add(Status.UNAUTHENTICATED.withDescription("API_KEY_INVALID: no"));
        assertEquals(CommandState.SUBMITTED, lost(() -> sugar.buyMarketAndWait("EURUSD", d("1"))).getLastCommand().getState());
    }

    @Test
    void stoppingCloseAllIsNotSwallowedAndKeepsTheResults() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "12", "buy", "1"), position("p3", "12", "buy", "1")));
        Thread me = Thread.currentThread();
        ApiException e;
        try (CTraderAccount a = cut("PositionClose", 2, Cut.AT_THE_SERVICE, First.THE_CANCEL, INTERRUPT)) {
            CTraderSugar bot = new CTraderSugar(a);
            e = lost(() -> {
                while (true) {
                    bot.closeAll();
                    bot.buyMarket("EURUSD", d("1"));
                }
            });
        }
        assertTrue(Thread.interrupted());
        assertTrue(e instanceof TradeOutcomeUnknownException);
        assertEquals(List.of("p1", "p2", "p3"), e.getResults().stream().map(CloseResult::positionId).toList());
        assertEquals(CommandState.COMPLETED, e.getResults().get(0).command().getState());
        assertTrue(e.getResults().get(1).isUnknown());
        assertFalse(e.getResults().get(2).attempted());
        assertEquals(2, script.trades.size());
        // Stopped between two closes
        script.onTrade = () -> { };
        script.onPositions = me::interrupt;
        ApiException between = assertThrows(ApiException.class, () -> sugar.closeAll());
        assertTrue(Thread.interrupted());
        assertEquals("CANCELLED", between.getCode());
        assertEquals(2, script.trades.size());
    }

    @Test
    void exceptionsSurviveSerialisation() throws Exception {
        account.connect("A", "g");
        script.tradeAnswers.add(Status.UNAVAILABLE);
        TradeOutcomeUnknownException lost = lost(() -> sugar.buyMarket("EURUSD", d("1")));
        lost.withResults(List.of(new CloseResult("p1", "r1", Command.newBuilder().setPositionId("p1").build(), lost(() -> {
            script.tradeAnswers.add(Status.UNAVAILABLE);
            sugar.buyMarket("EURUSD", d("1"));
        }), true)));
        TradeOutcomeUnknownException copy = copy(lost);
        assertEquals(lost.getOperation(), copy.getOperation());
        assertEquals(lost.getClientRequestId(), copy.getClientRequestId());
        assertEquals(lost.getConnectionId(), copy.getConnectionId());
        assertEquals(lost.getCode(), copy.getCode());
        assertEquals(lost.getStatusCode(), copy.getStatusCode());
        assertEquals(lost.getMessage(), copy.getMessage());
        assertTrue(copy.getCause().getMessage().contains("UNAVAILABLE"));
        assertEquals("p1", copy.getResults().get(0).command().getPositionId());
        assertEquals(lost.getResults().get(0).error().getClientRequestId(), copy.getResults().get(0).error().getClientRequestId());
        Command last = Command.newBuilder().setPositionId("p9").build();
        assertEquals(last, copy(new TradeOutcomeUnknownException("OrderSend", "r", "c", "stopped", null, last)).getLastCommand());
        ApiException plain = copy(assertThrows(ApiException.class, () -> service.symbol("NOPE")));
        assertEquals("SYMBOL_NOT_FOUND", plain.getCode());
        assertFalse(plain instanceof TradeOutcomeUnknownException);
    }

    @SuppressWarnings("unchecked")
    private static <T> T copy(T value) throws Exception {
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        try (java.io.ObjectOutputStream out = new java.io.ObjectOutputStream(bytes)) {
            out.writeObject(value);
        }
        try (java.io.ObjectInputStream in = new java.io.ObjectInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))) {
            return (T) in.readObject();
        }
    }

    /** Before and after are "side quantity"; the request is a buy of 1000. */
    @ParameterizedTest
    @CsvSource({"buy 5000,buy 6000,true,1000", "sell 600,buy 400,true,", "sell 3000,sell 2000,true,", "none,buy 1000,false,1000", "none,buy 400,false,400"})
    void onANettingAccountTheOlderUnitsAreNotCounted(String before, String after, boolean existed, String opened) {
        account.connect("A", "g");
        for (boolean withId : new boolean[] {true}) { // without an id nothing is taken at all, see above
            script.positions.clear();
            script.positions.add(before.equals("none") ? List.of() : List.of(position("p1", "12", before.split(" ")[0], before.split(" ")[1])));
            script.positions.add(List.of(position("p1", "12", after.split(" ")[0], after.split(" ")[1])));
            script.tradeAnswers.add(state(CommandState.COMPLETED).setPositionId(withId ? "p1" : ""));
            MarketResult r = sugar.buyMarketAndWait("EURUSD", d("1000"));
            assertEquals("p1", r.position().getId());
            assertEquals(existed, r.existedBefore());
            assertEquals(!existed, r.isNew());
            assertEquals(opened == null ? null : d(opened), r.opened());
        }
    }

    // ---------------------------------------------------------------- version 3: billing

    @Test
    void aRefusalAfterALostConnectForgetsNothing() {
        script.connectFailures.add(Status.UNAVAILABLE);
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        String tried = script.connects.get(0);
        for (String why : List.of("AUTHORITY_BUSY: wait", "INSUFFICIENT_FUNDS: top up")) {
            script.connectFailures.add(Status.RESOURCE_EXHAUSTED.withDescription(why));
            ApiException e = assertThrows(ApiException.class, () -> account.connect("A", "g"));
            assertEquals(tried, e.getConnectionId());
            assertEquals(List.of(tried), account.getConnectionIds());
        }
        account.connect("A", "g");
        assertEquals(Collections.nCopies(4, tried), script.connects);
        assertEquals(List.of(tried), account.getConnectionIds());
        assertEquals(List.of(), account.disconnectAll());
        assertEquals(0, script.accountOf.size());
    }

    @Test
    void aRefusedIdThatIsTakenIsNotTriedForEver() {
        script.connectFailures.add(Status.UNAVAILABLE);
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        script.connectFailures.add(Status.ALREADY_EXISTS.withDescription("CONNECTION_ID_IN_USE: no"));
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        account.connect("A", "g");
        assertNotEquals(script.connects.get(0), script.connects.get(2));
        assertTrue(account.getConnectionIds().contains(script.connects.get(0)), "it may still be open");
    }

    @Test
    void aRefusedConnectKeepsAnEarlierGoodConnectionWithTheSameId() throws Exception {
        String mine = "11111111-2222-3333-4444-555555555555";
        try (CTraderAccount a = openWithId(mine)) {
            a.connect("A", "g");
            script.connectFailures.add(Status.ALREADY_EXISTS.withDescription("CONNECTION_ID_IN_USE: other account"));
            assertEquals(mine, assertThrows(ApiException.class, () -> a.connect("B", "g")).getConnectionId());
            assertEquals(List.of(mine), a.getConnectionIds());
            assertEquals("A", a.accountSummary().getAccountId(), "the first one goes on");
            assertEquals(List.of(), a.disconnectAll());
            assertEquals(List.of(mine), script.disconnects);
        }
        try (CTraderAccount b = openWithId(mine)) {
            script.connectFailures.add(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up"));
            assertThrows(ApiException.class, () -> b.connect("A", "g"));
            assertEquals(List.of(), b.getConnectionIds(), "this call created it, and it was refused");
        }
    }

    @Test
    void disconnectAllGoesOnAndReportsWhatFailed() {
        account.connect("A", "g");
        String gone = account.getId();
        account.connect("B", "g");
        String failing = account.getId();
        account.connect("A", "g");
        String good = account.getId();
        script.accountOf.remove(gone);
        script.disconnectFailures.put(failing, Status.UNAVAILABLE);
        assertEquals(List.of(failing), account.disconnectAll());
        assertEquals(new java.util.HashSet<>(List.of(gone, failing, good)), new java.util.HashSet<>(script.disconnects));
        assertEquals(List.of(failing), account.getConnectionIds());
        script.disconnectFailures.clear();
        assertEquals(List.of(), account.disconnectAll());
    }

    @Test
    void oneDisconnectThatHangsDoesNotUseUpTheTimeOfTheOthers() {
        account.connect("A", "g");
        String hanging = account.getId();
        account.connect("B", "g");
        script.onDisconnect = id -> {
            if (id.equals(hanging)) {
                CTraderAccount.pause(3000);
            }
        };
        java.util.concurrent.FutureTask<List<String>> all = new java.util.concurrent.FutureTask<>(account::disconnectAll);
        new Thread(all).start();
        CTraderAccount.pause(1000);
        assertEquals(List.of(hanging), account.getConnectionIds(), "the other one is closed already");
        assertFalse(all.isDone());
    }

    @Test
    void disconnectAllClosesAConnectThatIsUnderWay() throws Exception {
        java.util.concurrent.CountDownLatch arrived = new java.util.concurrent.CountDownLatch(1);
        script.onConnect = () -> {
            arrived.countDown();
            CTraderAccount.pause(700);
        };
        Thread connecting = new Thread(() -> account.connect("A", "g"));
        connecting.start();
        arrived.await();
        assertEquals(List.of(), account.disconnectAll());
        connecting.join();
        assertEquals(0, script.accountOf.size(), "nothing is open");
        assertEquals(List.of(), account.getConnectionIds());
    }

    /** The service takes a moment for a Connect and notices whether it was cancelled on the wire. */
    private final AtomicInteger cancelledOnTheWire = new AtomicInteger();

    private java.util.concurrent.CountDownLatch slowConnect(long millis) {
        java.util.concurrent.CountDownLatch arrived = new java.util.concurrent.CountDownLatch(1);
        script.onConnect = () -> {
            arrived.countDown();
            CTraderAccount.pause(millis);
            if (io.grpc.Context.current().isCancelled()) {
                cancelledOnTheWire.incrementAndGet();
            }
        };
        return arrived;
    }

    @Test
    void stoppingAConnectDoesNotCancelItAndDisconnectAllWaitsForIt() throws Exception {
        String before = account.connect("B", "g").getId();
        java.util.concurrent.CountDownLatch arrived = slowConnect(1500);
        Thread me = Thread.currentThread();
        new Thread(() -> {
            try {
                arrived.await();
            } catch (InterruptedException ignored) {
                return;
            }
            me.interrupt();
        }).start();
        long start = System.nanoTime();
        ApiException e = assertThrows(ApiException.class, () -> account.connect("A", "g"));
        assertTrue(System.nanoTime() - start < 1_200_000_000L, "a stop is answered at once");
        assertEquals("CANCELLED", e.getCode());
        assertTrue(Thread.currentThread().isInterrupted());
        assertEquals(script.connects.get(1), e.getConnectionId());
        assertEquals(List.of(), account.disconnectAll()); // still interrupted, like in a finally block
        assertTrue(Thread.interrupted());
        assertEquals(0, script.accountOf.size(), "nothing is open");
        assertEquals(0, cancelledOnTheWire.get());
        assertEquals(before, account.getId(), "a stopped Connect does not become the current connection");
        assertEquals(List.of(), account.getConnectionIds());
    }

    @Test
    void aCancelledContextDoesNotCancelAConnect() throws Exception {
        java.util.concurrent.CountDownLatch arrived = slowConnect(500);
        io.grpc.Context.CancellableContext context = io.grpc.Context.current().withCancellation();
        Thread caller = new Thread(context.wrap(() -> {
            account.connect("A", "g");
        }));
        caller.start();
        arrived.await();
        context.cancel(null);
        account.disconnect(account.getConnectionIds().get(0)); // one id waits for it too
        caller.join();
        assertEquals(0, cancelledOnTheWire.get());
        assertEquals(0, script.accountOf.size());
    }

    @Test
    void closingTheAccountDoesNotCancelAConnect() throws Exception {
        java.util.concurrent.CountDownLatch arrived = slowConnect(500);
        Thread caller = new Thread(() -> account.connect("A", "g"));
        caller.start();
        arrived.await();
        account.close();
        caller.join();
        assertEquals(0, cancelledOnTheWire.get());
        assertEquals(1, script.accountOf.size());
        assertFalse(account.getConnectionIds().isEmpty(), "it is known that it is open");
    }

    @Test
    void theNextConnectWaitsForTheStoppedOneAndUsesItsId() throws Exception {
        java.util.concurrent.CountDownLatch arrived = slowConnect(700);
        Runnable slow = script.onConnect;
        AtomicInteger inside = new AtomicInteger(), most = new AtomicInteger();
        script.onConnect = () -> {
            most.accumulateAndGet(inside.incrementAndGet(), Math::max);
            slow.run();
            inside.decrementAndGet();
        };
        Thread caller = new Thread(() -> assertThrows(ApiException.class, () -> account.connect("A", "g")));
        caller.start();
        arrived.await();
        caller.interrupt();
        caller.join();
        account.connect("A", "g");
        assertEquals(1, most.get(), "never two at the same time");
        assertEquals(script.connects.get(0), script.connects.get(1));
        assertEquals(1, script.accountOf.size());
        assertEquals(List.of(account.getId()), account.getConnectionIds());
    }

    @Test
    void aConnectThatOpensAfterItsTimeLimitIsClosed() {
        account.setCallTimeout(Duration.ofMillis(300));
        script.onConnect = () -> CTraderAccount.pause(1500); // opens long after the caller has given up
        assertEquals("DEADLINE_EXCEEDED", assertThrows(ApiException.class, () -> account.connect("A", "g")).getCode());
        account.setCallTimeout(Duration.ofSeconds(5));
        assertEquals(List.of(), account.disconnectAll());
        assertEquals(0, script.accountOf.size());
        assertTrue(script.disconnects.size() >= 2, "asked again: " + script.disconnects.size());
        assertEquals(List.of(), account.getConnectionIds());
    }

    @Test
    void notFoundAfterAnUnclearConnectIsBelievedOnlyAfterAWhile() {
        assertEquals(Duration.ofSeconds(5), account.notFoundWait);
        account.notFoundWait = Duration.ofSeconds(2);
        script.connectFailures.add(Status.INTERNAL); // did not open
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        String tried = account.getConnectionIds().get(0);
        java.util.concurrent.FutureTask<List<String>> all = new java.util.concurrent.FutureTask<>(account::disconnectAll);
        long start = System.nanoTime();
        new Thread(all).start();
        CTraderAccount.pause(1000);
        assertEquals(List.of(tried), account.getConnectionIds(), "not believed yet");
        assertEquals(List.of(), assertDoesNotThrow(() -> all.get()));
        assertTrue(System.nanoTime() - start > 1_900_000_000L);
        assertEquals(List.of(), account.getConnectionIds());
        // A connection that was clearly open is not waited for
        account.connect("A", "g");
        script.accountOf.clear();
        start = System.nanoTime();
        assertEquals(List.of(), account.disconnectAll());
        assertTrue(System.nanoTime() - start < 1_000_000_000L);
    }

    @Test
    void aDisconnectThatFailsAfterAnUnclearConnectKeepsTheId() {
        script.connectFailures.add(Status.INTERNAL);
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        String tried = account.getConnectionIds().get(0);
        script.disconnectFailures.put(tried, Status.UNAVAILABLE);
        assertEquals(List.of(tried), account.disconnectAll());
        assertEquals(List.of(tried), account.getConnectionIds());
    }

    @Test
    void aConnectionOfAnEarlierRunIsClosedToo() throws Exception {
        String mine = "11111111-2222-3333-4444-555555555555";
        for (String how : List.of("connectByToken", "read", "trade", "nothing")) {
            script.disconnects.clear();
            script.accountOf.put(mine, "A"); // opened by an earlier run
            try (CTraderAccount a = openWithId(mine)) {
                switch (how) {
                    case "connectByToken" -> a.connectByToken();
                    case "read" -> a.accountSummary();
                    case "trade" -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build());
                    default -> { }
                }
                assertEquals(List.of(), a.disconnectAll());
                assertEquals(how.equals("nothing") ? List.of() : List.of(mine), script.disconnects, how);
            }
        }
        // It also counts when nothing came back, and stops to count only when the service says that it does not exist
        script.stream = o -> {
            o.onNext(event());
            return true;
        };
        for (String how : List.of("stream", "failed read", "lost trade", "question")) {
            script.disconnects.clear();
            script.accountOf.put(mine, "A");
            script.failSummary.set(0);
            try (CTraderAccount a = openWithId(mine)) {
                switch (how) {
                    case "stream" -> {
                        try (EventStream s = a.onAccount()) {
                            s.next();
                        }
                    }
                    case "failed read" -> {
                        script.failSummary.set(9);
                        assertThrows(ApiException.class, a::accountSummary);
                    }
                    case "lost trade" -> {
                        script.tradeAnswers.add(Status.UNAVAILABLE);
                        lost(() -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build()));
                    }
                    default -> {
                        script.commandAnswers.add(Status.NOT_FOUND.withDescription("Command not found."));
                        assertThrows(ApiException.class, () -> a.getCommand("OrderSend", "request-1"));
                    }
                }
                assertEquals(List.of(mine), a.getConnectionIds(), how);
                assertEquals(List.of(), a.disconnectAll());
                assertEquals(List.of(mine), script.disconnects, how);
            }
        }
        try (CTraderAccount a = openWithId(mine)) {
            script.tradeAnswers.add(Status.NOT_FOUND.withDescription("TERMINAL_INSTANCE_NOT_FOUND: gone"));
            assertThrows(ApiException.class, () -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build()));
            assertEquals(List.of(), a.getConnectionIds(), "the service says that it is not there");
            a.connect("A", "g");
            script.connectFailures.add(Status.INTERNAL); // the same account again, without an answer
            assertThrows(ApiException.class, () -> a.connect("A", "g"));
            script.tradeAnswers.add(Status.NOT_FOUND.withDescription("TERMINAL_INSTANCE_NOT_FOUND: gone"));
            ApiException refused = assertThrows(ApiException.class, () -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build()));
            assertEquals("TERMINAL_INSTANCE_NOT_FOUND", refused.getCode(), "it was really sent");
            assertEquals(List.of(mine), a.getConnectionIds(), "a Connect without an answer may still open it");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"aabbccdd-2222-3333-4444-5555555555ee", "AABBCCDD-2222-3333-4444-5555555555EE", "aabbccdd2222333344445555555555ee", "AABBCCDD222233334444555555555" + "5EE"})
    void everySpellingOfAnIdIsTheSameConnection(String spelling) throws Exception {
        String canonical = "aabbccdd-2222-3333-4444-5555555555ee";
        try (CTraderAccount a = openWithId(spelling)) {
            assertEquals(canonical, a.getId());
            CTraderService s = new CTraderService(a);
            a.connect("A", "g");
            assertEquals(List.of(canonical), script.connects);
            assertEquals(List.of(canonical), a.getConnectionIds());
            a.disconnect(spelling);
            assertEquals(List.of(), a.getConnectionIds());
            // The answer of Connect is lost, then a buy: nothing may reach the other account
            script.connectFailures.add(Status.UNAVAILABLE);
            assertThrows(ApiException.class, () -> a.connect("B", "g"));
            assertEquals("CONNECTION_CHANGED", assertThrows(ApiException.class, () -> s.order("EURUSD", "buy", d("1"))).getCode());
            // The answer is late
            List<String> codes = Collections.synchronizedList(new ArrayList<>());
            script.onConnect = () -> codes.add(assertThrows(ApiException.class, () -> s.order("EURUSD", "buy", d("1"))).getCode());
            a.connect("B", "g");
            script.onConnect = () -> { };
            assertEquals(List.of("CONNECTION_CHANGED"), codes);
            assertEquals(0, script.trades.size());
            script.tradeAnswers.add(state(CommandState.SUBMITTED));
            Command c = s.order("EURUSD", "buy", d("1"));
            script.commandAnswers.add(state(CommandState.COMPLETED));
            assertEquals(CommandState.COMPLETED, s.waitForResult(c.toBuilder().build(), spelling, Duration.ofSeconds(5)).getState());
            assertEquals(CommandState.COMPLETED, s.waitForResult("OrderSend", c.getClientRequestId(), spelling, Duration.ofSeconds(5)).getState());
            assertEquals(CommandState.COMPLETED, a.getCommand("OrderSend", c.getClientRequestId(), spelling).getState());
            assertEquals(CommandState.COMPLETED, s.waitForResult("OrderSend", c.getClientRequestId(), Duration.ofSeconds(5)).getState(), "one connection, not two");
            assertTrue(script.asked.stream().allMatch(q -> q.startsWith("B ")), script.asked.toString());
            assertEquals(List.of(), a.disconnectAll());
        }
    }

    @Test
    void requestIdsAreNotChanged() {
        account.connect("A", "g");
        script.tradeAnswers.add(state(CommandState.COMPLETED));
        service.order("EURUSD", "buy", "market", d("1"), null, null, null, "Signal-ABC_0001");
        assertTrue(script.trades.get(0).endsWith(" Signal-ABC_0001"));
    }

    @Test
    void connectByTokenAndThenConnectToTheSameAccountBreaksNothing() throws Exception {
        String mine = "11111111-2222-3333-4444-555555555555";
        script.accountOf.put(mine, "A");
        script.stream = o -> {
            o.onNext(event());
            o.onCompleted();
            return true;
        };
        try (CTraderAccount a = openWithId(mine); EventStream events = a.onAccount()) {
            events.next();
            a.connectByToken();
            script.tradeAnswers.add(Status.UNAVAILABLE);
            TradeOutcomeUnknownException e = lost(() -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build()));
            a.connect("A", "g");
            script.commandAnswers.add(state(CommandState.COMPLETED));
            assertEquals(CommandState.COMPLETED, new CTraderService(a).resolveOutcome(e).getState());
            events.next(); // subscribed again, still the same connection
        }
    }

    @Test
    void whileAConnectToAnotherAccountIsUnderWayOrLostNothingIsSent() throws Exception {
        for (boolean answerLost : new boolean[] {false, true}) {
            for (boolean disconnectFirst : new boolean[] {true, false}) {
                script.trades.clear();
                script.onConnect = () -> { };
                try (CTraderAccount a = openWithId("11111111-2222-3333-4444-555555555555")) {
                    CTraderService s = new CTraderService(a);
                    a.connect("A", "g");
                    if (disconnectFirst) {
                        a.disconnect();
                    }
                    List<String> codes = Collections.synchronizedList(new ArrayList<>());
                    script.onConnect = () -> {
                        script.accountOf.put("11111111-2222-3333-4444-555555555555", "B"); // the service has switched, the answer is still on its way
                        codes.add(assertThrows(ApiException.class, () -> s.order("EURUSD", "buy", d("1"))).getCode());
                        codes.add(assertThrows(ApiException.class, () -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build())).getCode());
                    };
                    if (answerLost) {
                        script.connectFailures.add(Status.UNAVAILABLE);
                        assertThrows(ApiException.class, () -> a.connect("B", "g"));
                        codes.add(assertThrows(ApiException.class, () -> s.order("EURUSD", "buy", d("1"))).getCode());
                        codes.add(assertThrows(ApiException.class, a::accountSummary).getCode());
                    } else {
                        a.connect("B", "g");
                    }
                    assertEquals(Collections.nCopies(answerLost ? 4 : 2, "CONNECTION_CHANGED"), codes);
                    assertEquals(List.of(), script.trades);
                    script.onConnect = () -> { };
                    a.connect("B", "g");
                    s.order("EURUSD", "buy", d("1"));
                    assertEquals("41", script.order.getSymbolId());
                    assertEquals(List.of(), a.disconnectAll());
                }
            }
        }
    }

    @Test
    void aStopDuringTheReadBeforeTheBuySendsNothing() {
        account.connect("A", "g");
        Thread me = Thread.currentThread();
        script.onPositions = () -> {
            me.interrupt();
            CTraderAccount.pause(300);
        };
        ApiException e = assertThrows(ApiException.class, () -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(Thread.interrupted());
        assertFalse(e instanceof TradeOutcomeUnknownException);
        script.onPositions = me::interrupt; // also when the read still succeeds
        assertThrows(ApiException.class, () -> sugar.buyMarketAndWait("EURUSD", d("1")));
        assertTrue(Thread.interrupted());
        assertEquals(0, script.trades.size());
    }

    @Test
    void aConnectionIdThatCannotBeSentIsRefused() {
        Command c = Command.newBuilder().setState(CommandState.SUBMITTED).setOperation("OrderSend").setClientRequestId("request-1").build();
        for (String bad : List.of("11111111-2222-3333-4444-555555555555\n", "11111111-2222-3333-4444-555555555555\r", "a b", "\u00fc")) {
            assertThrows(IllegalArgumentException.class, () -> service.waitForResult(c, bad, Duration.ofSeconds(1)));
            assertThrows(IllegalArgumentException.class, () -> service.waitForResult("OrderSend", "request-1", bad, Duration.ofSeconds(1)));
            assertThrows(IllegalArgumentException.class, () -> account.getCommand("OrderSend", "request-1", bad));
            assertThrows(IllegalArgumentException.class, () -> account.disconnect(bad));
        }
        assertEquals(0, script.asked.size());
    }

    @Test
    void disconnectWorksOnAnInterruptedThreadAndInACancelledContext() {
        account.connect("A", "g");
        script.onDisconnect = id -> CTraderAccount.pause(200); // slow enough that an interrupt is always noticed
        Thread.currentThread().interrupt();
        account.disconnect();
        assertTrue(Thread.interrupted(), "the interrupt stays visible");
        account.connect("A", "g");
        account.connect("B", "g");
        io.grpc.Context.CancellableContext cancelled = io.grpc.Context.current().withCancellation();
        cancelled.cancel(null);
        Thread.currentThread().interrupt();
        cancelled.run(() -> assertEquals(List.of(), account.disconnectAll()));
        assertTrue(Thread.interrupted());
        assertEquals(0, script.accountOf.size());
    }

    // ---------------------------------------------------------------- a stop after an unclear answer is "unknown", never "stopped"

    /** Where a call of the client is. The stop happens exactly there, on the calling thread: no timers. */
    private enum Where { BEFORE_IT_LEAVES, ANSWER_ON_ITS_WAY, ANSWERED }

    /** Runs something when the n-th call of a method is at a given place. */
    private static io.grpc.ClientInterceptor at(String method, int nth, Where where, Runnable what) {
        AtomicInteger calls = new AtomicInteger();
        return new io.grpc.ClientInterceptor() {
            @Override
            public <Q, A> io.grpc.ClientCall<Q, A> interceptCall(io.grpc.MethodDescriptor<Q, A> m, io.grpc.CallOptions options, io.grpc.Channel next) {
                io.grpc.ClientCall<Q, A> call = next.newCall(m, options);
                if (!m.getBareMethodName().equals(method) || calls.incrementAndGet() != nth) {
                    return call;
                }
                return new io.grpc.ForwardingClientCall.SimpleForwardingClientCall<>(call) {
                    @Override
                    public void start(Listener<A> listener, io.grpc.Metadata headers) {
                        if (where == Where.BEFORE_IT_LEAVES) {
                            what.run();
                        }
                        super.start(new io.grpc.ForwardingClientCallListener.SimpleForwardingClientCallListener<>(listener) {
                            @Override
                            public void onMessage(A message) {
                                if (where == Where.ANSWER_ON_ITS_WAY) {
                                    what.run();
                                }
                                super.onMessage(message);
                            }

                            @Override
                            public void onClose(Status status, io.grpc.Metadata trailers) {
                                super.onClose(status, trailers);
                                if (where == Where.ANSWERED) {
                                    what.run();
                                }
                            }
                        }, headers);
                    }
                };
            }
        };
    }

    /** A thread that does something when the SDK looks for a stop: the exact place between two steps, without timers. */
    private static final class Stopper extends Thread {
        private final java.util.concurrent.atomic.AtomicReference<Throwable> failure = new java.util.concurrent.atomic.AtomicReference<>();
        private Runnable armed;
        private int looks;

        Stopper(org.junit.jupiter.api.function.Executable body) {
            super((Runnable) null);
            this.body = body;
        }

        private final org.junit.jupiter.api.function.Executable body;

        @Override
        public void run() {
            try {
                body.execute();
            } catch (Throwable t) {
                failure.set(t);
            }
        }

        /** Does it at the look number {@code look} from now. */
        static void arm(int look, Runnable what) {
            Stopper me = (Stopper) currentThread();
            me.looks = look;
            me.armed = what;
        }

        @Override
        public boolean isInterrupted() {
            if (currentThread() == this && armed != null && --looks == 0) {
                Runnable what = armed;
                armed = null;
                what.run();
            }
            return super.isInterrupted();
        }

        static void run(org.junit.jupiter.api.function.Executable body) throws Throwable {
            Stopper t = new Stopper(body);
            t.start();
            t.join();
            if (t.failure.get() != null) {
                throw t.failure.get();
            }
        }
    }

    private CTraderAccount stoppable(String method, int nth, Where where, java.util.function.Consumer<CTraderAccount> stop) {
        return stoppable(method, nth, where, 1, stop);
    }

    /** {@code look} is for ANSWERED: 1 is the first place after the answer where the SDK looks for a stop, 2 the next. */
    private CTraderAccount stoppable(String method, int nth, Where where, int look, java.util.function.Consumer<CTraderAccount> stop) {
        if (Thread.currentThread() instanceof Stopper me) {
            me.armed = null; // what an earlier one did not reach
        }
        CTraderAccount[] a = new CTraderAccount[1];
        Runnable now = () -> stop.accept(a[0]);
        a[0] = new CTraderAccount("key-1", null, null, CTraderAccount.configure(InProcessChannelBuilder.forName(serverName)
                .intercept(at(method, nth, where, where == Where.ANSWERED ? () -> Stopper.arm(look, now) : now))).build());
        a[0].connect("A", "g");
        return a[0];
    }

    private static final java.util.function.Consumer<CTraderAccount> INTERRUPT = a -> Thread.currentThread().interrupt();

    private static boolean isFinal(CloseResult r) {
        return r.command() != null ? CTraderService.isFinal(r.command()) : r.error() == null || !(r.error() instanceof TradeOutcomeUnknownException);
    }

    /** The rule itself: "stopped" only when every trade that was sent has a final answer, else "unknown" with the id of one that has not. */
    private void checkStop(ApiException e, int positions, int sent) {
        Thread.interrupted();
        assertEquals(positions, e.getResults().size(), describe(e));
        assertEquals(sent, script.trades.size(), describe(e));
        List<CloseResult> open = e.getResults().stream().filter(r -> r.attempted() && !isFinal(r)).toList();
        if (open.isEmpty()) {
            assertFalse(e instanceof TradeOutcomeUnknownException, describe(e));
            return;
        }
        assertTrue(e instanceof TradeOutcomeUnknownException, "a trade without a final answer was reported as " + describe(e));
        TradeOutcomeUnknownException unknown = (TradeOutcomeUnknownException) e;
        assertEquals("PositionClose", unknown.getOperation());
        assertEquals(open.get(0).clientRequestId(), unknown.getClientRequestId());
        assertFalse(unknown.getClientRequestId().isEmpty());
        assertNotNull(unknown.getConnectionId());
        assertEquals(open.get(0).command(), unknown.getLastCommand());
    }

    private void threePositions() {
        script.positions.add(List.of(position("p1", "12", "buy", "1"), position("p2", "12", "buy", "1"), position("p3", "12", "buy", "1")));
    }

    @ParameterizedTest
    @CsvSource({"ACCEPTED,1", "DISPATCHING,1", "SUBMITTED,1", "EXECUTION_UNKNOWN,1", "COMPLETED,1", "REJECTED,1", "EXPIRED_BEFORE_DISPATCH,1",
            "ACCEPTED,2", "DISPATCHING,2", "SUBMITTED,2", "EXECUTION_UNKNOWN,2", "COMPLETED,2", "SUBMITTED,3", "EXECUTION_UNKNOWN,3", "COMPLETED,3"})
    void aStopAfterEachKindOfAnswer(CommandState answer, int nth) throws Throwable {
        Stopper.run(() -> stopAfter(answer, nth));
    }

    private void stopAfter(CommandState answer, int nth) {
        for (int way = 0; way < 4; way++) {
            java.util.function.Consumer<CTraderAccount> stop = way % 2 == 0 ? INTERRUPT : CTraderAccount::close;
            int look = 1 + way / 2; // right after the answer, or when the next close is about to be sent
            if (look == 2 && (nth == 3 || answer == CommandState.EXECUTION_UNKNOWN)) {
                continue; // there is no next one
            }
            script.trades.clear();
            script.positions.clear();
            threePositions();
            for (int i = 1; i < nth; i++) {
                script.tradeAnswers.add(state(CommandState.COMPLETED));
            }
            script.tradeAnswers.add(state(answer));
            try (CTraderAccount a = stoppable("PositionClose", nth, Where.ANSWERED, look, stop)) {
                ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
                checkStop(e, 3, nth);
                assertEquals(answer, e.getResults().get(nth - 1).command().getState());
                assertEquals(answer == CommandState.COMPLETED || answer == CommandState.REJECTED || answer == CommandState.EXPIRED_BEFORE_DISPATCH,
                        !(e instanceof TradeOutcomeUnknownException));
                for (int i = nth; i < 3; i++) {
                    assertFalse(e.getResults().get(i).attempted());
                    assertNull(e.getResults().get(i).clientRequestId());
                }
                if (!(e instanceof TradeOutcomeUnknownException)) {
                    assertEquals(way % 2 == 0 ? "CANCELLED" : "CLIENT_CLOSED", e.getCode());
                }
            }
        }
    }

    @Test
    void anEarlierUnclearAnswerIsNotForgotten() throws Throwable {
        Stopper.run(this::anEarlierUnclearAnswerIsNotForgottenNow);
    }

    private void anEarlierUnclearAnswerIsNotForgottenNow() {
        threePositions();
        script.tradeAnswers.add(state(CommandState.SUBMITTED)); // goes on after this one
        script.tradeAnswers.add(state(CommandState.COMPLETED));
        try (CTraderAccount a = stoppable("PositionClose", 2, Where.ANSWERED, INTERRUPT)) {
            ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
            assertTrue(Thread.currentThread().isInterrupted(), "the stop stays visible");
            checkStop(e, 3, 2);
            assertEquals(e.getResults().get(0).clientRequestId(), e.getClientRequestId());
        }
        // The first answer was lost, and the refusal of the thread comes with it
        script.trades.clear();
        script.positions.clear();
        threePositions();
        script.tradeAnswers.add(Status.UNAVAILABLE);
        try (CTraderAccount a = stoppable("PositionClose", 1, Where.ANSWERED, INTERRUPT)) {
            checkStop(assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll()), 3, 1);
        }
    }

    @Test
    void aRefusedCloseAndAStopIsOnlyStopped() throws Throwable {
        Stopper.run(this::aRefusedCloseAndAStopIsOnlyStoppedNow);
    }

    private void aRefusedCloseAndAStopIsOnlyStoppedNow() {
        threePositions();
        script.tradeAnswers.add(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up"));
        try (CTraderAccount a = stoppable("PositionClose", 1, Where.ANSWERED, INTERRUPT)) {
            ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
            checkStop(e, 3, 1);
            assertEquals("CANCELLED", e.getCode());
            assertTrue(e.getResults().get(0).attempted());
        }
    }

    @Test
    void aStopBeforeTheFirstClose() throws Throwable {
        Stopper.run(this::aStopBeforeTheFirstCloseNow);
    }

    private void aStopBeforeTheFirstCloseNow() {
        threePositions();
        try (CTraderAccount a = stoppable("OpenedOrders", 1, Where.ANSWERED, INTERRUPT)) {
            ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
            checkStop(e, 3, 0);
            assertEquals("CANCELLED", e.getCode());
            assertTrue(e.getResults().stream().noneMatch(CloseResult::attempted));
        }
    }

    /** Where the stop meets the n-th call of a trade. */
    private enum Cut { BEFORE_IT_LEAVES, AT_THE_SERVICE }

    /** Who is first when the client cancels: its cancel, or the answer that is already on its way. */
    private enum First { THE_CANCEL, THE_ANSWER }

    /**
     * An account whose n-th call of a method is cut by a stop. The service keeps its answer until the client's call has ended
     * ({@code THE_CANCEL}), or the client's cancel does not arrive and the service answers then ({@code THE_ANSWER}). Waiting for the
     * cancel at the service would not do: the service hears of a cancel before the client's call has ended, so both could come first.
     */
    private CTraderAccount cut(String method, int nth, Cut where, First first, java.util.function.Consumer<CTraderAccount> stop) {
        CTraderAccount[] a = new CTraderAccount[1];
        Thread caller = Thread.currentThread();
        java.util.concurrent.CountDownLatch mayAnswer = new java.util.concurrent.CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        io.grpc.ClientInterceptor interceptor = new io.grpc.ClientInterceptor() {
            @Override
            public <Q, A> io.grpc.ClientCall<Q, A> interceptCall(io.grpc.MethodDescriptor<Q, A> m, io.grpc.CallOptions options, io.grpc.Channel next) {
                io.grpc.ClientCall<Q, A> call = next.newCall(m, options);
                if (!m.getBareMethodName().equals(method) || calls.incrementAndGet() != nth) {
                    return call;
                }
                return new io.grpc.ForwardingClientCall.SimpleForwardingClientCall<>(call) {
                    @Override
                    public void start(Listener<A> listener, io.grpc.Metadata headers) {
                        if (where == Cut.BEFORE_IT_LEAVES) {
                            stop.accept(a[0]);
                        }
                        super.start(new io.grpc.ForwardingClientCallListener.SimpleForwardingClientCallListener<>(listener) {
                            @Override
                            public void onClose(Status status, io.grpc.Metadata trailers) {
                                mayAnswer.countDown();
                                super.onClose(status, trailers);
                            }
                        }, headers);
                    }

                    @Override
                    public void cancel(String message, Throwable cause) {
                        if (first == First.THE_ANSWER) {
                            mayAnswer.countDown();
                        } else {
                            super.cancel(message, cause);
                        }
                    }
                };
            }
        };
        script.onTrade = () -> {
            if (script.trades.size() != nth) {
                return;
            }
            if (where == Cut.AT_THE_SERVICE) {
                if (stop == INTERRUPT) {
                    caller.interrupt();
                } else {
                    stop.accept(a[0]);
                }
            }
            try {
                mayAnswer.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        };
        a[0] = new CTraderAccount("key-1", null, null, CTraderAccount.configure(InProcessChannelBuilder.forName(serverName).intercept(interceptor)).build());
        a[0].connect("A", "g");
        return a[0];
    }

    @ParameterizedTest
    @CsvSource({"1,BEFORE_IT_LEAVES", "2,BEFORE_IT_LEAVES", "3,BEFORE_IT_LEAVES", "1,AT_THE_SERVICE", "2,AT_THE_SERVICE", "3,AT_THE_SERVICE"})
    void aCloseCutByTheStopIsUnknown(int nth, Cut where) {
        threePositions();
        try (CTraderAccount a = cut("PositionClose", nth, where, First.THE_CANCEL, INTERRUPT)) {
            TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).closeAll());
            assertTrue(Thread.interrupted(), "the stop stays visible");
            assertEquals(3, e.getResults().size(), describe(e));
            assertTrue(e.getResults().get(nth - 1).attempted(), describe(e));
            assertTrue(e.getResults().get(nth - 1).error() instanceof TradeOutcomeUnknownException, describe(e));
            assertEquals(e.getResults().get(nth - 1).clientRequestId(), e.getClientRequestId());
            for (int i = 0; i < 3; i++) {
                assertEquals(i < nth, e.getResults().get(i).attempted(), describe(e));
            }
            if (where == Cut.AT_THE_SERVICE) {
                checkStop(e, 3, nth);
            }
        }
    }

    /** The answer wins the race against the cancel: then the result depends on that answer, and only a final one means "stopped". */
    @ParameterizedTest
    @CsvSource({"1,COMPLETED", "2,COMPLETED", "3,COMPLETED", "1,REJECTED", "2,EXPIRED_BEFORE_DISPATCH", "1,ACCEPTED", "2,DISPATCHING", "3,SUBMITTED", "1,SUBMITTED",
            "1,EXECUTION_UNKNOWN", "2,EXECUTION_UNKNOWN", "3,EXECUTION_UNKNOWN"})
    void aCloseWhoseAnswerBeatsTheCancel(int nth, CommandState answer) {
        for (Cut where : Cut.values()) {
            script.trades.clear();
            script.positions.clear();
            threePositions();
            for (int i = 1; i < nth; i++) {
                script.tradeAnswers.add(state(CommandState.COMPLETED));
            }
            script.tradeAnswers.add(state(answer));
            try (CTraderAccount a = cut("PositionClose", nth, where, First.THE_ANSWER, INTERRUPT)) {
                ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
                assertTrue(Thread.interrupted(), "the stop stays visible");
                checkStop(e, 3, nth);
                assertEquals(answer, e.getResults().get(nth - 1).command().getState(), describe(e));
                boolean isFinal = CTraderService.isFinal(e.getResults().get(nth - 1).command());
                assertEquals(isFinal ? "CANCELLED" : TradeOutcomeUnknownException.OUTCOME_UNKNOWN, e.getCode(), describe(e));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"PERMISSION_DENIED", "UNAVAILABLE", "CANCELLED", "UNKNOWN", "INTERNAL", "DEADLINE_EXCEEDED", "ABORTED", "DATA_LOSS"})
    void aCloseWhoseErrorBeatsTheCancel(Status.Code code) {
        threePositions();
        script.tradeAnswers.add(Status.fromCode(code).withDescription("SOME_REASON: from the service"));
        try (CTraderAccount a = cut("PositionClose", 1, Cut.AT_THE_SERVICE, First.THE_ANSWER, INTERRUPT)) {
            ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
            assertTrue(Thread.interrupted());
            checkStop(e, 3, 1);
            assertTrue(e.getResults().get(0).attempted(), describe(e));
            // Only a clear refusal is final. An error of the service is not, not even its CANCELLED.
            assertEquals(code == Status.Code.PERMISSION_DENIED ? "CANCELLED" : TradeOutcomeUnknownException.OUTCOME_UNKNOWN, e.getCode(), describe(e));
        }
    }

    @Test
    void anAccountClosedWhileACloseIsAtTheServiceIsUnknown() {
        threePositions();
        try (CTraderAccount a = cut("PositionClose", 2, Cut.AT_THE_SERVICE, First.THE_CANCEL, CTraderAccount::close)) {
            TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).closeAll());
            checkStop(e, 3, 2);
        }
    }

    @ParameterizedTest
    @CsvSource({"BEFORE_IT_LEAVES", "AT_THE_SERVICE"})
    void aMarketOrderCutByTheStopIsUnknown(Cut where) {
        try (CTraderAccount a = cut("OrderSend", 1, where, First.THE_CANCEL, INTERRUPT)) {
            TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")));
            assertTrue(Thread.interrupted());
            assertEquals(32, e.getClientRequestId().length());
            assertEquals("OrderSend", e.getOperation());
            if (where == Cut.AT_THE_SERVICE) {
                assertTrue(script.trades.get(0).endsWith(" " + e.getClientRequestId()), describe(e));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"OrderSend,BEFORE_IT_LEAVES", "PositionClose,BEFORE_IT_LEAVES", "OrderCancel,BEFORE_IT_LEAVES", "OrderModify,BEFORE_IT_LEAVES", "PositionModify,BEFORE_IT_LEAVES",
            "OrderSend,AT_THE_SERVICE", "PositionClose,AT_THE_SERVICE", "OrderCancel,AT_THE_SERVICE", "OrderModify,AT_THE_SERVICE", "PositionModify,AT_THE_SERVICE"})
    void aSingleTradeCutByTheStopIsUnknown(String method, Cut where) {
        try (CTraderAccount a = cut(method, 1, where, First.THE_CANCEL, INTERRUPT)) {
            TradeOutcomeUnknownException e = lost(() -> {
                switch (method) {
                    case "OrderSend" -> new CTraderSugar(a).buyMarket("EURUSD", d("1"));
                    case "PositionClose" -> new CTraderSugar(a).close("p1", d("1"));
                    case "OrderCancel" -> a.orderCancel(CancelOrderRequest.newBuilder().setOrderId("7").build());
                    case "OrderModify" -> a.orderModify(ModifyOrderRequest.newBuilder().setOrderId("7").build());
                    default -> a.positionModify(ModifyPositionRequest.newBuilder().setPositionId("p1").build());
                }
            });
            assertTrue(Thread.interrupted());
            assertEquals(method, e.getOperation());
            assertEquals(32, e.getClientRequestId().length());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void aCloseCutWhenItsAnswerIsOnItsWay(int nth) { // the stop or the answer may win; the rule holds for both
        threePositions();
        try (CTraderAccount a = stoppable("PositionClose", nth, Where.ANSWER_ON_ITS_WAY, INTERRUPT)) {
            checkStop(assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll()), 3, nth);
        }
    }

    @Test
    void aClosedAccountIsAPlainErrorWhenNothingWasSent() {
        account.connect("A", "g");
        service.symbol("EURUSD");
        threePositions();
        account.close();
        for (org.junit.jupiter.api.function.Executable call : List.<org.junit.jupiter.api.function.Executable>of(() -> sugar.closeAll(), () -> sugar.buyMarketAndWait("EURUSD", d("1")),
                () -> sugar.buyMarket("EURUSD", d("1")), () -> sugar.close("p1", d("1")), () -> account.accountSummary(), () -> account.connect("B", "g"))) {
            ApiException e = assertThrows(ApiException.class, call);
            assertEquals("CLIENT_CLOSED", e.getCode());
            assertFalse(e instanceof TradeOutcomeUnknownException);
        }
        assertEquals(0, script.trades.size());
        assertEquals(1, script.connects.size());
    }

    @Test
    void anAccountClosedBetweenThePositionsAndTheFirstCloseSendsNothing() throws Throwable {
        Stopper.run(this::anAccountClosedBetweenThePositionsAndTheFirstCloseSendsNothingNow);
    }

    private void anAccountClosedBetweenThePositionsAndTheFirstCloseSendsNothingNow() {
        threePositions();
        try (CTraderAccount a = stoppable("OpenedOrders", 1, Where.ANSWERED, CTraderAccount::close)) {
            ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).closeAll());
            checkStop(e, 3, 0);
            assertEquals("CLIENT_CLOSED", e.getCode());
        }
    }

    @ParameterizedTest
    @CsvSource({"ACCEPTED", "DISPATCHING", "SUBMITTED", "EXECUTION_UNKNOWN", "COMPLETED", "REJECTED", "EXPIRED_BEFORE_DISPATCH"})
    void aStopAfterEachKindOfAnswerToAMarketOrder(CommandState answer) throws Throwable {
        Stopper.run(() -> stopAfterMarket(answer));
    }

    private void stopAfterMarket(CommandState answer) {
        boolean refused = answer == CommandState.REJECTED || answer == CommandState.EXPIRED_BEFORE_DISPATCH;
        if (answer == CommandState.COMPLETED) {
            script.positions.add(List.of()); // no position is found: the search goes on until it is stopped
        }
        for (java.util.function.Consumer<CTraderAccount> stop : List.<java.util.function.Consumer<CTraderAccount>>of(INTERRUPT, CTraderAccount::close)) {
            script.trades.clear();
            script.commandAnswers.clear();
            script.commandAnswers.add(state(CommandState.SUBMITTED));
            script.tradeAnswers.add(state(answer));
            // A refusal is final at once. After the others the first question is cut: by a read of the positions, or by GetCommand.
            boolean search = answer == CommandState.COMPLETED;
            try (CTraderAccount a = stoppable(refused ? "OrderSend" : search ? "OpenedOrders" : "GetCommand", search ? 2 : 1, refused ? Where.ANSWERED : Where.BEFORE_IT_LEAVES, stop)) {
                if (refused) {
                    assertEquals(answer, new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")).command().getState(), "a final refusal needs no more questions");
                } else {
                    TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")));
                    assertTrue(script.trades.get(0).endsWith(" " + e.getClientRequestId()), e.toString());
                    assertEquals("OrderSend", e.getOperation());
                    assertTrue(e.getLastCommand().getState() == answer || e.getLastCommand().getState() == CommandState.SUBMITTED, e.toString());
                }
                Thread.interrupted();
                assertEquals(1, script.trades.size());
            }
            if (refused || search) {
                continue;
            }
            // After a question was answered: not final either
            script.trades.clear();
            script.tradeAnswers.add(state(answer));
            try (CTraderAccount a = stoppable("GetCommand", 1, Where.ANSWERED, stop)) {
                TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")));
                Thread.interrupted();
                assertTrue(script.trades.get(0).endsWith(" " + e.getClientRequestId()));
                assertEquals(CommandState.SUBMITTED, e.getLastCommand().getState());
            }
        }
    }

    @Test
    void aMarketOrderWithALostAnswerIsUnknownAndOneThatWasNotSentIsNot() throws Throwable {
        Stopper.run(this::aMarketOrderWithALostAnswerIsUnknownAndOneThatWasNotSentIsNotNow);
    }

    private void aMarketOrderWithALostAnswerIsUnknownAndOneThatWasNotSentIsNotNow() {
        script.tradeAnswers.add(Status.UNAVAILABLE); // the answer is lost, then the stop
        try (CTraderAccount a = stoppable("OrderSend", 1, Where.ANSWERED, INTERRUPT)) {
            TradeOutcomeUnknownException e = lost(() -> new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")));
            Thread.interrupted();
            assertTrue(script.trades.get(0).endsWith(" " + e.getClientRequestId()));
        }
        script.trades.clear();
        for (java.util.function.Consumer<CTraderAccount> stop : List.<java.util.function.Consumer<CTraderAccount>>of(INTERRUPT, CTraderAccount::close)) {
            try (CTraderAccount a = stoppable("OpenedOrders", 1, Where.ANSWERED, stop)) {
                ApiException e = assertThrows(ApiException.class, () -> new CTraderSugar(a).buyMarketAndWait("EURUSD", d("1")));
                Thread.interrupted();
                assertFalse(e instanceof TradeOutcomeUnknownException, "nothing was sent: " + e);
            }
        }
        assertEquals(0, script.trades.size());
    }

    // ---------------------------------------------------------------- dump tools

    @Test
    void jacksonAndGsonShowNoSecrets() throws Exception {
        com.fasterxml.jackson.databind.ObjectMapper jackson = new com.fasterxml.jackson.databind.ObjectMapper();
        com.google.gson.Gson gson = new com.google.gson.GsonBuilder().disableJdkUnsafe().create();
        String mine = "aabbccdd-2222-3333-4444-5555555555ee";
        try (CTraderAccount a = new CTraderAccount("secret-key", "http://127.0.0.1:1", mine)) {
            a.setCallTimeout(Duration.ofMillis(300));
            CTraderService s = new CTraderService(a);
            TradeOutcomeUnknownException e = lost(() -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("a \" quote").build()));
            try (EventStream stream = a.onTrade()) {
                List<Object> all = new ArrayList<>(List.of(a, s, new CTraderSugar(s), stream, e));
                all.add(new CTraderSignIn("https://secret-url", "secret-state"));
                for (Object o : all) {
                    String text = jackson.writeValueAsString(o);
                    assertFalse(text.contains("secret") || text.contains(mine), o.getClass() + ": " + text);
                }
                for (Object o : all) {
                    if (o instanceof Throwable) {
                        continue; // Gson cannot read exceptions on Java 17 and newer: it throws, with or without this SDK
                    }
                    String text = gson.toJson(o);
                    assertFalse(text.contains("secret") || text.contains(mine), o.getClass() + ": " + text);
                }
                assertTrue(jackson.writeValueAsString(e).contains(e.getClientRequestId()));
            }
            Position quoted = Position.newBuilder().setId("p1").setComment("a \" quote").build();
            MarketResult r = new MarketResult(Command.getDefaultInstance(), quoted, null, false, List.of(quoted), false, true);
            for (Object o : List.of(r, new CloseResult("p1", "r1", Command.getDefaultInstance(), e, true))) {
                assertFalse(o.toString().contains(mine));
                String text = assertDoesNotThrow(() -> jackson.writeValueAsString(o));
                assertFalse(text.contains(mine), text);
            }
        }
    }

    // ---------------------------------------------------------------- version 3: other

    @Test
    void printingShowsNoSecrets() {
        String mine = "11111111-2222-3333-4444-555555555555";
        try (CTraderAccount a = new CTraderAccount("secret-key", "http://127.0.0.1:1", mine)) {
            CTraderService s = new CTraderService(a);
            a.setCallTimeout(Duration.ofMillis(300));
            TradeOutcomeUnknownException e = lost(() -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build()));
            ApiException read = assertThrows(ApiException.class, a::accountSummary);
            java.io.StringWriter trace = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(trace));
            read.printStackTrace(new java.io.PrintWriter(trace));
            try (EventStream stream = a.onTrade()) {
                for (Object o : List.of(a, s, new CTraderSugar(s), stream, e, read, trace, a.link(), new CloseResult("p1", "r1", null, e, true))) {
                    assertFalse(o.toString().contains("secret-key") || o.toString().contains(mine), o.getClass() + " " + o);
                }
            }
            assertTrue(a.toString().contains("11111111..."), a.toString());
        }
    }

    @Test
    void timesAreChecked() {
        for (Duration bad : new Duration[] {null, Duration.ZERO, Duration.ofNanos(1), Duration.ofSeconds(-1), Duration.ofHours(2), java.time.temporal.ChronoUnit.FOREVER.getDuration()}) {
            assertThrows(IllegalArgumentException.class, () -> account.setCallTimeout(bad), "call " + bad);
        }
        Command c = Command.newBuilder().setState(CommandState.SUBMITTED).setOperation("OrderSend").setClientRequestId("request-1").build();
        account.connect("A", "g");
        for (Duration bad : new Duration[] {null, Duration.ofSeconds(-1), Duration.ofDays(2), java.time.temporal.ChronoUnit.FOREVER.getDuration()}) {
            assertThrows(IllegalArgumentException.class, () -> service.waitForResult(c, bad), "wait " + bad);
            assertThrows(IllegalArgumentException.class, () -> service.waitForResult("OrderSend", "request-1", bad));
            assertThrows(IllegalArgumentException.class, () -> service.marketAndWait("EURUSD", "buy", d("1"), bad));
            assertThrows(IllegalArgumentException.class, () -> account.completeBrowserSignIn(new CTraderSignIn("", "s"), bad));
        }
        assertEquals(0, script.trades.size());
        script.commandAnswers.add(state(CommandState.SUBMITTED));
        assertEquals(CommandState.SUBMITTED, service.waitForResult(c, Duration.ZERO).getState());
    }

    // ---------------------------------------------------------------- streams

    private static final EventStream.Owner QUIET = new EventStream.Owner() {
        @Override
        public boolean closed() {
            return false;
        }

        @Override
        public Duration silence() {
            return Duration.ofMinutes(1);
        }

        @Override
        public void subscribingAgain(ApiException reason) {
            fail("subscribed again");
        }
    };

    @Test
    void stoppingAFastStreamNeverThrowsIntoTheLoop() throws Exception {
        for (int round = 0; round < 300; round++) {
            StreamObserver<StreamEvent>[] source = observers();
            EventStream events = new EventStream("test", o -> source[0] = o, QUIET);
            boolean interrupt = round % 2 == 0;
            java.util.concurrent.FutureTask<Boolean> loop = new java.util.concurrent.FutureTask<>(() -> {
                for (StreamEvent e : events) {
                    assertNotNull(e);
                }
                return Thread.interrupted();
            });
            Thread reader = new Thread(loop);
            reader.start();
            while (source[0] == null) {
                Thread.onSpinWait();
            }
            for (int i = 0; i < 200; i++) {
                source[0].onNext(StreamEvent.newBuilder().setQuote(Quote.newBuilder().setSymbolId("s" + i)).build());
                if (i == 100) {
                    if (interrupt) {
                        reader.interrupt();
                    } else {
                        events.close();
                    }
                }
            }
            assertEquals(interrupt, loop.get(10, TimeUnit.SECONDS), "the interrupt stays visible");
        }
    }

    @Test
    void anEventThatWasFoundIsDeliveredAlsoAfterAClose() {
        StreamObserver<StreamEvent>[] source = observers();
        EventStream events = new EventStream("test", o -> {
            source[0] = o;
            o.onNext(event());
        }, QUIET);
        assertTrue(events.hasNext());
        events.close();
        assertEquals(1, events.next().getSequence());
        assertFalse(events.hasNext());
        assertThrows(java.util.NoSuchElementException.class, events::next);
    }

    @Test
    void aSlowLoopGetsTheNewestOfEachThing() {
        StreamObserver<StreamEvent>[] source = observers();
        try (EventStream events = new EventStream("test", o -> {
            source[0] = o;
            o.onNext(quote("12", "1", 1));
        }, QUIET)) {
            assertEquals("1", events.next().getQuote().getBid().getValue());
            for (int i = 2; i <= 100; i++) {
                source[0].onNext(quote("12", "" + i, i));
                source[0].onNext(quote("13", "x" + i, i));
                source[0].onNext(StreamEvent.newBuilder().setSequence(i).setSnapshot(Snapshot.newBuilder().addPositions(position("p" + i, "12", "buy", "1"))).build());
                source[0].onNext(StreamEvent.newBuilder().setSequence(i).setAccount(AccountSummaryReply.newBuilder().setAccountNumber("" + i)).build());
                source[0].onNext(StreamEvent.newBuilder().setSequence(i).setKind("heartbeat").build());
            }
            assertEquals("100", events.next().getQuote().getBid().getValue());
            assertEquals("x100", events.next().getQuote().getBid().getValue());
            assertEquals("p100", events.next().getSnapshot().getPositions(0).getId(), "a heartbeat does not replace a list");
            assertEquals("100", events.next().getAccount().getAccountNumber());
            assertEquals("heartbeat", events.next().getKind());
            assertEquals(5 * 98, events.getSkipped());
        }
    }

    @Test
    void everyPriceOfABatchIsTheNewestWhenItIsHandedOut() {
        StreamObserver<StreamEvent>[] source = observers();
        try (EventStream events = new EventStream("test", o -> source[0] = o, QUIET)) {
            Thread late = new Thread(() -> {
                while (source[0] == null) {
                    Thread.onSpinWait();
                }
                for (int symbol = 1; symbol <= 6; symbol++) {
                    source[0].onNext(quote("s" + symbol, "0", 1));
                }
            });
            late.start();
            events.hasNext();
            assertDoesNotThrow(() -> late.join());
            for (int round = 1; round <= 6; round++) {
                for (int symbol = 1; symbol <= 6; symbol++) {
                    if (round > 1) {
                        source[0].onNext(quote("s" + symbol, "" + round, round)); // newer prices come in between two reads
                    }
                }
                Quote q = events.next().getQuote();
                assertEquals("s" + round, q.getSymbolId(), "no symbol is starved");
                assertEquals(round == 1 ? "0" : "" + round, q.getBid().getValue());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static StreamObserver<StreamEvent>[] observers() {
        return new StreamObserver[1];
    }

    private static StreamEvent quote(String symbol, String bid, int sequence) {
        return StreamEvent.newBuilder().setSequence(sequence).setQuote(Quote.newBuilder().setSymbolId(symbol).setBid(DecimalValue.newBuilder().setValue(bid))).build();
    }

    private static StreamEvent event() {
        return StreamEvent.newBuilder().setSequence(1).build();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"UNAVAILABLE|SERVICE_STARTING: wait", "UNAVAILABLE|", "INTERNAL|", "UNKNOWN|HTTP status code 500", "CANCELLED|reset",
            "RESOURCE_EXHAUSTED|Account consumer is too slow; reconnect.", "RESOURCE_EXHAUSTED|AUTHORITY_BUSY: wait", "FAILED_PRECONDITION|RATE_LIMITED",
            "FAILED_PRECONDITION|TRADE_HISTORY_OVERFLOW_RESYNCHRONIZE", "FAILED_PRECONDITION|ACCOUNT_RESYNCHRONIZATION_REQUIRED"})
    void aStreamSubscribesAgainAfter(Status.Code code, String detail) {
        List<String> told = new ArrayList<>();
        account.setStreamReconnecting((stream, reason) -> told.add(stream + " " + reason.getStatusCode()));
        script.stream = o -> {
            o.onNext(event());
            if (script.subscriptions.get() == 1) {
                o.onError(code.toStatus().withDescription(detail).asRuntimeException());
            }
            return true;
        };
        try (EventStream events = account.onAccount()) {
            events.next();
            events.next();
        }
        assertEquals(List.of("OnAccount " + code), told);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"INTERNAL|BROKEN_THING: no", "CANCELLED|STOPPED_BY: service", "NOT_FOUND|TERMINAL_INSTANCE_NOT_FOUND: gone", "FAILED_PRECONDITION|REAUTHENTICATION_REQUIRED",
            "PERMISSION_DENIED|INSUFFICIENT_FUNDS: top up", "UNAUTHENTICATED|API_KEY_INVALID: no", "INVALID_ARGUMENT|bad symbol"})
    void aStreamEndsAfter(Status.Code code, String detail) {
        script.stream = o -> {
            o.onError(code.toStatus().withDescription(detail).asRuntimeException());
            return true;
        };
        try (EventStream events = account.onAccount()) {
            assertEquals(code, assertThrows(ApiException.class, events::hasNext).getStatusCode());
            assertFalse(events.hasNext());
        }
        assertEquals(1, script.subscriptions.get());
    }

    @Test
    void theWaitGrowsUntilAnEventArrives() {
        script.stream = o -> {
            int n = script.subscriptions.get();
            if (n == 3) {
                o.onNext(event());
            }
            if (n < 5) {
                o.onError(Status.UNAVAILABLE.asRuntimeException());
            } else {
                o.onNext(event());
            }
            return true;
        };
        List<Long> when = new ArrayList<>();
        account.setStreamReconnecting((stream, reason) -> when.add(System.nanoTime()));
        try (EventStream events = account.onAccount()) {
            events.next();
            long first = System.nanoTime() - when.get(0);
            assertTrue(first > 1_400_000_000L, "0.5 s and 1 s: " + first);
            events.next();
            long second = System.nanoTime() - when.get(2);
            assertTrue(second > 1_400_000_000L && second < 2_900_000_000L, "0.5 s and 1 s again: " + second);
        }
    }

    @Test
    void aSilentStreamIsDroppedAndSubscribedAgain() {
        account.streamSilence = Duration.ofMillis(300);
        List<String> told = new ArrayList<>();
        account.setStreamReconnecting((stream, reason) -> told.add(reason.getCode()));
        AtomicInteger cancelled = new AtomicInteger();
        script.stream = o -> {
            ((io.grpc.stub.ServerCallStreamObserver<StreamEvent>) o).setOnCancelHandler(cancelled::incrementAndGet);
            if (script.subscriptions.get() == 2) {
                o.onNext(event());
            }
            return true;
        };
        try (EventStream events = account.onAccount()) {
            events.next();
            assertEquals(List.of("STREAM_SILENT"), told);
            assertEquals(2, script.subscriptions.get());
            assertEquals(1, cancelled.get());
        }
    }

    @Test
    void theCallersCancelEndsQuietlyWhateverHappensAtTheSameMoment() throws Exception {
        script.stream = o -> {
            o.onNext(event());
            return true;
        };
        EventStream interrupted = account.onAccount();
        interrupted.next();
        Thread me = Thread.currentThread();
        Thread other = new Thread(() -> {
            CTraderAccount.pause(100);
            me.interrupt();
        });
        other.start();
        assertFalse(interrupted.hasNext());
        assertTrue(Thread.interrupted(), "the interrupt stays visible");
        other.join();
        // While it waits to subscribe again
        script.stream = o -> {
            o.onError(Status.UNAVAILABLE.asRuntimeException());
            return true;
        };
        EventStream waiting = account.onAccount();
        account.setStreamReconnecting((stream, reason) -> waiting.close());
        assertFalse(waiting.hasNext());
        // Closed, and at the same moment an error that would end it loudly
        EventStream[] closed = new EventStream[1];
        closed[0] = new EventStream("test", observer -> {
            closed[0].close();
            observer.onError(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up").asRuntimeException());
        }, QUIET);
        assertFalse(closed[0].hasNext());
    }
}
