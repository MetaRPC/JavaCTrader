package pro.mrpc.ctrader;

import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.netty.shaded.io.netty.bootstrap.ServerBootstrap;
import io.grpc.netty.shaded.io.netty.buffer.Unpooled;
import io.grpc.netty.shaded.io.netty.channel.Channel;
import io.grpc.netty.shaded.io.netty.channel.ChannelHandlerContext;
import io.grpc.netty.shaded.io.netty.channel.ChannelInitializer;
import io.grpc.netty.shaded.io.netty.channel.EventLoopGroup;
import io.grpc.netty.shaded.io.netty.channel.SimpleChannelInboundHandler;
import io.grpc.netty.shaded.io.netty.channel.nio.NioEventLoopGroup;
import io.grpc.netty.shaded.io.netty.channel.socket.nio.NioServerSocketChannel;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.DefaultHttp2DataFrame;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.DefaultHttp2GoAwayFrame;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.DefaultHttp2Headers;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.DefaultHttp2HeadersFrame;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.DefaultHttp2ResetFrame;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2DataFrame;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2Error;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2FrameCodecBuilder;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2Headers;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2MultiplexHandler;
import io.grpc.netty.shaded.io.netty.handler.codec.http2.Http2StreamFrame;
import io.grpc.netty.shaded.io.netty.util.ReferenceCountUtil;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/** What the network can do to a trade and to a stream, over real sockets. */
@Timeout(90)
class CTraderNetworkTest {

    /** A bare HTTP/2 server. It reads the whole request and then does whatever the test wants. */
    private static final class Raw implements AutoCloseable {
        final AtomicInteger requests = new AtomicInteger();
        private final EventLoopGroup loop = new NioEventLoopGroup(1);
        private final Channel channel;

