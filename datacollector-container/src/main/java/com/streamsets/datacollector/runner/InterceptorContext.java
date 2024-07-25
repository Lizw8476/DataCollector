package com.streamsets.datacollector.runner;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.streamsets.datacollector.blobstore.BlobStoreRuntime;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.lineage.LineagePublisherDelegator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.BlobStore;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator;
import java.security.AccessController;
import java.security.PrivilegedAction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Function;

public class InterceptorContext implements Interceptor.Context {
   private static final String CUSTOM_METRICS_PREFIX = "interceptor.custom.";
   private final InterceptorCreator.InterceptorType type;
   private final StageLibraryTask stageLibrary;
   private final String pipelineId;
   private final String pipelineTitle;
   private final String rev;
   private final String sdcId;
   private final Stage.UserContext userContext;
   private final boolean isPreview;
   private final MetricRegistry metrics;
   private final ExecutionMode executionMode;
   private final DeliveryGuarantee deliveryGuarantee;
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final EmailSender emailSender;
   private final long startTime;
   private final LineagePublisherDelegator lineagePublisherDelegator;
   private final BlobStore blobStore;
   private final Configuration configuration;
   private final String stageInstanceName;
   private final String metricName;
   private boolean allowCreateStage = false;
   private List issues = new ArrayList();
   private List stageRuntimes = new ArrayList();
   private final ClassLoader containerClassLoader = Thread.currentThread().getContextClassLoader();

   public void setAllowCreateStage(boolean allowCreateStage) {
      this.allowCreateStage = allowCreateStage;
   }

   public List getIssues() {
      return this.issues;
   }

   public List getStageRuntimes() {
      return Collections.unmodifiableList(this.stageRuntimes);
   }

   public InterceptorContext(InterceptorCreator.InterceptorType type, BlobStore blobStore, Configuration configuration, String stageInstanceName, String metricName, StageLibraryTask stageLibrary, String pipelineId, String pipelineTitle, String rev, String sdcId, boolean isPreview, Stage.UserContext userContext, MetricRegistry metrics, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee, BuildInfo buildInfo, RuntimeInfo runtimeInfo, EmailSender emailSender, long startTime, LineagePublisherDelegator lineagePublisherDelegator) {
      this.type = type;
      this.blobStore = new BlobStoreRuntime(this.containerClassLoader, blobStore);
      this.configuration = configuration;
      this.stageInstanceName = stageInstanceName;
      this.metricName = metricName;
      this.stageLibrary = stageLibrary;
      this.pipelineId = pipelineId;
      this.pipelineTitle = pipelineTitle;
      this.sdcId = sdcId;
      this.isPreview = isPreview;
      this.rev = rev;
      this.userContext = userContext;
      this.metrics = metrics;
      this.executionMode = executionMode;
      this.deliveryGuarantee = deliveryGuarantee;
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.emailSender = emailSender;
      this.startTime = startTime;
      this.lineagePublisherDelegator = lineagePublisherDelegator;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public String getRev() {
      return this.rev;
   }

   public String getStageInstanceName() {
      return this.stageInstanceName;
   }

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public Timer createTimer(String name) {
      return MetricsConfigurator.createStageTimer(this.getMetrics(), this.createMetricName(name), this.pipelineId, this.rev);
   }

   public Timer getTimer(String name) {
      return MetricsConfigurator.getTimer(this.getMetrics(), this.createMetricName(name));
   }

   public Meter createMeter(String name) {
      return MetricsConfigurator.createStageMeter(this.getMetrics(), this.createMetricName(name), this.pipelineId, this.rev);
   }

   public Meter getMeter(String name) {
      return MetricsConfigurator.getMeter(this.getMetrics(), this.createMetricName(name));
   }

   public Counter createCounter(String name) {
      return MetricsConfigurator.createStageCounter(this.getMetrics(), this.createMetricName(name), this.pipelineId, this.rev);
   }

   public Counter getCounter(String name) {
      return MetricsConfigurator.getCounter(this.getMetrics(), this.createMetricName(name));
   }

   public Histogram createHistogram(String name) {
      return MetricsConfigurator.createStageHistogram5Min(this.getMetrics(), this.createMetricName(name), this.pipelineId, this.rev);
   }

   public Histogram getHistogram(String name) {
      return MetricsConfigurator.getHistogram(this.getMetrics(), this.createMetricName(name));
   }

   public Gauge createGauge(String name) {
      return MetricsConfigurator.createStageGauge(this.getMetrics(), this.createMetricName(name), null, this.pipelineId, this.rev);
   }

   public Gauge createGauge(String name, Comparator comparator) {
      return MetricsConfigurator.createStageGauge(this.getMetrics(), this.createMetricName(name), comparator, this.pipelineId, this.rev);
   }

   public Gauge getGauge(String name) {
      return MetricsConfigurator.getGauge(this.getMetrics(), this.createMetricName(name));
   }

   private String createMetricName(String name) {
      return "interceptor.custom." + this.type.name() + "." + this.stageInstanceName + "." + this.metricName + "." + name;
   }

   public ConfigIssue createConfigIssue(ErrorCode errorCode, Object... args) {
      Preconditions.checkNotNull(errorCode, "errorCode cannot be null");
      args = args != null ? (Object[])args.clone() : ProtoContext.NULL_ONE_ARG;
      return new ProtoContext.ConfigIssueImpl(this.stageInstanceName, null, null, null, errorCode, args);
   }

   public String getConfig(String configName) {
      return this.configuration.get(configName, null);
   }

   public com.streamsets.pipeline.api.Configuration getConfiguration() {
      return this.configuration;
   }

   public BlobStore getBlobStore() {
      return this.blobStore;
   }

   public Object createStage(String jsonDefinition, Class klass) {
      if (!this.allowCreateStage) {
         throw new IllegalStateException("Method createStage can only be called during initialization phase!");
      } else if (!DetachedStageRuntime.supports(klass)) {
         throw new IllegalArgumentException("This runtime does not support " + klass.getName());
      } else {
         ClassLoader interceptorClassLoader = Thread.currentThread().getContextClassLoader();
         return AccessController.doPrivileged((PrivilegedAction) () -> {
            DetachedStageRuntime stageRuntime;
            try {
               Thread.currentThread().setContextClassLoader(this.containerClassLoader);
               if (!Strings.isNullOrEmpty(jsonDefinition)) {
                  stageRuntime = DetachedStage.get().createDetachedStage(jsonDefinition, this.stageLibrary, this.pipelineId, this.pipelineTitle, this.rev, this.userContext, this.metrics, this.executionMode, this.deliveryGuarantee, this.buildInfo, this.runtimeInfo, this.emailSender, this.configuration, this.startTime, this.lineagePublisherDelegator, klass, this.issues);
                  List localIssues;
                  if (stageRuntime == null) {
                     localIssues = null;
                     return localIssues;
                  }

                  this.stageRuntimes.add(stageRuntime);
                  localIssues = stageRuntime.runInit();
                  DetachedStageRuntime var6;
                  if (!localIssues.isEmpty()) {
                     this.issues.addAll(localIssues);
                     var6 = null;
                     return var6;
                  }

                  var6 = stageRuntime;
                  return var6;
               }

               stageRuntime = null;
            } finally {
               Thread.currentThread().setContextClassLoader(interceptorClassLoader);
            }

            return stageRuntime;
         });
      }
   }

   public boolean isPreview() {
      return this.isPreview;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public Object localIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      throw new UnsupportedOperationException();
   }

   public Object remoteIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      throw new UnsupportedOperationException();
   }
}
