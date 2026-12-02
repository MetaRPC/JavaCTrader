package examples.services;

import examples.SignIn;
import examples.Stop;
import pro.mrpc.ctrader.EventStream;
import pro.mrpc.ctrader.CTraderAccount;
import pro.mrpc.ctrader.CTraderService;
import pro.mrpc.ctrader.api.StreamEvent;

import java.util.List;

/** Twenty live quotes, or less when you press Ctrl+C. */
public final class StreamingExample {

    private StreamingExample() {
    }

    public static void run(String apiKey) {
        try (CTraderAccount account = SignIn.account(apiKey)) {
            Stop.guard(account, () -> {
                if (!SignIn.connect(account)) {
                    return;
                }
                account.setStreamReconnecting((stream, reason) -> System.out.println(stream + " subscribes again: " + reason.getCode()));
                String symbolId = new CTraderService(account).symbol("EURUSD").getId();
                int seen = 0;
                try (EventStream events = account.onQuotes(List.of(symbolId))) {
                    for (StreamEvent e : events) {
                        if (e.hasQuote()) {
                            System.out.println(e.getQuote().getBid().getValue() + " / " + e.getQuote().getAsk().getValue());
                        }
                        if (++seen == 20) {
                            break;
                        }
                    }
                }
            });
        }
    }
}
