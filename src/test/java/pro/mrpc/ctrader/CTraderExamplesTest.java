package pro.mrpc.ctrader;

import io.grpc.Context;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import pro.mrpc.ctrader.api.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The trading example, as its own program, stopped like SIGTERM stops it. The service here executes the trades of an account one after another,
 * as brokers do, and refuses a trade that still waits when the connection is closed.
 */
@Timeout(90)
class CTraderExamplesTest {

    private static final class Queue {
        final ReentrantLock line = new ReentrantLock(true);
        final List<String> log = Collections.synchronizedList(new ArrayList<>());
        final Map<String, Command> commands = new ConcurrentHashMap<>();
        final AtomicBoolean connected = new AtomicBoolean(), positionOpen = new AtomicBoolean();
        volatile long buyMs, protectMs, otherAfterBuyMs, otherAfterProtectMs;

        private void note(String what) {
            log.add(what);
        }

        private void otherTrade(long millis) {
            if (millis > 0) {
                Thread other = new Thread(() -> {
                    line.lock();
                    try {
                        CTraderAccount.pause(millis);
                    } finally {
                        line.unlock();
                    }
                });
                other.setDaemon(true);
                other.start();
                while (!line.hasQueuedThread(other) && other.isAlive() && !line.isLocked()) {
                    Thread.onSpinWait();
                }
            }
        }

        private void trade(String operation, String requestId, long millis, long otherMs, StreamObserver<Command> o, Supplier<Command.Builder> work) {
            note(operation + " arrived");
            Command.Builder base = Command.newBuilder().setOperation(operation).setClientRequestId(requestId);
            commands.put(requestId, base.clone().setState(CommandState.ACCEPTED).build());
            Context call = Context.current();
            Context.ROOT.run(() -> {
                Command result;
                line.lock();
                try {
                    if (call.isCancelled()) {
                        note(operation + " cancelled while it waited");
                        result = base.clone().setState(CommandState.EXPIRED_BEFORE_DISPATCH).build();
                    } else if (!connected.get()) {
                        note(operation + " refused");
                        result = base.clone().setState(CommandState.REJECTED).setErrorCode("NotFound").build();
                    } else {
                        note(operation + " executed");
                        commands.put(requestId, base.clone().setState(CommandState.DISPATCHING).build());
                        otherTrade(otherMs);
                        CTraderAccount.pause(millis);
                        result = work.get().setOperation(operation).setClientRequestId(requestId).setState(CommandState.COMPLETED).build();
                    }
                } finally {
                    line.unlock();
                }
                commands.put(requestId, result);
                try {
                    o.onNext(result);
                    o.onCompleted();
                } catch (RuntimeException e) {
                    // the caller is gone
                }
            });
        }

