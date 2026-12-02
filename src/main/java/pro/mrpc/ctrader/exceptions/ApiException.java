package pro.mrpc.ctrader.exceptions;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The service refused the call, or could not be reached. */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private static final Pattern REASON = Pattern.compile("^([A-Z0-9_]{3,})(?::|$)");

    private final String code;
    private final Status.Code statusCode;
    private final String clientRequestId;
    private final String connectionId;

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

    /** The connection the trade was sent on, or the one a Connect without an answer may have opened; null otherwise. */
    public String getConnectionId() {
        return connectionId;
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
}
