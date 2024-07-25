package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.lineage.LineageEventImpl;
import com.streamsets.datacollector.lineage.LineagePublisherDelegator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.record.EventRecordImpl;
import com.streamsets.datacollector.record.HeaderImpl;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.gateway.GatewayInfo;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.stage.exception.NoReceiverErrorHandler;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StageContext extends ProtoContext implements Source.Context, PushSource.Context, Target.Context, Processor.Context {
   private static final Logger LOG = LoggerFactory.getLogger(StageContext.class);
   private static final String SINK_HALTED_MESSAGE = "You are processing while stage is not executing.";
   private static final String JOB_ID = "JOB_ID";
   private static final String JOB_NAME = "JOB_NAME";
   private final int runnerId;
   private final List pipelineInfo;
   private final Stage.UserContext userContext;
   private final boolean isPreview;
   private final Stage.Info stageInfo;
   private final List outputLanes;
   private final OnRecordError onRecordError;
   private ErrorSink errorSink;
   private EventSink eventSink;
   private ProcessedSink processedSink;
   private SourceResponseSink sourceResponseSink;
   private long lastBatchTime;
   private final ExecutionMode executionMode;
   private final DeliveryGuarantee deliveryGuarantee;
   private final String sdcId;
   private final String pipelineTitle;
   private final String pipelineDescription;
   private final Map pipelineMetadata;
   private volatile boolean stop;
   private final Map sharedRunnerMap;
   private final long startTime;
   private final LineagePublisherDelegator lineagePublisherDelegator;
   private PipelineFinisherDelegate pipelineFinisherDelegate;
   private BuildInfo buildInfo;
   private RuntimeInfo runtimeInfo;
   private final Map services;
   private final boolean isErrorStage;
   private final RecordCloner recordCloner;
   private BatchTimeCorrector batchTimeCorrector;
   private final ExplorerSchema explorerSchema;
   PushSourceContextDelegate pushSourceContextDelegate;
   ReportErrorDelegate reportErrorDelegate;

   public StageContext(final String instanceName, StageType stageType, int runnerId, boolean isPreview, OnRecordError onRecordError, List outputLanes, Map configToElDefMap, Map constants, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee, String resourcesDir, EmailSender emailSender, Configuration configuration, LineagePublisherDelegator lineagePublisherDelegator, RuntimeInfo runtimeInfo, Map services) {
      super(configuration, configToElDefMap, Collections.unmodifiableMap(constants), emailSender, new MetricRegistry(), "myPipeline", "0", 0, "x", stageType, null, resourcesDir, null, null, null);
      this.pipelineTitle = "My Pipeline";
      this.pipelineDescription = "Sample Pipeline";
      this.pipelineMetadata = new HashMap();
      this.sdcId = "mySDC";
      this.stageInfo = new Stage.Info() {
         public String getName() {
            return "x";
         }

         public int getVersion() {
            return 0;
         }

         public String getInstanceName() {
            return instanceName;
         }

         public String getLabel() {
            return instanceName;
         }
      };
      this.userContext = new UserContext("sdk-user", runtimeInfo.isDPMEnabled(), configuration.get("dpm.alias.name.enabled", false), Collections.emptyList(), null);
      this.pipelineInfo = ImmutableList.of(this.stageInfo);
      this.runnerId = runnerId;
      this.isPreview = isPreview;
      this.outputLanes = ImmutableList.copyOf(outputLanes);
      this.onRecordError = onRecordError;
      this.errorSink = new ErrorSink();
      this.eventSink = new EventSink();
      this.executionMode = executionMode;
      this.deliveryGuarantee = deliveryGuarantee;
      this.reportErrorDelegate = this.errorSink;
      this.sharedRunnerMap = new ConcurrentHashMap();
      this.runtimeInfo = runtimeInfo;
      this.services = services;
      this.isErrorStage = false;
      this.recordCloner = new RecordCloner(false);
      this.sourceResponseSink = new SourceResponseSinkImpl();
      this.startTime = System.currentTimeMillis();
      this.lineagePublisherDelegator = lineagePublisherDelegator;
      this.batchTimeCorrector = new BatchTimeCorrector();
      this.explorerSchema = null;
   }

   public StageContext(String pipelineId, String pipelineTitle, String pipelineDescription, String rev, Map metadata, List pipelineInfo, Stage.UserContext userContext, StageType stageType, int runnerId, boolean isPreview, MetricRegistry metrics, List configDefinitions, OnRecordError onRecordError, List outputLanes, Map constants, Stage.Info stageInfo, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee, BuildInfo buildInfo, RuntimeInfo runtimeInfo, EmailSender emailSender, Configuration configuration, Map sharedRunnerMap, long startTime, LineagePublisherDelegator lineagePublisherDelegator, Map services, boolean isErrorStage, AntennaDoctor antennaDoctor, AntennaDoctorStageContext antennaDoctorContext, StatsCollector statsCollector, boolean recordByRef, ExplorerSchema explorerSchema) {
      super(configuration, getConfigToElDefMap(configDefinitions), constants, emailSender, metrics, pipelineId, rev, runnerId, stageInfo.getInstanceName(), stageType, null, runtimeInfo.getResourcesDir(), antennaDoctor, antennaDoctorContext, statsCollector);
      this.pipelineTitle = pipelineTitle;
      this.pipelineInfo = pipelineInfo;
      this.pipelineDescription = pipelineDescription;
      this.pipelineMetadata = metadata;
      this.userContext = userContext;
      this.runnerId = runnerId;
      this.isPreview = isPreview;
      this.stageInfo = stageInfo;
      this.outputLanes = ImmutableList.copyOf(outputLanes);
      this.onRecordError = onRecordError;
      this.executionMode = executionMode;
      this.deliveryGuarantee = deliveryGuarantee;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.sdcId = runtimeInfo.getId();
      this.sharedRunnerMap = sharedRunnerMap;
      this.startTime = startTime;
      this.lineagePublisherDelegator = lineagePublisherDelegator;
      this.services = services;
      this.isErrorStage = isErrorStage;
      this.recordCloner = new RecordCloner(recordByRef);
      this.batchTimeCorrector = new BatchTimeCorrector();
      this.explorerSchema = explorerSchema;
   }

   public StageContext setBatchTimeCorrector(BatchTimeCorrector batchTimeCorrector) {
      this.batchTimeCorrector = batchTimeCorrector;
      return this;
   }

   private Object idleCall(Consumer accumulator, Callable callable, Function isIdleTime, String msg, Object... msgArgs) throws StageException {
      long start = System.currentTimeMillis();
      Object t = null;
      boolean var18 = false;

      Object var9;
      try {
         var18 = true;
         t = callable.call();
         var9 = t;
         var18 = false;
      } catch (StageException var19) {
         throw var19;
      } catch (Exception var20) {
         throw new RuntimeException(var20);
      } finally {
         if (var18) {
            long idle = System.currentTimeMillis() - start;
            if ((Boolean)isIdleTime.apply(t)) {
               accumulator.accept(idle);
               LOG.debug("Idle time '{}'ms - {}", idle, Utils.formatL(msg, msgArgs));
            } else {
               LOG.debug("Idle time ignored '{}'ms - {}", idle, Utils.formatL(msg, msgArgs));
            }

         }
      }

      long idle = System.currentTimeMillis() - start;
      if ((Boolean)isIdleTime.apply(t)) {
         accumulator.accept(idle);
         LOG.debug("Idle time '{}'ms - {}", idle, Utils.formatL(msg, msgArgs));
      } else {
         LOG.debug("Idle time ignored '{}'ms - {}", idle, Utils.formatL(msg, msgArgs));
      }

      return var9;
   }

   public Object localIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      BatchTimeCorrector var10001 = this.batchTimeCorrector;
      Objects.requireNonNull(var10001);
      return this.idleCall((Consumer<Long>) (var10001::incLocalIdleTime), callable, isIdleTime, msg, msgArgs);
   }

   public Object remoteIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      BatchTimeCorrector var10001 = this.batchTimeCorrector;
      Objects.requireNonNull(var10001);
      return this.idleCall((Consumer<Long>)(var10001::incRemoteIdleTime), callable, isIdleTime, msg, msgArgs);
   }

   public void finishPipeline() {
      this.finishPipeline(false);
   }

   public void finishPipeline(boolean resetOffset) {
      this.pipelineFinisherDelegate.setFinished(resetOffset);
   }

   public void setPipelineFinisherDelegate(PipelineFinisherDelegate runner) {
      this.pipelineFinisherDelegate = runner;
   }

   public void setPushSourceContextDelegate(PushSourceContextDelegate delegate) {
      this.pushSourceContextDelegate = delegate;
   }

   public BatchContext startBatch() {
      BatchTimeCorrector batchTimeCorrector = new BatchTimeCorrector();
      this.setBatchTimeCorrector(batchTimeCorrector);
      return this.pushSourceContextDelegate.startBatch(batchTimeCorrector);
   }

   public boolean processBatch(BatchContext batchContext) {
      return this.pushSourceContextDelegate.processBatch(batchContext, null, null);
   }

   public boolean processBatch(BatchContext batchContext, String entityName, String entityOffset) {
      Preconditions.checkNotNull(entityName);
      return this.pushSourceContextDelegate.processBatch(batchContext, entityName, entityOffset);
   }

   public String registerApiGateway(GatewayInfo gatewayInfo) {
      return this.runtimeInfo.registerApiGateway(gatewayInfo);
   }

   public void unregisterApiGateway(GatewayInfo gatewayInfo) {
      this.runtimeInfo.unregisterApiGateway(gatewayInfo);
   }

   public void commitOffset(String entity, String offset) {
      this.pushSourceContextDelegate.commitOffset(entity, offset);
   }

   public DeliveryGuarantee getDeliveryGuarantee() {
      return this.deliveryGuarantee;
   }

   public Stage.Info getStageInfo() {
      return this.stageInfo;
   }

   public String getEnvironmentVersion() {
      return this.buildInfo.getVersion();
   }

   public ExecutionMode getExecutionMode() {
      return this.executionMode;
   }

   /** @deprecated */
   @Deprecated
   public long getPipelineMaxMemory() {
      return -1L;
   }

   public boolean isPreview() {
      return this.isPreview;
   }

   public Stage.UserContext getUserContext() {
      return this.userContext;
   }

   public List getPipelineInfo() {
      return this.pipelineInfo;
   }

   public ErrorSink getErrorSink() {
      return this.errorSink;
   }

   public void setErrorSink(ErrorSink errorSink) {
      this.errorSink = errorSink;
   }

   public EventSink getEventSink() {
      return this.eventSink;
   }

   public void setEventSink(EventSink sink) {
      this.eventSink = sink;
   }

   public ProcessedSink getProcessedSink() {
      return this.processedSink;
   }

   public void setProcessedSink(ProcessedSink sink) {
      this.processedSink = sink;
   }

   public SourceResponseSink getSourceResponseSink() {
      return this.sourceResponseSink;
   }

   public void setSourceResponseSink(SourceResponseSink sourceResponseSink) {
      this.sourceResponseSink = sourceResponseSink;
   }

   public void setReportErrorDelegate(ReportErrorDelegate delegate) {
      this.reportErrorDelegate = delegate;
   }

   public void reportError(Exception exception) {
      Preconditions.checkNotNull(exception, "exception cannot be null");
      if (exception instanceof StageException) {
         StageException stageException = (StageException)exception;
         if (this.statsCollector != null) {
            this.statsCollector.errorCode(stageException.getErrorCode());
         }

         if (this.reportErrorDelegate == null) {
            throw new NoReceiverErrorHandler("No Current Error Reporting Delegate. You are processing while stage is not executing.");
         }

         this.reportErrorDelegate.reportError(this.stageInfo.getInstanceName(), this.produceErrorMessage(stageException.getErrorCode(), stageException.getParams()));
      } else {
         if (this.reportErrorDelegate == null) {
            throw new NoReceiverErrorHandler("No Current Error Reporting Delegate. You are processing while stage is not executing.");
         }

         this.reportErrorDelegate.reportError(this.stageInfo.getInstanceName(), this.produceErrorMessage(exception));
      }

   }

   public void reportError(String errorMessage) {
      Preconditions.checkNotNull(errorMessage, "errorMessage cannot be null");
      if (this.reportErrorDelegate == null) {
         throw new NoReceiverErrorHandler("No Current Error Reporting Delegate. You are processing while stage is not executing.");
      } else {
         this.reportErrorDelegate.reportError(this.stageInfo.getInstanceName(), this.produceErrorMessage(errorMessage));
      }
   }

   public void reportError(ErrorCode errorCode, Object... args) {
      Preconditions.checkNotNull(errorCode, "errorId cannot be null");
      if (this.statsCollector != null) {
         this.statsCollector.errorCode(errorCode);
      }

      if (this.reportErrorDelegate == null) {
         throw new NoReceiverErrorHandler("No Current Error Reporting Delegate. You are processing while stage is not executing.");
      } else {
         this.reportErrorDelegate.reportError(this.stageInfo.getInstanceName(), this.produceErrorMessage(errorCode, args));
      }
   }

   public OnRecordError getOnErrorRecord() {
      return this.onRecordError;
   }

   public void toError(Record record, Exception ex) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(ex, "exception cannot be null");
      if (ex instanceof StageException) {
         this.toError(record, new ErrorMessage((StageException)ex));
      } else {
         this.toError(record, new ErrorMessage(ContainerError.CONTAINER_0001, new Object[]{ex.toString(), ex}));
      }

   }

   public void toError(Record record, String errorMessage) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(errorMessage, "errorMessage cannot be null");
      this.toError(record, new ErrorMessage(ContainerError.CONTAINER_0001, new Object[]{errorMessage}));
   }

   public void toError(Record record, ErrorCode errorCode, Object... args) {
      Preconditions.checkNotNull(record, "record cannot be null");
      Preconditions.checkNotNull(errorCode, "errorId cannot be null");
      if (this.statsCollector != null) {
         this.statsCollector.errorCode(errorCode);
      }

      this.toError(record, new ErrorMessage(errorCode, args));
   }

   private void toError(Record record, ErrorMessage errorMessage) {
      String jobId = (String)this.getPipelineConstants().get("JOB_ID");
      String jobName = (String)this.getPipelineConstants().get("JOB_NAME");
      RecordImpl recordImpl = this.recordCloner.cloneRecordIfNeeded(record);
      if (recordImpl.isInitialRecord()) {
         recordImpl.getHeader().setSourceRecord(recordImpl);
         recordImpl.setInitialRecord(false);
      }

      recordImpl.getHeader().setError(this.stageInfo.getInstanceName(), this.stageInfo.getLabel(), errorMessage);
      if (jobId != null) {
         recordImpl.getHeader().setErrorJobId(jobId);
      }

      if (jobName != null) {
         recordImpl.getHeader().setErrorJobName(jobName);
      }

      if (this.errorSink == null) {
         throw new NoReceiverErrorHandler("No Current Error Records Sink. You are processing while stage is not executing.");
      } else {
         this.errorSink.addRecord(this.stageInfo.getInstanceName(), recordImpl);
      }
   }

   public ErrorMessage produceErrorMessage(Exception exception) {
      List messages = Collections.emptyList();
      if (this.antennaDoctor != null) {
         messages = this.antennaDoctor.onStage(this.antennaDoctorContext, exception);
      }

      return new ErrorMessage(messages, ContainerError.CONTAINER_0001, new Object[]{exception.toString()});
   }

   public ErrorMessage produceErrorMessage(ErrorCode errorCode, Object... args) {
      List messages = Collections.emptyList();
      if (this.antennaDoctor != null) {
         messages = this.antennaDoctor.onStage(this.antennaDoctorContext, errorCode, args);
      }

      return new ErrorMessage(messages, errorCode, args);
   }

   public ErrorMessage produceErrorMessage(String errorMessage) {
      List messages = Collections.emptyList();
      if (this.antennaDoctor != null) {
         messages = this.antennaDoctor.onStage(this.antennaDoctorContext, errorMessage);
      }

      return new ErrorMessage(messages, ContainerError.CONTAINER_0001, new Object[]{errorMessage});
   }

   public List getOutputLanes() {
      return this.outputLanes;
   }

   public long getLastBatchTime() {
      return this.lastBatchTime;
   }

   public boolean isStopped() {
      return this.stop;
   }

   public boolean isErrorStage() {
      return this.isErrorStage;
   }

   public EventRecord createEventRecord(String type, int version, String recordSourceId) {
      return new EventRecordImpl(type, version, this.stageInfo.getInstanceName(), recordSourceId, (byte[])null, null);
   }

   public LineageEvent createLineageEvent(LineageEventType type) {
      if (type.isFrameworkOnly()) {
         throw new IllegalArgumentException(Utils.format(ContainerError.CONTAINER_01401.getMessage(), new Object[]{type.getLabel()}));
      } else {
         return new LineageEventImpl(type, this.pipelineId, this.getUserContext().getUser(), this.startTime, this.pipelineId, this.getSdcId(), this.runtimeInfo.getBaseHttpUrl(true) + "/collector/pipeline/" + this.pipelineId, this.stageInfo.getInstanceName(), this.pipelineDescription, this.rev, this.pipelineMetadata, this.getPipelineConstants());
      }
   }

   public void publishLineageEvent(LineageEvent event) throws IllegalArgumentException {
      List missingOrEmpty = new ArrayList(event.missingSpecificAttributes());
      if (missingOrEmpty.isEmpty()) {
         this.lineagePublisherDelegator.publishLineageEvent(event);
      } else {
         List args = new ArrayList();
         Iterator var4 = missingOrEmpty.iterator();

         while(var4.hasNext()) {
            LineageSpecificAttribute attrib = (LineageSpecificAttribute)var4.next();
            args.add(attrib.name());
         }

         throw new IllegalArgumentException(Utils.format(ContainerError.CONTAINER_01403.getMessage(), new Object[]{StringUtils.join(args, ", ")}));
      }
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public Map getStageRunnerSharedMap() {
      return this.sharedRunnerMap;
   }

   public Object getService(Class serviceInterface) {
      if (!this.services.containsKey(serviceInterface)) {
         throw new RuntimeException(Utils.format("Trying to retrieve undeclared service: {}", new Object[]{serviceInterface}));
      } else {
         return this.services.get(serviceInterface);
      }
   }

   public void toEvent(EventRecord record) {
      EventRecordImpl recordImpl = this.recordCloner.cloneEventIfNeeded(record);
      if (recordImpl.isInitialRecord()) {
         recordImpl.getHeader().setSourceRecord(recordImpl);
         recordImpl.setInitialRecord(false);
      }

      if (this.eventSink == null) {
         throw new NoReceiverErrorHandler("No Current Events Sink. You are processing while stage is not executing.");
      } else {
         this.eventSink.addEvent(this.stageInfo.getInstanceName(), recordImpl);
      }
   }

   public void toSourceResponse(Record record) {
      if (this.sourceResponseSink != null) {
         this.sourceResponseSink.addResponse(record);
      }

   }

   public void complete(Record record) {
      if (this.processedSink == null) {
         throw new NoReceiverErrorHandler("No Current Processed Records Sink. You are processing while stage is not executing.");
      } else {
         this.processedSink.addRecord(this.stageInfo.getInstanceName(), record);
      }
   }

   public void complete(Collection records) {
      if (this.processedSink == null) {
         throw new NoReceiverErrorHandler("No Current Processed Records Sink. You are processing while stage is not executing.");
      } else {
         this.processedSink.addRecords(this.stageInfo.getInstanceName(), records);
      }
   }

   public void setStop(boolean stop) {
      this.stop = stop;
   }

   public void setLastBatchTime(long lastBatchTime) {
      this.lastBatchTime = lastBatchTime;
   }

   public Record createRecord(Record originatorRecord) {
      Preconditions.checkNotNull(originatorRecord, "originatorRecord cannot be null");
      RecordImpl record = new RecordImpl(this.stageInfo.getInstanceName(), originatorRecord, (byte[])null, null);
      HeaderImpl header = record.getHeader();
      header.setStagesPath("");
      return record;
   }

   public Record createRecord(Record originatorRecord, String sourceIdPostfix) {
      Preconditions.checkNotNull(originatorRecord, "originatorRecord cannot be null");
      RecordImpl record = new RecordImpl(this.stageInfo.getInstanceName(), originatorRecord, (byte[])null, null);
      HeaderImpl header = record.getHeader();
      header.setSourceId(header.getSourceId() + "_" + sourceIdPostfix);
      header.setStagesPath("");
      return record;
   }

   public Record createRecord(Record originatorRecord, byte[] raw, String rawMime) {
      return new RecordImpl(this.stageInfo.getInstanceName(), originatorRecord, raw, rawMime);
   }

   public Record cloneRecord(Record record) {
      RecordImpl clonedRecord = ((RecordImpl)record).clone();
      HeaderImpl header = clonedRecord.getHeader();
      header.setStagesPath("");
      return clonedRecord;
   }

   public Record cloneRecord(Record record, String sourceIdPostfix) {
      RecordImpl clonedRecord = ((RecordImpl)record).clone();
      HeaderImpl header = clonedRecord.getHeader();
      header.setSourceId(header.getSourceId() + "_" + sourceIdPostfix);
      header.setStagesPath("");
      return clonedRecord;
   }

   public String toString() {
      return Utils.format("StageContext[instance='{}']", new Object[]{this.stageInfo.getInstanceName()});
   }

   public ExplorerSchema getExplorerSchema() {
      return this.explorerSchema;
   }
}
