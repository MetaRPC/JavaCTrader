package pro.mrpc.ctrader;

import com.fasterxml.jackson.annotation.JsonValue;
import io.grpc.Status;
import pro.mrpc.ctrader.api.BarsReply;
import pro.mrpc.ctrader.api.BarsRequest;
import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.CommandState;
import pro.mrpc.ctrader.api.HistoryReply;
import pro.mrpc.ctrader.api.HistoryRequest;
import pro.mrpc.ctrader.api.Instrument;
import pro.mrpc.ctrader.api.Order;
import pro.mrpc.ctrader.api.PlaceOrderRequest;
import pro.mrpc.ctrader.api.Position;
import pro.mrpc.ctrader.api.Quote;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static pro.mrpc.ctrader.CTraderAccount.dec;

/**
 * Middle layer: plain decimals and symbol names instead of raw messages, and waiting for the result of a trade. Every operation stays on the
 * connection that was current when it started.
 */
public final class CTraderService {

    /**
     * Prices of a symbol. A null side is not available.
     *
     * @param bid the price to sell at
     * @param ask the price to buy at
     */
    public record BidAsk(BigDecimal bid, BigDecimal ask) {
    }

    /** How long {@link #waitForResult} and {@link #resolveOutcome} wait unless told otherwise. The service itself works on a trade for up to 30 seconds. */
    public static final Duration RESULT_TIMEOUT = Duration.ofSeconds(45);
    /** The largest {@code limit} of one history or bars call, and the one the helpers use. */
    public static final int MAX_LIMIT = 1000;

    private static final Duration MAX_RANGE = Duration.ofDays(31);
    private static final Duration ONE_QUESTION = Duration.ofSeconds(10);
    private static final int REMEMBERED_LISTS = 32;

    /** How long "Command not found." must last before it is believed: the trade may still be on its way. Changed by tests only. */
    transient Duration noRecordWait = Duration.ofSeconds(3);
    /** How long a position of a finished order is looked for. Changed by tests only. */
    transient Duration positionWait = Duration.ofSeconds(5);

