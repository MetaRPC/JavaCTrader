# JavaCTrader SDK

Read accounts, stream prices and trade on CTrader from any Java app. The SDK talks to the MetaRPC cloud (`ct.mrpc.pro:443`) over gRPC with TLS, so you run no trading terminal.

!!! warning "Demo accounts only for now"
    The production service currently accepts CTrader demo accounts, not live ones.

!!! danger "An open connection costs money until you disconnect it"
    The first hour is the minimum. Ending your program does not stop it. See [Billing and trial](billing.md).

## Where to go

- [Getting started](getting_started.md): install, first program, examples
- [Sign-in](sign_in.md): how to sign in and choose an account
- [Billing and trial](billing.md): what costs money and when it stops
- [Trading safely](trading.md): what to do when the answer to an order is lost
- [Streaming](streaming.md): live quotes, positions and account figures
- [Errors and retries](errors.md)
- [API reference](api.md): every method

## Three layers

| Class | Use it for |
| :-- | :-- |
| `CTraderAccount` | every API call, one method each, raw messages |
| `CTraderService` | plain `BigDecimal` values and symbol names |
| `CTraderSugar` | one-line trading |

## Rules for values

- Money, prices and quantities are exact decimals. The SDK uses `BigDecimal` and sends plain text such as `1.10001`.
- Quantities are **units**, not lots. One standard lot of EURUSD is 100000 units.
- A value the broker did not give is left out. The service layer returns `null`. It never means zero.
