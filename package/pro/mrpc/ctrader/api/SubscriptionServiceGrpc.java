package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class SubscriptionServiceGrpc {

  private SubscriptionServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.SubscriptionService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SubscribeRequest,
      pro.mrpc.ctrader.api.StreamEvent> getOnQuotesMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OnQuotes",
      requestType = pro.mrpc.ctrader.api.SubscribeRequest.class,
      responseType = pro.mrpc.ctrader.api.StreamEvent.class,
      methodType = io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SubscribeRequest,
      pro.mrpc.ctrader.api.StreamEvent> getOnQuotesMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SubscribeRequest, pro.mrpc.ctrader.api.StreamEvent> getOnQuotesMethod;
    if ((getOnQuotesMethod = SubscriptionServiceGrpc.getOnQuotesMethod) == null) {
      synchronized (SubscriptionServiceGrpc.class) {
        if ((getOnQuotesMethod = SubscriptionServiceGrpc.getOnQuotesMethod) == null) {
          SubscriptionServiceGrpc.getOnQuotesMethod = getOnQuotesMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.SubscribeRequest, pro.mrpc.ctrader.api.StreamEvent>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OnQuotes"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.SubscribeRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.StreamEvent.getDefaultInstance()))
              .setSchemaDescriptor(new SubscriptionServiceMethodDescriptorSupplier("OnQuotes"))
              .build();
        }
      }
    }
    return getOnQuotesMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.StreamEvent> getOnTradeMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OnTrade",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.StreamEvent.class,
      methodType = io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.StreamEvent> getOnTradeMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.StreamEvent> getOnTradeMethod;
    if ((getOnTradeMethod = SubscriptionServiceGrpc.getOnTradeMethod) == null) {
      synchronized (SubscriptionServiceGrpc.class) {
        if ((getOnTradeMethod = SubscriptionServiceGrpc.getOnTradeMethod) == null) {
          SubscriptionServiceGrpc.getOnTradeMethod = getOnTradeMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.StreamEvent>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OnTrade"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.StreamEvent.getDefaultInstance()))
              .setSchemaDescriptor(new SubscriptionServiceMethodDescriptorSupplier("OnTrade"))
              .build();
        }
      }
    }
    return getOnTradeMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.StreamEvent> getOnAccountMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OnAccount",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.StreamEvent.class,
      methodType = io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.StreamEvent> getOnAccountMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.StreamEvent> getOnAccountMethod;
    if ((getOnAccountMethod = SubscriptionServiceGrpc.getOnAccountMethod) == null) {
      synchronized (SubscriptionServiceGrpc.class) {
        if ((getOnAccountMethod = SubscriptionServiceGrpc.getOnAccountMethod) == null) {
          SubscriptionServiceGrpc.getOnAccountMethod = getOnAccountMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.StreamEvent>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.SERVER_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OnAccount"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.StreamEvent.getDefaultInstance()))
              .setSchemaDescriptor(new SubscriptionServiceMethodDescriptorSupplier("OnAccount"))
              .build();
        }
      }
    }
    return getOnAccountMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static SubscriptionServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceStub>() {
        @java.lang.Override
        public SubscriptionServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SubscriptionServiceStub(channel, callOptions);
        }
      };
    return SubscriptionServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static SubscriptionServiceBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceBlockingV2Stub>() {
        @java.lang.Override
        public SubscriptionServiceBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SubscriptionServiceBlockingV2Stub(channel, callOptions);
        }
      };
    return SubscriptionServiceBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static SubscriptionServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceBlockingStub>() {
        @java.lang.Override
        public SubscriptionServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SubscriptionServiceBlockingStub(channel, callOptions);
        }
      };
    return SubscriptionServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static SubscriptionServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<SubscriptionServiceFutureStub>() {
        @java.lang.Override
        public SubscriptionServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new SubscriptionServiceFutureStub(channel, callOptions);
        }
      };
    return SubscriptionServiceFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void onQuotes(pro.mrpc.ctrader.api.SubscribeRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOnQuotesMethod(), responseObserver);
    }

    /**
     */
    default void onTrade(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOnTradeMethod(), responseObserver);
    }

    /**
     */
    default void onAccount(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOnAccountMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service SubscriptionService.
   */
  public static abstract class SubscriptionServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return SubscriptionServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service SubscriptionService.
   */
  public static final class SubscriptionServiceStub
      extends io.grpc.stub.AbstractAsyncStub<SubscriptionServiceStub> {
    private SubscriptionServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SubscriptionServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SubscriptionServiceStub(channel, callOptions);
    }

    /**
     */
    public void onQuotes(pro.mrpc.ctrader.api.SubscribeRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ClientCalls.asyncServerStreamingCall(
          getChannel().newCall(getOnQuotesMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void onTrade(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ClientCalls.asyncServerStreamingCall(
          getChannel().newCall(getOnTradeMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void onAccount(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent> responseObserver) {
      io.grpc.stub.ClientCalls.asyncServerStreamingCall(
          getChannel().newCall(getOnAccountMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service SubscriptionService.
   */
  public static final class SubscriptionServiceBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<SubscriptionServiceBlockingV2Stub> {
    private SubscriptionServiceBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SubscriptionServiceBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SubscriptionServiceBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    @io.grpc.ExperimentalApi("https://github.com/grpc/grpc-java/issues/10918")
    public io.grpc.stub.BlockingClientCall<?, pro.mrpc.ctrader.api.StreamEvent>
        onQuotes(pro.mrpc.ctrader.api.SubscribeRequest request) {
      return io.grpc.stub.ClientCalls.blockingV2ServerStreamingCall(
          getChannel(), getOnQuotesMethod(), getCallOptions(), request);
    }

    /**
     */
    @io.grpc.ExperimentalApi("https://github.com/grpc/grpc-java/issues/10918")
    public io.grpc.stub.BlockingClientCall<?, pro.mrpc.ctrader.api.StreamEvent>
        onTrade(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingV2ServerStreamingCall(
          getChannel(), getOnTradeMethod(), getCallOptions(), request);
    }

    /**
     */
    @io.grpc.ExperimentalApi("https://github.com/grpc/grpc-java/issues/10918")
    public io.grpc.stub.BlockingClientCall<?, pro.mrpc.ctrader.api.StreamEvent>
        onAccount(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingV2ServerStreamingCall(
          getChannel(), getOnAccountMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service SubscriptionService.
   */
  public static final class SubscriptionServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<SubscriptionServiceBlockingStub> {
    private SubscriptionServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SubscriptionServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SubscriptionServiceBlockingStub(channel, callOptions);
    }

    /**
     */
    public java.util.Iterator<pro.mrpc.ctrader.api.StreamEvent> onQuotes(
        pro.mrpc.ctrader.api.SubscribeRequest request) {
      return io.grpc.stub.ClientCalls.blockingServerStreamingCall(
          getChannel(), getOnQuotesMethod(), getCallOptions(), request);
    }

    /**
     */
    public java.util.Iterator<pro.mrpc.ctrader.api.StreamEvent> onTrade(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingServerStreamingCall(
          getChannel(), getOnTradeMethod(), getCallOptions(), request);
    }

    /**
     */
    public java.util.Iterator<pro.mrpc.ctrader.api.StreamEvent> onAccount(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingServerStreamingCall(
          getChannel(), getOnAccountMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service SubscriptionService.
   */
  public static final class SubscriptionServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<SubscriptionServiceFutureStub> {
    private SubscriptionServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected SubscriptionServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new SubscriptionServiceFutureStub(channel, callOptions);
    }
  }

  private static final int METHODID_ON_QUOTES = 0;
  private static final int METHODID_ON_TRADE = 1;
  private static final int METHODID_ON_ACCOUNT = 2;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_ON_QUOTES:
          serviceImpl.onQuotes((pro.mrpc.ctrader.api.SubscribeRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent>) responseObserver);
          break;
        case METHODID_ON_TRADE:
          serviceImpl.onTrade((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent>) responseObserver);
          break;
        case METHODID_ON_ACCOUNT:
          serviceImpl.onAccount((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.StreamEvent>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getOnQuotesMethod(),
          io.grpc.stub.ServerCalls.asyncServerStreamingCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.SubscribeRequest,
              pro.mrpc.ctrader.api.StreamEvent>(
                service, METHODID_ON_QUOTES)))
        .addMethod(
          getOnTradeMethod(),
          io.grpc.stub.ServerCalls.asyncServerStreamingCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.StreamEvent>(
                service, METHODID_ON_TRADE)))
        .addMethod(
          getOnAccountMethod(),
          io.grpc.stub.ServerCalls.asyncServerStreamingCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.StreamEvent>(
                service, METHODID_ON_ACCOUNT)))
        .build();
  }

  private static abstract class SubscriptionServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    SubscriptionServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("SubscriptionService");
    }
  }

  private static final class SubscriptionServiceFileDescriptorSupplier
      extends SubscriptionServiceBaseDescriptorSupplier {
    SubscriptionServiceFileDescriptorSupplier() {}
  }

  private static final class SubscriptionServiceMethodDescriptorSupplier
      extends SubscriptionServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    SubscriptionServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (SubscriptionServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new SubscriptionServiceFileDescriptorSupplier())
              .addMethod(getOnQuotesMethod())
              .addMethod(getOnTradeMethod())
              .addMethod(getOnAccountMethod())
              .build();
        }
      }
    }
    return result;
  }
}
