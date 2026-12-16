# JavaCTrader SDK

Read accounts, stream prices and trade on CTrader from any Java app. The SDK talks to the MetaRPC cloud (`ct.mrpc.pro:443`) over gRPC with TLS, so you run no trading terminal.

!!! warning "Demo accounts only for now"
    The production service currently accepts CTrader demo accounts, not live ones.

!!! danger "An open connection costs money until you disconnect it"
    The first hour is the minimum. Ending your program does not stop it. See [Billing and trial](billing.md).

## Estimate the cost of a cTrader demo connection

[Open the terminal cost calculator](https://mrpc.pro/tools/terminal-cost?lang=en&utm_source=github&utm_medium=referral&utm_campaign=sdk_docs_cost&utm_content=javactrader_en&platform=ct) and select **cTrader / TradeLocker**. For one short paid test, enter **1 terminal**, **0 copiers**, **1 day** and **1 hour**. Use the full first hour even if you disconnect after ten minutes. The calculator does not connect to your account.

<details>
<summary>Cost calculator in 16 languages</summary>
<p>
<a lang="en" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=en&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_en&amp;platform=ct">English</a> ·
<a lang="es" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=es&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_es&amp;platform=ct">Español</a> ·
<a lang="pt" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=pt&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_pt&amp;platform=ct">Português</a> ·
<a lang="fr" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=fr&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_fr&amp;platform=ct">Français</a> ·
<a lang="ru" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=ru&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_ru&amp;platform=ct">Русский</a> ·
<a lang="zh" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=zh&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_zh&amp;platform=ct">中文</a> ·
<a lang="ja" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=ja&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_ja&amp;platform=ct">日本語</a> ·
<a lang="ko" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=ko&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_ko&amp;platform=ct">한국어</a> ·
<a lang="vi" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=vi&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_vi&amp;platform=ct">Tiếng Việt</a> ·
<a lang="id" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=id&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_id&amp;platform=ct">Bahasa Indonesia</a> ·
<a lang="th" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=th&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_th&amp;platform=ct">ไทย</a> ·
<a lang="tr" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=tr&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_tr&amp;platform=ct">Türkçe</a> ·
<a lang="ar" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=ar&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_ar&amp;platform=ct">العربية</a> ·
<a lang="hi" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=hi&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_hi&amp;platform=ct">हिन्दी</a> ·
<a lang="bn" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=bn&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_bn&amp;platform=ct">বাংলা</a> ·
<a lang="ur" dir="auto" href="https://mrpc.pro/tools/terminal-cost?lang=ur&amp;utm_source=github&amp;utm_medium=referral&amp;utm_campaign=sdk_docs_cost&amp;utm_content=javactrader_ur&amp;platform=ct">اردو</a>
</p>
</details>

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
