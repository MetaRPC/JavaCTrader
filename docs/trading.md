# Trading safely

## The safe way, step by step

```java
import pro.mrpc.ctrader.*;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.*;
import java.math.BigDecimal;
import java.time.Duration;

CTraderSugar sugar = new CTraderSugar(account);
CTraderService service = sugar.getService();

// 1. Do not start when the symbol already has a position: on an account that merges positions you would change it.
if (!service.positions("EURUSD").isEmpty()) {
    return;
}

// 2. Send once, wait for the result, find the position. Units, not lots.
MarketResult bought = sugar.buyMarketAndWait("EURUSD", new BigDecimal("1000"));
if (!bought.hasPosition()) {
    // The broker named no position for this order. Positions that only look right are in candidates(): never close one of them,
    // it can belong to another program.
    System.out.println("WARNING: a position may be open. State " + bought.command().getState() + ", changed: " + bought.candidates()
            + (bought.olderChanged() ? ", an older position is gone or smaller" : ""));
    return;
}
System.out.println("opened " + bought.opened() + " units");      // can be less than you asked for; null = cannot tell
if (!bought.isNew()) {
    System.out.println("WARNING: it was there before. Close only opened() units and leave its stop loss alone.");
    return;
}

// 3. Protect it. null = leave unchanged.
service.waitForResult(sugar.protect(bought.position().getId(), new BigDecimal("1.08000"), null));

// 4. Close what this order bought, and check that it is gone.
service.waitForResult(sugar.close(bought.position().getId(), bought.opened()));
boolean stillOpen = service.positions("EURUSD").stream().anyMatch(p -> p.getId().equals(bought.position().getId()));
```

From step 2 until the position is gone, every error must tell you that a position may be open. The trading example (`examples/sugar/TradingExample.java`) shows how, also for Ctrl+C.

cTrader does not accept a stop loss or take profit on a market order. That is why step 3 is a step of its own.

## States of a command

| State | Meaning | What to do |
| :-- | :-- | :-- |
| `ACCEPTED` | the service has it, the broker does not yet | `waitForResult` |
| `DISPATCHING` | on its way to the broker | `waitForResult` |
| `SUBMITTED` | the broker has it, the result is not known yet. A limit or stop order stays here until its price is reached | `waitForResult` |
| `COMPLETED` | processing finished. **Not** "fully filled": the order can be filled in part, or be cancelled by the broker | look at the position |
| `REJECTED` | refused, see `getErrorCode()` such as `NOT_ENOUGH_MONEY` | nothing happened |
| `EXPIRED_BEFORE_DISPATCH` | never sent to the broker | nothing happened |
| `EXECUTION_UNKNOWN` | **not known.** Neither success nor failure | `resolveOutcome`, then check your positions |

Only `COMPLETED`, `REJECTED` and `EXPIRED_BEFORE_DISPATCH` are final. A refused trade is a normal answer, not an exception: always check the state.

`waitForResult` waits up to 45 seconds, also through short outages, and returns the last state. It only asks. It never sends a trade.

On cTrader only `OrderSend` can be settled later. A close, cancel or change that is `EXECUTION_UNKNOWN` stays that for ever. Read the positions and orders instead.

## Accounts that merge positions (netting)

There an order does not open a position of its own. It makes an older one bigger, smaller, or turns it round. `buyMarketAndWait` reports this:

| | Meaning |
| :-- | :-- |
| `isNew()` | the position holds only the units of this order |
| `existedBefore()` | it holds older units too |
| `opened()` | units this order added. `null` = cannot tell: the order went against the older position, or more is there than you ordered |
| `olderChanged()` | an older position of the symbol is gone or smaller. It is not known whether this order did that |
| `candidates()` | without a position named by the broker: what is new or changed. One of them may be yours, or none |
| `nothingChanged()` | nothing of all this: no position, no candidate, no older position that changed |

