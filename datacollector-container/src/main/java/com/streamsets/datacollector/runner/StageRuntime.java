package com.streamsets.datacollector.runner;

import com.google.common.base.Preconditions;
import com.google.common.collect.Iterables;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBean;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.runner.production.ReportErrorDelegate;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.CreateByRef;
import com.streamsets.pipeline.api.impl.Utils;
import java.security.AccessController;
import java.security.PrivilegedAction;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;

public class StageRuntime implements PushSourceContextDelegate {
   private final PipelineBean pipelineBean;
   private final StageDefinition def;
   private final StageConfiguration conf;
   private final StageBean stageBean;
   private final Stage.Info info;
   private final Collection services;
   private final List preInterceptors;
   private final List postInterceptors;
   private final AntennaDoctor antennaDoctor;
   private final AntennaDoctorStageContext antennaDoctorContext;
   private StageContext context;
   private volatile long runnerThread;
   private PushSourceContextDelegate pushSourceContextDelegate;
   private ReportErrorDelegate reportErrorDelegate;
   private ClassLoader mainClassLoader;

   public StageRuntime(PipelineBean pipelineBean, StageBean stageBean, Collection services, List preInterceptors, List postInterceptors, AntennaDoctor antennaDoctor, AntennaDoctorStageContext antennaDoctorContext) {
      this.pipelineBean = pipelineBean;
      this.def = stageBean.getDefinition();
      this.stageBean = stageBean;
      this.conf = stageBean.getConfiguration();
      final String label = Optional.ofNullable(this.conf.getUiInfo().get("label")).orElse("").toString();
      this.services = services;
      this.preInterceptors = preInterceptors;
      this.postInterceptors = postInterceptors;
      this.antennaDoctor = antennaDoctor;
      this.antennaDoctorContext = antennaDoctorContext;
      this.info = new Stage.Info() {
         public String getName() {
            return StageRuntime.this.def.getName();
         }

         public int getVersion() {
            return StageRuntime.this.def.getVersion();
         }

         public String getInstanceName() {
            return StageRuntime.this.conf.getInstanceName();
         }

         public String getLabel() {
            return label;
         }

         public String toString() {
            return Utils.format("Info[instance='{}' name='{}' version='{}']", new Object[]{this.getInstanceName(), this.getName(), this.getVersion()});
         }
      };
   }

   public Map getConstants() {
      return this.pipelineBean.getConfig().constants;
   }

   public StageDefinition getDefinition() {
      return this.def;
   }

   public StageConfiguration getConfiguration() {
      return this.conf;
   }

   public List getRequiredFields() {
      return this.stageBean.getSystemConfigs().stageRequiredFields;
   }

   public List getPreconditions() {
      return this.stageBean.getSystemConfigs().stageRecordPreconditions;
   }

   public OnRecordError getOnRecordError() {
      return this.stageBean.getSystemConfigs().stageOnRecordError;
   }

   public Stage getStage() {
      return this.stageBean.getStage();
   }

   public List getPreInterceptors() {
      return this.preInterceptors;
   }

   public List getPostInterceptors() {
      return this.postInterceptors;
   }

   public void setContext(StageContext context) {
      this.context = context;
   }

   public void setSinks(ErrorSink errorSink, EventSink eventSink, ProcessedSink processedSink, SourceResponseSink sourceResponseSink) {
      this.context.setReportErrorDelegate((ReportErrorDelegate)(this.reportErrorDelegate == null ? errorSink : this.reportErrorDelegate));
      this.context.setErrorSink(errorSink);
      this.context.setEventSink(eventSink);
      this.context.setProcessedSink(processedSink);
      this.context.setSourceResponseSink(sourceResponseSink);
   }

   public Stage.Context getContext() {
      return this.context;
   }

   public List<Issue> init() {
      Preconditions.checkState(this.context != null, "context has not been set");
      if (this.context.isPreview()) {
         this.runnerThread = Thread.currentThread().getId();
      }

      List<Issue> issues = new LinkedList();
      Iterator var2 = Iterables.concat(this.preInterceptors, this.postInterceptors).iterator();

      while(var2.hasNext()) {
         InterceptorRuntime interceptor = (InterceptorRuntime)var2.next();

         try {
            interceptor.getContext().setAllowCreateStage(true);
            issues.addAll(interceptor.init());
            issues.addAll(interceptor.getContext().getIssues());
         } finally {
            interceptor.getContext().setAllowCreateStage(false);
         }
      }

      var2 = this.services.iterator();

      while(var2.hasNext()) {
         ServiceRuntime serviceRuntime = (ServiceRuntime)var2.next();
         issues.addAll(serviceRuntime.init());
      }

      if (issues.isEmpty()) {
         issues.addAll((Collection)LambdaUtil.withClassLoader(this.getDefinition().getStageClassLoader(), () -> {
            return this.getStage().init(this.info, this.context);
         }));
      }

      return issues;
   }

