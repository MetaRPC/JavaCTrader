package pro.mrpc.ctrader;

import io.grpc.Status;
import pro.mrpc.ctrader.api.ClosePositionRequest;
import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.ModifyPositionRequest;
import pro.mrpc.ctrader.api.Position;
import pro.mrpc.ctrader.api.ProtectionChange;
import pro.mrpc.ctrader.exceptions.ApiException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static pro.mrpc.ctrader.CTraderAccount.dec;

/** Top layer: one-line trading helpers. Quantities are UNITS, not lots. Every trading call is sent exactly once. */
public final class CTraderSugar {

    private final CTraderService service;

    public CTraderSugar(CTraderService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    public CTraderSugar(CTraderAccount account) {
        this(new CTraderService(account));
    }

    /** The service below. */
    public CTraderService getService() {
        return service;
    }

    /** Buys at market. */
    public Command buyMarket(String symbol, BigDecimal units) {
        return service.order(symbol, "buy", units);
    }

    /** Sells at market. */
    public Command sellMarket(String symbol, BigDecimal units) {
        return service.order(symbol, "sell", units);
    }

    /** Buys at market, waits for the result and looks for the position: {@link CTraderService#marketAndWait}. */
    public MarketResult buyMarketAndWait(String symbol, BigDecimal units) {
        return service.marketAndWait(symbol, "buy", units);
    }

    /** Sells at market, waits for the result and looks for the position: {@link CTraderService#marketAndWait}. */
    public MarketResult sellMarketAndWait(String symbol, BigDecimal units) {
        return service.marketAndWait(symbol, "sell", units);
    }

    /** Places a buy limit. */
    public Command buyLimit(String symbol, BigDecimal units, BigDecimal price) {
        return buyLimit(symbol, units, price, null, null);
    }

    /** Places a buy limit with a stop loss and/or take profit (null: none). */
    public Command buyLimit(String symbol, BigDecimal units, BigDecimal price, BigDecimal stopLoss, BigDecimal takeProfit) {
        return service.order(symbol, "buy", "limit", units, price, stopLoss, takeProfit, null);
    }

    /** Places a sell limit. */
    public Command sellLimit(String symbol, BigDecimal units, BigDecimal price) {
        return sellLimit(symbol, units, price, null, null);
    }

    /** Places a sell limit with a stop loss and/or take profit (null: none). */
    public Command sellLimit(String symbol, BigDecimal units, BigDecimal price, BigDecimal stopLoss, BigDecimal takeProfit) {
        return service.order(symbol, "sell", "limit", units, price, stopLoss, takeProfit, null);
    }

    /** Places a buy stop. */
    public Command buyStop(String symbol, BigDecimal units, BigDecimal price) {
        return buyStop(symbol, units, price, null, null);
    }

    /** Places a buy stop with a stop loss and/or take profit (null: none). */
    public Command buyStop(String symbol, BigDecimal units, BigDecimal price, BigDecimal stopLoss, BigDecimal takeProfit) {
        return service.order(symbol, "buy", "stop", units, price, stopLoss, takeProfit, null);
    }

    /** Places a sell stop. */
    public Command sellStop(String symbol, BigDecimal units, BigDecimal price) {
        return sellStop(symbol, units, price, null, null);
    }

    /** Places a sell stop with a stop loss and/or take profit (null: none). */
    public Command sellStop(String symbol, BigDecimal units, BigDecimal price, BigDecimal stopLoss, BigDecimal takeProfit) {
        return service.order(symbol, "sell", "stop", units, price, stopLoss, takeProfit, null);
    }

    /** Sets the stop loss and/or take profit of a position. A value left null is not changed; at least one is needed. */
    public Command protect(String positionId, BigDecimal stopLoss, BigDecimal takeProfit) {
        CTraderAccount.needId(positionId, "position");
        if (stopLoss == null && takeProfit == null) {
            throw new IllegalArgumentException("give a stop loss or a take profit");
        }
        CTraderService.needPositive(stopLoss, "stopLoss");
        CTraderService.needPositive(takeProfit, "takeProfit");
        ModifyPositionRequest.Builder request = ModifyPositionRequest.newBuilder().setPositionId(positionId);
        if (stopLoss != null) {
            request.setStopLoss(ProtectionChange.newBuilder().setValue(dec(stopLoss)));
        }
        if (takeProfit != null) {
            request.setTakeProfit(ProtectionChange.newBuilder().setValue(dec(takeProfit)));
        }
        return service.getAccount().positionModify(request.build());
    }

    /** Removes the stop loss and the take profit of a position. */
    public Command clearProtection(String positionId) {
        return clearProtection(positionId, true, true);
    }

    /** Removes the stop loss and/or the take profit of a position. */
    public Command clearProtection(String positionId, boolean stopLoss, boolean takeProfit) {
        CTraderAccount.needId(positionId, "position");
        if (!stopLoss && !takeProfit) {
            throw new IllegalArgumentException("nothing to clear");
        }
        ModifyPositionRequest.Builder request = ModifyPositionRequest.newBuilder().setPositionId(positionId);
        if (stopLoss) {
            request.setStopLoss(ProtectionChange.newBuilder().setClear(true));
        }
        if (takeProfit) {
            request.setTakeProfit(ProtectionChange.newBuilder().setClear(true));
        }
        return service.getAccount().positionModify(request.build());
    }

    /** Closes a whole position: reads the open positions and sends this one's own quantity. Throws POSITION_NOT_FOUND when it is not open. */
    public Command close(String positionId) {
        CTraderAccount.needId(positionId, "position");
        String connectionId = service.getAccount().getId();
        for (Position p : service.positions(null, connectionId)) {
            if (p.getId().equals(positionId)) {
                return closeWhole(p, "", connectionId);
            }
        }
        throw new ApiException("POSITION_NOT_FOUND", "POSITION_NOT_FOUND: " + positionId, Status.Code.NOT_FOUND, null);
    }

    /** Closes a part of a position (all of it when {@code units} is null). */
    public Command close(String positionId, BigDecimal units) {
        if (units == null) {
            return close(positionId);
        }
        CTraderAccount.needId(positionId, "position");
        CTraderService.needPositive(units, "units");
        return service.getAccount().positionClose(ClosePositionRequest.newBuilder().setPositionId(positionId).setQuantity(dec(units)).build());
    }

    private Command closeWhole(Position p, String requestId, String connectionId) {
        needQuantity(p);
        return service.getAccount().positionClose(ClosePositionRequest.newBuilder().setClientRequestId(requestId).setPositionId(p.getId())
                .setQuantity(p.getQuantity()).build(), connectionId);
    }

    private static void needQuantity(Position p) {
        if (p.getQuantity().getValue().isEmpty()) {
            throw new ApiException("QUANTITY_NOT_AVAILABLE", "QUANTITY_NOT_AVAILABLE: the broker did not give the size of position " + p.getId(), Status.Code.FAILED_PRECONDITION, null);
        }
    }

    /** {@link #closeAll(String)} for every symbol. */
    public List<CloseResult> closeAll() {
        return closeAll(null);
    }

    /**
     * Closes every open position (of one symbol when given), one after another, and returns one result per position. It throws only when the
     * positions cannot be read, before anything is sent. It goes on after a refusal and stops after an unknown outcome; the positions after
     * that are in the list with {@code attempted} false. Check every result: a refused close is a command with state REJECTED, and SUBMITTED
     * means "sent, result not known yet" ({@link CTraderService#waitForResult}).
     */
    public List<CloseResult> closeAll(String symbol) {
        String connectionId = service.getAccount().getId();
        List<CloseResult> results = new ArrayList<>();
        boolean stopped = false;
        for (Position p : service.positions(symbol, connectionId)) {
            CloseResult result = stopped ? new CloseResult(p.getId(), null, null, null, false) : closeOne(p, connectionId);
            results.add(result);
            stopped |= result.isUnknown() || Thread.currentThread().isInterrupted();
        }
        return results;
    }

    private CloseResult closeOne(Position p, String connectionId) {
        try {
            needQuantity(p);
        } catch (ApiException e) {
            return new CloseResult(p.getId(), null, null, e, false);
        }
        String requestId = CTraderService.newRequestId();
        try {
            return new CloseResult(p.getId(), requestId, closeWhole(p, requestId, connectionId), null, true);
        } catch (ApiException e) {
            return new CloseResult(p.getId(), requestId, null, e, true);
        }
    }
}
