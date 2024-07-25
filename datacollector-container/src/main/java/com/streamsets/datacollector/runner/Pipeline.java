package com.streamsets.datacollector.runner;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.base.Throwables;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.InterceptorBean;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.creation.PipelineStageBeans;
import com.streamsets.datacollector.creation.ServiceBean;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.execution.runner.common.PipelineStopReason;
import com.streamsets.datacollector.lineage.LineageEventImpl;
import com.streamsets.datacollector.lineage.LineagePublisherDelegator;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.record.EventRecordImpl;
import com.streamsets.datacollector.runner.production.BadRecordsHandler;
import com.streamsets.datacollector.runner.production.StatsAggregationHandler;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoSource;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator.InterceptorType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Pipeline {
   private static final Logger LOG = LoggerFactory.getLogger(Pipeline.class);
   private static final String EXECUTION_MODE_CONFIG_KEY = "executionMode";
   private static final String DELIVERY_GUARANTEE_CONFIG_KEY = "deliveryGuarantee";
   public static final String MAX_RUNNERS_CONFIG_KEY = "pipeline.max.runners.count";
   public static final int MAX_RUNNERS_DEFAULT = 50;
   public static final String FRAMEWORK_NAME = "Framework";
   private final StageLibraryTask stageLib;
   private final PipelineBean pipelineBean;
   private final String name;
   private final String rev;
   private final Configuration configuration;
   private final PipelineConfiguration pipelineConf;
   private final SourcePipe originPipe;
   private final List<PipeRunner> pipes;
   private final PipelineRunner runner;
   private final Observer observer;
   private final BadRecordsHandler badRecordsHandler;
   private final StatsAggregationHandler statsAggregationHandler;
   private final ResourceControlledScheduledExecutor scheduledExecutorService;
   private volatile boolean running;
   private final ResourceControlledScheduledExecutor scheduledExecutor;
   private final List stageInfos;
   private final UserContext userContext;
   private final List runnerSharedMaps;
   private final Map runtimeParameters;
   private final long startTime;
   private final BlobStoreTask blobStore;
   private final LineagePublisherTask lineagePublisherTask;
   private final StatsCollector statsCollector;
   private final InterceptorCreatorContextBuilder interceptorContextBuilder;
   private final StageRuntime startEventStage;
   private final StageRuntime stopEventStage;
   private final Map connections;
   private boolean stopEventStageInitialized;
   private String controlHubJobId;
   private String controlHubJobName;
   private Long controlHubJobRunCount;

   private Pipeline(StageLibraryTask stageLib, String name, String rev, Configuration configuration, PipelineConfiguration pipelineConf, PipelineBean pipelineBean, SourcePipe originPipe, List pipes, Observer observer, BadRecordsHandler badRecordsHandler, PipelineRunner runner, ResourceControlledScheduledExecutor scheduledExecutorService, StatsAggregationHandler statsAggregationHandler, ResourceControlledScheduledExecutor scheduledExecutor, List stageInfos, UserContext userContext, List runnerSharedMaps, Map runtimeParameters, long startTime, BlobStoreTask blobStore, LineagePublisherTask lineagePublisherTask, StatsCollector statsCollector, InterceptorCreatorContextBuilder interceptorCreatorContextBuilder, StageRuntime startEventStage, StageRuntime stopEventStage, Map connections) {
      this.controlHubJobId = null;
      this.controlHubJobName = null;
      this.controlHubJobRunCount = null;
      this.stageLib = stageLib;
      this.pipelineBean = pipelineBean;
      this.name = name;
      this.rev = rev;
      this.configuration = configuration;
      this.pipelineConf = pipelineConf;
      this.originPipe = originPipe;
      this.pipes = pipes;
      this.observer = observer;
      this.badRecordsHandler = badRecordsHandler;
      this.runner = runner;
      this.scheduledExecutorService = scheduledExecutorService;
      this.running = false;
      this.statsAggregationHandler = statsAggregationHandler;
      this.scheduledExecutor = scheduledExecutor;
      this.stageInfos = stageInfos;
      this.runnerSharedMaps = runnerSharedMaps;
      this.userContext = userContext;
      this.runtimeParameters = runtimeParameters;
      this.startTime = startTime;
      this.blobStore = blobStore;
      this.lineagePublisherTask = lineagePublisherTask;
      this.statsCollector = statsCollector;
      this.interceptorContextBuilder = interceptorCreatorContextBuilder;
      this.startEventStage = startEventStage;
      this.stopEventStage = stopEventStage;
      this.connections = connections;
      PipelineBeanCreator.prepareForConnections(configuration, runner.getRuntimeInfo());
      Map parameters = pipelineBean.getConfig().constants;
      if (parameters != null && parameters.get("JOB_ID") != null) {
         this.controlHubJobId = (String)parameters.get("JOB_ID");
         this.controlHubJobName = (String)parameters.get("JOB_NAME");
         if (parameters.containsKey("JOB_RUN_COUNT")) {
            try {
               this.controlHubJobRunCount = Long.parseUnsignedLong((String)parameters.get("JOB_RUN_COUNT"));
            } catch (NumberFormatException var30) {
               LOG.warn("Error parsing jobRunCount from pipelineConfigBean constants as Long: {}", var30.getMessage());
            }
         }
      }

   }

   public PipelineConfigBean getPipelineConfig() {
      return this.pipelineBean.getConfig();
   }

   public PipelineConfiguration getPipelineConf() {
      return this.pipelineConf;
   }

   @VisibleForTesting
   public Pipe getSourcePipe() {
      return this.originPipe;
   }

   public List getRunners() {
      return this.pipes;
   }

   @VisibleForTesting
   StageRuntime getStartEventStage() {
      return this.startEventStage;
   }

   public long getStartTime() {
      return this.startTime;
   }

   @VisibleForTesting
   StageRuntime getStopEventStage() {
      return this.stopEventStage;
   }

   public int getNumOfRunners() {
      return this.pipes.size();
   }

   public ProtoSource getSource() {
      return (ProtoSource)this.originPipe.getStage().getStage();
   }

   public PipelineRunner getRunner() {
      return this.runner;
   }

   public List<Issue>  validateConfigs() throws StageException {
      List var1;
      try {
         var1 = this.init(false);
      } catch (Throwable var10) {
         LOG.error("Uncaught error in init: " + var10, var10);
         throw Throwables.propagate(var10);
      } finally {
         try {
            this.destroy(false, PipelineStopReason.UNUSED);
         } catch (PipelineRuntimeException | StageException var9) {
            LOG.error("Exception while destroying() pipeline", var9);
         }

      }

      return var1;
   }

   public Map getRuntimeParameters() {
      return this.runtimeParameters;
   }

   public String getControlHubJobId() {
      return this.controlHubJobId;
   }

   public Long getControlHubJobRunCount() {
      return this.controlHubJobRunCount;
   }

   public List<Issue> init(boolean productionExecution) {
      PipeContext pipeContext = new PipeContext();
      this.runner.setRuntimeConfiguration(pipeContext, this.pipelineConf, this.pipelineBean.getConfig());
      List<Issue> issues = new ArrayList();
      if (productionExecution) {
         LineageEvent event = this.createLineageEvent(LineageEventType.START, this.runner.getRuntimeInfo().getBaseHttpUrl(true));
         this.lineagePublisherTask.publishEvent(event);
      }

      try {
         issues.addAll(this.badRecordsHandler.init(pipeContext));
      } catch (Exception var15) {
         LOG.warn(ContainerError.CONTAINER_0700.getMessage(), var15.toString(), var15);
         issues.add(IssueCreator.getStage(this.badRecordsHandler.getInstanceName()).create(ContainerError.CONTAINER_0700, var15.toString()));
      }

      if (this.statsAggregationHandler != null) {
         try {
            issues.addAll(this.statsAggregationHandler.init(pipeContext));
         } catch (Exception var14) {
            LOG.warn(ContainerError.CONTAINER_0703.getMessage(), var14.toString(), var14);
            issues.add(IssueCreator.getStage(this.statsAggregationHandler.getInstanceName()).create(ContainerError.CONTAINER_0703, var14.toString()));
         }
      }

      IssueCreator issueCreator;
      if (this.startEventStage != null) {
         issueCreator = IssueCreator.getStage(this.startEventStage.getInfo().getInstanceName());
         boolean validationSuccessful = false;

         try {
            List startIssues = this.startEventStage.init();
            validationSuccessful = startIssues.isEmpty();
            issues.addAll(startIssues);
         } catch (Exception var13) {
            LOG.warn(ContainerError.CONTAINER_0790.getMessage(), var13.toString(), var13);
            issues.add(issueCreator.create(ContainerError.CONTAINER_0790, var13.toString()));
         }

         try {
            if (productionExecution && validationSuccessful) {
               LOG.info("Processing lifecycle start event with stage");
               this.runner.runLifecycleEvent(this.createStartEvent(), this.startEventStage);
            }
         } catch (Exception var12) {
            LOG.warn(ContainerError.CONTAINER_0791.getMessage(), var12.toString(), var12);
            issues.add(issueCreator.create(ContainerError.CONTAINER_0791, var12.toString()));
         }
      }

      if (this.stopEventStage != null) {
         issueCreator = IssueCreator.getStage(this.stopEventStage.getInfo().getInstanceName());

         try {
            issues.addAll(this.stopEventStage.init());
            this.stopEventStageInitialized = issues.isEmpty();
         } catch (Exception var11) {
            LOG.warn(ContainerError.CONTAINER_0790.getMessage(), var11.toString(), var11);
            issues.add(issueCreator.create(ContainerError.CONTAINER_0790, var11.toString()));
         }
      }

      issues.addAll(this.initPipe(this.originPipe, pipeContext));
      int runnerCount = 1;
      if (this.originPipe.getStage().getStage() instanceof PushSource) {
         Preconditions.checkArgument(this.pipes.size() == 1, "There are already more runners then expected");
         runnerCount = ((PushSource)this.originPipe.getStage().getStage()).getNumberOfThreads();
         int finalRunnerCount = this.pipelineBean.getConfig().maxRunners;
         if (finalRunnerCount > 0) {
            runnerCount = Math.min(runnerCount, finalRunnerCount);
         }

         int sdcRunnerMax = this.configuration.get("pipeline.max.runners.count", 50);
         boolean createAdditionalRunners = true;
         if (runnerCount > sdcRunnerMax) {
            createAdditionalRunners = false;
            issues.add(IssueCreator.getPipeline().create(ContainerError.CONTAINER_0705, runnerCount, sdcRunnerMax));
         }

         if (createAdditionalRunners) {
            try {
               for(int runnerId = 1; runnerId < runnerCount; ++runnerId) {
                  List localIssues = new ArrayList();
                  PipelineStageBeans beans = PipelineBeanCreator.get().duplicatePipelineStageBeans(this.stageLib, this.pipelineBean.getPipelineStageBeans(), this.interceptorContextBuilder, this.originPipe.getStage().getConstants(), this.userContext.getUser(), this.connections, localIssues);
                  if (!localIssues.isEmpty()) {
                     issues.addAll(localIssues);
                     beans.getStages().forEach(StageBean::releaseClassLoader);
                     break;
                  }

                  this.pipes.add(createSourceLessRunner(this.stageLib, this.name, this.rev, this.configuration, this.pipelineConf, this.runner, this.stageInfos, this.userContext, this.pipelineBean, this.originPipe.getStage(), runnerId, beans, this.observer, this.scheduledExecutor, this.runnerSharedMaps, this.startTime, this.blobStore, this.lineagePublisherTask, this.statsCollector));
               }
            } catch (PipelineRuntimeException var16) {
               LOG.error("Can't create additional source-less pipeline runner number {}: {}", new Object[]{runnerCount, var16.toString(), var16});
               issues.add(IssueCreator.getPipeline().create(ContainerError.CONTAINER_0704, var16.toString()));
            }
         }
      }

      final int finalRunnerCount = runnerCount;

      for(PipeRunner pipeRunner: pipes) {
         pipeRunner.forEach("Starting", (pipe) -> {
            ((StageContext)pipe.getStage().getContext()).setPipelineFinisherDelegate(this.runner);
            ((StageContext)pipe.getStage().getContext()).setRunnerCount(finalRunnerCount);
            issues.addAll(this.initPipe(pipe, pipeContext));
         });
      }

      ((StageContext)this.originPipe.getStage().getContext()).setRunnerCount(runnerCount);
      ((StageContext)this.originPipe.getStage().getContext()).setPipelineFinisherDelegate(this.runner);
      return issues;
   }

   private List initPipe(Pipe pipe, PipeContext pipeContext) {
      try {
         return pipe.init(pipeContext);
      } catch (Exception var5) {
         String instanceName = pipe.getStage().getConfiguration().getInstanceName();
         LOG.warn(ContainerError.CONTAINER_0701.getMessage(), new Object[]{instanceName, var5.toString(), var5});
         return ImmutableList.of(IssueCreator.getStage(instanceName).create(ContainerError.CONTAINER_0701, instanceName, var5.toString()));
      }
   }

   public void errorNotification(Throwable throwable) {
      this.runner.errorNotification(this.originPipe, this.pipes, throwable);
   }

   public void destroy(boolean productionExecution, PipelineStopReason stopReason) throws StageException, PipelineRuntimeException {
      LOG.info("Destroying pipeline with reason={}", stopReason.name());
      this.stop();
      Throwable exception = null;

      String msg;
      try {
         this.runner.destroy(this.originPipe, this.pipes, this.badRecordsHandler, this.statsAggregationHandler);
      } catch (PipelineRuntimeException | StageException var11) {
         msg = Utils.format("Exception thrown in destroy phase: {}", new Object[]{var11.getMessage()});
         LOG.error(msg, var11);
         if (exception == null) {
            exception = var11;
         }

         stopReason = PipelineStopReason.FAILURE;
      }

      if (this.startEventStage != null) {
         try {
            this.startEventStage.destroy(null, null, null);
         } catch (Exception var10) {
            msg = Utils.format("Exception thrown during pipeline start event handler destroy: {}", new Object[]{var10});
            LOG.error(msg, var10);
            if (exception == null) {
               exception = var10;
            }

            stopReason = PipelineStopReason.FAILURE;
         }
      }

      try {
         this.badRecordsHandler.destroy();
      } catch (Exception var9) {
         msg = Utils.format("Exception thrown during bad record handler destroy: {}", new Object[]{var9});
         LOG.error(msg, var9);
         if (exception == null) {
            exception = var9;
         }

         stopReason = PipelineStopReason.FAILURE;
      }

      try {
         if (this.statsAggregationHandler != null) {
            this.statsAggregationHandler.destroy();
         }
      } catch (Exception var8) {
         msg = Utils.format("Exception thrown during Stats Aggregator handler destroy: {}", new Object[]{var8});
         LOG.error(msg, var8);
         if (exception == null) {
            exception = var8;
         }

         stopReason = PipelineStopReason.FAILURE;
      }

      if (this.stopEventStage != null) {
         try {
            if (productionExecution && this.stopEventStageInitialized) {
               LOG.info("Processing lifecycle stop event");
               this.runner.runLifecycleEvent(this.createStopEvent(stopReason), this.stopEventStage);
            }
         } catch (Exception var6) {
            msg = Utils.format("Can't execute pipeline stop stage: {}", new Object[]{var6});
            LOG.error(msg, var6);
            exception = new PipelineRuntimeException(ContainerError.CONTAINER_0791, new Object[]{var6.toString()});
         }

         try {
            this.stopEventStage.destroy(null, null, null);
         } catch (Exception var7) {
            msg = Utils.format("Exception thrown during pipeline stop event handler destroy: {}", new Object[]{var7});
            LOG.error(msg, var7);
            if (exception == null) {
               exception = var7;
            }
         }
      }

      if (this.scheduledExecutorService != null) {
         this.scheduledExecutorService.shutdown();
      }

      if (productionExecution) {
         LineageEvent event = this.createLineageEvent(LineageEventType.STOP, this.runner.getRuntimeInfo().getBaseHttpUrl(true));
         event.getProperties().put("Pipeline_Stop_Reason", stopReason.name());
         this.lineagePublisherTask.publishEvent(event);
      }

      if (LOG.isInfoEnabled()) {
         LOG.info("Pipeline finished destroying with final reason={}", stopReason.name());
      }

      if (exception != null) {
         Throwables.propagateIfInstanceOf((Throwable)exception, StageException.class);
         Throwables.propagateIfInstanceOf((Throwable)exception, PipelineRuntimeException.class);
         throw new RuntimeException((Throwable)exception);
      }
   }

   public void run() throws StageException, PipelineRuntimeException {
      this.running = true;

      try {
         this.runner.setObserver(this.observer);
         this.runner.run(this.originPipe, this.pipes, this.badRecordsHandler, this.statsAggregationHandler);
      } finally {
         this.running = false;
      }

   }

   public void run(List stageOutputsToOverride) throws StageException, PipelineRuntimeException {
      this.running = true;

      try {
         this.runner.setObserver(this.observer);
         this.runner.run(this.originPipe, this.pipes, this.badRecordsHandler, stageOutputsToOverride, this.statsAggregationHandler);
      } finally {
         this.running = false;
      }

   }

   public boolean isRunning() {
      return this.running;
   }

   public void stop() {
      ((StageContext)this.originPipe.getStage().getContext()).setStop(true);
      Iterator var1 = this.pipes.iterator();

      while(var1.hasNext()) {
         PipeRunner pipeRunner = (PipeRunner)var1.next();
         pipeRunner.forEach("Destroying", (p) -> {
            ((StageContext)p.getStage().getContext()).setStop(true);
         });
      }

   }

   private static PipeRunner createSourceLessRunner(StageLibraryTask stageLib, String pipelineName, String rev, Configuration configuration, PipelineConfiguration pipelineConf, PipelineRunner runner, List stageInfos, UserContext userContext, PipelineBean pipelineBean, StageRuntime originRuntime, int runnerId, PipelineStageBeans beans, Observer observer, ResourceControlledScheduledExecutor scheduledExecutor, List sharedRunnerMaps, long startTime, BlobStoreTask blobStore, LineagePublisherTask lineagePublisherTask, StatsCollector statsCollector) throws PipelineRuntimeException {
      Preconditions.checkArgument(beans.size() == sharedRunnerMaps.size(), Utils.format("New runner have different number of states then original one! ({} != {})", new Object[]{beans.size(), sharedRunnerMaps.size()}));
      List stages = new ArrayList(1 + beans.size());
      stages.add(originRuntime);

      for(int i = 0; i < beans.getStages().size(); ++i) {
         StageBean stageBean = beans.get(i);
         Map sharedRunnerMap = (Map)sharedRunnerMaps.get(i);
         stages.add(createAndInitializeStageRuntime(stageLib, pipelineConf, pipelineBean, stageBean, runner, stageInfos, true, pipelineName, rev, userContext, configuration, runnerId, sharedRunnerMap, startTime, blobStore, lineagePublisherTask, false, statsCollector));
      }

      return new PipeRunner(pipelineName, rev, runnerId, runner.getMetrics(), createPipes(pipelineName, rev, stages, runner, observer));
   }

   private static ExecutionMode getExecutionMode(PipelineConfiguration pipelineConf) {
      Config executionModeConfig = (Config)Utils.checkNotNull(pipelineConf.getConfiguration("executionMode"), "executionMode");
      String executionMode = executionModeConfig.getValue().toString();
      Utils.checkState(executionMode != null && !executionMode.isEmpty(), "Execution mode cannot be null or empty");
      return ExecutionMode.valueOf(executionMode);
   }

   private static DeliveryGuarantee getDeliveryGuarantee(PipelineConfiguration pipelineConf) {
      Config deliveryGuaranteeConfig = (Config)Utils.checkNotNull(pipelineConf.getConfiguration("deliveryGuarantee"), "deliveryGuarantee");
      String deliveryGuarantee = deliveryGuaranteeConfig.getValue().toString();
      Utils.checkState(deliveryGuarantee != null && !deliveryGuarantee.isEmpty(), "Delivery guarantee cannot be null or empty");
      return DeliveryGuarantee.valueOf(deliveryGuarantee);
   }

   private static List createPipes(String pipelineName, String rev, List stages, PipelineRunner runner, Observer observer) throws PipelineRuntimeException {
      LaneResolver laneResolver = new LaneResolver(stages);
      ImmutableList.Builder pipesBuilder = ImmutableList.builder();
      int idx = -1;
      Iterator var8 = stages.iterator();

      while(var8.hasNext()) {
         StageRuntime stage = (StageRuntime)var8.next();
         ++idx;
         Pipe pipe;
         switch (stage.getDefinition().getType()) {
            case SOURCE:
               pipe = new ObserverPipe(stage, laneResolver.getObserverInputLanes(idx), laneResolver.getObserverOutputLanes(idx), observer);
               pipesBuilder.add(pipe);
               pipe = new MultiplexerPipe(stage, laneResolver.getMultiplexerInputLanes(idx), laneResolver.getMultiplexerOutputLanes(idx));
               pipesBuilder.add(pipe);
               break;
            case PROCESSOR:
               pipe = new StagePipe(pipelineName, rev, stage, laneResolver.getStageInputLanes(idx), laneResolver.getStageOutputLanes(idx), laneResolver.getStageEventLanes(idx), runner.getMetricRegistryJson());
               pipesBuilder.add(pipe);
               pipe = new ObserverPipe(stage, laneResolver.getObserverInputLanes(idx), laneResolver.getObserverOutputLanes(idx), observer);
               pipesBuilder.add(pipe);
               pipe = new MultiplexerPipe(stage, laneResolver.getMultiplexerInputLanes(idx), laneResolver.getMultiplexerOutputLanes(idx));
               pipesBuilder.add(pipe);
               break;
            case EXECUTOR:
            case TARGET:
               pipe = new StagePipe(pipelineName, rev, stage, laneResolver.getStageInputLanes(idx), laneResolver.getStageOutputLanes(idx), laneResolver.getStageEventLanes(idx), runner.getMetricRegistryJson());
               pipesBuilder.add(pipe);
               if (stage.getConfiguration().getEventLanes().size() > 0) {
                  pipe = new ObserverPipe(stage, laneResolver.getObserverInputLanes(idx), laneResolver.getObserverOutputLanes(idx), observer);
                  pipesBuilder.add(pipe);
                  pipe = new MultiplexerPipe(stage, laneResolver.getMultiplexerInputLanes(idx), laneResolver.getMultiplexerOutputLanes(idx));
                  pipesBuilder.add(pipe);
               }
               break;
            default:
               throw new IllegalStateException("Unexpected DefinitionType " + stage.getDefinition().getType());
         }
      }

      return pipesBuilder.build();
   }

   public static StageRuntime createAndInitializeStageRuntime(StageLibraryTask stageLib, PipelineConfiguration pipelineConfiguration, PipelineBean pipelineBean, StageBean stageBean, PipelineRunner pipelineRunner, List stageInfos, boolean addToStageInfos, String pipelineName, String pipelineRev, UserContext userContext, Configuration configuration, int runnerId, Map runnerSharedMap, long startTime, BlobStoreTask blobStore, LineagePublisherTask lineagePublisherTask, boolean isErrorStage, StatsCollector statsCollector) {
      EmailSender emailSender = new EmailSender(configuration);
      Map services = new HashMap();
      Iterator var21 = stageBean.getServices().iterator();

      while(var21.hasNext()) {
         ServiceBean serviceBean = (ServiceBean)var21.next();
         ServiceRuntime runtime = new ServiceRuntime(pipelineBean, serviceBean);
         runtime.setContext(new ServiceContext(configuration, pipelineBean.getConfig().constants, emailSender, pipelineRunner.getMetrics(), pipelineName, pipelineRev, runnerId, stageBean.getConfiguration().getInstanceName(), runtime, serviceBean.getDefinition().getClassName(), pipelineRunner.getRuntimeInfo().getResourcesDir()));
         services.put(serviceBean.getDefinition().getProvides(), runtime);
      }

      List preInterceptors = new ArrayList();
      Iterator var27 = stageBean.getPreInterceptors().iterator();

      while(var27.hasNext()) {
         InterceptorBean interceptorBean = (InterceptorBean)var27.next();
         InterceptorRuntime interceptorRuntime = new InterceptorRuntime(InterceptorType.PRE_STAGE, interceptorBean);
         interceptorRuntime.setContext(new InterceptorContext(InterceptorType.PRE_STAGE, blobStore, configuration, stageBean.getConfiguration().getInstanceName(), interceptorBean.getMetricName(), stageLib, pipelineName, pipelineConfiguration.getTitle(), pipelineRev, pipelineRunner.getRuntimeInfo().getId(), pipelineRunner.isPreview(), userContext, pipelineRunner.getMetrics(), getExecutionMode(pipelineConfiguration), getDeliveryGuarantee(pipelineConfiguration), pipelineRunner.getBuildInfo(), pipelineRunner.getRuntimeInfo(), emailSender, startTime, new LineagePublisherDelegator.TaskDelegator(lineagePublisherTask)));
         preInterceptors.add(interceptorRuntime);
      }

      List postInterceptors = new ArrayList();
      Iterator var30 = stageBean.getPostInterceptors().iterator();

      while(var30.hasNext()) {
         InterceptorBean interceptorBean = (InterceptorBean)var30.next();
         InterceptorRuntime interceptorRuntime = new InterceptorRuntime(InterceptorType.POST_STAGE, interceptorBean);
         interceptorRuntime.setContext(new InterceptorContext(InterceptorType.POST_STAGE, blobStore, configuration, stageBean.getConfiguration().getInstanceName(), interceptorBean.getMetricName(), stageLib, pipelineName, pipelineConfiguration.getTitle(), pipelineRev, pipelineRunner.getRuntimeInfo().getId(), pipelineRunner.isPreview(), userContext, pipelineRunner.getMetrics(), getExecutionMode(pipelineConfiguration), getDeliveryGuarantee(pipelineConfiguration), pipelineRunner.getBuildInfo(), pipelineRunner.getRuntimeInfo(), emailSender, startTime, new LineagePublisherDelegator.TaskDelegator(lineagePublisherTask)));
         postInterceptors.add(interceptorRuntime);
      }

      AntennaDoctor antennaDoctor = AntennaDoctor.getInstance();
      AntennaDoctorStageContext antennaDoctorContext = null;
      if (antennaDoctor != null) {
         antennaDoctorContext = antennaDoctor.getContext().forStage(stageBean.getDefinition(), stageBean.getConfiguration(), pipelineConfiguration);
      }

      StageRuntime stageRuntime = new StageRuntime(pipelineBean, stageBean, services.values(), preInterceptors, postInterceptors, antennaDoctor, antennaDoctorContext);
      if (addToStageInfos) {
         stageInfos.add(stageRuntime.getInfo());
      }

      stageRuntime.setContext(new StageContext(pipelineName, pipelineConfiguration.getTitle(), pipelineConfiguration.getDescription(), pipelineRev, pipelineConfiguration.getMetadata(), Collections.unmodifiableList(stageInfos), userContext, stageRuntime.getDefinition().getType(), runnerId, pipelineRunner.isPreview(), pipelineRunner.getMetrics(), stageRuntime.getDefinition().getConfigDefinitions(), stageRuntime.getOnRecordError(), stageRuntime.getConfiguration().getOutputLanes(), stageRuntime.getConstants(), stageRuntime.getInfo(), getExecutionMode(pipelineConfiguration), getDeliveryGuarantee(pipelineConfiguration), pipelineRunner.getBuildInfo(), pipelineRunner.getRuntimeInfo(), emailSender, configuration, runnerSharedMap, startTime, new LineagePublisherDelegator.TaskDelegator(lineagePublisherTask), services, isErrorStage, antennaDoctor, antennaDoctorContext, statsCollector, stageRuntime.getDefinition().getRecordsByRef(), stageRuntime.getDefinition().getExplorerSchema()));
      return stageRuntime;
   }

   public String toString() {
      Set instances = new LinkedHashSet();
      ((PipeRunner)this.pipes.get(0)).forEach("", (pipe) -> {
         instances.add(pipe.getStage().getInfo().getInstanceName());
      });
      String observerName = this.observer != null ? this.observer.getClass().getSimpleName() : null;
      return Utils.format("Pipeline[source='{}' stages='{}' runner='{}' observer='{}']", new Object[]{this.originPipe.getStage().getInfo().getInstanceName(), instances, this.runner.getClass().getSimpleName(), observerName});
   }

   private Record createStartEvent() {
      Preconditions.checkState(this.startEventStage != null, "Start Event Stage is not set!");
      EventRecord eventRecord = new EventRecordImpl("pipeline-start", 1, this.startEventStage.getInfo().getInstanceName(), "", (byte[])null, null);
      Map rootField = new LinkedHashMap();
      rootField.put("user", Field.create(Type.STRING, this.userContext.getUser()));
      rootField.put("pipelineId", Field.create(Type.STRING, this.name));
      rootField.put("pipelineTitle", Field.create(Type.STRING, this.pipelineConf.getTitle()));
      if (this.controlHubJobId != null) {
         rootField.put("jobId", Field.create(this.controlHubJobId));
         rootField.put("jobName", Field.create(this.controlHubJobName));
      }

      Map parameters = new LinkedHashMap();
      if (this.runtimeParameters != null) {
         Iterator var4 = this.runtimeParameters.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            parameters.put((String)entry.getKey(), Field.create(Type.STRING, entry.getValue().toString()));
         }
      }

      rootField.put("parameters", Field.create(parameters));
      eventRecord.set(Field.create(rootField));
      return eventRecord;
   }

   private Record createStopEvent(PipelineStopReason stopReason) {
      Preconditions.checkState(this.stopEventStage != null, "Stop Event Stage is not set!");
      EventRecord eventRecord = new EventRecordImpl("pipeline-stop", 1, this.stopEventStage.getInfo().getInstanceName(), "", (byte[])null, null);
      Map rootField = new LinkedHashMap();
      rootField.put("reason", Field.create(Type.STRING, stopReason.name()));
      rootField.put("pipelineId", Field.create(Type.STRING, this.name));
      rootField.put("pipelineTitle", Field.create(Type.STRING, this.pipelineConf.getTitle()));
      if (this.controlHubJobId != null) {
         rootField.put("jobId", Field.create(this.controlHubJobId));
         rootField.put("jobName", Field.create(this.controlHubJobName));
      }

      eventRecord.set(Field.create(rootField));
      return eventRecord;
   }

   private LineageEvent createLineageEvent(LineageEventType type, String partURL) {
      if (!type.isFrameworkOnly()) {
         throw new IllegalArgumentException(Utils.format(ContainerError.CONTAINER_01402.getMessage(), new Object[]{type.getLabel()}));
      } else {
         return new LineageEventImpl(type, this.pipelineConf.getTitle(), this.userContext.getUser(), this.startTime, this.pipelineConf.getPipelineId(), this.runner.getRuntimeInfo().getId(), partURL + "/collector/pipeline/" + this.pipelineConf.getPipelineId(), "Framework", this.pipelineConf.getDescription(), this.rev, this.pipelineConf.getMetadata(), this.pipelineBean.getConfig().constants);
      }
   }

   // $FF: synthetic method
   Pipeline(StageLibraryTask x0, String x1, String x2, Configuration x3, PipelineConfiguration x4, PipelineBean x5, SourcePipe x6, List x7, Observer x8, BadRecordsHandler x9, PipelineRunner x10, ResourceControlledScheduledExecutor x11, StatsAggregationHandler x12, ResourceControlledScheduledExecutor x13, List x14, UserContext x15, List x16, Map x17, long x18, BlobStoreTask x19, LineagePublisherTask x20, StatsCollector x21, InterceptorCreatorContextBuilder x22, StageRuntime x23, StageRuntime x24, Map x25, Object x26) {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10, x11, x12, x13, x14, x15, x16, x17, x18, x19, x20, x21, x22, x23, x24, x25);
   }

   public static class Builder {
      private final StageLibraryTask stageLib;
      private final Configuration configuration;
      private final String name;
      private final String pipelineName;
      private final String rev;
      private final UserContext userContext;
      private final PipelineConfiguration pipelineConf;
      private final long startTime;
      private final BlobStoreTask blobStore;
      private final LineagePublisherTask lineagePublisherTask;
      private final InterceptorCreatorContextBuilder interceptorCreatorContextBuilder;
      private final StatsCollector statsCollector;
      private Observer observer;
      private final ResourceControlledScheduledExecutor scheduledExecutor = null;
      private final Map connections;
      private List errors;

      public Builder(StageLibraryTask stageLib, Configuration configuration, RuntimeInfo runtimeInfo, String name, String pipelineName, String rev, UserContext userContext, PipelineConfiguration pipelineConf, long startTime, BlobStoreTask blobStore, LineagePublisherTask lineagePublisherTask, StatsCollector statsCollector, List interceptorConfs, Map connections) {
         this.stageLib = stageLib;
         this.name = name;
         this.pipelineName = pipelineName;
         this.rev = rev;
         this.userContext = userContext;
         this.configuration = configuration;
         this.pipelineConf = pipelineConf;
         this.errors = Collections.emptyList();
         this.startTime = startTime;
         this.blobStore = blobStore;
         this.lineagePublisherTask = lineagePublisherTask;
         this.statsCollector = statsCollector;
         this.interceptorCreatorContextBuilder = new InterceptorCreatorContextBuilder(blobStore, configuration, interceptorConfs);
         PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
         this.connections = connections;
      }

      public Builder setObserver(Observer observer) {
         this.observer = observer;
         return this;
      }

      public Pipeline build(PipelineRunner runner) throws PipelineRuntimeException {
         return this.build(runner, null);
      }

      public Pipeline build(PipelineRunner runner, Map runtimeParameters) throws PipelineRuntimeException {
         Pipeline pipeline = null;
         this.errors = new ArrayList();
         List stageInfos = new ArrayList();
         PipelineBean pipelineBean = PipelineBeanCreator.get().create(true, this.stageLib, this.pipelineConf, this.interceptorCreatorContextBuilder, this.errors, runtimeParameters, this.userContext.getUser(), this.connections);
         List pipes = new ArrayList();
         List runnerSharedMaps = new ArrayList();
         if (pipelineBean != null) {
            StageRuntime originRuntime = Pipeline.createAndInitializeStageRuntime(this.stageLib, this.pipelineConf, pipelineBean, pipelineBean.getOrigin(), runner, stageInfos, true, this.pipelineName, this.rev, this.userContext, this.configuration, 0, new ConcurrentHashMap(), this.startTime, this.blobStore, this.lineagePublisherTask, false, this.statsCollector);
            SourcePipe originPipe = this.createOriginPipe(originRuntime, runner);
            Iterator var12 = pipelineBean.getPipelineStageBeans().getStages().iterator();

            while(var12.hasNext()) {
               StageBean ignore = (StageBean)var12.next();
               runnerSharedMaps.add(new ConcurrentHashMap());
            }

            pipes.add(Pipeline.createSourceLessRunner(this.stageLib, this.pipelineName, this.rev, this.configuration, this.pipelineConf, runner, stageInfos, this.userContext, pipelineBean, originRuntime, 0, pipelineBean.getPipelineStageBeans(), this.observer, this.scheduledExecutor, runnerSharedMaps, this.startTime, this.blobStore, this.lineagePublisherTask, this.statsCollector));
            BadRecordsHandler badRecordsHandler = null;
            if (pipelineBean.getErrorStage() != null) {
               StageRuntime errorStage = Pipeline.createAndInitializeStageRuntime(this.stageLib, this.pipelineConf, pipelineBean, pipelineBean.getErrorStage(), runner, stageInfos, false, this.pipelineName, this.rev, this.userContext, this.configuration, 0, new ConcurrentHashMap(), this.startTime, this.blobStore, this.lineagePublisherTask, true, this.statsCollector);
               badRecordsHandler = new BadRecordsHandler(pipelineBean.getConfig().errorRecordPolicy, runner.getRuntimeInfo(), errorStage, this.pipelineName);
            }

            StatsAggregationHandler statsAggregationHandler = null;
            if (pipelineBean.getStatsAggregatorStage() != null) {
               StageRuntime statsAggregator = Pipeline.createAndInitializeStageRuntime(this.stageLib, this.pipelineConf, pipelineBean, pipelineBean.getStatsAggregatorStage(), runner, stageInfos, false, this.pipelineName, this.rev, this.userContext, this.configuration, 0, new ConcurrentHashMap(), this.startTime, this.blobStore, this.lineagePublisherTask, false, this.statsCollector);
               statsAggregationHandler = new StatsAggregationHandler(statsAggregator);
            }

            Preconditions.checkArgument(pipelineBean.getStartEventStages().size() < 2, "Unsupported number of start event stages: " + pipelineBean.getStartEventStages().size());
            Preconditions.checkArgument(pipelineBean.getStopEventStages().size() < 2, "Unsupported number of stop event stages: " + pipelineBean.getStopEventStages().size());
            StageRuntime startEventStageRuntime = null;
            StageRuntime stopEventStageRuntime = null;
            if (pipelineBean.getStartEventStages().size() == 1) {
               startEventStageRuntime = Pipeline.createAndInitializeStageRuntime(this.stageLib, this.pipelineConf, pipelineBean, pipelineBean.getStartEventStages().get(0), runner, stageInfos, false, this.pipelineName, this.rev, this.userContext, this.configuration, 0, new ConcurrentHashMap(), this.startTime, this.blobStore, this.lineagePublisherTask, false, this.statsCollector);
            }

            if (pipelineBean.getStopEventStages().size() == 1) {
               stopEventStageRuntime = Pipeline.createAndInitializeStageRuntime(this.stageLib, this.pipelineConf, pipelineBean, pipelineBean.getStopEventStages().get(0), runner, stageInfos, false, this.pipelineName, this.rev, this.userContext, this.configuration, 0, new ConcurrentHashMap(), this.startTime, this.blobStore, this.lineagePublisherTask, false, this.statsCollector);
            }

            try {
               pipeline = new Pipeline(this.stageLib, this.name, this.rev, this.configuration, this.pipelineConf, pipelineBean, originPipe, pipes, this.observer, badRecordsHandler, runner, this.scheduledExecutor, statsAggregationHandler, this.scheduledExecutor, stageInfos, this.userContext, runnerSharedMaps, runtimeParameters, this.startTime, this.blobStore, this.lineagePublisherTask, this.statsCollector, this.interceptorCreatorContextBuilder, startEventStageRuntime, stopEventStageRuntime, this.connections);
            } catch (Exception var18) {
               String msg = "Can't instantiate pipeline: " + var18;
               Pipeline.LOG.error(msg, var18);
               throw new PipelineRuntimeException(ContainerError.CONTAINER_0151, new Object[]{msg, var18});
            }
         }

         return pipeline;
      }

      public List getIssues() {
         return this.errors;
      }

      private SourcePipe createOriginPipe(StageRuntime originRuntime, PipelineRunner runner) {
         LaneResolver laneResolver = new LaneResolver(ImmutableList.of(originRuntime));
         return new SourcePipe(this.pipelineName, this.rev, originRuntime, laneResolver.getStageInputLanes(0), laneResolver.getStageOutputLanes(0), laneResolver.getStageEventLanes(0), this.statsCollector, runner.getMetricRegistryJson());
      }
   }
}
