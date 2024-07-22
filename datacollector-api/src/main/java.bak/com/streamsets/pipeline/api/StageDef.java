package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.base.configurablestage.DStage;
import com.streamsets.pipeline.api.service.ServiceDependency;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.TYPE})
public @interface StageDef {
   int version();

   Class brandOf() default DStage.class;

   String label();

   String description() default "";

   String icon() default "";

   boolean hidden() default false;

   String outputStreamsDrivenByConfig() default "";

   Class outputStreams() default DefaultOutputStreams.class;

   ExecutionMode[] execution() default {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.CLUSTER_MESOS_STREAMING, ExecutionMode.EMR_BATCH};

   boolean resetOffset() default false;

   boolean recordsByRef() default false;

   boolean privateClassLoader() default false;

   Class upgrader() default StageUpgrader.Default.class;

   String upgraderDef() default "";

   String[] libJarsRegex() default {};

   String onlineHelpRefUrl();

   boolean producesEvents() default false;

   boolean sendsResponse() default false;

   boolean beta() default false;

   ServiceDependency[] services() default {};

   StageBehaviorFlags[] flags() default {};

   String[] tags() default {};

   int numberOfInputStreams() default -1;

   boolean bisectable() default false;

   Class inputStreams() default DefaultInputStreams.class;

   Class[] eventDefs() default {};

   String dynamicLabel() default "";

   ExplorerStageDef[] explorers() default {};

   @GenerateResourceBundle
   public static enum DefaultInputStreams implements Label {
      INPUT;
      @Override
      public String getLabel() {
         return null;
      }
      // $FF: synthetic method
      private static DefaultInputStreams[] $values() {
         return new DefaultInputStreams[0];
      }

   }

   @GenerateResourceBundle
   public static enum DefaultOutputStreams implements Label {
      OUTPUT("Output");

      private final String label;

      private DefaultOutputStreams(String label) {
         this.label = label;
      }

      @Override
      public String getLabel() {
         return this.label;
      }

      // $FF: synthetic method
      private static DefaultOutputStreams[] $values() {
         return new DefaultOutputStreams[]{OUTPUT};
      }
   }

   @GenerateResourceBundle
   public static enum VariableOutputStreams implements Label {
      OUTPUT;

      public String getLabel() {
         return null;
      }

      // $FF: synthetic method
      private static VariableOutputStreams[] $values() {
         return new VariableOutputStreams[0];
      }
   }
}