    private final transient CTraderAccount account;
    private final transient Map<Link, Symbols> symbols = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<Link, Symbols> eldest) {
            return size() > REMEMBERED_LISTS;
        }
    });

    public CTraderService(CTraderAccount account) {
        this.account = Objects.requireNonNull(account, "account");
    }

    /** The low-level account. */
    public CTraderAccount getAccount() {
        return account;
    }

    // ---------------------------------------------------------------- reads

    /** Account balance, or null when not available. */
    public BigDecimal balance() {
        return dec(account.accountSummary().getBalance());
    }

    /** Account equity, or null when not available. */
    public BigDecimal equity() {
        return dec(account.accountSummary().getEquity());
    }

    /**
     * Finds an instrument: by name exactly as written, else by name in any case, else by id. When several names differ only in case and none
     * is exactly the one asked for, it throws SYMBOL_AMBIGUOUS. The list is kept for one Connect and read again when nothing is found.
     */
    public Instrument symbol(String nameOrId) {
        return symbol(nameOrId, account.link());
    }

    Instrument symbol(String nameOrId, Link connectionId) {
        CTraderAccount.needId(nameOrId, "symbol");
        Symbols known = symbols.get(connectionId);
        Instrument found = known == null ? null : known.find(nameOrId);
        if (found == null) {
            found = readSymbols(connectionId).find(nameOrId);
        }
        return found != null ? found : notFound(nameOrId);
    }

    /** Finds an instrument by its id only. */
    public Instrument symbolById(String id) {
        CTraderAccount.needId(id, "symbol");
        Link connectionId = account.link();
        Symbols known = symbols.get(connectionId);
        Instrument found = known == null ? null : known.byId(id);
        if (found == null) {
            found = readSymbols(connectionId).byId(id);
        }
        return found != null ? found : notFound(id);
    }

    private Symbols readSymbols(Link connectionId) {
        List<Instrument> all = account.symbols(connectionId).getInstrumentsList();
        Symbols read = new Symbols(all);
        if (!all.isEmpty()) {
            symbols.put(connectionId, read);
        }
        return read;
    }

    private static Instrument notFound(String asked) {
        throw new ApiException("SYMBOL_NOT_FOUND", "SYMBOL_NOT_FOUND: " + asked, Status.Code.NOT_FOUND, null);
    }

    /** Bid and ask of a symbol. */
    public BidAsk quote(String symbol) {
        Link connectionId = account.link();
        Quote q = account.quote(symbol(symbol, connectionId).getId(), connectionId);
        return new BidAsk(dec(q.getBid()), dec(q.getAsk()));
    }

    /** All open positions. */
    public List<Position> positions() {
        return positions(null);
    }

    /** Open positions of one symbol (all when null). */
    public List<Position> positions(String symbol) {
        return positions(symbol, account.link());
    }

    List<Position> positions(String symbol, Link connectionId) {
        if (symbol == null) {
            return account.openedOrders(connectionId).getPositionsList();
        }
        String id = symbol(symbol, connectionId).getId();
        return account.openedOrders(connectionId).getPositionsList().stream().filter(p -> p.getSymbolId().equals(id)).toList();
    }

    /**
     * Deals between two times (unix milliseconds), at most 31 days and 1000 deals. Check {@code getHasMore()}.
     */
    public HistoryReply history(long fromMs, long toMs) {
        needRange(fromMs, toMs);
        return account.history(HistoryRequest.newBuilder().setFromMs(fromMs).setToMs(toMs).setLimit(MAX_LIMIT).build());
    }

    /** Price bars between two times (unix milliseconds), at most 31 days and 1000 bars. Check {@code getHasMore()}. */
    public BarsReply bars(String symbol, String period, long fromMs, long toMs) {
        needRange(fromMs, toMs);
        Link connectionId = account.link();
        return account.bars(BarsRequest.newBuilder().setSymbolId(symbol(symbol, connectionId).getId()).setPeriod(period).setFromMs(fromMs).setToMs(toMs)
                .setLimit(MAX_LIMIT).build(), connectionId);
    }

    private static void needRange(long fromMs, long toMs) {
        if (fromMs <= 0 || toMs <= fromMs || toMs - fromMs > MAX_RANGE.toMillis()) {
            throw new IllegalArgumentException("The time range must be positive and at most 31 days.");
        }
    }

    // ---------------------------------------------------------------- trading

    /** Places a market order. {@code quantity} is in UNITS. Sent exactly once. */
    public Command order(String symbol, String side, BigDecimal quantity) {
        return order(symbol, side, "market", quantity, null, null, null, null);
    }

    /**
     * Places an order. Sent exactly once. The answer may be SUBMITTED, which means "sent, result not known yet": use {@link #waitForResult}.
     *
     * @param side            buy or sell
     * @param type            market, limit or stop
     * @param quantity        in UNITS, not lots
     * @param price           needed for limit and stop orders, null for a market order
     * @param stopLoss        absolute price or null
     * @param takeProfit      absolute price or null
     * @param clientRequestId 8-100 of [A-Za-z0-9_-]; null generates one
     */
    public Command order(String symbol, String side, String type, BigDecimal quantity, BigDecimal price, BigDecimal stopLoss, BigDecimal takeProfit, String clientRequestId) {
        Link connectionId = account.link();
        return account.orderSend(prepare(connectionId, symbol, side, type, quantity, price, stopLoss, takeProfit, clientRequestId), connectionId);
    }

    private PlaceOrderRequest prepare(Link connectionId, String symbol, String side, String type, BigDecimal quantity, BigDecimal price, BigDecimal stopLoss,
                                      BigDecimal takeProfit, String clientRequestId) {
        if (!"buy".equals(side) && !"sell".equals(side)) {
            throw new IllegalArgumentException("side must be buy or sell");
        }
        if (!"market".equals(type) && !"limit".equals(type) && !"stop".equals(type)) {
            throw new IllegalArgumentException("type must be market, limit or stop");
        }
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("quantity must be above zero");
        }
        if ("market".equals(type) && price != null) {
            throw new IllegalArgumentException("a market order has no price");
        }
        needPositive(price, "price");
        needPositive(stopLoss, "stopLoss");
        needPositive(takeProfit, "takeProfit");
        if (!"market".equals(type) && price == null) {
            throw new IllegalArgumentException("price is required for limit and stop orders");
        }
        PlaceOrderRequest.Builder request = PlaceOrderRequest.newBuilder().setClientRequestId(clientRequestId == null ? "" : clientRequestId)
                .setSymbolId(symbol(symbol, connectionId).getId()).setSide(side).setType(type).setQuantity(dec(quantity));
        if (price != null) {
            request.setPrice(dec(price));
        }
        if (stopLoss != null) {
            request.setStopLoss(dec(stopLoss));
        }
        if (takeProfit != null) {
            request.setTakeProfit(dec(takeProfit));
        }
        return request.build();
    }

    /** Refuses a given value that is zero or negative. Null means not given. */
    static void needPositive(BigDecimal value, String what) {
        if (value != null && value.signum() <= 0) {
            throw new IllegalArgumentException(what + " must be above zero");
        }
    }

    /** {@link #marketAndWait(String, String, BigDecimal, Duration)} with 45 seconds. */
    public MarketResult marketAndWait(String symbol, String side, BigDecimal quantity) {
        return marketAndWait(symbol, side, quantity, RESULT_TIMEOUT);
    }

    /**
     * Places a market order, waits for its result and looks for the position. The order is sent exactly once. When its answer is lost, this asks
     * what became of it; it throws {@link TradeOutcomeUnknownException} only when that cannot be found out, or when you stop it (interrupt the
     * thread, close the account) after the order was sent.
     *
     * <p>Look at the position, not only at the state: COMPLETED means "processing finished", and an order can be filled in part or not at all.
     * Only a position the broker names for this order is returned; everything else that changed is in {@link MarketResult#candidates()}.
     */
    public MarketResult marketAndWait(String symbol, String side, BigDecimal quantity, Duration timeout) {
        CTraderAccount.checkWait(timeout);
        Link connectionId = account.link();
        PlaceOrderRequest request = prepare(connectionId, symbol, side, "market", quantity, null, null, null, newRequestId());
        List<Position> before = account.openedOrders(connectionId).getPositionsList();
        long until = System.nanoTime() + timeout.toNanos();
        Command command = null;
        try {
            try {
                command = account.orderSend(request, connectionId);
            } catch (TradeOutcomeUnknownException lost) {
                command = resolveOutcome(lost, left(until));
                if (command == null) {
                    throw lost;
                }
            }
            command = waitForResult(command, connectionId.id(), left(until));
            if (command.getState() == CommandState.REJECTED || command.getState() == CommandState.EXPIRED_BEFORE_DISPATCH) {
                return new MarketResult(command, null, null, false, List.of(), false, true); // refused: never a position, whatever else is open
            }
            return findPosition(command, request, before, connectionId);
        } catch (TradeOutcomeUnknownException e) {
            throw e;
        } catch (ApiException e) {
            if (command == null) {
                throw e; // refused, or never sent
            }
            throw unknown(command, connectionId.id(), e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new TradeOutcomeUnknownException("OrderSend", request.getClientRequestId(), connectionId.id(), "an error inside the SDK", e, command);
        }
    }

    private static Duration left(long until) {
        return Duration.ofNanos(Math.max(0, until - System.nanoTime()));
    }

    private static TradeOutcomeUnknownException unknown(Command command, String connectionId, String why, Throwable cause) {
        return new TradeOutcomeUnknownException(command.getOperation(), command.getClientRequestId(), connectionId, why, cause, command);
    }

    private MarketResult findPosition(Command command, PlaceOrderRequest request, List<Position> before, Link connectionId) {
        // Only the broker's word makes a position "this order's". The same symbol, side and size proves nothing.
        String named = !command.getPositionId().isEmpty() ? command.getPositionId() : command.getConfirmedPosition().getId();
        long until = System.nanoTime() + positionWait.toNanos();
        boolean read = false;
        boolean olderChanged = false;
        while (true) {
            try {
                List<Position> now = account.askOrders(connectionId, atLeastASecond(until)).getPositionsList();
                read = true;
                olderChanged = before.stream().anyMatch(old -> old.getSymbolId().equals(request.getSymbolId()) && isGoneOrSmaller(old, now));
                if (!named.isEmpty()) {
                    for (Position p : now) {
                        if (p.getId().equals(named)) {
                            return new MarketResult(command, p, opened(p, request, before), same(p, before) != null, List.of(p), olderChanged, true);
                        }
                    }
                } else {
                    List<Position> candidates = now.stream().filter(p -> p.getSymbolId().equals(request.getSymbolId()) && isNewOrChanged(p, before)).toList();
                    if (!candidates.isEmpty()) {
                        return new MarketResult(command, null, null, false, candidates, olderChanged, true);
                    }
                }
            } catch (ApiException e) {
                read = false;
                if (Thread.currentThread().isInterrupted() || account.isClosed()) {
                    throw unknown(command, connectionId.id(), "the search for its position was stopped", e);
                }
                if (!keepAsking(e)) {
                    return new MarketResult(command, null, null, false, List.of(), false, false);
                }
            }
            if (System.nanoTime() - until >= 0) {
                return new MarketResult(command, null, null, false, List.of(), olderChanged, read);
            }
            try {
                CTraderAccount.pause(200);
            } catch (ApiException interrupted) {
                throw unknown(command, connectionId.id(), "the search for its position was interrupted", interrupted);
            }
        }
    }

    private static boolean isGoneOrSmaller(Position old, List<Position> now) {
        Position p = same(old, now);
        if (p == null || !p.getSide().equals(old.getSide())) {
            return true;
        }
        BigDecimal size = dec(p.getQuantity()), oldSize = dec(old.getQuantity());
        return size != null && oldSize != null && size.compareTo(oldSize) < 0;
    }

    private static boolean isNewOrChanged(Position p, List<Position> before) {
        Position old = same(p, before);
        if (old == null || !p.getSide().equals(old.getSide())) {
            return true;
        }
        BigDecimal size = dec(p.getQuantity()), oldSize = dec(old.getQuantity());
        return size == null ? oldSize != null : oldSize == null || size.compareTo(oldSize) != 0;
    }

    private static Duration atLeastASecond(long until) {
        return Duration.ofNanos(Math.max(Duration.ofSeconds(1).toNanos(), until - System.nanoTime()));
    }

    /** The position with this id before the order, or null. */
    private static Position same(Position p, List<Position> before) {
        return before.stream().filter(old -> old.getId().equals(p.getId())).findFirst().orElse(null);
    }

    /**
     * The units this order opened. Null means "cannot tell": the size is missing, the order went against an older position, or there is more than
     * was ordered, so another trade is in it.
     */
    private static BigDecimal opened(Position p, PlaceOrderRequest request, List<Position> before) {
        BigDecimal size = dec(p.getQuantity());
        Position old = same(p, before);
        if (size == null || !p.getSide().equals(request.getSide())) {
            return null;
        }
        BigDecimal units = size;
        if (old != null) {
            BigDecimal oldSize = dec(old.getQuantity());
            if (oldSize == null || !old.getSide().equals(p.getSide()) || size.compareTo(oldSize) <= 0) {
                return null;
            }
            units = size.subtract(oldSize);
        }
        return units.compareTo(dec(request.getQuantity())) > 0 ? null : units;
    }

    // ---------------------------------------------------------------- what became of a trade

    /** True when the state will not change any more: COMPLETED, REJECTED or EXPIRED_BEFORE_DISPATCH. */
    public static boolean isFinal(Command command) {
        return command.getState() == CommandState.COMPLETED || command.getState() == CommandState.REJECTED || command.getState() == CommandState.EXPIRED_BEFORE_DISPATCH;
    }

    /** {@link #waitForResult(Command, Duration)} with 45 seconds. */
    public Command waitForResult(Command command) {
        return waitForResult(command, RESULT_TIMEOUT);
    }

    /**
     * Waits for the final state of a trade, on the connection it was sent on, also through short outages. It only reads; it never sends a trade.
     * When you stop the wait (interrupt the thread, close the account) it throws {@link TradeOutcomeUnknownException} with the last state.
     * When the time is over it returns the last state, which may be ACCEPTED, DISPATCHING, SUBMITTED or EXECUTION_UNKNOWN: that is not a success.
     * An order that rests until its price is reached stays SUBMITTED, so it is returned as soon as its order id is known.
     * On cTrader only OrderSend can be settled later. For the other four an EXECUTION_UNKNOWN stays that: read the positions and orders.
     */
    public Command waitForResult(Command command, Duration timeout) {
        CTraderAccount.checkWait(timeout);
        if (isFinal(command)) {
            return command;
        }
        return waitForResult(command, account.connectionOf(command.getOperation(), command.getClientRequestId(), command), timeout);
    }

    /** The same for a command of a given connection: needed when a request id was used on several connections (AMBIGUOUS_REQUEST_ID). */
    public Command waitForResult(Command command, String connectionId, Duration timeout) {
        CTraderAccount.checkWait(timeout);
        if (isFinal(command)) {
            return command;
        }
        Asked asked = ask(command.getOperation(), command.getClientRequestId(), connectionId, timeout);
        Command last = asked.last == null ? command : asked.last;
        if (asked.stopped) {
            throw unknown(last, connectionId, "the wait for its result was stopped", asked.error);
        }
        if (asked.last == null && asked.error != null && !keepAsking(asked.error)) {
            // The question was refused, not the trade.
            throw unknown(last, connectionId, "asking about it was refused (" + asked.error.getCode() + ")", asked.error);
        }
        return last;
    }

    /**
     * The same for an operation (for example OrderSend) and its request id. Throws {@link TradeOutcomeUnknownException} when the service gave no
     * state at all in that time, and NOT_FOUND when it has no record, which does not prove that nothing happened.
     */
    public Command waitForResult(String operation, String clientRequestId, Duration timeout) {
        return waitForResult(operation, clientRequestId, account.connectionOf(operation, clientRequestId, null), timeout);
    }

    /** The same on a given connection. */
    public Command waitForResult(String operation, String clientRequestId, String connectionId, Duration timeout) {
        Asked asked = ask(operation, clientRequestId, connectionId, CTraderAccount.checkWait(timeout));
        if (asked.stopped) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, "the wait for its result was stopped", asked.error, asked.last);
        }
        if (asked.noRecord) {
            throw about(asked.error, clientRequestId, connectionId);
        }
        if (asked.last == null) {
            throw new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, "asking about it got no answer (" + asked.error.getCode() + ")", asked.error, null);
        }
        return asked.last;
    }

    /** {@link #resolveOutcome(TradeOutcomeUnknownException, Duration)} with 45 seconds. */
    public Command resolveOutcome(TradeOutcomeUnknownException lost) {
        return resolveOutcome(lost, RESULT_TIMEOUT);
    }

    /**
     * Asks what became of a trade whose answer was lost, on the connection it was sent on, like {@link #waitForResult}. It only reads; it never
     * sends the trade again.
     *
     * <p>Returns null when the service has no record of the trade. That alone does not prove that nothing happened: <b>check your positions</b>.
     * When it cannot find out, or when you stop it, it throws the exception it was given again, so that the request id is not lost.
     */
    public Command resolveOutcome(TradeOutcomeUnknownException lost, Duration timeout) {
        Asked asked = ask(lost.getOperation(), lost.getClientRequestId(), lost.getConnectionId(), CTraderAccount.checkWait(timeout));
        if (!asked.stopped && (asked.last != null || asked.noRecord)) {
            return asked.last;
        }
        if (asked.error != null) {
            lost.addSuppressed(asked.error);
        }
        throw lost;
    }

    /** {@link #waitForResult(Command)}: for a command that came back as EXECUTION_UNKNOWN. */
    public Command resolveOutcome(Command command) {
        return waitForResult(command);
    }

    /** {@link #waitForResult(Command, Duration)}: for a command that came back as EXECUTION_UNKNOWN. */
    public Command resolveOutcome(Command command, Duration timeout) {
        return waitForResult(command, timeout);
    }

    /** What the asking brought: the last state, or that there is no record, or why nothing is known. */
    private record Asked(Command last, boolean noRecord, ApiException error, boolean stopped) {
    }

    private Asked ask(String operation, String clientRequestId, String anyId, Duration timeout) {
        String connectionId = anyId.isEmpty() ? anyId : CTraderAccount.needConnectionId(anyId);
        long until = System.nanoTime() + timeout.toNanos();
        boolean first = true;
        long pause = 200;
        long missingSince = 0;
        boolean missing = false;
        Command last = null;
        ApiException error = null;
        while (true) {
            long left = until - System.nanoTime();
            try {
                last = account.askCommand(operation, clientRequestId, connectionId, Duration.ofNanos(Math.max(Duration.ofMillis(first ? 1000 : 50).toNanos(), Math.min(left, ONE_QUESTION.toNanos()))));
                first = false;
                error = null;
                missing = false;
                if (isFinal(last) || isResting(operation, clientRequestId, connectionId, last)) {
                    return new Asked(last, false, null, false);
                }
            } catch (ApiException e) {
                error = e;
                first = false;
                if (Thread.currentThread().isInterrupted() || account.isClosed()) {
                    return new Asked(last, false, e, true);
                }
                if (last == null && e.getStatusCode() == Status.Code.NOT_FOUND && "Command not found.".equals(e.getMessage())) {
                    if (!missing) {
                        missing = true;
                        missingSince = System.nanoTime();
                    }
                    if (System.nanoTime() - missingSince >= noRecordWait.toNanos() || left <= 0) {
                        return new Asked(null, true, e, false);
                    }
                } else if (!keepAsking(e)) {
                    return new Asked(last, false, e, false);
                }
            }
            left = until - System.nanoTime();
            if (account.isClosed() || Thread.currentThread().isInterrupted()) {
                return new Asked(last, false, error, true);
            }
            if (left <= 0) {
                return new Asked(last, false, error, false);
            }
            try {
                CTraderAccount.pause(Math.max(1, Math.min(pause, left / 1_000_000)));
            } catch (ApiException interrupted) {
                return new Asked(last, false, interrupted, true);
            }
            pause = Math.min(pause * 2, 1000);
        }
    }

    /** Asking again makes sense after these. */
    private static boolean keepAsking(ApiException e) {
        if (Thread.currentThread().isInterrupted()) {
            return false;
        }
        switch (e.getStatusCode()) {
            case UNAVAILABLE:
            case DEADLINE_EXCEEDED:
                return true;
            case INTERNAL:
            case UNKNOWN:
            case CANCELLED:
                return !e.hasReason(); // from the network, not from the service
            default:
                return e.getCode().equals("RATE_LIMITED") || e.getCode().equals("AUTHORITY_BUSY");
        }
    }

    /** A limit or stop order that the broker has: it stays SUBMITTED until its price is reached. */
    private boolean isResting(String operation, String clientRequestId, String connectionId, Command command) {
        if (command.getState() != CommandState.SUBMITTED || !operation.equals("OrderSend") || command.getOrderId().isEmpty()) {
            return false;
        }
        Boolean resting = account.isResting(operation, clientRequestId, connectionId);
        if (resting != null) {
            return resting;
        }
        // Sent by another run of the program: look at the order itself.
        try {
            for (Order o : account.askOrders(Link.unchecked(connectionId), Duration.ofSeconds(2)).getOrdersList()) {
                if (o.getId().equals(command.getOrderId())) {
                    return !o.getType().equals("market");
                }
            }
        } catch (ApiException e) {
            return false;
        }
        return false;
    }

    private static ApiException about(ApiException e, String clientRequestId, String connectionId) {
        return new ApiException(e.getCode(), e.getMessage(), e.getStatusCode(), e, clientRequestId, connectionId);
    }

    /** Without the key and the connection. Jackson writes the same. */
    @JsonValue
    @Override
    public String toString() {
        return "CTraderService[" + account + "]";
    }

    static String newRequestId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
