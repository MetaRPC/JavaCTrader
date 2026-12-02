package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class ConnectionGrpc {

  private ConnectionGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.Connection";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ConnectRequest,
      pro.mrpc.ctrader.api.ConnectionReply> getConnectMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Connect",
      requestType = pro.mrpc.ctrader.api.ConnectRequest.class,
      responseType = pro.mrpc.ctrader.api.ConnectionReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ConnectRequest,
      pro.mrpc.ctrader.api.ConnectionReply> getConnectMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ConnectRequest, pro.mrpc.ctrader.api.ConnectionReply> getConnectMethod;
    if ((getConnectMethod = ConnectionGrpc.getConnectMethod) == null) {
      synchronized (ConnectionGrpc.class) {
        if ((getConnectMethod = ConnectionGrpc.getConnectMethod) == null) {
          ConnectionGrpc.getConnectMethod = getConnectMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.ConnectRequest, pro.mrpc.ctrader.api.ConnectionReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Connect"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ConnectRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ConnectionReply.getDefaultInstance()))
              .setSchemaDescriptor(new ConnectionMethodDescriptorSupplier("Connect"))
              .build();
        }
      }
    }
    return getConnectMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.ConnectionReply> getConnectByTokenMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "ConnectByToken",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.ConnectionReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.ConnectionReply> getConnectByTokenMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.ConnectionReply> getConnectByTokenMethod;
    if ((getConnectByTokenMethod = ConnectionGrpc.getConnectByTokenMethod) == null) {
      synchronized (ConnectionGrpc.class) {
        if ((getConnectByTokenMethod = ConnectionGrpc.getConnectByTokenMethod) == null) {
          ConnectionGrpc.getConnectByTokenMethod = getConnectByTokenMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.ConnectionReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "ConnectByToken"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ConnectionReply.getDefaultInstance()))
              .setSchemaDescriptor(new ConnectionMethodDescriptorSupplier("ConnectByToken"))
              .build();
        }
      }
    }
    return getConnectByTokenMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ReconnectRequest,
      pro.mrpc.ctrader.api.ReconnectReply> getReconnectMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Reconnect",
      requestType = pro.mrpc.ctrader.api.ReconnectRequest.class,
      responseType = pro.mrpc.ctrader.api.ReconnectReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ReconnectRequest,
      pro.mrpc.ctrader.api.ReconnectReply> getReconnectMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.ReconnectRequest, pro.mrpc.ctrader.api.ReconnectReply> getReconnectMethod;
    if ((getReconnectMethod = ConnectionGrpc.getReconnectMethod) == null) {
      synchronized (ConnectionGrpc.class) {
        if ((getReconnectMethod = ConnectionGrpc.getReconnectMethod) == null) {
          ConnectionGrpc.getReconnectMethod = getReconnectMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.ReconnectRequest, pro.mrpc.ctrader.api.ReconnectReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Reconnect"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ReconnectRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.ReconnectReply.getDefaultInstance()))
              .setSchemaDescriptor(new ConnectionMethodDescriptorSupplier("Reconnect"))
              .build();
        }
      }
    }
    return getReconnectMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.Empty> getDisconnectMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Disconnect",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.Empty.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.Empty> getDisconnectMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.Empty> getDisconnectMethod;
    if ((getDisconnectMethod = ConnectionGrpc.getDisconnectMethod) == null) {
      synchronized (ConnectionGrpc.class) {
        if ((getDisconnectMethod = ConnectionGrpc.getDisconnectMethod) == null) {
          ConnectionGrpc.getDisconnectMethod = getDisconnectMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.Empty>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Disconnect"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setSchemaDescriptor(new ConnectionMethodDescriptorSupplier("Disconnect"))
              .build();
        }
      }
    }
    return getDisconnectMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static ConnectionStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ConnectionStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ConnectionStub>() {
        @java.lang.Override
        public ConnectionStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ConnectionStub(channel, callOptions);
        }
      };
    return ConnectionStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static ConnectionBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ConnectionBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ConnectionBlockingV2Stub>() {
        @java.lang.Override
        public ConnectionBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ConnectionBlockingV2Stub(channel, callOptions);
        }
      };
    return ConnectionBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static ConnectionBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ConnectionBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ConnectionBlockingStub>() {
        @java.lang.Override
        public ConnectionBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ConnectionBlockingStub(channel, callOptions);
        }
      };
    return ConnectionBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static ConnectionFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<ConnectionFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<ConnectionFutureStub>() {
        @java.lang.Override
        public ConnectionFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new ConnectionFutureStub(channel, callOptions);
        }
      };
    return ConnectionFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void connect(pro.mrpc.ctrader.api.ConnectRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getConnectMethod(), responseObserver);
    }

    /**
     */
    default void connectByToken(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getConnectByTokenMethod(), responseObserver);
    }

    /**
     */
    default void reconnect(pro.mrpc.ctrader.api.ReconnectRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ReconnectReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getReconnectMethod(), responseObserver);
    }

    /**
     */
    default void disconnect(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Empty> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getDisconnectMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service Connection.
   */
  public static abstract class ConnectionImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return ConnectionGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service Connection.
   */
  public static final class ConnectionStub
      extends io.grpc.stub.AbstractAsyncStub<ConnectionStub> {
    private ConnectionStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ConnectionStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ConnectionStub(channel, callOptions);
    }

    /**
     */
    public void connect(pro.mrpc.ctrader.api.ConnectRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getConnectMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void connectByToken(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getConnectByTokenMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void reconnect(pro.mrpc.ctrader.api.ReconnectRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ReconnectReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getReconnectMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void disconnect(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Empty> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getDisconnectMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service Connection.
   */
  public static final class ConnectionBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<ConnectionBlockingV2Stub> {
    private ConnectionBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ConnectionBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ConnectionBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ConnectionReply connect(pro.mrpc.ctrader.api.ConnectRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getConnectMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ConnectionReply connectByToken(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getConnectByTokenMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ReconnectReply reconnect(pro.mrpc.ctrader.api.ReconnectRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getReconnectMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Empty disconnect(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getDisconnectMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service Connection.
   */
  public static final class ConnectionBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<ConnectionBlockingStub> {
    private ConnectionBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ConnectionBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ConnectionBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ConnectionReply connect(pro.mrpc.ctrader.api.ConnectRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getConnectMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ConnectionReply connectByToken(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getConnectByTokenMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.ReconnectReply reconnect(pro.mrpc.ctrader.api.ReconnectRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getReconnectMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Empty disconnect(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getDisconnectMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service Connection.
   */
  public static final class ConnectionFutureStub
      extends io.grpc.stub.AbstractFutureStub<ConnectionFutureStub> {
    private ConnectionFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected ConnectionFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new ConnectionFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.ConnectionReply> connect(
        pro.mrpc.ctrader.api.ConnectRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getConnectMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.ConnectionReply> connectByToken(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getConnectByTokenMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.ReconnectReply> reconnect(
        pro.mrpc.ctrader.api.ReconnectRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getReconnectMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Empty> disconnect(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getDisconnectMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_CONNECT = 0;
  private static final int METHODID_CONNECT_BY_TOKEN = 1;
  private static final int METHODID_RECONNECT = 2;
  private static final int METHODID_DISCONNECT = 3;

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
        case METHODID_CONNECT:
          serviceImpl.connect((pro.mrpc.ctrader.api.ConnectRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply>) responseObserver);
          break;
        case METHODID_CONNECT_BY_TOKEN:
          serviceImpl.connectByToken((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ConnectionReply>) responseObserver);
          break;
        case METHODID_RECONNECT:
          serviceImpl.reconnect((pro.mrpc.ctrader.api.ReconnectRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.ReconnectReply>) responseObserver);
          break;
        case METHODID_DISCONNECT:
          serviceImpl.disconnect((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Empty>) responseObserver);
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
          getConnectMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.ConnectRequest,
              pro.mrpc.ctrader.api.ConnectionReply>(
                service, METHODID_CONNECT)))
        .addMethod(
          getConnectByTokenMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.ConnectionReply>(
                service, METHODID_CONNECT_BY_TOKEN)))
        .addMethod(
          getReconnectMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.ReconnectRequest,
              pro.mrpc.ctrader.api.ReconnectReply>(
                service, METHODID_RECONNECT)))
        .addMethod(
          getDisconnectMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.Empty>(
                service, METHODID_DISCONNECT)))
        .build();
  }

  private static abstract class ConnectionBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    ConnectionBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("Connection");
    }
  }

  private static final class ConnectionFileDescriptorSupplier
      extends ConnectionBaseDescriptorSupplier {
    ConnectionFileDescriptorSupplier() {}
  }

  private static final class ConnectionMethodDescriptorSupplier
      extends ConnectionBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    ConnectionMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (ConnectionGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new ConnectionFileDescriptorSupplier())
              .addMethod(getConnectMethod())
              .addMethod(getConnectByTokenMethod())
              .addMethod(getReconnectMethod())
              .addMethod(getDisconnectMethod())
              .build();
        }
      }
    }
    return result;
  }
}
