package examples;

import pro.mrpc.ctrader.CTraderAccount;
import pro.mrpc.ctrader.CTraderSignIn;
import pro.mrpc.ctrader.api.ProviderAccount;

import java.util.List;
import java.util.Scanner;

/** Signs in with settings from environment variables, shows the accounts, lets you choose a demo account and connects it. */
public final class SignIn {

    private SignIn() {
    }

    /** MRPC_GRPC_SERVER and MRPC_CONNECTION_ID are optional: another endpoint, and a GUID to use the same connection on every run. */
    public static CTraderAccount account(String apiKey) {
        return new CTraderAccount(apiKey, setting("MRPC_GRPC_SERVER"), setting("MRPC_CONNECTION_ID"));
    }

    /** False when there is no account to connect. An open connection costs money until {@link #disconnect}. */
    public static boolean connect(CTraderAccount account) {
        String access = setting("CTRADER_ACCESS_TOKEN");
        if (access != null) {
            // Only the access token: a refresh token would be used up by this call.
            account.authenticateWithTokens(access);
        } else {
            CTraderSignIn signIn = account.beginBrowserSignIn();
            System.out.println("Open this address in your own browser and allow access:\n" + signIn.authorizeUrl());
            account.completeBrowserSignIn(signIn);
        }
        Stop.check();
        ProviderAccount chosen = choose(account.getAccounts());
        if (chosen == null) {
            return false;
        }
        Stop.check(); // before anything that costs money
        account.connect(chosen.getAccountId());
        return true;
    }

    private static ProviderAccount choose(List<ProviderAccount> accounts) {
        if (accounts.isEmpty()) {
            System.out.println("This sign-in has no account.");
            return null;
        }
        for (int i = 0; i < accounts.size(); i++) {
            ProviderAccount a = accounts.get(i);
            System.out.println((i + 1) + ") " + a.getAccountNumber() + " " + a.getName() + " " + a.getCurrency() + (a.getLive() ? " LIVE" : " demo"));
        }
        System.out.print("Which account (1-" + accounts.size() + ")? ");
        Stop.waitingForInput(true);
        Scanner in = new Scanner(System.in);
        String answer = in.hasNextLine() ? in.nextLine().trim() : "";
        Stop.waitingForInput(false);
        ProviderAccount chosen = answer.matches("[0-9]{1,4}") && Integer.parseInt(answer) >= 1 && Integer.parseInt(answer) <= accounts.size()
                ? accounts.get(Integer.parseInt(answer) - 1) : null;
        if (chosen == null) {
            System.out.println("No account chosen.");
        } else if (chosen.getLive()) {
            System.out.println("These examples use demo accounts only.");
            return null;
        }
        return chosen;
    }

    /** Closes every connection this program opened: each one costs money until then. */
    public static void disconnect(CTraderAccount account) {
        for (String id : account.disconnectAll()) {
            System.out.println("WARNING: connection " + id + " may still be open and cost money. Keep this id private and disconnect it later.");
        }
    }

    /** A system property, else an environment variable; null when it is not set. */
    public static String setting(String name) {
        String value = System.getProperty(name, System.getenv(name));
        return value == null || value.isBlank() ? null : value;
    }
}
