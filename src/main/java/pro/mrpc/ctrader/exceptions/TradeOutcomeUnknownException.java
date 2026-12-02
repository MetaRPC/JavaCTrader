package pro.mrpc.ctrader.exceptions;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import pro.mrpc.ctrader.api.Command;

/**
 * A trading call lost its answer, or the wait for its result was stopped. The trade may or may not have happened. It was NOT sent again.
 * Ask {@code getCommand(getOperation(), getClientRequestId(), getConnectionId())} and check the open positions before doing anything else;
 * {@code resolveOutcome} of the service layer does the asking.
 */
public final class TradeOutcomeUnknownException extends ApiException {

    private static final long serialVersionUID = 1L;

    /** The code, the same in every MetaRPC SDK. */
    public static final String OUTCOME_UNKNOWN = "TRADE_OUTCOME_UNKNOWN";

    private final String operation;
    private final transient Command lastCommand;

    public TradeOutcomeUnknownException(String operation, String clientRequestId, String connectionId, StatusRuntimeException cause) {
        this(operation, clientRequestId, connectionId, cause.getStatus().getCode(), "it lost its answer (" + cause.getStatus().getCode() + ")", cause);
    }

    /** With another reason, and the last state that is known (may be null). */
    public TradeOutcomeUnknownException(String operation, String clientRequestId, String connectionId, String why, Throwable cause, Command lastCommand) {
        this(operation, clientRequestId, connectionId, Status.Code.UNKNOWN, text(operation, clientRequestId, why), cause, lastCommand);
    }

    private TradeOutcomeUnknownException(String operation, String clientRequestId, String connectionId, Status.Code status, String why, Throwable cause) {
        this(operation, clientRequestId, connectionId, status, text(operation, clientRequestId, why), cause, null);
    }

    TradeOutcomeUnknownException(String operation, String clientRequestId, String connectionId, Status.Code status, String message, Throwable cause, Command lastCommand) {
        super(OUTCOME_UNKNOWN, message, status, cause, clientRequestId, connectionId);
        this.operation = operation;
        this.lastCommand = lastCommand;
    }

    private static String text(String operation, String clientRequestId, String why) {
        return OUTCOME_UNKNOWN + ": " + operation + " " + clientRequestId + ": " + why + "; it may or may not have been executed and was not sent again. Check your positions.";
    }

    /** For example OrderSend. */
    public String getOperation() {
        return operation;
    }

    /** The last state that is known, or null. It is not final. */
    public Command getLastCommand() {
        return lastCommand;
    }
}
