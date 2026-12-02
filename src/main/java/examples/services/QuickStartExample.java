package examples.services;

import examples.SignIn;
import pro.mrpc.ctrader.CTraderAccount;
import pro.mrpc.ctrader.CTraderService;

/** Balance and one price. */
public final class QuickStartExample {

    private QuickStartExample() {
    }

    public static void run(String apiKey) {
        try (CTraderAccount account = SignIn.account(apiKey)) {
            try {
                if (!SignIn.connect(account)) {
                    return;
                }
                CTraderService service = new CTraderService(account);
                System.out.println("balance " + service.balance() + ", equity " + service.equity() + "   (null = not available)");
                CTraderService.BidAsk price = service.quote("EURUSD");
                System.out.println("EURUSD " + price.bid() + " / " + price.ask());
            } finally {
                SignIn.disconnect(account);
            }
        }
    }
}