`close(positionId)` closes all of it, the older units too. Use `close(positionId, opened)`. When `opened()` is `null`, stop and check the account: `close(positionId, null)` is refused.

## Stopping

Interrupt the thread, or close the account:

- **Nothing new is sent** on an interrupted thread: a trading call throws `ApiException` `CANCELLED`. On a closed account it throws `CLIENT_CLOSED`.
- **A trade on its way, and a wait for its result** (`waitForResult`, `resolveOutcome`, `buyMarketAndWait`) throw `TradeOutcomeUnknownException` with the request id and `getLastCommand()`.
- **`closeAll`** throws too. `getResults()` holds what it had done. It is a `TradeOutcomeUnknownException` when a close that was sent has no final answer yet, with the request id of the first such close. Otherwise it is `CANCELLED`, or `CLIENT_CLOSED` when you closed the account.
- The thread stays interrupted, so a loop "trade, wait, trade" ends. `disconnect` and `disconnectAll` still work.

## A trading call is sent exactly once

`orderSend`, `orderCancel`, `orderModify`, `positionClose` and `positionModify` are never sent again by the SDK. The retries built into gRPC are switched off too, and redirects are not followed. Sending an order twice could open two positions.

When the answer is lost, when it is empty, when the network made up an error, or when you interrupt the thread or close the account while the trade is on its way, you get `TradeOutcomeUnknownException`. The trade may or may not have happened. Ask:

```java
try {
    sugar.buyMarket("EURUSD", units);
} catch (TradeOutcomeUnknownException lost) {
    Command found = service.resolveOutcome(lost);   // only asks
    if (found == null) {
        // The service has no record. That does not prove that nothing happened: check your positions.
    }
}
```

`resolveOutcome` asks on the connection the trade was sent on, also when you connected again meanwhile. If it cannot reach the service, or the service refuses the question, it throws the same exception again (a refused question is not a refused order), so you keep `getOperation()`, `getClientRequestId()` and `getConnectionId()`.

## Close

```java
sugar.close(positionId);                           // all of it: reads the position and sends its own quantity
sugar.close(positionId, new BigDecimal("400"));    // a part
sugar.clearProtection(positionId);                 // removes stop loss and take profit
sugar.clearProtection(positionId, true, false);    // removes only the stop loss

for (CloseResult r : sugar.closeAll()) {
    System.out.println(r.positionId() + " " + r.clientRequestId() + " " + (r.attempted() ? r.command() != null ? r.command().getState() : r.error() : "not attempted"));
}
```

`close` throws `POSITION_NOT_FOUND` when the position is not open, and sends nothing. `closeAll` gives one result per position. It goes on after a refusal and stops after an unknown outcome; the rest is then marked as not attempted.

## Symbols

Symbol ids differ between accounts. The SDK keeps the symbol list for one connect of one connection, so a name always means the symbol of that account. A name is looked up as written first, then in any case. When two names differ only in case and you wrote neither, you get `SYMBOL_AMBIGUOUS` and nothing is sent.

## Two accounts on one object

Every operation uses the connection that was current when it started, for all its steps. Connecting another account meanwhile does not move it.

## Wrong input never leaves your computer

The SDK throws `IllegalArgumentException`, for example for a quantity of zero, a limit order without a price, a market order with a price, or a bad request id.

## Your own request id

Every trade has a `client_request_id` (8-100 of `A-Z a-z 0-9 _ -`). The SDK makes one when you give none. If you give your own, store it and the connection id before you send, so that you can ask about the trade after a crash:

```java
service.order("EURUSD", "buy", "limit", units, price, stopLoss, takeProfit, "my-request-1");
account.getCommand("OrderSend", "my-request-1", connectionId);
```

The same request id protects you from a double trade only on the same connection id. If you use one id on several connections, name the connection when you ask: `waitForResult(command, connectionId, timeout)`. Otherwise you can get `AMBIGUOUS_REQUEST_ID`, never the answer of another account.
