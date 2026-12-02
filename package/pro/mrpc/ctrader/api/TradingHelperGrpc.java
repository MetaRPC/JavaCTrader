package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class TradingHelperGrpc {

  private TradingHelperGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.TradingHelper";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.PlaceOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderSendMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OrderSend",
      requestType = pro.mrpc.ctrader.api.PlaceOrderRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.PlaceOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderSendMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.PlaceOrderRequest, pro.mrpc.ctrader.api.Command> getOrderSendMethod;
    if ((getOrderSendMethod = TradingHelperGrpc.getOrderSendMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getOrderSendMethod = TradingHelperGrpc.getOrderSendMethod) == null) {
          TradingHelperGrpc.getOrderSendMethod = getOrderSendMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.PlaceOrderRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OrderSend"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.PlaceOrderRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("OrderSend"))
              .build();
        }
      }
    }
    return getOrderSendMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.CancelOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderCancelMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OrderCancel",
      requestType = pro.mrpc.ctrader.api.CancelOrderRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.CancelOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderCancelMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.CancelOrderRequest, pro.mrpc.ctrader.api.Command> getOrderCancelMethod;
    if ((getOrderCancelMethod = TradingHelperGrpc.getOrderCancelMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getOrderCancelMethod = TradingHelperGrpc.getOrderCancelMethod) == null) {
          TradingHelperGrpc.getOrderCancelMethod = getOrderCancelMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.CancelOrderRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OrderCancel"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.CancelOrderRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("OrderCancel"))
              .build();
        }
      }
    }
    return getOrderCancelMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderModifyMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OrderModify",
      requestType = pro.mrpc.ctrader.api.ModifyOrderRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyOrderRequest,
      pro.mrpc.ctrader.api.Command> getOrderModifyMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyOrderRequest, pro.mrpc.ctrader.api.Command> getOrderModifyMethod;
    if ((getOrderModifyMethod = TradingHelperGrpc.getOrderModifyMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getOrderModifyMethod = TradingHelperGrpc.getOrderModifyMethod) == null) {
          TradingHelperGrpc.getOrderModifyMethod = getOrderModifyMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.ModifyOrderRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OrderModify"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ModifyOrderRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("OrderModify"))
              .build();
        }
      }
    }
    return getOrderModifyMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ClosePositionRequest,
      pro.mrpc.ctrader.api.Command> getPositionCloseMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "PositionClose",
      requestType = pro.mrpc.ctrader.api.ClosePositionRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ClosePositionRequest,
      pro.mrpc.ctrader.api.Command> getPositionCloseMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ClosePositionRequest, pro.mrpc.ctrader.api.Command> getPositionCloseMethod;
    if ((getPositionCloseMethod = TradingHelperGrpc.getPositionCloseMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getPositionCloseMethod = TradingHelperGrpc.getPositionCloseMethod) == null) {
          TradingHelperGrpc.getPositionCloseMethod = getPositionCloseMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.ClosePositionRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "PositionClose"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ClosePositionRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("PositionClose"))
              .build();
        }
      }
    }
    return getPositionCloseMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyPositionRequest,
      pro.mrpc.ctrader.api.Command> getPositionModifyMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "PositionModify",
      requestType = pro.mrpc.ctrader.api.ModifyPositionRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyPositionRequest,
      pro.mrpc.ctrader.api.Command> getPositionModifyMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ModifyPositionRequest, pro.mrpc.ctrader.api.Command> getPositionModifyMethod;
    if ((getPositionModifyMethod = TradingHelperGrpc.getPositionModifyMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getPositionModifyMethod = TradingHelperGrpc.getPositionModifyMethod) == null) {
          TradingHelperGrpc.getPositionModifyMethod = getPositionModifyMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.ModifyPositionRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "PositionModify"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ModifyPositionRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("PositionModify"))
              .build();
        }
      }
    }
    return getPositionModifyMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.GetCommandRequest,
      pro.mrpc.ctrader.api.Command> getGetCommandMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetCommand",
      requestType = pro.mrpc.ctrader.api.GetCommandRequest.class,
      responseType = pro.mrpc.ctrader.api.Command.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.GetCommandRequest,
      pro.mrpc.ctrader.api.Command> getGetCommandMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.GetCommandRequest, pro.mrpc.ctrader.api.Command> getGetCommandMethod;
    if ((getGetCommandMethod = TradingHelperGrpc.getGetCommandMethod) == null) {
      synchronized (TradingHelperGrpc.class) {
        if ((getGetCommandMethod = TradingHelperGrpc.getGetCommandMethod) == null) {
          TradingHelperGrpc.getGetCommandMethod = getGetCommandMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.GetCommandRequest, pro.mrpc.ctrader.api.Command>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetCommand"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.GetCommandRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Command.getDefaultInstance()))
              .setSchemaDescriptor(new TradingHelperMethodDescriptorSupplier("GetCommand"))
              .build();
        }
      }
    }
    return getGetCommandMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static TradingHelperStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<TradingHelperStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<TradingHelperStub>() {
        @java.lang.Override
        public TradingHelperStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new TradingHelperStub(channel, callOptions);
        }
      };
    return TradingHelperStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static TradingHelperBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<TradingHelperBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<TradingHelperBlockingV2Stub>() {
        @java.lang.Override
        public TradingHelperBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new TradingHelperBlockingV2Stub(channel, callOptions);
        }
      };
    return TradingHelperBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static TradingHelperBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<TradingHelperBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<TradingHelperBlockingStub>() {
        @java.lang.Override
        public TradingHelperBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new TradingHelperBlockingStub(channel, callOptions);
        }
      };
    return TradingHelperBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static TradingHelperFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<TradingHelperFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<TradingHelperFutureStub>() {
        @java.lang.Override
        public TradingHelperFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new TradingHelperFutureStub(channel, callOptions);
        }
      };
    return TradingHelperFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void orderSend(pro.mrpc.ctrader.api.PlaceOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOrderSendMethod(), responseObserver);
    }

    /**
     */
    default void orderCancel(pro.mrpc.ctrader.api.CancelOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOrderCancelMethod(), responseObserver);
    }

    /**
     */
    default void orderModify(pro.mrpc.ctrader.api.ModifyOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOrderModifyMethod(), responseObserver);
    }

    /**
     */
    default void positionClose(pro.mrpc.ctrader.api.ClosePositionRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getPositionCloseMethod(), responseObserver);
    }

    /**
     */
    default void positionModify(pro.mrpc.ctrader.api.ModifyPositionRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getPositionModifyMethod(), responseObserver);
    }

    /**
     */
    default void getCommand(pro.mrpc.ctrader.api.GetCommandRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetCommandMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service TradingHelper.
   */
  public static abstract class TradingHelperImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return TradingHelperGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service TradingHelper.
   */
  public static final class TradingHelperStub
      extends io.grpc.stub.AbstractAsyncStub<TradingHelperStub> {
    private TradingHelperStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected TradingHelperStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new TradingHelperStub(channel, callOptions);
    }

    /**
     */
    public void orderSend(pro.mrpc.ctrader.api.PlaceOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getOrderSendMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void orderCancel(pro.mrpc.ctrader.api.CancelOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getOrderCancelMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void orderModify(pro.mrpc.ctrader.api.ModifyOrderRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getOrderModifyMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void positionClose(pro.mrpc.ctrader.api.ClosePositionRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getPositionCloseMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void positionModify(pro.mrpc.ctrader.api.ModifyPositionRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getPositionModifyMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void getCommand(pro.mrpc.ctrader.api.GetCommandRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetCommandMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service TradingHelper.
   */
  public static final class TradingHelperBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<TradingHelperBlockingV2Stub> {
    private TradingHelperBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected TradingHelperBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new TradingHelperBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderSend(pro.mrpc.ctrader.api.PlaceOrderRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getOrderSendMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderCancel(pro.mrpc.ctrader.api.CancelOrderRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getOrderCancelMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderModify(pro.mrpc.ctrader.api.ModifyOrderRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getOrderModifyMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command positionClose(pro.mrpc.ctrader.api.ClosePositionRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getPositionCloseMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command positionModify(pro.mrpc.ctrader.api.ModifyPositionRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getPositionModifyMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command getCommand(pro.mrpc.ctrader.api.GetCommandRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getGetCommandMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service TradingHelper.
   */
  public static final class TradingHelperBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<TradingHelperBlockingStub> {
    private TradingHelperBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected TradingHelperBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new TradingHelperBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderSend(pro.mrpc.ctrader.api.PlaceOrderRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getOrderSendMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderCancel(pro.mrpc.ctrader.api.CancelOrderRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getOrderCancelMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command orderModify(pro.mrpc.ctrader.api.ModifyOrderRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getOrderModifyMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command positionClose(pro.mrpc.ctrader.api.ClosePositionRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getPositionCloseMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command positionModify(pro.mrpc.ctrader.api.ModifyPositionRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getPositionModifyMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Command getCommand(pro.mrpc.ctrader.api.GetCommandRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetCommandMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service TradingHelper.
   */
  public static final class TradingHelperFutureStub
      extends io.grpc.stub.AbstractFutureStub<TradingHelperFutureStub> {
    private TradingHelperFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected TradingHelperFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new TradingHelperFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> orderSend(
        pro.mrpc.ctrader.api.PlaceOrderRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getOrderSendMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> orderCancel(
        pro.mrpc.ctrader.api.CancelOrderRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getOrderCancelMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> orderModify(
        pro.mrpc.ctrader.api.ModifyOrderRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getOrderModifyMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> positionClose(
        pro.mrpc.ctrader.api.ClosePositionRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getPositionCloseMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> positionModify(
        pro.mrpc.ctrader.api.ModifyPositionRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getPositionModifyMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Command> getCommand(
        pro.mrpc.ctrader.api.GetCommandRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetCommandMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_ORDER_SEND = 0;
  private static final int METHODID_ORDER_CANCEL = 1;
  private static final int METHODID_ORDER_MODIFY = 2;
  private static final int METHODID_POSITION_CLOSE = 3;
  private static final int METHODID_POSITION_MODIFY = 4;
  private static final int METHODID_GET_COMMAND = 5;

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
        case METHODID_ORDER_SEND:
          serviceImpl.orderSend((pro.mrpc.ctrader.api.PlaceOrderRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
          break;
        case METHODID_ORDER_CANCEL:
          serviceImpl.orderCancel((pro.mrpc.ctrader.api.CancelOrderRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
          break;
        case METHODID_ORDER_MODIFY:
          serviceImpl.orderModify((pro.mrpc.ctrader.api.ModifyOrderRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
          break;
        case METHODID_POSITION_CLOSE:
          serviceImpl.positionClose((pro.mrpc.ctrader.api.ClosePositionRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
          break;
        case METHODID_POSITION_MODIFY:
          serviceImpl.positionModify((pro.mrpc.ctrader.api.ModifyPositionRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
          break;
        case METHODID_GET_COMMAND:
          serviceImpl.getCommand((pro.mrpc.ctrader.api.GetCommandRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Command>) responseObserver);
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
          getOrderSendMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.PlaceOrderRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_ORDER_SEND)))
        .addMethod(
          getOrderCancelMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.CancelOrderRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_ORDER_CANCEL)))
        .addMethod(
          getOrderModifyMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.ModifyOrderRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_ORDER_MODIFY)))
        .addMethod(
          getPositionCloseMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.ClosePositionRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_POSITION_CLOSE)))
        .addMethod(
          getPositionModifyMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.ModifyPositionRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_POSITION_MODIFY)))
        .addMethod(
          getGetCommandMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.GetCommandRequest,
              pro.mrpc.ctrader.api.Command>(
                service, METHODID_GET_COMMAND)))
        .build();
  }

  private static abstract class TradingHelperBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    TradingHelperBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("TradingHelper");
    }
  }

  private static final class TradingHelperFileDescriptorSupplier
      extends TradingHelperBaseDescriptorSupplier {
    TradingHelperFileDescriptorSupplier() {}
  }

  private static final class TradingHelperMethodDescriptorSupplier
      extends TradingHelperBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    TradingHelperMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (TradingHelperGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new TradingHelperFileDescriptorSupplier())
              .addMethod(getOrderSendMethod())
              .addMethod(getOrderCancelMethod())
              .addMethod(getOrderModifyMethod())
              .addMethod(getPositionCloseMethod())
              .addMethod(getPositionModifyMethod())
              .addMethod(getGetCommandMethod())
              .build();
        }
      }
    }
    return result;
  }
}
