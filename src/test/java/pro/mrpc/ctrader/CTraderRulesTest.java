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
        volatile Runnable onSymbols = () -> { }, onPositions = () -> { }, onSummary = () -> { };
        volatile PlaceOrderRequest order;
        volatile HistoryRequest history;
        volatile BarsRequest bars;
        volatile Function<StreamObserver<StreamEvent>, Boolean> stream;
        final AtomicInteger subscriptions = new AtomicInteger();

        private void trade(String operation, String requestId, StreamObserver<Command> o) {
            trades.add(operation + " " + accountOf.getOrDefault(header(ID), "none") + " " + requestId);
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
                        public void disconnect(Empty r, StreamObserver<Empty> o) {
                            disconnects.add(header(ID));
                            if (accountOf.remove(header(ID)) == null) {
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
    private Server server;
    private CTraderAccount account;
    private CTraderService service;
    private CTraderSugar sugar;

    @BeforeEach
    void start() throws Exception {
        String name = InProcessServerBuilder.generateName();
        server = script.start(name);
        account = open(name, "key-1");
        service = new CTraderService(account);
        service.noRecordWait = Duration.ofMillis(300);
        service.positionWait = Duration.ofMillis(400);
        sugar = new CTraderSugar(service);
        script.symbols.put("A", List.of(symbol("12", "EURUSD"), symbol("16", "Dup"), symbol("17", "DUP"), symbol("99", "12")));
        script.symbols.put("B", List.of(symbol("41", "EURUSD"), symbol("12", "XAUUSD")));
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

    private static TradeOutcomeUnknownException lost(org.junit.jupiter.api.function.Executable f) {
        return assertThrows(TradeOutcomeUnknownException.class, f);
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
    void aLostConnectIsNotMixedUpWithAnotherAccountAndARefusedOneIsForgotten() {
        script.connectFailures.add(Status.UNAVAILABLE);
        assertThrows(ApiException.class, () -> account.connect("A", "g"));
        account.connect("B", "g");
        assertNotEquals(script.connects.get(0), script.connects.get(1));
        script.connectFailures.add(Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up"));
        ApiException e = assertThrows(ApiException.class, () -> account.connect("A", "g"));
        assertEquals("INSUFFICIENT_FUNDS", e.getCode());
        assertEquals(List.of(account.getId()), account.getConnectionIds());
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
        ApiException e = assertThrows(ApiException.class, () -> service.waitForResult(sent));
        assertEquals("API_KEY_INVALID", e.getCode());
        assertEquals(sent.getClientRequestId(), e.getClientRequestId());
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
        assertTrue(e.getMessage().contains(first) && e.getMessage().contains(e.getClientRequestId()), e.getMessage());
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
    void withoutAPositionIdTheNewPositionIsFoundByComparing() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "sell", "5")));
        script.positions.add(List.of(position("p1", "12", "buy", "100"), position("p2", "12", "sell", "9"), position("p3", "13", "buy", "1")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertEquals("p1", r.position().getId());
        assertEquals(d("30"), r.opened());
    }

    @Test
    void aPositionThatWasThereBeforeIsNotTaken() {
        account.connect("A", "g");
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "buy", "90")));
        script.positions.add(List.of(position("p1", "12", "buy", "70"), position("p2", "12", "buy", "40")));
        MarketResult r = sugar.buyMarketAndWait("EURUSD", d("30"));
        assertFalse(r.hasPosition());
        assertEquals(List.of(), r.candidates());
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
        script.commandAnswers.add(state(CommandState.COMPLETED));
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

    // ---------------------------------------------------------------- streams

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
        closed[0] = new EventStream(() -> new java.util.Iterator<>() {
            @Override
            public boolean hasNext() {
                closed[0].close();
                throw Status.PERMISSION_DENIED.withDescription("INSUFFICIENT_FUNDS: top up").asRuntimeException();
            }

            @Override
            public StreamEvent next() {
                throw new IllegalStateException();
            }
        }, new EventStream.Owner() {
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
                fail("subscribed again after close");
            }
        });
        assertFalse(closed[0].hasNext());
    }
}
