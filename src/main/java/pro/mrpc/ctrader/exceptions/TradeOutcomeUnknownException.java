package pro.mrpc.ctrader.exceptions;

import io.grpc.StatusRuntimeException;

/**
 * A trading call lost its answer. The trade may or may not have happened. It was NOT sent again.
 * Ask {@code getCommand(getOperation(), getClientRequestId(), getConnectionId())} and check the open positions before doing anything else;
 * {@code resolveOutcome} of the service layer does the asking.
 */
public final class TradeOutcomeUnknownException extends ApiException {

    private static final long serialVersionUID = 1L;

    /** The code, the same in every MetaRPC SDK. */
    public static final String OUTCOME_UNKNOWN = "TRADE_OUTCOME_UNKNOWN";

    private final String operation;

    public TradeOutcomeUnknownException(String operation, String clientRequestId, String connectionId, StatusRuntimeException cause) {
        super(OUTCOME_UNKNOWN, OUTCOME_UNKNOWN + ": " + operation + " " + clientRequestId + " on connection " + connectionId + " lost its answer ("
                + cause.getStatus().getCode() + "); it may or may not have been executed and was not sent again. Check your positions.",
                cause.getStatus().getCode(), cause, clientRequestId, connectionId);
        this.operation = operation;
    }

    /** For example OrderSend. */
    public String getOperation() {
        return operation;
    }
}
