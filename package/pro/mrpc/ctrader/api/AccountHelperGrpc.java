package pro.mrpc.ctrader.api;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@io.grpc.stub.annotations.GrpcGenerated
public final class AccountHelperGrpc {

  private AccountHelperGrpc() {}

  public static final java.lang.String SERVICE_NAME = "ctrader_api.v1.AccountHelper";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.AccountSummaryReply> getAccountSummaryMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "AccountSummary",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.AccountSummaryReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.AccountSummaryReply> getAccountSummaryMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.AccountSummaryReply> getAccountSummaryMethod;
    if ((getAccountSummaryMethod = AccountHelperGrpc.getAccountSummaryMethod) == null) {
      synchronized (AccountHelperGrpc.class) {
        if ((getAccountSummaryMethod = AccountHelperGrpc.getAccountSummaryMethod) == null) {
          AccountHelperGrpc.getAccountSummaryMethod = getAccountSummaryMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.AccountSummaryReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "AccountSummary"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.AccountSummaryReply.getDefaultInstance()))
              .setSchemaDescriptor(new AccountHelperMethodDescriptorSupplier("AccountSummary"))
              .build();
        }
      }
    }
    return getAccountSummaryMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.Snapshot> getOpenedOrdersMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "OpenedOrders",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.Snapshot.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.Snapshot> getOpenedOrdersMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.Snapshot> getOpenedOrdersMethod;
    if ((getOpenedOrdersMethod = AccountHelperGrpc.getOpenedOrdersMethod) == null) {
      synchronized (AccountHelperGrpc.class) {
        if ((getOpenedOrdersMethod = AccountHelperGrpc.getOpenedOrdersMethod) == null) {
          AccountHelperGrpc.getOpenedOrdersMethod = getOpenedOrdersMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.Snapshot>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "OpenedOrders"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Snapshot.getDefaultInstance()))
              .setSchemaDescriptor(new AccountHelperMethodDescriptorSupplier("OpenedOrders"))
              .build();
        }
      }
    }
    return getOpenedOrdersMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest,
      pro.mrpc.ctrader.api.HistoryReply> getHistoryMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "History",
      requestType = pro.mrpc.ctrader.api.HistoryRequest.class,
      responseType = pro.mrpc.ctrader.api.HistoryReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest,
      pro.mrpc.ctrader.api.HistoryReply> getHistoryMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest, pro.mrpc.ctrader.api.HistoryReply> getHistoryMethod;
    if ((getHistoryMethod = AccountHelperGrpc.getHistoryMethod) == null) {
      synchronized (AccountHelperGrpc.class) {
        if ((getHistoryMethod = AccountHelperGrpc.getHistoryMethod) == null) {
          AccountHelperGrpc.getHistoryMethod = getHistoryMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.HistoryRequest, pro.mrpc.ctrader.api.HistoryReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "History"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.HistoryRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.HistoryReply.getDefaultInstance()))
              .setSchemaDescriptor(new AccountHelperMethodDescriptorSupplier("History"))
              .build();
        }
      }
    }
    return getHistoryMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest,
      pro.mrpc.ctrader.api.BalanceOperationsReply> getBalanceOperationsMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "BalanceOperations",
      requestType = pro.mrpc.ctrader.api.HistoryRequest.class,
      responseType = pro.mrpc.ctrader.api.BalanceOperationsReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest,
      pro.mrpc.ctrader.api.BalanceOperationsReply> getBalanceOperationsMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.HistoryRequest, pro.mrpc.ctrader.api.BalanceOperationsReply> getBalanceOperationsMethod;
    if ((getBalanceOperationsMethod = AccountHelperGrpc.getBalanceOperationsMethod) == null) {
      synchronized (AccountHelperGrpc.class) {
        if ((getBalanceOperationsMethod = AccountHelperGrpc.getBalanceOperationsMethod) == null) {
          AccountHelperGrpc.getBalanceOperationsMethod = getBalanceOperationsMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.HistoryRequest, pro.mrpc.ctrader.api.BalanceOperationsReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "BalanceOperations"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.HistoryRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.BalanceOperationsReply.getDefaultInstance()))
              .setSchemaDescriptor(new AccountHelperMethodDescriptorSupplier("BalanceOperations"))
              .build();
        }
      }
    }
    return getBalanceOperationsMethod;
  }

  private static volatile io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.JournalReply> getJournalMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "Journal",
      requestType = pro.mrpc.ctrader.api.Empty.class,
      responseType = pro.mrpc.ctrader.api.JournalReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty,
      pro.mrpc.ctrader.api.JournalReply> getJournalMethod() {
    io.grpc.MethodDescriptor<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.JournalReply> getJournalMethod;
    if ((getJournalMethod = AccountHelperGrpc.getJournalMethod) == null) {
      synchronized (AccountHelperGrpc.class) {
        if ((getJournalMethod = AccountHelperGrpc.getJournalMethod) == null) {
          AccountHelperGrpc.getJournalMethod = getJournalMethod =
              io.grpc.MethodDescriptor.<pro.mrpc.ctrader.api.Empty, pro.mrpc.ctrader.api.JournalReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "Journal"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.Empty.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  pro.mrpc.ctrader.api.JournalReply.getDefaultInstance()))
              .setSchemaDescriptor(new AccountHelperMethodDescriptorSupplier("Journal"))
              .build();
        }
      }
    }
    return getJournalMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static AccountHelperStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AccountHelperStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AccountHelperStub>() {
        @java.lang.Override
        public AccountHelperStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AccountHelperStub(channel, callOptions);
        }
      };
    return AccountHelperStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports all types of calls on the service
   */
  public static AccountHelperBlockingV2Stub newBlockingV2Stub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AccountHelperBlockingV2Stub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AccountHelperBlockingV2Stub>() {
        @java.lang.Override
        public AccountHelperBlockingV2Stub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AccountHelperBlockingV2Stub(channel, callOptions);
        }
      };
    return AccountHelperBlockingV2Stub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static AccountHelperBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AccountHelperBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AccountHelperBlockingStub>() {
        @java.lang.Override
        public AccountHelperBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AccountHelperBlockingStub(channel, callOptions);
        }
      };
    return AccountHelperBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static AccountHelperFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AccountHelperFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AccountHelperFutureStub>() {
        @java.lang.Override
        public AccountHelperFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AccountHelperFutureStub(channel, callOptions);
        }
      };
    return AccountHelperFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void accountSummary(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.AccountSummaryReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getAccountSummaryMethod(), responseObserver);
    }

    /**
     */
    default void openedOrders(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Snapshot> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getOpenedOrdersMethod(), responseObserver);
    }

    /**
     */
    default void history(pro.mrpc.ctrader.api.HistoryRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.HistoryReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getHistoryMethod(), responseObserver);
    }

    /**
     */
    default void balanceOperations(pro.mrpc.ctrader.api.HistoryRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BalanceOperationsReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getBalanceOperationsMethod(), responseObserver);
    }

    /**
     */
    default void journal(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.JournalReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getJournalMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service AccountHelper.
   */
  public static abstract class AccountHelperImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return AccountHelperGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service AccountHelper.
   */
  public static final class AccountHelperStub
      extends io.grpc.stub.AbstractAsyncStub<AccountHelperStub> {
    private AccountHelperStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AccountHelperStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AccountHelperStub(channel, callOptions);
    }

    /**
     */
    public void accountSummary(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.AccountSummaryReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getAccountSummaryMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void openedOrders(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Snapshot> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getOpenedOrdersMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void history(pro.mrpc.ctrader.api.HistoryRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.HistoryReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getHistoryMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void balanceOperations(pro.mrpc.ctrader.api.HistoryRequest request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BalanceOperationsReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getBalanceOperationsMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public void journal(pro.mrpc.ctrader.api.Empty request,
        io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.JournalReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getJournalMethod(), getCallOptions()), request, responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service AccountHelper.
   */
  public static final class AccountHelperBlockingV2Stub
      extends io.grpc.stub.AbstractBlockingStub<AccountHelperBlockingV2Stub> {
    private AccountHelperBlockingV2Stub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AccountHelperBlockingV2Stub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AccountHelperBlockingV2Stub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.AccountSummaryReply accountSummary(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getAccountSummaryMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Snapshot openedOrders(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getOpenedOrdersMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.HistoryReply history(pro.mrpc.ctrader.api.HistoryRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getHistoryMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.BalanceOperationsReply balanceOperations(pro.mrpc.ctrader.api.HistoryRequest request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getBalanceOperationsMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.JournalReply journal(pro.mrpc.ctrader.api.Empty request) throws io.grpc.StatusException {
      return io.grpc.stub.ClientCalls.blockingV2UnaryCall(
          getChannel(), getJournalMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do limited synchronous rpc calls to service AccountHelper.
   */
  public static final class AccountHelperBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<AccountHelperBlockingStub> {
    private AccountHelperBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AccountHelperBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AccountHelperBlockingStub(channel, callOptions);
    }

    /**
     */
    public pro.mrpc.ctrader.api.AccountSummaryReply accountSummary(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getAccountSummaryMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.Snapshot openedOrders(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getOpenedOrdersMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.HistoryReply history(pro.mrpc.ctrader.api.HistoryRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getHistoryMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.BalanceOperationsReply balanceOperations(pro.mrpc.ctrader.api.HistoryRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getBalanceOperationsMethod(), getCallOptions(), request);
    }

    /**
     */
    public pro.mrpc.ctrader.api.JournalReply journal(pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getJournalMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service AccountHelper.
   */
  public static final class AccountHelperFutureStub
      extends io.grpc.stub.AbstractFutureStub<AccountHelperFutureStub> {
    private AccountHelperFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AccountHelperFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AccountHelperFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.AccountSummaryReply> accountSummary(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getAccountSummaryMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.Snapshot> openedOrders(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getOpenedOrdersMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.HistoryReply> history(
        pro.mrpc.ctrader.api.HistoryRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getHistoryMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.BalanceOperationsReply> balanceOperations(
        pro.mrpc.ctrader.api.HistoryRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getBalanceOperationsMethod(), getCallOptions()), request);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<pro.mrpc.ctrader.api.JournalReply> journal(
        pro.mrpc.ctrader.api.Empty request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getJournalMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_ACCOUNT_SUMMARY = 0;
  private static final int METHODID_OPENED_ORDERS = 1;
  private static final int METHODID_HISTORY = 2;
  private static final int METHODID_BALANCE_OPERATIONS = 3;
  private static final int METHODID_JOURNAL = 4;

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
        case METHODID_ACCOUNT_SUMMARY:
          serviceImpl.accountSummary((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.AccountSummaryReply>) responseObserver);
          break;
        case METHODID_OPENED_ORDERS:
          serviceImpl.openedOrders((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.Snapshot>) responseObserver);
          break;
        case METHODID_HISTORY:
          serviceImpl.history((pro.mrpc.ctrader.api.HistoryRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.HistoryReply>) responseObserver);
          break;
        case METHODID_BALANCE_OPERATIONS:
          serviceImpl.balanceOperations((pro.mrpc.ctrader.api.HistoryRequest) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.BalanceOperationsReply>) responseObserver);
          break;
        case METHODID_JOURNAL:
          serviceImpl.journal((pro.mrpc.ctrader.api.Empty) request,
              (io.grpc.stub.StreamObserver<pro.mrpc.ctrader.api.JournalReply>) responseObserver);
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
          getAccountSummaryMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.AccountSummaryReply>(
                service, METHODID_ACCOUNT_SUMMARY)))
        .addMethod(
          getOpenedOrdersMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.Snapshot>(
                service, METHODID_OPENED_ORDERS)))
        .addMethod(
          getHistoryMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.HistoryRequest,
              pro.mrpc.ctrader.api.HistoryReply>(
                service, METHODID_HISTORY)))
        .addMethod(
          getBalanceOperationsMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.HistoryRequest,
              pro.mrpc.ctrader.api.BalanceOperationsReply>(
                service, METHODID_BALANCE_OPERATIONS)))
        .addMethod(
          getJournalMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              pro.mrpc.ctrader.api.Empty,
              pro.mrpc.ctrader.api.JournalReply>(
                service, METHODID_JOURNAL)))
        .build();
  }

  private static abstract class AccountHelperBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    AccountHelperBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return pro.mrpc.ctrader.api.Ctrader.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("AccountHelper");
    }
  }

  private static final class AccountHelperFileDescriptorSupplier
      extends AccountHelperBaseDescriptorSupplier {
    AccountHelperFileDescriptorSupplier() {}
  }

  private static final class AccountHelperMethodDescriptorSupplier
      extends AccountHelperBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    AccountHelperMethodDescriptorSupplier(java.lang.String methodName) {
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
      synchronized (AccountHelperGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new AccountHelperFileDescriptorSupplier())
              .addMethod(getAccountSummaryMethod())
              .addMethod(getOpenedOrdersMethod())
              .addMethod(getHistoryMethod())
              .addMethod(getBalanceOperationsMethod())
              .addMethod(getJournalMethod())
              .build();
        }
      }
    }
    return result;
  }
}
