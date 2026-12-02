# Getting started

## Install

You need Java 17 or newer and Maven. The library is not on Maven Central, so build it once:

```bash
git clone https://github.com/MetaRPC/JavaCTrader.git
cd JavaCTrader
mvn install
```

This puts `pro.mrpc:ctrader:0.1.0` in your local Maven repository. Add it to your own project, in another folder (a whole `pom.xml` is in the README; set `maven.compiler.release` to 17 or more):

```xml
<dependency>
    <groupId>pro.mrpc</groupId>
    <artifactId>ctrader</artifactId>
    <version>0.1.0</version>
</dependency>
```

The library brings grpc-java 1.85.1 and protobuf-java 3.25.9 with it.

## API key

Create a key at [mrpc.pro/my](https://mrpc.pro/my). The SDK uses, in this order:

1. the key you give to the constructor
2. the environment variable `MRPC_API_KEY`
3. the shared `TRIAL` key: about 15 minutes, see [Billing and trial](billing.md)

## First program

!!! danger "An open connection costs money until you disconnect it"
    Closing the account object, or ending your program, only closes the network channel.

```java
import pro.mrpc.ctrader.*;
import pro.mrpc.ctrader.api.*;

try (CTraderAccount account = new CTraderAccount("your_mrpc_api_key")) {
    Runtime.getRuntime().addShutdownHook(new Thread(account::disconnectAll));   // Ctrl+C skips finally in Java
    try {
        account.authenticateWithTokens(accessToken);
        for (ProviderAccount a : account.getAccounts()) {
            System.out.println(a.getAccountId() + " " + a.getName() + (a.getLive() ? " LIVE" : " demo"));
        }
        account.connect(chosenAccountId);        // let the user choose a demo account from the list

        CTraderService service = new CTraderService(account);
        System.out.println(service.balance());
        System.out.println(service.quote("EURUSD"));
    } finally {
        account.disconnectAll();                 // stops the cost; open positions stay at the broker
    }
}
```

## Examples

```bash
./run.sh 1        # Windows: run.bat 1
```

| Number | File | What it does |
| :-- | :-- | :-- |
| 1 | `examples/services/QuickStartExample.java` | balance and one price |
| 2 | `examples/services/StreamingExample.java` | twenty live quotes |
| 3 | `examples/sugar/TradingExample.java` | opens, protects and closes the smallest position on a demo account |
| 4 | `examples/lowlevel/LowLevelExample.java` | bars, deals and instruments with raw messages |

They list your accounts, ask which one to use, refuse live accounts, and disconnect also on Ctrl+C.
