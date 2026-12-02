# Streaming

| Method | Events |
| :-- | :-- |
| `onQuotes(symbolIds)` | live prices of 1 to 20 symbols |
| `onTrade()` | positions and orders. The full list each time, and it is **repeated while nothing changes**. Compare it with the one before |
| `onAccount()` | account figures, at least once a second |

```java
import pro.mrpc.ctrader.*;
import pro.mrpc.ctrader.api.StreamEvent;
import java.util.List;

String id = service.symbol("EURUSD").getId();
try (EventStream events = account.onQuotes(List.of(id))) {
    for (StreamEvent e : events) {
        if (e.hasQuote()) {
            System.out.println(e.getQuote().getBid().getValue());
        }
    }
}
```

The loop waits for the next event. Read one stream from one thread. These end it quietly: `events.close()` from any thread, closing the account, or interrupting the reading thread.

## When your loop is slow

You get the newest data, not a backlog: the newest quote of each symbol, the newest list of positions and orders, the newest account figures. `events.getSkipped()` counts what was replaced, and `getSequence()` has gaps then. `getTimestampMs()` tells how old an event is. Always close a stream you do not read any more: it receives events until then.

## When the service goes away

The stream subscribes again by itself, after 0.5 to 10 seconds, when

- the service ends it normally (it does that on every update) or is unavailable
- the network breaks it
- the service or the broker is too busy (`RATE_LIMITED`, `AUTHORITY_BUSY`), or asks for a new start (`..._RESYNCHRONIZE`, `..._RESYNCHRONIZATION_REQUIRED`)
- no event came for 45 seconds

Then:

- `getSequence()` of the events starts again
- `events.getReconnects()` is one higher
- events in between are missed, so read the state again if you need every change

Any other error ends the loop with an `ApiException`, for example `TERMINAL_INSTANCE_NOT_FOUND` after a disconnect.

To be told each time:

```java
account.setStreamReconnecting((stream, reason) -> System.out.println(stream + " subscribes again: " + reason.getCode()));
```

`stream` is `OnQuotes`, `OnTrade` or `OnAccount`. The code is `STREAM_ENDED` after a normal end and `STREAM_SILENT` after 45 silent seconds. Your listener runs on the thread that reads the stream. What it throws is ignored.

## Two accounts

A stream stays with the connection it was opened on, also when you connect the same object to another account. When that connection is closed, or its id goes to another account, the stream ends with `CONNECTION_CHANGED`.

## Dead links

Every 20 seconds of silence the SDK pings the service. A link that does not answer within 10 seconds is dropped and replaced.
