package pro.mrpc.ctrader.exceptions;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIncludeProperties;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import pro.mrpc.ctrader.CloseResult;
import pro.mrpc.ctrader.api.Command;

import java.io.Serializable;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The service refused the call, or could not be reached. It can be sent to another process: every field survives Java serialisation. */
@JsonIncludeProperties({"code", "statusCode", "message", "clientRequestId", "operation"})
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private static final Pattern REASON = Pattern.compile("^([A-Z0-9_]{3,})(?::|$)");

    private final String code;
    private final Status.Code statusCode;
    private final String clientRequestId;
    private final transient String connectionId;
    private transient List<CloseResult> results = List.of();

    public ApiException(String code, String message, Status.Code statusCode, Throwable cause) {
        this(code, message, statusCode, cause, null, null);
    }

    public ApiException(String code, String message, Status.Code statusCode, Throwable cause, String clientRequestId, String connectionId) {
        super(message, cause);
        this.code = code;
        this.statusCode = statusCode;
        this.clientRequestId = clientRequestId;
        this.connectionId = connectionId;
    }

    /** Stable reason, for example TERMINAL_INSTANCE_NOT_FOUND, or the gRPC status name when the service gave none. */
    public String getCode() {
        return code;
    }

    /** The gRPC status. */
    public Status.Code getStatusCode() {
        return statusCode;
    }

    /** The request id of the trade this is about; null when it is not about a trade that was sent. */
    public String getClientRequestId() {
        return clientRequestId;
    }

    /** The connection the trade was sent on, or the one a failed Connect asked for; null otherwise. It is not part of the message: it is a secret. */
    @JsonIgnore
    public String getConnectionId() {
        return connectionId;
    }

    /** The results so far, when closeAll was stopped. Empty otherwise. */
    public List<CloseResult> getResults() {
        return results;
    }

    /** Attaches the results so far. Used by closeAll. */
    public ApiException withResults(List<CloseResult> soFar) {
        this.results = List.copyOf(soFar);
        return this;
    }

    /** True when {@link #getCode()} is a reason of the service, not just the gRPC status name. */
    public boolean hasReason() {
        return !code.equals(statusCode.name());
    }

    /** Reads the {@code REASON: text}, or a bare {@code REASON}, of a gRPC status. */
    public static ApiException from(StatusRuntimeException e) {
        return from(e, null, null);
    }

    /** The same, about a trade or a connection. */
    public static ApiException from(StatusRuntimeException e, String clientRequestId, String connectionId) {
        Status status = e.getStatus();
        String detail = status.getDescription() == null ? "" : status.getDescription();
        Matcher reason = REASON.matcher(detail);
        return new ApiException(reason.find() ? reason.group(1) : status.getCode().name(), detail.isEmpty() ? status.getCode().name() : detail,
                status.getCode(), e, clientRequestId, connectionId);
    }

    /** gRPC's own exceptions cannot be serialised, so the cause travels as text. */
    protected Object writeReplace() {
        return new Sent(this);
    }

    /** The form that travels. */
    private static final class Sent implements Serializable {
        private static final long serialVersionUID = 1L;
        private final boolean unknownTrade;
        private final String code, message, clientRequestId, connectionId, operation, cause;
        private final Status.Code statusCode;
        private final Command lastCommand;
        private final CloseResult[] results;
        private final StackTraceElement[] stack;

        Sent(ApiException e) {
            TradeOutcomeUnknownException trade = e instanceof TradeOutcomeUnknownException t ? t : null;
            unknownTrade = trade != null;
            operation = trade == null ? null : trade.getOperation();
            lastCommand = trade == null ? null : trade.getLastCommand();
            code = e.code;
            message = e.getMessage();
            clientRequestId = e.clientRequestId;
            connectionId = e.connectionId;
            statusCode = e.statusCode;
            cause = e.getCause() == null ? null : e.getCause().toString();
            results = e.results.toArray(new CloseResult[0]);
            stack = e.getStackTrace();
        }

        private Object readResolve() {
            RuntimeException why = cause == null ? null : new RuntimeException(cause);
            ApiException e = unknownTrade ? new TradeOutcomeUnknownException(operation, clientRequestId, connectionId, statusCode, message, why, lastCommand)
                    : new ApiException(code, message, statusCode, why, clientRequestId, connectionId);
            e.setStackTrace(stack);
            return e.withResults(List.of(results));
        }
    }
}
