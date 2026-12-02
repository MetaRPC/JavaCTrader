import examples.lowlevel.LowLevelExample;
import examples.services.QuickStartExample;
import examples.services.StreamingExample;
import examples.sugar.TradingExample;

/** Runs one example: run.sh / run.bat with 1-4 and, if you like, --api-key=your_key (else MRPC_API_KEY, else TRIAL). */
public final class Program {

    private Program() {
    }

    public static void main(String[] args) {
        String apiKey = null;
        String choice = "";
        for (String arg : args) {
            if (arg.startsWith("--api-key=")) {
                apiKey = arg.substring("--api-key=".length());
            } else {
                choice = arg;
            }
        }
        switch (choice) {
            case "1" -> QuickStartExample.run(apiKey);
            case "2" -> StreamingExample.run(apiKey);
            case "3" -> TradingExample.run(apiKey);
            case "4" -> LowLevelExample.run(apiKey);
            default -> System.out.println("1 = quick start, 2 = streaming, 3 = trading (opens and closes a position on a demo account), 4 = low level");
        }
    }
}