        Raw(Consumer<ChannelHandlerContext> act) throws Exception {
            channel = new ServerBootstrap().group(loop).channel(NioServerSocketChannel.class).childHandler(new ChannelInitializer<Channel>() {
                @Override
                protected void initChannel(Channel c) {
                    c.pipeline().addLast(Http2FrameCodecBuilder.forServer().build(), new Http2MultiplexHandler(new ChannelInitializer<Channel>() {
                        @Override
                        protected void initChannel(Channel stream) {
                            stream.pipeline().addLast(new SimpleChannelInboundHandler<Http2StreamFrame>() {
                                @Override
                                protected void channelRead0(ChannelHandlerContext ctx, Http2StreamFrame frame) {
                                    if (frame instanceof Http2DataFrame data && data.isEndStream()) {
                                        requests.incrementAndGet();
                                        act.accept(ctx);
                                    }
                                }
                            });
                        }
                    }));
                }
            }).bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0)).sync().channel();
        }

        CTraderAccount account() {
            int port = ((InetSocketAddress) channel.localAddress()).getPort();
            return new CTraderAccount("key-1", "http://127.0.0.1:" + port);
        }

        @Override
        public void close() {
            channel.close();
            loop.shutdownGracefully(0, 1, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    private static Http2Headers headers(String status, String... more) {
        Http2Headers h = new DefaultHttp2Headers().status(status);
        for (int i = 0; i < more.length; i += 2) {
            h.add(more[i], more[i + 1]);
        }
        return h;
    }

    private static void page(ChannelHandlerContext ctx, String status, String... more) {
        ctx.write(new DefaultHttp2HeadersFrame(headers(status, more), false));
        ctx.writeAndFlush(new DefaultHttp2DataFrame(Unpooled.copiedBuffer("<html>", StandardCharsets.UTF_8), true));
    }

    private static void goAway(ChannelHandlerContext ctx, Http2Error error) {
        Channel connection = ctx.channel().parent();
        connection.writeAndFlush(new DefaultHttp2GoAwayFrame(error)).addListener(f -> connection.close());
    }

    private static Consumer<ChannelHandlerContext> act(String what) {
        return switch (what) {
            case "RST 11" -> ctx -> ctx.writeAndFlush(new DefaultHttp2ResetFrame(Http2Error.ENHANCE_YOUR_CALM));
            case "RST 12" -> ctx -> ctx.writeAndFlush(new DefaultHttp2ResetFrame(Http2Error.INADEQUATE_SECURITY));
            case "RST 7" -> ctx -> ctx.writeAndFlush(new DefaultHttp2ResetFrame(Http2Error.REFUSED_STREAM));
            case "RST 2" -> ctx -> ctx.writeAndFlush(new DefaultHttp2ResetFrame(Http2Error.INTERNAL_ERROR));
            case "GOAWAY 11" -> ctx -> goAway(ctx, Http2Error.ENHANCE_YOUR_CALM);
            case "GOAWAY 12" -> ctx -> goAway(ctx, Http2Error.INADEQUATE_SECURITY);
            case "cut" -> ctx -> ctx.channel().parent().close();
            case "page 307" -> ctx -> page(ctx, "307", "location", "http://127.0.0.1:1/elsewhere", "content-type", "text/html");
            case "page 301" -> ctx -> page(ctx, "301", "location", "/elsewhere", "content-type", "text/html");
            case "page 401" -> ctx -> page(ctx, "401", "content-type", "text/html");
            case "page 403" -> ctx -> page(ctx, "403", "content-type", "text/html");
            case "page 404" -> ctx -> page(ctx, "404", "content-type", "text/html");
            case "page 429" -> ctx -> page(ctx, "429", "content-type", "text/html");
            case "page 502" -> ctx -> page(ctx, "502", "content-type", "text/html");
            case "403 as grpc" -> ctx -> ctx.writeAndFlush(new DefaultHttp2HeadersFrame(headers("403", "content-type", "application/grpc"), true));
            case "no status" -> ctx -> ctx.writeAndFlush(new DefaultHttp2HeadersFrame(headers("200", "content-type", "application/grpc"), true));
            case "no trailers" -> ctx -> {
                ctx.write(new DefaultHttp2HeadersFrame(headers("200", "content-type", "application/grpc"), false));
                ctx.writeAndFlush(new DefaultHttp2DataFrame(Unpooled.EMPTY_BUFFER, true));
            };
            case "ok without an answer" -> ctx -> {
                ctx.write(new DefaultHttp2HeadersFrame(headers("200", "content-type", "application/grpc"), false));
                ctx.writeAndFlush(new DefaultHttp2HeadersFrame(headers0("grpc-status", "0"), true));
            };
            default -> throw new IllegalArgumentException(what);
        };
    }

    private static Http2Headers headers0(String... more) {
        Http2Headers h = new DefaultHttp2Headers();
        for (int i = 0; i < more.length; i += 2) {
            h.add(more[i], more[i + 1]);
        }
        return h;
    }

    private static Command trade(CTraderAccount a) {
        return a.positionClose(ClosePositionRequest.newBuilder().setPositionId("p1").setQuantity(DecimalValue.newBuilder().setValue("1")).setClientRequestId("request-1").build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"RST 2", "RST 7", "RST 11", "RST 12", "GOAWAY 11", "GOAWAY 12", "cut", "page 301", "page 307", "page 401", "page 403", "page 404", "page 429", "page 502",
            "403 as grpc", "no status", "no trailers", "ok without an answer"})
    void aStatusTheLibraryMadeUpIsNotARefusal(String what) throws Exception {
        try (Raw raw = new Raw(act(what)); CTraderAccount a = raw.account()) {
            TradeOutcomeUnknownException e = assertThrows(TradeOutcomeUnknownException.class, () -> trade(a));
            assertEquals("request-1", e.getClientRequestId());
            assertEquals("PositionClose", e.getOperation());
            assertEquals(1, raw.requests.get(), "sent once; no retry, no redirect");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"RST 2", "RST 7", "RST 11", "RST 12", "GOAWAY 11", "GOAWAY 12", "cut", "page 307", "page 401", "page 403", "page 404", "page 429", "page 502", "403 as grpc",
            "no status", "no trailers", "ok without an answer"})
    void aConnectWithAMadeUpStatusMayBeOpen(String what) throws Exception {
        try (Raw raw = new Raw(act(what)); CTraderAccount a = raw.account()) {
            ApiException e = assertThrows(ApiException.class, () -> a.connect("A", "g"));
            assertEquals(java.util.List.of(e.getConnectionId()), a.getConnectionIds());
            assertEquals(e.getConnectionId(), assertThrows(ApiException.class, () -> a.connect("A", "g")).getConnectionId(), "the same id again");
            assertEquals(2, raw.requests.get());
            assertEquals(java.util.List.of(e.getConnectionId()), a.disconnectAll(), "not reported as closed");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"RST 11", "RST 12", "page 401", "page 403", "page 404", "page 429", "403 as grpc", "no status"})
    void aQuestionWithAMadeUpStatusIsAskedAgainAndIsNoRefusal(String what) throws Exception {
        try (Raw raw = new Raw(act(what)); CTraderAccount a = raw.account()) {
            CTraderService s = new CTraderService(a);
            TradeOutcomeUnknownException lost = assertThrows(TradeOutcomeUnknownException.class, () -> trade(a));
            assertSame(lost, assertThrows(TradeOutcomeUnknownException.class, () -> s.resolveOutcome(lost, Duration.ofMillis(1500))));
            assertTrue(raw.requests.get() >= 3, "asked " + (raw.requests.get() - 1) + " times");
            Command submitted = Command.newBuilder().setOperation("OrderSend").setClientRequestId("request-2").setState(CommandState.SUBMITTED).build();
            assertEquals(CommandState.SUBMITTED, s.waitForResult(submitted, Duration.ofMillis(300)).getState());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"3", "5", "6", "7", "8", "9", "12", "16"})
    void aRefusalOfTheServiceIsARefusal(String status) throws Exception {
        try (Raw raw = new Raw(ctx -> ctx.writeAndFlush(new DefaultHttp2HeadersFrame(headers("200", "content-type", "application/grpc", "grpc-status", status,
                "grpc-message", "SOME_REASON: no"), true))); CTraderAccount a = raw.account()) {
            ApiException e = assertThrows(ApiException.class, () -> trade(a));
            assertFalse(e instanceof TradeOutcomeUnknownException);
            assertEquals("SOME_REASON", e.getCode());
            assertEquals("request-1", e.getClientRequestId());
        }
    }

    @Test
    void aSignInIsNotRedirectedEither() throws Exception {
        try (Raw raw = new Raw(act("page 307")); CTraderAccount a = raw.account()) {
            assertThrows(ApiException.class, () -> a.authenticate(AuthenticationRequest.newBuilder().setPassword("secret").build()));
            assertEquals(1, raw.requests.get());
        }
    }

    /** A proxy that can stop moving bytes without closing anything, like a vanished network. */
    private static final class Freezer implements AutoCloseable {
        final ServerSocket listener = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        final AtomicInteger links = new AtomicInteger();
        volatile boolean frozen;

        Freezer(int target) throws Exception {
            Thread t = new Thread(() -> {
                try {
                    while (true) {
                        Socket in = listener.accept();
                        links.incrementAndGet();
                        frozen = false; // a new link works
                        Socket out = new Socket(InetAddress.getLoopbackAddress(), target);
                        boolean first = links.get() == 1;
                        pump(in, out, first);
                        pump(out, in, first);
                    }
                } catch (Exception e) {
                    // closed
                }
            });
            t.setDaemon(true);
            t.start();
        }

        private void pump(Socket from, Socket to, boolean canFreeze) {
            Thread t = new Thread(() -> {
                try {
                    InputStream in = from.getInputStream();
                    OutputStream out = to.getOutputStream();
                    byte[] buffer = new byte[8192];
                    boolean dead = false;
                    for (int n; (n = in.read(buffer)) > 0; ) {
                        dead |= canFreeze && frozen;
                        if (!dead) {
                            out.write(buffer, 0, n);
                        }
                    }
                } catch (Exception e) {
                    // closed
                }
            });
            t.setDaemon(true);
            t.start();
        }

        @Override
        public void close() throws Exception {
            listener.close();
        }
    }

    private static Server serve(long tradeDelayMs, AtomicInteger subscriptions, boolean silentFirst) throws Exception {
        return NettyServerBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0))
                .permitKeepAliveTime(1, java.util.concurrent.TimeUnit.SECONDS)
                .addService(new SubscriptionServiceGrpc.SubscriptionServiceImplBase() {
                    @Override
                    public void onAccount(Empty r, StreamObserver<StreamEvent> o) {
                        if (subscriptions.incrementAndGet() > 1 || !silentFirst) {
                            o.onNext(StreamEvent.newBuilder().setSequence(1).build());
                        }
                    }
                })
                .addService(new TradingHelperGrpc.TradingHelperImplBase() {
                    @Override
                    public void positionClose(ClosePositionRequest r, StreamObserver<Command> o) {
                        new Thread(() -> {
                            CTraderAccount.pause(tradeDelayMs);
                            CTraderTest.answer(o, Command.newBuilder().setOperation("PositionClose").setState(CommandState.COMPLETED).build());
                        }).start();
                    }
                }).build().start();
    }

    /** The shortest ping gRPC for Java allows is every 10 seconds. */
    @Test
    @Timeout(40)
    void aDeadLinkIsNoticedByThePing() throws Exception {
        AtomicInteger subscriptions = new AtomicInteger();
        Server server = serve(0, subscriptions, false);
        try (Freezer freezer = new Freezer(server.getPort())) {
            ManagedChannel channel = CTraderAccount.configure(NettyChannelBuilder.forAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), freezer.listener.getLocalPort()))
                    .usePlaintext(), 10, 1).build();
            try (CTraderAccount a = new CTraderAccount("key-1", null, null, channel); EventStream events = a.onAccount()) {
                a.streamSilence = Duration.ofMinutes(10); // only the ping can notice it
                events.next();
                freezer.frozen = true;
                events.next(); // only arrives over a new link
                assertEquals(2, freezer.links.get());
                assertEquals(2, subscriptions.get());
            }
        } finally {
            server.shutdownNow();
        }
    }

    /** Dropping the link of a silent stream must not break a trade that is under way on it. */
    @Test
    void droppingASilentLinkLeavesATradeUnderWayAlone() throws Exception {
        AtomicInteger subscriptions = new AtomicInteger();
        Server server = serve(8_000, subscriptions, true);
        try (CTraderAccount a = new CTraderAccount("key-1", "http://127.0.0.1:" + server.getPort())) {
            a.streamSilence = Duration.ofMillis(500);
            java.util.concurrent.FutureTask<Command> trade = new java.util.concurrent.FutureTask<>(() -> trade(a));
            new Thread(trade).start();
            CTraderAccount.pause(300);
            try (EventStream events = a.onAccount()) {
                events.next();
                assertEquals(1, events.getReconnects());
            }
            assertEquals(CommandState.COMPLETED, trade.get().getState());
        } finally {
            server.shutdownNow();
        }
    }

    @Test
    void theShippedPingIsEvery20SecondsWithATimeoutOf10() {
        assertEquals(20, CTraderAccount.PING_SECONDS);
        assertEquals(10, CTraderAccount.PING_TIMEOUT_SECONDS);
        try (CTraderAccount a = new CTraderAccount("key-1")) {
            assertEquals(Duration.ofSeconds(45), a.streamSilence);
        }
    }

    @Test
    void aMessageTooLargeToReadIsNotARefusal() {
        assertFalse(new ServerAnswer().isRefusal(Status.RESOURCE_EXHAUSTED), "no trailers were seen");
    }
}
