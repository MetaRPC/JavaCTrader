package pro.mrpc.ctrader;

/**
 * A started browser sign-in.
 *
 * @param authorizeUrl open this in the account owner's browser
 * @param state        the secret that ties the result to this sign-in; keep it private
 */
public record CTraderSignIn(String authorizeUrl, String state) {

    /** Without the values: both are private and must not end up in a log. */
    @Override
    public String toString() {
        return "CTraderSignIn[private]";
    }
}
