package examples.sugar;

import examples.SignIn;
import examples.Stop;
import pro.mrpc.ctrader.MarketResult;
import pro.mrpc.ctrader.CTraderAccount;
import pro.mrpc.ctrader.CTraderService;
import pro.mrpc.ctrader.CTraderSugar;
import pro.mrpc.ctrader.api.Command;
import pro.mrpc.ctrader.api.CommandState;
import pro.mrpc.ctrader.api.Instrument;
import pro.mrpc.ctrader.api.Position;
import pro.mrpc.ctrader.exceptions.ApiException;
import pro.mrpc.ctrader.exceptions.TradeOutcomeUnknownException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * On a DEMO account: opens the smallest market position, waits for the result, finds it, protects it and closes it. It does not start when the
 * symbol already has a position, and closes only what it bought. From the buy until the close is confirmed, every way out prints a warning.
 */
public final class TradingExample {

    private static final String SYMBOL = "EURUSD";

    private final CTraderSugar sugar;
    private final CTraderService service;
    private boolean maybeOpen;
    private String positionId;

    private TradingExample(CTraderAccount account) {
        sugar = new CTraderSugar(account);
        service = sugar.getService();
    }

    public static void run(String apiKey) {
        try (CTraderAccount account = SignIn.account(apiKey)) {
            Stop.guard(account, () -> {
                if (SignIn.connect(account)) {
                    new TradingExample(account).trade();
                }
            });
        }
    }

    private void trade() {
        Instrument symbol = service.symbol(SYMBOL);
        BigDecimal units = CTraderAccount.dec(symbol.getMinQuantity());
        if (units == null) {
            units = new BigDecimal("1000");
        }
        if (!service.positions(SYMBOL).isEmpty()) {
            System.out.println(SYMBOL + " already has a position. This example does not touch it and buys nothing.");
            return;
        }
        Stop.check();
        maybeOpen = true;
        try {
            buyProtectClose(symbol, units);
        } finally {
            if (maybeOpen) {
                Stop.warn((positionId == null ? "a position may be open" : "position " + positionId + " may still be open") + ". Check your account.");
            }
        }
    }

    private void buyProtectClose(Instrument symbol, BigDecimal units) {
        MarketResult bought = buy(units);
        if (bought == null) {
            return;
        }
        Position position = bought.position();
        positionId = position.getId();
        System.out.println("position " + positionId + ": " + bought.opened() + " of " + units + " units");
        if (!bought.isNew() || bought.opened() == null) {
            System.out.println("It was there before this order, so this example leaves it alone.");
            return;
        }
        try {
            protect(symbol, position);
        } catch (ApiException e) {
            System.out.println("not protected: " + e.getCode()); // close it all the same
        }
        close(bought.opened());
    }

    /** Null when there is no position to work with. */
    private MarketResult buy(BigDecimal units) {
        MarketResult bought;
        try {
            // Sent once. Waits until the broker is done, then looks for the position: COMPLETED alone does not mean "filled".
            bought = sugar.buyMarketAndWait(SYMBOL, units);
        } catch (TradeOutcomeUnknownException lost) {
            System.out.println("buy: " + lost.getMessage());
            Stop.finishTheJob();
            List<Position> now = service.positions(SYMBOL); // there was none before, so this is ours
            if (now.size() != 1) {
                return null;
            }
            positionId = now.get(0).getId();
            close(CTraderAccount.dec(now.get(0).getQuantity()));
            return null;
        } catch (ApiException e) {
            maybeOpen = false; // refused, or never sent
            throw e;
        }
        Command buy = bought.command();
        System.out.println("buy: " + buy.getState() + " " + buy.getErrorCode());
        if (buy.getState() == CommandState.REJECTED || buy.getState() == CommandState.EXPIRED_BEFORE_DISPATCH) {
            maybeOpen = false;
            System.out.println("The order was refused, nothing was opened.");
            return null;
        }
        if (!bought.hasPosition()) {
            System.out.println("no position was found, request id " + buy.getClientRequestId());
            return null;
        }
        return bought;
    }

    private void protect(Instrument symbol, Position position) {
        BigDecimal price = CTraderAccount.dec(position.getPrice());
        if (price == null) {
            price = service.quote(SYMBOL).bid();
        }
        if (price == null) {
            System.out.println("not protected: no price");
            return;
        }
        int digits = symbol.getDigits() > 0 ? symbol.getDigits() : 5;
        BigDecimal stopLoss = price.multiply(new BigDecimal("0.99")).setScale(digits, RoundingMode.HALF_UP);
        Command protect = service.waitForResult(sugar.protect(position.getId(), stopLoss, null));
        System.out.println("stop loss " + stopLoss + ": " + protect.getState() + " " + protect.getErrorCode());
    }

    /** Sends the close once, and never again when its outcome is unknown. Then looks whether the position is really gone. */
    private void close(BigDecimal units) {
        Stop.finishTheJob();
        Command close = null;
        try {
            close = units == null ? sugar.close(positionId) : sugar.close(positionId, units); // null only after a lost buy: then all of it is ours
            close = service.waitForResult(close);
        } catch (TradeOutcomeUnknownException lost) {
            Stop.finishTheJob();
            close = service.resolveOutcome(lost); // only asks
        } catch (ApiException e) {
            System.out.println("close refused: " + e.getCode());
        }
        if (close != null) {
            System.out.println("close: " + close.getState() + " " + close.getErrorCode());
        }
        Stop.finishTheJob();
        if (service.positions(SYMBOL).stream().noneMatch(p -> p.getId().equals(positionId))) {
            maybeOpen = false;
            System.out.println("closed");
        }
    }
}