        Server start() throws Exception {
            return NettyServerBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0))
                    .addService(new AuthenticationGrpc.AuthenticationImplBase() {
                        @Override
                        public void authenticate(AuthenticationRequest r, StreamObserver<AuthenticationReply> o) {
                            CTraderTest.answer(o, AuthenticationReply.newBuilder().setGrantId("g").addAccounts(ProviderAccount.newBuilder().setAccountId("A").setAccountNumber("1")).build());
                        }
                    })
                    .addService(new ConnectionGrpc.ConnectionImplBase() {
                        @Override
                        public void connect(ConnectRequest r, StreamObserver<ConnectionReply> o) {
                            connected.set(true);
                            CTraderTest.answer(o, ConnectionReply.newBuilder().setData(ConnectionData.newBuilder().setId("11111111-2222-3333-4444-555555555555").setAccountId("A")).build());
                        }

                        @Override
                        public void disconnect(Empty r, StreamObserver<Empty> o) {
                            note("Disconnect");
                            connected.set(false);
                            CTraderTest.answer(o, Empty.getDefaultInstance());
                        }
                    })
                    .addService(new MarketInfoGrpc.MarketInfoImplBase() {
                        @Override
                        public void symbols(Empty r, StreamObserver<InstrumentsReply> o) {
                            CTraderTest.answer(o, InstrumentsReply.newBuilder().addInstruments(Instrument.newBuilder().setId("12").setName("EURUSD").setDigits(5)
                                    .setMinQuantity(DecimalValue.newBuilder().setValue("1000"))).build());
                        }
                    })
                    .addService(new AccountHelperGrpc.AccountHelperImplBase() {
                        @Override
                        public void openedOrders(Empty r, StreamObserver<Snapshot> o) {
                            if (!connected.get()) {
                                o.onError(Status.NOT_FOUND.withDescription("TERMINAL_INSTANCE_NOT_FOUND: gone").asRuntimeException());
                                return;
                            }
                            Snapshot.Builder s = Snapshot.newBuilder();
                            if (positionOpen.get()) {
                                s.addPositions(Position.newBuilder().setId("p1").setSymbolId("12").setSide("buy").setQuantity(DecimalValue.newBuilder().setValue("1000"))
                                        .setPrice(DecimalValue.newBuilder().setValue("1.1")));
                            }
                            CTraderTest.answer(o, s.build());
                        }
                    })
                    .addService(new TradingHelperGrpc.TradingHelperImplBase() {
                        @Override
                        public void orderSend(PlaceOrderRequest r, StreamObserver<Command> o) {
                            trade("OrderSend", r.getClientRequestId(), buyMs, otherAfterBuyMs, o, () -> {
                                positionOpen.set(true);
                                return Command.newBuilder().setPositionId("p1");
                            });
                        }

                        @Override
                        public void positionModify(ModifyPositionRequest r, StreamObserver<Command> o) {
                            trade("PositionModify", r.getClientRequestId(), protectMs, otherAfterProtectMs, o, Command::newBuilder);
                        }

                        @Override
                        public void positionClose(ClosePositionRequest r, StreamObserver<Command> o) {
                            trade("PositionClose", r.getClientRequestId(), 100, 0, o, () -> {
                                positionOpen.set(false);
                                return Command.newBuilder();
                            });
                        }

                        @Override
                        public void getCommand(GetCommandRequest r, StreamObserver<Command> o) {
                            Command c = commands.get(r.getClientRequestId());
                            if (c == null) {
                                o.onError(Status.NOT_FOUND.withDescription("Command not found.").asRuntimeException());
                            } else {
                                CTraderTest.answer(o, c);
                            }
                        }
                    }).build().start();
        }
    }

    /** The example program in its own process; a moment after it printed a text, System.exit runs its shutdown hooks, as SIGTERM does. */
    public static void main(String[] args) throws Exception {
        PrintStream real = System.out;
        System.setOut(new PrintStream(real, true) {
            private boolean started;

            @Override
            public void print(String s) {
                real.print(s);
                real.flush();
                look(s);
            }

            @Override
            public void println(String s) {
                real.println(s);
                look(s);
            }

            private synchronized void look(String s) {
                if (!started && s.contains(args[0])) {
                    started = true;
                    Thread stop = new Thread(() -> {
                        CTraderAccount.pause(Long.parseLong(args[1]));
                        real.println("\nEXITING");
                        System.exit(143);
                    });
                    stop.setDaemon(true);
                    stop.start();
                }
            }
        });
        Class.forName("Program").getMethod("main", String[].class).invoke(null, (Object) new String[] {"3", "--api-key=key-1"});
    }

    private static String stopped(Queue queue, String text, int waitMs) throws Exception {
        Server server = queue.start();
        try {
            ProcessBuilder builder = new ProcessBuilder(System.getProperty("java.home") + File.separator + "bin" + File.separator + "java", "-Dstdout.encoding=UTF-8",
                    "-cp", System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")), CTraderExamplesTest.class.getName(), text, "" + waitMs);
            builder.environment().putAll(Map.of("MRPC_GRPC_SERVER", "http://127.0.0.1:" + server.getPort(), "CTRADER_ACCESS_TOKEN", "t", "TRADELOCKER_EMAIL", "e",
                    "TRADELOCKER_PASSWORD", "p", "TRADELOCKER_SERVER", "s"));
            Process p = builder.redirectErrorStream(true).start();
            p.getOutputStream().write("1\n".getBytes(StandardCharsets.US_ASCII));
            p.getOutputStream().flush();
            List<String> lines = new ArrayList<>();
            long exiting = 0;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                for (String line; (line = in.readLine()) != null; ) {
                    lines.add(line);
                    exiting = line.startsWith("EXITING") ? System.nanoTime() : exiting;
                }
            }
            assertTrue(p.waitFor(30, TimeUnit.SECONDS));
            assertNotEquals(0, exiting, lines.toString());
            assertTrue(System.nanoTime() - exiting < 8_000_000_000L, "took too long: " + lines);
            String all = String.join("\n", lines);
            assertTrue(all.indexOf("WARNING: the connection") > all.indexOf("Stopping..."), all);
            int close = all.indexOf("\nclose:");
            assertTrue(all.indexOf("WARNING:") > 0 && (close < 0 || all.indexOf("WARNING:") < close || all.indexOf("EXITING") > close), "the warnings come first: " + all);
            CTraderAccount.pause(2500); // whatever still waits at the service
            return all + "\n" + queue.log;
        } finally {
            server.shutdownNow();
        }
    }

    private static void closed(Queue queue, String text) {
        assertTrue(queue.log.contains("PositionClose executed"), text);
        assertFalse(queue.positionOpen.get(), "the position stayed open: " + text);
        assertFalse(queue.connected.get(), "the connection stayed open: " + text);
        assertEquals(1, Collections.frequency(queue.log, "PositionClose arrived"), text);
        assertTrue(queue.log.indexOf("PositionClose executed") < queue.log.indexOf("Disconnect"), text);
    }

    @Test
    void theDisconnectDoesNotOvertakeACloseThatWaitsBehindASlowTrade() throws Exception {
        Queue queue = new Queue();
        queue.protectMs = 1500;
        closed(queue, stopped(queue, "position p1", 200));
    }

    @Test
    void aCloseThatGoesOutLateGetsItsTimeToo() throws Exception {
        Queue queue = new Queue();
        queue.buyMs = 1500; // stopped during the buy; behind it another trade of the account waits
        queue.otherAfterBuyMs = 2500;
        closed(queue, stopped(queue, "Which account", 700));
    }

    @Test
    void aStopDoesNotCancelACloseThatWasSent() throws Exception {
        Queue queue = new Queue();
        queue.protectMs = 100;
        queue.otherAfterProtectMs = 1200;
        closed(queue, stopped(queue, "stop loss", 300));
    }

    @Test
    void withoutAStopEverythingIsClosed() throws Exception {
        Queue queue = new Queue();
        assertTrue(Arrays.asList(queue.log.toArray()).isEmpty());
        Server server = queue.start();
        try (CTraderAccount a = new CTraderAccount("key-1", "http://127.0.0.1:" + server.getPort())) {
            a.authenticate(AuthenticationRequest.getDefaultInstance());
            a.connect("A");
            assertTrue(new CTraderSugar(a).buyMarketAndWait("EURUSD", new java.math.BigDecimal("1000")).isNew());
            a.disconnectAll();
            assertEquals(CommandState.REJECTED, assertDoesNotThrow(() -> a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").build())).getState(),
                    "this service refuses a trade after the disconnect");
        } finally {
            server.shutdownNow();
        }
    }
}
