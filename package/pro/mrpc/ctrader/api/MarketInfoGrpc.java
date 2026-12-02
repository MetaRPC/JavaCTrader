package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class MarketInfoGrpc {

  private MarketInfoGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.MarketInfo";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.InstrumentsReply> getSymbolsMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Symbols",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.InstrumentsReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.InstrumentsReply> getSymbolsMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.InstrumentsReply> getSymbolsMethod;
    if ((getSymbolsMethod = MarketInfoGrpc.getSymbolsMethod) == null) {
      synchronized (MarketInfoGrpc.class) {
        if ((getSymbolsMethod = MarketInfoGrpc.getSymbolsMethod) == null) {
          MarketInfoGrpc.getSymbolsMethod = getSymbolsMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.InstrumentsReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Symbols"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.InstrumentsReply.getDefaultInstance()))
              .setSchemaDescriptor(new MarketInfoMethodDescriptorSupplier("Symbols"))
              .build();
        }
      }
    }
    return getSymbolsMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest,
      pro.mrpc.ctrader.api.Instrument> getSymbolInfoMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "SymbolInfo",
      requestType = pro.mrpc.ctrader.api.SymbolRequest.class,
      responseType = pro.mrpc.ctrader.api.Instrument.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest,
      pro.mrpc.ctrader.api.Instrument> getSymbolInfoMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest, pro.mrpc.ctrader.api.Instrument> getSymbolInfoMethod;
    if ((getSymbolInfoMethod = MarketInfoGrpc.getSymbolInfoMethod) == null) {
      synchronized (MarketInfoGrpc.class) {
        if ((getSymbolInfoMethod = MarketInfoGrpc.getSymbolInfoMethod) == null) {
          MarketInfoGrpc.getSymbolInfoMethod = getSymbolInfoMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.SymbolRequest, pro.mrpc.ctrader.api.Instrument>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "SymbolInfo"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.SymbolRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Instrument.getDefaultInstance()))
              .setSchemaDescriptor(new MarketInfoMethodDescriptorSupplier("SymbolInfo"))
              .build();
        }
      }
    }
    return getSymbolInfoMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest,
      pro.mrpc.ctrader.api.Quote> getQuoteMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Quote",
      requestType = pro.mrpc.ctrader.api.SymbolRequest.class,
      responseType = pro.mrpc.ctrader.api.Quote.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest,
      pro.mrpc.ctrader.api.Quote> getQuoteMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.SymbolRequest, pro.mrpc.ctrader.api.Quote> getQuoteMethod;
    if ((getQuoteMethod = MarketInfoGrpc.getQuoteMethod) == null) {
      synchronized (MarketInfoGrpc.class) {
        if ((getQuoteMethod = MarketInfoGrpc.getQuoteMethod) == null) {
          MarketInfoGrpc.getQuoteMethod = getQuoteMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.SymbolRequest, pro.mrpc.ctrader.api.Quote>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Quote"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.SymbolRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Quote.getDefaultInstance()))
              .setSchemaDescriptor(new MarketInfoMethodDescriptorSupplier("Quote"))
              .build();
        }
      }
    }
    return getQuoteMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.RequiredMarginRequest,
      pro.mrpc.ctrader.api.RequiredMarginReply> getRequiredMarginMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "RequiredMargin",
      requestType = pro.mrpc.ctrader.api.RequiredMarginRequest.class,
      responseType = pro.mrpc.ctrader.api.RequiredMarginReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.RequiredMarginRequest,
      pro.mrpc.ctrader.api.RequiredMarginReply> getRequiredMarginMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.RequiredMarginRequest, pro.mrpc.ctrader.api.RequiredMarginReply> getRequiredMarginMethod;
    if ((getRequiredMarginMethod = MarketInfoGrpc.getRequiredMarginMethod) == null) {
      synchronized (MarketInfoGrpc.class) {
        if ((getRequiredMarginMethod = MarketInfoGrpc.getRequiredMarginMethod) == null) {
          MarketInfoGrpc.getRequiredMarginMethod = getRequiredMarginMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.RequiredMarginRequest, pro.mrpc.ctrader.api.RequiredMarginReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "RequiredMargin"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.RequiredMarginRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.RequiredMarginReply.getDefaultInstance()))
              .setSchemaDescriptor(new MarketInfoMethodDescriptorSupplier("RequiredMargin"))
              .build();
        }
      }
    }
    return getRequiredMarginMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static MarketInfoStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MarketInfoStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MarketInfoStub>() {
        @java.lang.Override
        public MarketInfoStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MarketInfoStub(channel, callOptions);
        }
      };
    return MarketInfoStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static MarketInfoBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MarketInfoBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MarketInfoBlockingV2Stub>() {
        @java.lang.Override
        public MarketInfoBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MarketInfoBlockingV2Stub(channel, callOptions);
        }
      };
    return MarketInfoBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static MarketInfoBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MarketInfoBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MarketInfoBlockingStub>() {
        @java.lang.Override
        public MarketInfoBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MarketInfoBlockingStub(channel, callOptions);
        }
      };
    return MarketInfoBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static MarketInfoFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MarketInfoFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MarketInfoFutureStub>() {
        @java.lang.Override
        public MarketInfoFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MarketInfoFutureStub(channel, callOptions);
        }
      };
    return MarketInfoFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void symbols(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.InstrumentsReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getSymbolsMethod(), responseObserver);
    }

    /**
     */
    default void symbolInfo(pro.mrpc.ctrader.api.SymbolRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Instrument> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getSymbolInfoMethod(), responseObserver);
    }

    /**
     */
    default void quote(pro.mrpc.ctrader.api.SymbolRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Quote> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getQuoteMethod(), responseObserver);
    }

    /**
     */
    default void requiredMargin(pro.mrpc.ctrader.api.RequiredMarginRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.RequiredMarginReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getRequiredMarginMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service MarketInfo.
   */
  public static abstract class MarketInfoImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return MarketInfoGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service MarketInfo.
   */
  public static final class MarketInfoStub
      extends io.grpc.stub.AbstractAsyncStub<MarketInfoStub> {
    private MarketInfoStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MarketInfoStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MarketInfoStub(channel, callOptions);
    }

    /**
     */
    public void symbols(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.InstrumentsReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getSymbolsMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void symbolInfo(pro.mrpc.ctrader.api.SymbolRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Instrument> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getSymbolInfoMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void quote(pro.mrpc.ctrader.api.SymbolRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Quote> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getQuoteMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void requiredMargin(pro.mrpc.ctrader.api.RequiredMarginRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.RequiredMarginReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getRequiredMarginMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service MarketInfo.
   */
  public static final class MarketInfoBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<MarketInfoBlockingV2Stub> {
    private MarketInfoBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MarketInfoBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MarketInfoBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.InstrumentsReply symbols(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getSymbolsMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Instrument symbolInfo(pro.mrpc.ctrader.api.SymbolRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getSymbolInfoMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Quote quote(pro.mrpc.ctrader.api.SymbolRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getQuoteMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.RequiredMarginReply requiredMargin(pro.mrpc.ctrader.api.RequiredMarginRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getRequiredMarginMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service MarketInfo.
   */
  public static final class MarketInfoBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<MarketInfoBlockingStub> {
    private MarketInfoBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MarketInfoBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MarketInfoBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.InstrumentsReply symbols(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getSymbolsMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Instrument symbolInfo(pro.mrpc.ctrader.api.SymbolRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getSymbolInfoMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Quote quote(pro.mrpc.ctrader.api.SymbolRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getQuoteMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.RequiredMarginReply requiredMargin(pro.mrpc.ctrader.api.RequiredMarginRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getRequiredMarginMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service MarketInfo.
   */
  public static final class MarketInfoFutureStub
      extends io.grpc.stub.AbstractFutureStub<MarketInfoFutureStub> {
    private MarketInfoFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MarketInfoFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MarketInfoFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.InstrumentsReply> symbols(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getSymbolsMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Instrument> symbolInfo(
        pro.mrpc.ctrader.api.SymbolRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getSymbolInfoMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Quote> quote(
        pro.mrpc.ctrader.api.SymbolRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getQuoteMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.RequiredMarginReply> requiredMargin(
        pro.mrpc.ctrader.api.RequiredMarginRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getRequiredMarginMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_SYMBOLS = 0;
  private static final int METHODID_SYMBOL_INFO = 1;
  private static final int METHODID_QUOTE = 2;
  private static final int METHODID_REQUIRED_MARGIN = 3;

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
        case METHODID_SYMBOLS:
          serviceImpl.symbols((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.InstrumentsReply>) responseObserver);
          break;
        case METHODID_SYMBOL_INFO:
          serviceImpl.symbolInfo((pro.mrpc.ctrader.api.SymbolRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Instrument>) responseObserver);
          break;
        case METHODID_QUOTE:
          serviceImpl.quote((pro.mrpc.ctrader.api.SymbolRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Quote>) responseObserver);
          break;
        case METHODID_REQUIRED_MARGIN:
          serviceImpl.requiredMargin((pro.mrpc.ctrader.api.RequiredMarginRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.RequiredMarginReply>) responseObserver);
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
          getSymbolsMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.InstrumentsReply>(
                service, METHODID_SYMBOLS)))
        .addMethod(
          getSymbolInfoMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.SymbolRequest,
              pro.mrpc.ctrader.api.Instrument>(
                service, METHODID_SYMBOL_INFO)))
        .addMethod(
          getQuoteMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.SymbolRequest,
              pro.mrpc.ctrader.api.Quote>(
                service, METHODID_QUOTE)))
        .addMethod(
          getRequiredMarginMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.RequiredMarginRequest,
              pro.mrpc.ctrader.api.RequiredMarginReply>(
                service, METHODID_REQUIRED_MARGIN)))
        .build();
  }

  private static abstract class MarketInfoBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    MarketInfoBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("MarketInfo");
    }
  }

  private static final class MarketInfoFileDescriptorSupplier
      extends MarketInfoBaseDescriptorSupplier {
    MarketInfoFileDescriptorSupplier() {}
  }

  private static final class MarketInfoMethodDescriptorSupplier
      extends MarketInfoBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    MarketInfoMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (MarketInfoGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new MarketInfoFileDescriptorSupplier())
              .addMethod(getSymbolsMethod())
              .addMethod(getSymbolInfoMethod())
              .addMethod(getQuoteMethod())
              .addMethod(getRequiredMarginMethod())
              .build();
        }
      }
    }
    return result;
  }
}
