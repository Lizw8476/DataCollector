package com.streamsets.datacollector.execution.preview.sync;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.el.JobEL;
import com.streamsets.datacollector.el.PipelineEL;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.execution.PreviewOutput;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.PreviewerListener;
import com.streamsets.datacollector.execution.RawPreview;
import com.streamsets.datacollector.execution.preview.common.PreviewError;
import com.streamsets.datacollector.execution.preview.common.PreviewOutputImpl;
import com.streamsets.datacollector.execution.preview.common.RawPreviewImpl;
import com.streamsets.datacollector.execution.runner.common.PipelineStopReason;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import com.streamsets.datacollector.runner.UserContext;
import com.streamsets.datacollector.runner.preview.PreviewPipeline;
import com.streamsets.datacollector.runner.preview.PreviewPipelineBuilder;
import com.streamsets.datacollector.runner.preview.PreviewPipelineOutput;
import com.streamsets.datacollector.runner.preview.PreviewPipelineRunner;
import com.streamsets.datacollector.runner.preview.PreviewSourceOffsetTracker;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.pipeline.api.RawSourcePreviewer;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import dagger.ObjectGraph;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.inject.Inject;
import javax.ws.rs.core.MultivaluedMap;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.BoundedInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SyncPreviewer implements Previewer {
   private static final Logger LOG = LoggerFactory.getLogger(SyncPreviewer.class);
   private static final String MAX_SOURCE_PREVIEW_SIZE_KEY = "preview.maxSourcePreviewSize";
   private static final int MAX_SOURCE_PREVIEW_SIZE_DEFAULT = 4096;
   private final String id;
   private final UserContext userContext;
   private final String name;
   private final String rev;
   private final Map<String, ConnectionConfiguration> connections;
   private final PreviewerListener previewerListener;
   private final List<PipelineStartEvent.InterceptorConfiguration> interceptorConfs;
   private final Function afterActionsFunction;
   @Inject
   Configuration configuration;
   @Inject
   StageLibraryTask stageLibrary;
   @Inject
   PipelineStoreTask pipelineStore;
   @Inject
   RuntimeInfo runtimeInfo;
   @Inject
   BuildInfo buildInfo;
   @Inject
   BlobStoreTask blobStoreTask;
   @Inject
   LineagePublisherTask lineagePublisherTask;
   @Inject
   StatsCollector statsCollector;
   private volatile PreviewStatus previewStatus;
   private volatile PreviewOutput previewOutput;
   private volatile PreviewPipeline previewPipeline;
   private volatile boolean timingOut = false;

   public SyncPreviewer(
           String id,
           String user,
           String name,
           String rev,
           PreviewerListener previewerListener,
           ObjectGraph objectGraph,
           List<PipelineStartEvent.InterceptorConfiguration> interceptorConfs,
           Function<Object, Void> afterActionsFunction,
           Map<String, ConnectionConfiguration> connections
   ) {
      objectGraph.inject(this);
      this.id = id;
      boolean aliasNameEnabled = this.configuration.get("dpm.alias.name.enabled", false);
      this.userContext = new UserContext(user, this.runtimeInfo.isDPMEnabled(), aliasNameEnabled, Collections.emptyList(), null);
      this.name = name;
      this.rev = rev;
      this.previewerListener = previewerListener;
      this.previewStatus = PreviewStatus.CREATED;
      this.interceptorConfs = interceptorConfs;
      this.afterActionsFunction = afterActionsFunction;
      this.connections = connections;
   }

   public String getId() {
      return this.id;
   }

   public String getName() {
      return this.name;
   }

   public String getRev() {
      return this.rev;
   }

   public List getInterceptorConfs() {
      return this.interceptorConfs;
   }

   public Map getConnections() {
      return this.connections;
   }

   public Pipeline getRawPipeline() throws PipelineException {
      return this.buildPreviewPipeline(0, 0, null, false, true, false).getPipeline();
   }

   public void validateConfigs(long timeoutMillis) throws PipelineException {
      this.changeState(PreviewStatus.VALIDATING, null);

      try {
         this.previewPipeline = this.buildPreviewPipeline(0, 0, null, false, true, false);
         List<Issue> stageIssues = this.previewPipeline.validateConfigs();
         PreviewStatus status = stageIssues.isEmpty() ? PreviewStatus.VALID : PreviewStatus.INVALID;
         this.changeState(status, new PreviewOutputImpl(status, new Issues(stageIssues), (List)null));
      } catch (PipelineRuntimeException var10) {
         if (var10.getErrorCode() != ContainerError.CONTAINER_0165) {
            this.changeState(PreviewStatus.VALIDATION_ERROR, new PreviewOutputImpl(PreviewStatus.VALIDATION_ERROR, var10));
            throw var10;
         }

         this.changeState(PreviewStatus.INVALID, new PreviewOutputImpl(PreviewStatus.INVALID, var10.getIssues(), var10));
      } catch (PipelineStoreException var11) {
         this.changeState(PreviewStatus.VALIDATION_ERROR, new PreviewOutputImpl(PreviewStatus.VALIDATION_ERROR, var11));
         throw var11;
      } catch (Throwable var12) {
         this.changeState(PreviewStatus.VALIDATION_ERROR, new PreviewOutputImpl(PreviewStatus.VALIDATION_ERROR, var12));
         throw new PipelineException(PreviewError.PREVIEW_0003, new Object[]{var12.toString(), var12});
      } finally {
         PipelineEL.unsetConstantsInContext();
         JobEL.unsetConstantsInContext();
      }

   }

   public RawPreview getRawSource(int maxLength, MultivaluedMap<String, String> previewParams) throws PipelineException {
      this.changeState(PreviewStatus.RUNNING, null);
      int bytesToRead = this.configuration.get("preview.maxSourcePreviewSize", 4096);
      bytesToRead = Math.min(bytesToRead, maxLength);
      PipelineConfiguration pipelineConf = this.pipelineStore.load(this.name, this.rev);
      if (pipelineConf.getStages().isEmpty()) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0159, new Object[]{this.name});
      } else {
         StageDefinition sourceStageDef = this.getSourceStageDef(pipelineConf);
         RawSourcePreviewer rawSourcePreviewer = this.createRawSourcePreviewer(sourceStageDef, previewParams);
         ClassLoader classLoader = sourceStageDef.getStageClassLoader();
         ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();

         RawPreviewImpl rawPreview;
         try {
            Thread.currentThread().setContextClassLoader(classLoader);
            BoundedInputStream bIn = new BoundedInputStream(rawSourcePreviewer.preview(bytesToRead), (long)bytesToRead);

            try {
               rawPreview = new RawPreviewImpl(IOUtils.toString(bIn), rawSourcePreviewer.getMimeType());
            } catch (Throwable var19) {
               try {
                  bIn.close();
               } catch (Throwable var18) {
                  var19.addSuppressed(var18);
               }

               throw var19;
            }

            bIn.close();
         } catch (IOException var20) {
            throw new PipelineRuntimeException(PreviewError.PREVIEW_0003, new Object[]{var20.toString(), var20});
         } finally {
            Thread.currentThread().setContextClassLoader(contextClassLoader);
         }

         this.changeState(PreviewStatus.FINISHED, null);
         return rawPreview;
      }
   }

   public void start(int batches, int batchSize, boolean skipTargets, boolean skipLifecycleEvents, String stopStage, List stagesOverride, long timeoutMillis, boolean testOrigin) throws PipelineException {
      this.changeState(PreviewStatus.RUNNING, null);

      try {
         try {
            this.previewPipeline = this.buildPreviewPipeline(batches, batchSize, stopStage, skipTargets, skipLifecycleEvents, testOrigin);
            PreviewPipelineOutput output = this.previewPipeline.run(stagesOverride);
            this.changeState(PreviewStatus.FINISHED, new PreviewOutputImpl(PreviewStatus.FINISHED, output.getIssues(), output.getBatchesOutput()));
            return;
         } catch (PipelineRuntimeException var25) {
            if (this.timingOut) {
               LOG.debug("Ignoring exception during time out {}", var25.toString(), var25);
               return;
            }

            if (var25.getErrorCode() != ContainerError.CONTAINER_0165) {
               this.changeState(PreviewStatus.RUN_ERROR, new PreviewOutputImpl(PreviewStatus.RUN_ERROR, var25.getIssues(), var25));
               throw var25;
            }

            this.changeState(PreviewStatus.INVALID, new PreviewOutputImpl(PreviewStatus.INVALID, var25.getIssues(), var25));
            return;
         } catch (PipelineStoreException var26) {
            if (!this.timingOut) {
               this.changeState(PreviewStatus.RUN_ERROR, new PreviewOutputImpl(PreviewStatus.RUN_ERROR, var26));
               throw var26;
            }

            LOG.debug("Ignoring exception during time out {}", var26.toString(), var26);
            return;
         } catch (Throwable var27) {
            if (!this.timingOut) {
               this.changeState(PreviewStatus.RUN_ERROR, new PreviewOutputImpl(PreviewStatus.RUN_ERROR, var27));
               throw new PipelineException(PreviewError.PREVIEW_0003, new Object[]{var27.toString(), var27});
            }
            LOG.debug("Ignoring exception during time out {}", var27.toString(), var27);
         }

      } finally {
         if (this.previewPipeline != null) {
            try {
               this.previewPipeline.destroy(PipelineStopReason.FINISHED);
            } catch (StageException var24) {
               throw new PipelineException(PreviewError.PREVIEW_0003, new Object[]{var24.toString(), var24});
            }

            this.previewPipeline = null;
         }

         PipelineEL.unsetConstantsInContext();
         JobEL.unsetConstantsInContext();
      }

   }

   public void stop() {
      if (this.previewStatus.isActive()) {
         this.changeState(PreviewStatus.CANCELLING, null);
      }

      this.destroyPipeline(PipelineStopReason.USER_ACTION);
      if (this.previewStatus == PreviewStatus.CANCELLING) {
         this.changeState(PreviewStatus.CANCELLED, null);
      }

      PipelineEL.unsetConstantsInContext();
      JobEL.unsetConstantsInContext();
      this.runAfterActionsIfNecessary();
   }

   public void runAfterActionsIfNecessary() {
      if (this.afterActionsFunction != null) {
         Object ignored = this.afterActionsFunction.apply(this);
         if (LOG.isTraceEnabled()) {
            LOG.trace("Return value from afterActionsFunction: {}", ignored);
         }
      }

   }

   public void prepareForTimeout() {
      this.timingOut = true;
   }

   public void timeout() {
      if (this.previewStatus.isActive()) {
         this.changeState(PreviewStatus.TIMING_OUT, null);
      }

      this.destroyPipeline(PipelineStopReason.FAILURE);
      if (this.previewStatus == PreviewStatus.TIMING_OUT) {
         this.changeState(PreviewStatus.TIMED_OUT, null);
      }

      PipelineEL.unsetConstantsInContext();
      JobEL.unsetConstantsInContext();
   }

   private void destroyPipeline(PipelineStopReason reason) {
      if (this.previewPipeline != null) {
         try {
            this.previewPipeline.destroy(reason);
         } catch (PipelineRuntimeException | StageException var3) {
            LOG.error("Error destroying pipeline", var3);
         }

         this.previewPipeline = null;
      }
   }

   public boolean waitForCompletion(long timeoutMillis) {
      return true;
   }

   public PreviewStatus getStatus() {
      return this.previewStatus;
   }

   public PreviewOutput getOutput() {
      if (!this.previewStatus.isActive()) {
         this.previewerListener.outputRetrieved(this.id);
         return this.previewOutput;
      } else {
         return null;
      }
   }

   @VisibleForTesting
   PreviewPipeline buildPreviewPipeline(int batches, int batchSize, String endStageInstanceName, boolean skipTargets, boolean skipLifecycleEvents, boolean testOrigin) throws PipelineException {
      int maxBatchSize = this.configuration.get("preview.maxBatchSize", 1000);
      batchSize = Math.min(maxBatchSize, batchSize);
      int maxBatches = this.configuration.get("preview.maxBatches", 10);
      PipelineConfiguration pipelineConf = this.pipelineStore.load(this.name, this.rev);
      PipelineEL.setConstantsInContext(pipelineConf, this.userContext, System.currentTimeMillis());
      JobEL.setConstantsInContext(null);
      batches = Math.min(maxBatches, batches);
      SourceOffsetTracker tracker = new PreviewSourceOffsetTracker(Collections.emptyMap());
      PreviewPipelineRunner runner = new PreviewPipelineRunner(this.name, this.rev, this.buildInfo, this.runtimeInfo, tracker, batchSize, batches, skipTargets, skipLifecycleEvents, testOrigin);
      return (new PreviewPipelineBuilder(this.stageLibrary, this.buildInfo, this.configuration, this.runtimeInfo, this.name, this.rev, pipelineConf, endStageInstanceName, this.blobStoreTask, this.lineagePublisherTask, this.statsCollector, testOrigin, this.interceptorConfs, this.connections)).build(this.userContext, runner);
   }

   private RawSourcePreviewer createRawSourcePreviewer(StageDefinition sourceStageDef, MultivaluedMap<String, String> previewParams) throws PipelineRuntimeException {
      RawSourceDefinition rawSourceDefinition = sourceStageDef.getRawSourceDefinition();
      List configDefinitions = rawSourceDefinition.getConfigDefinitions();
      validateParameters(previewParams, configDefinitions);

      Class previewerClass;
      try {
         previewerClass = sourceStageDef.getStageClassLoader().loadClass(sourceStageDef.getRawSourceDefinition().getRawSourcePreviewerClass());
      } catch (ClassNotFoundException var11) {
         try {
            previewerClass = this.getClass().getClassLoader().loadClass(sourceStageDef.getRawSourceDefinition().getRawSourcePreviewerClass());
         } catch (ClassNotFoundException var10) {
            throw new RuntimeException(var10);
         }
      }

      try {
         RawSourcePreviewer rawSourcePreviewer = (RawSourcePreviewer)previewerClass.newInstance();
         Iterator var7 = configDefinitions.iterator();

         while(var7.hasNext()) {
            ConfigDefinition confDef = (ConfigDefinition)var7.next();
            Field f = previewerClass.getField(confDef.getFieldName());
            f.set(rawSourcePreviewer, getValueFromParam(f, (String)((List)previewParams.get(confDef.getName())).get(0)));
         }

         rawSourcePreviewer.setMimeType(rawSourceDefinition.getMimeType());
         return rawSourcePreviewer;
      } catch (InstantiationException | NoSuchFieldException | IllegalAccessException var12) {
         throw new RuntimeException(var12);
      }
   }

   private static Object getValueFromParam(Field field, String stringValue) {
      Class type = field.getType();
      if (String.class.isAssignableFrom(type)) {
         return stringValue;
      } else if (!Integer.class.isAssignableFrom(type) && Integer.TYPE != type) {
         if (!Long.class.isAssignableFrom(type) && Long.TYPE != type) {
            return !Boolean.class.isAssignableFrom(type) && Boolean.TYPE != type ? null : Boolean.parseBoolean(stringValue);
         } else {
            return Long.parseLong(stringValue);
         }
      } else {
         return Integer.parseInt(stringValue);
      }
   }

   private static void validateParameters(MultivaluedMap previewParams, List configDefinitions) throws PipelineRuntimeException {
      List requiredPropertiesNotSet = new ArrayList();
      Iterator var3 = configDefinitions.iterator();

      while(var3.hasNext()) {
         ConfigDefinition confDef = (ConfigDefinition)var3.next();
         if (confDef.isRequired() && !previewParams.containsKey(confDef.getName())) {
            requiredPropertiesNotSet.add(confDef.getName());
         }
      }

      if (!requiredPropertiesNotSet.isEmpty()) {
         StringBuilder sb = new StringBuilder();
         sb.append((String)requiredPropertiesNotSet.get(0));

         for(int i = 1; i < requiredPropertiesNotSet.size(); ++i) {
            sb.append(", ").append((String)requiredPropertiesNotSet.get(i));
         }

         throw new PipelineRuntimeException(ContainerError.CONTAINER_0160, new Object[]{sb.toString()});
      }
   }

   private void changeState(PreviewStatus previewStatus, PreviewOutput previewOutput) {
      this.previewStatus = previewStatus;
      this.previewOutput = previewOutput;
      this.previewerListener.statusChange(this.id, previewStatus);
   }

   private StageDefinition getSourceStageDef(PipelineConfiguration pipelineConf) {
      StageDefinition sourceStageDef = null;
      Iterator var3 = pipelineConf.getStages().iterator();

      while(var3.hasNext()) {
         StageConfiguration stageConf = (StageConfiguration)var3.next();
         StageDefinition stageDefinition = this.stageLibrary.getStage(stageConf.getLibrary(), stageConf.getStageName(), false);
         if (stageDefinition.getType() == StageType.SOURCE) {
            sourceStageDef = stageDefinition;
         }
      }

      return sourceStageDef;
   }
}
