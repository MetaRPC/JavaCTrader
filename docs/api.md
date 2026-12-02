# API reference

The messages are in `pro.mrpc.ctrader.api`, generated from `proto/ctrader.proto`.

## CTraderAccount

| Method | What it does |
| :-- | :-- |
| `beginBrowserSignIn()` | starts a browser sign-in |
| `completeBrowserSignIn(signIn)` | waits for it (10 minutes), returns the accounts |
| `authenticateWithTokens(access)` | signs in with a Spotware access token |
| `authenticateWithTokens(access, refresh)` | the same, and **uses up the refresh token** |
| `authenticate(request)` | the raw sign-in call |
| `getAccounts()`, `getGrantId()` | result of the last sign-in |
| `connect(accountId)`, `connect(accountId, grantId)` | opens one account, **which costs money until `disconnect`** |
| `getId()`, `getConnectionIds()` | the newest connection, and all that are still open |
| `disconnect()`, `disconnect(connectionId)` | closes a connection, positions stay open |
| `disconnectAll()` | closes all of them, returns the ids that may still be open |
| `connectByToken()` | checks the connection, opens no new one |
| `reconnect()`, `reconnect(force)` | repairs the broker link |
| `isTrial()` | true without an API key |
| `getCapabilities()` | what the service supports, needs no connection |
| `accountSummary()` | balance, equity, margin, profit |
| `openedOrders()` | open positions and pending orders |
| `history(request)` | deals, at most 31 days, `limit` 1 to 1000 |
| `balanceOperations(request)` | deposits, withdrawals and other balance changes, at most 31 days |
| `journal()` | recent events of the connection |
| `symbols()`, `symbolInfo(symbolId)` | instruments |
| `quote(symbolId)` | bid and ask |
| `requiredMargin(request)` | margin an order would need |
| `bars(request)` | price bars: M1 M5 M15 M30 H1 H4 D1 W1 MN1, at most 31 days, `limit` 1 to 1000 |
| `orderSend`, `orderCancel`, `orderModify` | orders, sent exactly once |
| `positionClose`, `positionModify` | positions, sent exactly once |
| `getCommand(operation, clientRequestId)` | stored state of a trade of the current connection |
| `getCommand(operation, clientRequestId, connectionId)` | the same for another connection |
| `onQuotes(symbolIds)`, `onTrade()`, `onAccount()` | streams |
| `setStreamReconnecting(listener)` | told when a stream subscribes again |
| `dec(...)` | `BigDecimal` to and from the wire format |

## CTraderService

| Method | What it does |
| :-- | :-- |
| `balance()`, `equity()` | `BigDecimal`, or `null` when not available |
| `symbol(nameOrId)`, `symbolById(id)` | one instrument of the current account |
| `quote(symbol)` | `BidAsk` |
| `positions()`, `positions(symbol)` | open positions |
| `history(fromMs, toMs)`, `bars(symbol, period, fromMs, toMs)` | with limit 1000. Check `getHasMore()` |
| `order(symbol, side, quantity)` | market order |
| `order(symbol, side, type, quantity, price, stopLoss, takeProfit, clientRequestId)` | any order |
| `marketAndWait(symbol, side, quantity)` | market order, its result and its position (`MarketResult`) |
| `waitForResult(command)`, `waitForResult(operation, clientRequestId, timeout)` | waits for the final state, only asks |
| `waitForResult(command, connectionId, timeout)` | the same when one request id was used on several connections |
| `resolveOutcome(lost)`, `resolveOutcome(command)` | asks what became of an unknown trade |

## CTraderSugar

| Method | What it does |
| :-- | :-- |
| `buyMarketAndWait`, `sellMarketAndWait` | market order, its result and its position |
| `buyMarket`, `sellMarket` | market order, first answer only |
| `buyLimit`, `sellLimit`, `buyStop`, `sellStop` | resting orders |
| `protect(positionId, stopLoss, takeProfit)` | sets them, `null` = unchanged |
| `clearProtection(positionId)`, `clearProtection(positionId, stopLoss, takeProfit)` | removes them |
| `close(positionId)`, `close(positionId, units)` | all of it, or a part |
| `closeAll()`, `closeAll(symbol)` | one `CloseResult` per position |
