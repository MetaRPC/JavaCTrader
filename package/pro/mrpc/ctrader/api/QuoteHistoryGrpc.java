package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class QuoteHistoryGrpc {

  private QuoteHistoryGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.QuoteHistory";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.BarsRequest,
      pro.mrpc.ctrader.api.BarsReply> getBarsMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Bars",
      requestType = pro.mrpc.ctrader.api.BarsRequest.class,
      responseType = pro.mrpc.ctrader.api.BarsReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.BarsRequest,
      pro.mrpc.ctrader.api.BarsReply> getBarsMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.BarsRequest, pro.mrpc.ctrader.api.BarsReply> getBarsMethod;
    if ((getBarsMethod = QuoteHistoryGrpc.getBarsMethod) == null) {
      synchronized (QuoteHistoryGrpc.class) {
        if ((getBarsMethod = QuoteHistoryGrpc.getBarsMethod) == null) {
          QuoteHistoryGrpc.getBarsMethod = getBarsMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.BarsRequest, pro.mrpc.ctrader.api.BarsReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Bars"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.BarsRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.BarsReply.getDefaultInstance()))
              .setSchemaDescriptor(new QuoteHistoryMethodDescriptorSupplier("Bars"))
              .build();
        }
      }
    }
    return getBarsMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static QuoteHistoryStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryStub>() {
        @java.lang.Override
        public QuoteHistoryStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new QuoteHistoryStub(channel, callOptions);
        }
      };
    return QuoteHistoryStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static QuoteHistoryBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryBlockingV2Stub>() {
        @java.lang.Override
        public QuoteHistoryBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new QuoteHistoryBlockingV2Stub(channel, callOptions);
        }
      };
    return QuoteHistoryBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static QuoteHistoryBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryBlockingStub>() {
        @java.lang.Override
        public QuoteHistoryBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new QuoteHistoryBlockingStub(channel, callOptions);
        }
      };
    return QuoteHistoryBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static QuoteHistoryFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<QuoteHistoryFutureStub>() {
        @java.lang.Override
        public QuoteHistoryFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new QuoteHistoryFutureStub(channel, callOptions);
        }
      };
    return QuoteHistoryFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void bars(pro.mrpc.ctrader.api.BarsRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BarsReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getBarsMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service QuoteHistory.
   */
  public static abstract class QuoteHistoryImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return QuoteHistoryGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service QuoteHistory.
   */
  public static final class QuoteHistoryStub
      extends io.grpc.stub.AbstractAsyncStub<QuoteHistoryStub> {
    private QuoteHistoryStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected QuoteHistoryStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new QuoteHistoryStub(channel, callOptions);
    }

    /**
     */
    public void bars(pro.mrpc.ctrader.api.BarsRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BarsReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getBarsMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service QuoteHistory.
   */
  public static final class QuoteHistoryBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<QuoteHistoryBlockingV2Stub> {
    private QuoteHistoryBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected QuoteHistoryBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new QuoteHistoryBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.BarsReply bars(pro.mrpc.ctrader.api.BarsRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getBarsMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service QuoteHistory.
   */
  public static final class QuoteHistoryBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<QuoteHistoryBlockingStub> {
    private QuoteHistoryBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected QuoteHistoryBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new QuoteHistoryBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.BarsReply bars(pro.mrpc.ctrader.api.BarsRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getBarsMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service QuoteHistory.
   */
  public static final class QuoteHistoryFutureStub
      extends io.grpc.stub.AbstractFutureStub<QuoteHistoryFutureStub> {
    private QuoteHistoryFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected QuoteHistoryFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new QuoteHistoryFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.BarsReply> bars(
        pro.mrpc.ctrader.api.BarsRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getBarsMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_BARS = 0;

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
        case METHODID_BARS:
          serviceImpl.bars((pro.mrpc.ctrader.api.BarsRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BarsReply>) responseObserver);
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
          getBarsMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.BarsRequest,
              pro.mrpc.ctrader.api.BarsReply>(
                service, METHODID_BARS)))
        .build();
  }

  private static abstract class QuoteHistoryBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    QuoteHistoryBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("QuoteHistory");
    }
  }

  private static final class QuoteHistoryFileDescriptorSupplier
      extends QuoteHistoryBaseDescriptorSupplier {
    QuoteHistoryFileDescriptorSupplier() {}
  }

  private static final class QuoteHistoryMethodDescriptorSupplier
      extends QuoteHistoryBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    QuoteHistoryMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (QuoteHistoryGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new QuoteHistoryFileDescriptorSupplier())
              .addMethod(getBarsMethod())
              .build();
        }
      }
    }
    return result;
  }
}
