package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class CapabilitiesGrpc {

  private CapabilitiesGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.Capabilities";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.CapabilitiesReply> getGetCapabilitiesMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "GetCapabilities",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.CapabilitiesReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.CapabilitiesReply> getGetCapabilitiesMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.CapabilitiesReply> getGetCapabilitiesMethod;
    if ((getGetCapabilitiesMethod = CapabilitiesGrpc.getGetCapabilitiesMethod) == null) {
      synchronized (CapabilitiesGrpc.class) {
        if ((getGetCapabilitiesMethod = CapabilitiesGrpc.getGetCapabilitiesMethod) == null) {
          CapabilitiesGrpc.getGetCapabilitiesMethod = getGetCapabilitiesMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.CapabilitiesReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "GetCapabilities"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.CapabilitiesReply.getDefaultInstance()))
              .setSchemaDescriptor(new CapabilitiesMethodDescriptorSupplier("GetCapabilities"))
              .build();
        }
      }
    }
    return getGetCapabilitiesMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static CapabilitiesStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<CapabilitiesStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<CapabilitiesStub>() {
        @java.lang.Override
        public CapabilitiesStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new CapabilitiesStub(channel, callOptions);
        }
      };
    return CapabilitiesStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static CapabilitiesBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<CapabilitiesBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<CapabilitiesBlockingV2Stub>() {
        @java.lang.Override
        public CapabilitiesBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new CapabilitiesBlockingV2Stub(channel, callOptions);
        }
      };
    return CapabilitiesBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static CapabilitiesBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<CapabilitiesBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<CapabilitiesBlockingStub>() {
        @java.lang.Override
        public CapabilitiesBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new CapabilitiesBlockingStub(channel, callOptions);
        }
      };
    return CapabilitiesBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static CapabilitiesFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<CapabilitiesFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<CapabilitiesFutureStub>() {
        @java.lang.Override
        public CapabilitiesFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new CapabilitiesFutureStub(channel, callOptions);
        }
      };
    return CapabilitiesFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void getCapabilities(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.CapabilitiesReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getGetCapabilitiesMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service Capabilities.
   */
  public static abstract class CapabilitiesImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return CapabilitiesGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service Capabilities.
   */
  public static final class CapabilitiesStub
      extends io.grpc.stub.AbstractAsyncStub<CapabilitiesStub> {
    private CapabilitiesStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected CapabilitiesStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new CapabilitiesStub(channel, callOptions);
    }

    /**
     */
    public void getCapabilities(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.CapabilitiesReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getGetCapabilitiesMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service Capabilities.
   */
  public static final class CapabilitiesBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<CapabilitiesBlockingV2Stub> {
    private CapabilitiesBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected CapabilitiesBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new CapabilitiesBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.CapabilitiesReply getCapabilities(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getGetCapabilitiesMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service Capabilities.
   */
  public static final class CapabilitiesBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<CapabilitiesBlockingStub> {
    private CapabilitiesBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected CapabilitiesBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new CapabilitiesBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.CapabilitiesReply getCapabilities(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getGetCapabilitiesMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service Capabilities.
   */
  public static final class CapabilitiesFutureStub
      extends io.grpc.stub.AbstractFutureStub<CapabilitiesFutureStub> {
    private CapabilitiesFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected CapabilitiesFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new CapabilitiesFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.CapabilitiesReply> getCapabilities(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getGetCapabilitiesMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_GET_CAPABILITIES = 0;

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
        case METHODID_GET_CAPABILITIES:
          serviceImpl.getCapabilities((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.CapabilitiesReply>) responseObserver);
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
          getGetCapabilitiesMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.CapabilitiesReply>(
                service, METHODID_GET_CAPABILITIES)))
        .build();
  }

  private static abstract class CapabilitiesBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    CapabilitiesBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("Capabilities");
    }
  }

  private static final class CapabilitiesFileDescriptorSupplier
      extends CapabilitiesBaseDescriptorSupplier {
    CapabilitiesFileDescriptorSupplier() {}
  }

  private static final class CapabilitiesMethodDescriptorSupplier
      extends CapabilitiesBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    CapabilitiesMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (CapabilitiesGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new CapabilitiesFileDescriptorSupplier())
              .addMethod(getGetCapabilitiesMethod())
              .build();
        }
      }
    }
    return result;
  }
}