   String execute(Callable callable, ErrorSink errorSink, EventSink eventSink, ProcessedSink processedSink, SourceResponseSink sourceResponseSink) throws StageException {
      this.mainClassLoader = Thread.currentThread().getContextClassLoader();

      String var6;
      try {
         this.context.setPushSourceContextDelegate(this);
         this.setSinks(errorSink, eventSink, processedSink, sourceResponseSink);
         Thread.currentThread().setContextClassLoader(this.getDefinition().getStageClassLoader());

         try {
            var6 = this.def.getRecordsByRef() && !this.context.isPreview() ? (String)CreateByRef.call(callable) : (String)callable.call();
         } catch (Exception var11) {
            if (var11 instanceof StageException) {
               if (this.antennaDoctor != null) {
                  StageException e = (StageException)var11;
                  e.setAntennaDoctorMessages(this.antennaDoctor.onStage(this.antennaDoctorContext, e.getErrorCode(), e.getParams()));
               }

               throw (StageException)var11;
            }

            if (var11 instanceof RuntimeException) {
               throw (RuntimeException)var11;
            }

            throw new RuntimeException(var11);
         }
      } finally {
         this.setSinks(null, null, null, null);
         Thread.currentThread().setContextClassLoader(this.mainClassLoader);
      }

      return var6;
   }

   public void execute(Map offsets, int batchSize) throws StageException {
      Callable callable = () -> {
         switch (this.getDefinition().getType()) {
            case SOURCE:
               if (this.getStage() instanceof PushSource) {
                  ((PushSource)this.getStage()).produce(offsets, batchSize);
                  return null;
               }
            default:
               throw new IllegalStateException(Utils.format("Unknown stage type: '{}'", new Object[]{this.getDefinition().getType()}));
         }
      };
      this.execute(callable, null, null, null, null);
   }

   public String execute(String previousOffset, int batchSize, Batch batch, BatchMaker batchMaker, ErrorSink errorSink, EventSink eventSink, ProcessedSink processedSink, SourceResponseSink sourceResponseSink) throws StageException {
      Callable callable = () -> {
         String newOffset = null;
         switch (this.getDefinition().getType()) {
            case SOURCE:
               newOffset = ((Source)this.getStage()).produce(previousOffset, batchSize, batchMaker);
               break;
            case PROCESSOR:
               ((Processor)this.getStage()).process(batch, batchMaker);
               break;
            case EXECUTOR:
            case TARGET:
               ((Target)this.getStage()).write(batch);
               break;
            default:
               throw new IllegalStateException(Utils.format("Unknown stage type: '{}'", new Object[]{this.getDefinition().getType()}));
         }

         return newOffset;
      };
      return this.execute(callable, errorSink, eventSink, processedSink, sourceResponseSink);
   }

   public void destroy(ErrorSink errorSink, EventSink eventSink, ProcessedSink processedSink) {
      this.mainClassLoader = Thread.currentThread().getContextClassLoader();

      try {
         this.setSinks(errorSink, eventSink, processedSink, null);
         LambdaUtil.withClassLoader(this.getDefinition().getStageClassLoader(), () -> {
            this.getStage().destroy();
            return null;
         });
         Iterator var4 = this.services.iterator();

         while(var4.hasNext()) {
            ServiceRuntime serviceRuntime = (ServiceRuntime)var4.next();
            serviceRuntime.destroy();
         }

         var4 = Iterables.concat(this.preInterceptors, this.postInterceptors).iterator();

         while(var4.hasNext()) {
            InterceptorRuntime interceptor = (InterceptorRuntime)var4.next();
            interceptor.destroy();
            Iterator var6 = interceptor.getContext().getStageRuntimes().iterator();

            while(var6.hasNext()) {
               DetachedStageRuntime stageRuntime = (DetachedStageRuntime)var6.next();
               stageRuntime.runDestroy();
            }
         }
      } finally {
         if (!this.context.isPreview() || this.runnerThread == Thread.currentThread().getId()) {
            this.setSinks(null, null, null, null);
         }

         this.stageBean.releaseClassLoader();
      }

   }

   public Stage.Info getInfo() {
      return this.info;
   }

   public final BatchContext startBatch(final BatchTimeCorrector batchTimeCorrector) {
      return (BatchContext)AccessController.doPrivileged(new PrivilegedAction() {
         public Object run() {
            BatchContext var1;
            try {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.mainClassLoader);
               var1 = StageRuntime.this.pushSourceContextDelegate.startBatch(batchTimeCorrector);
            } finally {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.getDefinition().getStageClassLoader());
            }

            return var1;
         }
      });
   }

   public final boolean processBatch(final BatchContext batchContext, final String entity, final String offset) {
      return (Boolean)AccessController.doPrivileged(new PrivilegedAction() {
         public Object run() {
            Boolean var1;
            try {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.mainClassLoader);
               var1 = StageRuntime.this.pushSourceContextDelegate.processBatch(batchContext, entity, offset);
            } finally {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.getDefinition().getStageClassLoader());
            }

            return var1;
         }
      });
   }

   public final void commitOffset(final String entity, final String offset) {
      AccessController.doPrivileged(new PrivilegedAction() {
         public Object run() {
            Object var1;
            try {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.mainClassLoader);
               StageRuntime.this.pushSourceContextDelegate.commitOffset(entity, offset);
               var1 = null;
            } finally {
               Thread.currentThread().setContextClassLoader(StageRuntime.this.getDefinition().getStageClassLoader());
            }

            return var1;
         }
      });
   }

   public void setPushSourceContextDelegate(PushSourceContextDelegate delegate) {
      this.pushSourceContextDelegate = delegate;
   }

   public void setReportErrorDelegate(ReportErrorDelegate delegate) {
      this.reportErrorDelegate = delegate;
   }
}
