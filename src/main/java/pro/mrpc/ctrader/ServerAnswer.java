package pro.mrpc.ctrader;

import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ClientStreamTracer;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Status;

/**
 * Tells a refusal of the service from a status the client library made up. A stream reset, a GOAWAY, a proxy page or missing trailers also
 * arrive as a status, some of them as PERMISSION_DENIED or RESOURCE_EXHAUSTED, although nobody refused anything. Only a status in the
 * trailers of the call came from the service.
 */
final class ServerAnswer implements ClientInterceptor {

    private volatile boolean trailers;

    @Override
    public <Q, A> ClientCall<Q, A> interceptCall(MethodDescriptor<Q, A> method, CallOptions options, Channel next) {
        ClientStreamTracer tracer = new ClientStreamTracer() {
            @Override
            public void inboundTrailers(Metadata received) {
                trailers = true;
            }
        };
        return next.newCall(method, options.withStreamTracerFactory(new ClientStreamTracer.Factory() {
            @Override
            public ClientStreamTracer newClientStreamTracer(ClientStreamTracer.StreamInfo info, Metadata headers) {
                return tracer;
            }
        }));
    }

    /** True when the status came from the service, not from the network or from the library. */
    boolean fromService(Status status) {
        String detail = status.getDescription() == null ? "" : status.getDescription();
        // Trailers without a gRPC status, and an answer the library refused to read: the status in hand is the library's.
        return trailers && !detail.contains("missing GRPC status") && !detail.startsWith("gRPC message exceeds maximum size");
    }

    /** True when the service itself answered that it did not do it. Everything else leaves the outcome open. */
    boolean isRefusal(Status status) {
        if (!fromService(status)) {
            return false;
        }
        switch (status.getCode()) {
            case INVALID_ARGUMENT:
            case NOT_FOUND:
            case ALREADY_EXISTS:
            case PERMISSION_DENIED:
            case UNAUTHENTICATED:
            case FAILED_PRECONDITION:
            case RESOURCE_EXHAUSTED:
            case OUT_OF_RANGE:
            case UNIMPLEMENTED:
                return true;
            default:
                return false;
        }
    }
}
