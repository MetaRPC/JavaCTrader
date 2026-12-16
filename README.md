# JavaCTrader SDK: Java SDK for the MetaRPC CTrader API

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Read accounts, stream prices and trade on CTrader from any Java app. You talk to the MetaRPC cloud over gRPC, so you run no trading terminal.

> **Demo accounts only for now.** The production service currently accepts CTrader demo accounts, not live ones.

> **Money: an open connection costs money until you disconnect it.** The first hour is the minimum. Ending your program or calling `close()` does **not** stop it. Call `disconnectAll()` in a `finally` block **and** in a shutdown hook, as below: Java skips `finally` when a program is stopped with Ctrl+C or SIGTERM. [More about billing](docs/billing.md).

**Before you connect.** [Estimate the cost](https://mrpc.pro/tools/terminal-cost?lang=en&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_en). Select **cTrader / TradeLocker**, set the number of connected accounts and enter zero copiers for an API-only estimate. [Preview the Java REST request](https://livecodes.io/?mode=result&config=https://raw.githubusercontent.com/MetaRPC/MetaRPC/0243b5b48ba2d9336d17efe451fc492f5b6d1d2a/request-lab/livecodes.json&htmlAttrs=data-lab%3D%22ct--java%22) without credentials. [Check the public cTrader REST contract](https://mrpc.pro/openapi/ct.json) or [run the Postman and Bruno checks](https://github.com/MetaRPC/MetaRPC/tree/main/api-clients). The SDK below uses gRPC.

In VS Code, use the [read-only Java snippet](https://github.com/MetaRPC/MetaRPC/tree/main/editor) `mrpc-ctrader` to check a connected demo terminal. It prints only the HTTP status.

<details>
<summary>Cost calculator in 16 languages</summary>

[English](https://mrpc.pro/tools/terminal-cost?lang=en&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_en) · [Español](https://mrpc.pro/tools/terminal-cost?lang=es&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_es) · [Português](https://mrpc.pro/tools/terminal-cost?lang=pt&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_pt) · [Français](https://mrpc.pro/tools/terminal-cost?lang=fr&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_fr) · [Русский](https://mrpc.pro/tools/terminal-cost?lang=ru&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_ru) · [中文](https://mrpc.pro/tools/terminal-cost?lang=zh&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_zh) · [日本語](https://mrpc.pro/tools/terminal-cost?lang=ja&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_ja) · [한국어](https://mrpc.pro/tools/terminal-cost?lang=ko&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_ko) · [العربية](https://mrpc.pro/tools/terminal-cost?lang=ar&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_ar) · [हिन्दी](https://mrpc.pro/tools/terminal-cost?lang=hi&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_hi) · [Bahasa Indonesia](https://mrpc.pro/tools/terminal-cost?lang=id&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_id) · [Türkçe](https://mrpc.pro/tools/terminal-cost?lang=tr&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_tr) · [Tiếng Việt](https://mrpc.pro/tools/terminal-cost?lang=vi&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_vi) · [ไทย](https://mrpc.pro/tools/terminal-cost?lang=th&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_th) · [বাংলা](https://mrpc.pro/tools/terminal-cost?lang=bn&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_bn) · [اردو](https://mrpc.pro/tools/terminal-cost?lang=ur&utm_source=github&utm_medium=referral&utm_campaign=provider_sdk_setup&utm_content=javactrader_ur)

</details>

## Install

You need Java 17 or newer and Maven. The library is not on Maven Central. Build it and put it in your local Maven repository:

```bash
git clone https://github.com/MetaRPC/JavaCTrader.git
cd JavaCTrader
mvn install
```

Then make your own project **in another folder**, with this `pom.xml`:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>my</groupId>
    <artifactId>my-ctrader-app</artifactId>
    <version>1.0</version>
    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <exec.mainClass>Main</exec.mainClass>
    </properties>
    <dependencies>
        <dependency>
            <groupId>pro.mrpc</groupId>
            <artifactId>ctrader</artifactId>
            <version>0.1.0</version>
        </dependency>
    </dependencies>
</project>
```

Gradle: add `mavenLocal()` to `repositories` and `implementation 'pro.mrpc:ctrader:0.1.0'` to `dependencies`.

## Quick start

Save this as `src/main/java/Main.java` in your project:

```java
import pro.mrpc.ctrader.*;
import pro.mrpc.ctrader.api.*;
import pro.mrpc.ctrader.exceptions.ApiException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // Get your API key at https://mrpc.pro/my
        try (CTraderAccount account = new CTraderAccount("your_mrpc_api_key")) {
            Runtime.getRuntime().addShutdownHook(new Thread(account::disconnectAll));   // Ctrl+C skips finally in Java
            try {
                run(account);
            } catch (ApiException e) {
                System.out.println(e.getCode() + ": " + e.getMessage());
            } finally {
                List<String> open = account.disconnectAll();    // stops the cost
                if (!open.isEmpty()) {
                    System.out.println("WARNING: still open and costing money: " + open);
                }
            }
        }
    }

    static void run(CTraderAccount account) {
        // Sign in through your browser (or use authenticateWithTokens if you already have a Spotware access token)
        CTraderSignIn signIn = account.beginBrowserSignIn();
        System.out.println(signIn.authorizeUrl());              // open this in your own browser
        account.completeBrowserSignIn(signIn);

        // Show the accounts and let the user choose
        List<ProviderAccount> accounts = account.getAccounts();
        if (accounts.isEmpty()) {
            System.out.println("This sign-in has no account.");
            return;
        }
        for (int i = 0; i < accounts.size(); i++) {
            ProviderAccount a = accounts.get(i);
            System.out.println((i + 1) + ") " + a.getAccountNumber() + " " + a.getName() + (a.getLive() ? " LIVE" : " demo"));
        }
        ProviderAccount chosen = accounts.get(new Scanner(System.in).nextInt() - 1);
        if (chosen.getLive()) {
            System.out.println("Demo accounts only.");
            return;
        }
        account.connect(chosen.getAccountId());                 // from here on the connection costs money

        AccountSummaryReply summary = account.accountSummary();
        System.out.println(summary.getBalance().getValue() + " " + summary.getCurrency());
    }
}
```

Run it:

```bash
mvn compile exec:java
```

Without a key in the code the SDK uses the environment variable `MRPC_API_KEY`. Without that it uses the shared `TRIAL` key: about 15 minutes, at most 3 connections per sign-in, connection ids chosen by the service. Never leave a trial trading on its own. `account.isTrial()` tells you.

## Examples

```bash
./run.sh 1        # Windows: run.bat 1
```

1 = quick start, 2 = streaming, 3 = trading (demo only), 4 = low level. They list your accounts, ask which one to use and refuse live accounts. What happens when you stop them:

- **Ctrl+C:** they stop before the buy, or try once to close what they bought. Then they disconnect. They print a warning if something may still be open.
- **SIGTERM, `docker stop`:** the same, but the system gives a program only a few seconds. So they warn first, then send the close, and disconnect when it is answered or 2 seconds after it was sent. It takes about 4 seconds. With a slow broker a position or a connection can stay open.
- **Closing the window on Windows, `kill -9`, Task Manager:** Java gets no chance to do anything. Nothing is closed, there is no warning, and the connection goes on costing money. Use Ctrl+C.
They read `CTRADER_ACCESS_TOKEN`. Without it they use the browser.

## Three layers

| Class | Use it for |
| :-- | :-- |
| `CTraderAccount` | every API call, one method each |
| `CTraderService` | plain `BigDecimal` values, symbol names, waiting for the result of a trade |
| `CTraderSugar` | one-line trading: `buyMarketAndWait`, `protect`, `clearProtection`, `close`, `closeAll` |

## Good to know

- **Quantities are units, not lots.** One standard lot of EURUSD is 100000 units.
- **A missing value means "not available", never zero.** The service layer returns `null` for it.
- **A trading call is sent exactly once.** If its answer is lost you get `TradeOutcomeUnknownException`. Call `resolveOutcome` and check your positions. Do not send the order again blindly.
- **SUBMITTED means "sent, result not known yet".** Use `waitForResult`.
- **COMPLETED means "processing finished", not "fully filled".** Use `buyMarketAndWait` and look at the position. It gives you only the position the broker names for your order. Positions that only look right are in `candidates()`: do not close them, they can belong to another program.
- **On an account that merges positions (netting) your order can change an older position.** `buyMarketAndWait` tells you (`existedBefore()`, `olderChanged()`). Then close only `opened()` units, and leave its stop loss alone.
- **Interrupting the thread stops you for real.** Nothing new is sent on an interrupted thread. A wait that you stop throws `TradeOutcomeUnknownException` with everything known so far.
- A refused trade is not an exception. It is a command with state `REJECTED` and an error code.
- A command can also come back as `EXECUTION_UNKNOWN`. Use `resolveOutcome` and check your positions.
- cTrader does not accept a stop loss or take profit on a market order. Open the position, then call `protect`.
- **A refresh token is used up when you sign in with it.** Sign in with the access token only, or keep `getGrantId()` and use `connect(accountId, grantId)`.
- A stream that is slower than the market gives you the newest data, not old data.
- One object can connect a second account. The first connection stays open and keeps costing money until you disconnect it. Running operations and streams stay on the account they started on.
- Reads are retried up to twice when the service is briefly unavailable. Streams subscribe again by themselves.
- Errors are `ApiException`. Its `getCode()` holds a stable reason such as `TERMINAL_INSTANCE_NOT_FOUND`.

More in [docs/](docs/index.md).

## Links

- REST console: https://ct.mrpc.pro/apiui
- Portal and API keys: https://mrpc.pro/my

## License

[MIT](LICENSE)
