package pro.mrpc.ctrader;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Objects;

/** A started browser sign-in. Both values are private: nothing that prints or dumps this object shows them. */
public final class CTraderSignIn {

    private final transient String authorizeUrl;
    private final transient String state;

    public CTraderSignIn(String authorizeUrl, String state) {
        this.authorizeUrl = Objects.requireNonNull(authorizeUrl, "authorizeUrl");
        this.state = Objects.requireNonNull(state, "state");
    }

    /** Open this in the account owner's browser. */
    public String authorizeUrl() {
        return authorizeUrl;
    }

    /** The secret that ties the result to this sign-in. Keep it private. */
    public String state() {
        return state;
    }

    /** Without the values. Jackson writes the same. */
    @JsonValue
    @Override
    public String toString() {
        return "CTraderSignIn[private]";
    }
}
