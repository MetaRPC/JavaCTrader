# Errors and retries

All errors from the service are `ApiException` (unchecked).

| Method | Holds |
| :-- | :-- |
| `getCode()` | a stable reason such as `TERMINAL_INSTANCE_NOT_FOUND`, or the gRPC status name |
| `getStatusCode()` | the gRPC status |
| `getMessage()` | text for people |
| `getClientRequestId()` | the request id, when it is about a trade that was sent |
| `getConnectionId()` | the connection of that trade, or the one a failed `connect` asked for. It is a secret and not part of the message |
| `getResults()` | what `closeAll` had done when you stopped it |

Exceptions can be sent to another process (Java serialisation): every field survives, the cause travels as text.

`TradeOutcomeUnknownException` is an `ApiException` with code `TRADE_OUTCOME_UNKNOWN`. See [Trading safely](trading.md).

## Codes

| Code | Meaning | What to do |
| :-- | :-- | :-- |
| `TRADE_OUTCOME_UNKNOWN` | the answer to a trade was lost | `resolveOutcome`, check your positions |
| `TERMINAL_INSTANCE_NOT_FOUND` | no such connection, or it was disconnected, or it belongs to another key | connect |
| `CONNECTION_ID_IN_USE` | your GUID belongs to another account or owner | use another GUID |
| `CONNECTION_ID_INVALID` | the connection id is not a GUID | fix it |
| `SESSION_LIMIT_REACHED` | too many open connections (trial: 3 per sign-in) | disconnect some |
| `GRANT_NOT_FOUND` | this sign-in is gone | sign in again |
| `GRANT_LIMIT_REACHED` | too many sign-ins | use the ones you have |
| `REAUTHENTICATION_REQUIRED` | the broker does not accept the stored sign-in any more | sign in again |
| `CH_ACCESS_TOKEN_INVALID`, `OA_AUTH_TOKEN_EXPIRED` | the same, as cTrader says it | sign in again |
| `API_KEY_INVALID`, `API_KEY_REQUIRED` | the key is unknown, or there is none | check the key |
| `API_KEY_READ_ONLY` | this key may not sign in, connect or trade | use another key |
| `CONTRACTOR_NOT_FOUND` | the owner of the key does not exist any more | ask support |
| `INSUFFICIENT_FUNDS` | your MetaRPC balance is empty | top up |
| `CUSTOMER_KEYS_NOT_CONFIGURED`, `AUTHORITY_UNAVAILABLE` | keys cannot be checked right now | try again |
| `AUTHORITY_BUSY`, `RATE_LIMITED` | too busy | wait, try again |
| `SERVICE_STARTING`, `PROVIDER_UNAVAILABLE` | not ready right now | try again |
| `TRIAL_EXPIRED` | the trial time is over | use an API key |
| `TRIAL_RATE_LIMITED`, `TRIAL_ACCOUNT_LIMIT`, `TRIAL_CAPACITY_REACHED` | no trial available right now, or not for this account today | use an API key, or wait |
| `RECONNECT_UNSUPPORTED` | this broker link cannot be rebuilt | connect again |
| `BILLING_ID_INVALID` | the account cannot be billed | ask support |
| `OAUTH_PENDING` | the browser sign-in is not finished | wait, or call `completeBrowserSignIn` again |
| `OAUTH_ACCESS_DENIED` | the person said no | start again |
| `OAUTH_STATE_INVALID`, `OAUTH_STATE_EXPIRED` | this sign-in is used up or too old | start again |
| `OAUTH_EXCHANGE_FAILED`, `OAUTH_AUTHENTICATE_FAILED` | the broker did not finish the sign-in | start again |
| `OAUTH_RATE_LIMITED` | too many sign-ins started | wait |
| `OAUTH_NOT_CONFIGURED`, `OAUTH_RETURN_URL_NOT_ALLOWED` | browser sign-in is not available | use tokens |
| `BAD_RESPONSE` | the answer makes no sense | try again |
| `SYMBOL_NOT_FOUND` | no such symbol on this account | check the name |
| `SYMBOL_AMBIGUOUS` | several symbols differ only in upper and lower case | write it exactly, or use `symbolById` |
| `AMBIGUOUS_REQUEST_ID` | you used one request id on several connections | say which: `waitForResult(command, connectionId, timeout)` |
| `CONNECTION_CHANGED` | the connection this started on was closed, or belongs to another account now, or may belong to it after a `connect` without an answer | nothing was sent; connect again |
| `CANCELLED` | you interrupted the thread, or closed the account while a read was under way | nothing was sent, or see `getResults()` |
| `CLIENT_CLOSED` | you closed the account object | nothing was sent, or see `getResults()` |
| `POSITION_NOT_FOUND` | this position is not open | nothing was sent |
| `QUANTITY_NOT_AVAILABLE` | the broker did not give the size of the position | close it with a quantity |
| `STREAM_ENDED`, `STREAM_SILENT` | only in the stream listener: the stream subscribes again | nothing |

Error codes of refused trades, such as `NOT_ENOUGH_MONEY`, are in the command (`getErrorCode()`).

## What is retried

| Call | Retried |
| :-- | :-- |
| reads | up to twice, only on `UNAVAILABLE`, after 0.25 and 0.5 seconds |
| `authenticate`, `connect`, `reconnect`, `disconnect` | no |
| the five trading calls | **never** |
| streams | subscribe again, see [Streaming](streaming.md) |

Each call has a time limit of 30 seconds. Change it with `setCallTimeout` (1 millisecond to 1 hour). Waiting times are 0 to 24 hours. Other values are refused.

One account object may be used from several threads.

## Limits

| What | Limit |
| :-- | :-- |
| `history`, `bars` | `limit` 1 to 1000 (the service layer uses 1000), at most 31 days per call. Check `getHasMore()` |
| `onQuotes` | 1 to 20 symbols |
| request id | 8 to 100 letters, digits, `-` or `_` |

## Network

Always TLS. Plain `http://` is accepted only for this computer (`localhost`, `127.0.0.1`, `[::1]`). Redirects are never followed.
