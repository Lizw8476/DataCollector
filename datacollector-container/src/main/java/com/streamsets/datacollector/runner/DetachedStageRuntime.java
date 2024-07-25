package com.streamsets.datacollector.runner;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Executor;
import com.streamsets.pipeline.api.FieldBatch;
import com.streamsets.pipeline.api.FieldProcessor;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import java.util.List;
import java.util.Set;

public abstract class DetachedStageRuntime {
   private static Set SUPPORTED_TYPES = ImmutableSet.of(FieldProcessor.class, Processor.class, Target.class, Executor.class);
   protected final StageBean stageBean;
   protected final Stage.Info info;
   protected final Stage.Context context;
   protected final ClassLoader cl;

   public static boolean supports(Class type) {
      return SUPPORTED_TYPES.contains(type);
   }

   public static DetachedStageRuntime create(StageBean bean, Stage.Info info, Stage.Context context, Class klass) {
      switch (bean.getDefinition().getType()) {
         case PROCESSOR:
            return new DetachedProcessor(bean, info, context);
         case TARGET:
         case EXECUTOR:
            return new DetachedTarget(bean, info, context);
         default:
            throw new RuntimeException("Unsupported stage type: " + bean.getDefinition().getType());
      }
   }

   private DetachedStageRuntime(StageBean bean, Stage.Info info, Stage.Context context) {
      this.stageBean = bean;
      this.cl = bean.getDefinition().getStageClassLoader();
      this.info = info;
      this.context = context;
   }

   public List runInit() {
      return (List)LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
         return this.stageBean.getStage().init(this.info, this.context);
      });
   }

   public void runDestroy() {
      LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
         this.stageBean.getStage().destroy();
         return null;
      });
   }

   // $FF: synthetic method
   DetachedStageRuntime(StageBean x0, Stage.Info x1, Stage.Context x2, Object x3) {
      this(x0, x1, x2);
   }

   public static class DetachedProcessor extends DetachedStageRuntime implements Processor, FieldProcessor {
      private DetachedProcessor(StageBean bean, Stage.Info info, Stage.Context context) {
         super(bean, info, context, null);
      }

      public void process(FieldBatch batch) throws StageException {
         LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
            ((FieldProcessor)this.stageBean.getStage()).process(batch);
            return null;
         });
      }

      public void process(Batch batch, BatchMaker batchMaker) throws StageException {
         LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
            ((Processor)this.stageBean.getStage()).process(batch, batchMaker);
            return null;
         });
      }

      public List init(Stage.Info info, Processor.Context context) {
         throw new IllegalStateException("Calling init() directly on the delegated stage is not allowed.");
      }

      public void destroy() {
         throw new IllegalStateException("Calling destroy() directly on the delegated stage is not allowed.");
      }

      // $FF: synthetic method
      DetachedProcessor(StageBean x0, Stage.Info x1, Stage.Context x2, Object x3) {
         this(x0, x1, x2);
      }
   }

   public static class DetachedTarget extends DetachedStageRuntime implements Target, Executor {
      private DetachedTarget(StageBean bean, Stage.Info info, Stage.Context context) {
         super(bean, info, context, null);
      }

      public void write(Batch batch) throws StageException {
         LambdaUtil.privilegedWithClassLoader(this.cl, () -> {
            ((Target)this.stageBean.getStage()).write(batch);
            return null;
         });
      }

      public List init(Stage.Info info, Target.Context context) {
         throw new IllegalStateException("Calling init() directly on the delegated stage is not allowed.");
      }

      public void destroy() {
         throw new IllegalStateException("Calling destroy() directly on the delegated stage is not allowed.");
      }

      // $FF: synthetic method
      DetachedTarget(StageBean x0, Stage.Info x1, Stage.Context x2, Object x3) {
         this(x0, x1, x2);
      }
   }
}
