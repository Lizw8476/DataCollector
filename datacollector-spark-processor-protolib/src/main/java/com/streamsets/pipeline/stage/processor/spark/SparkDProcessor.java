package com.streamsets.pipeline.stage.processor.spark;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.concurrent.Semaphore;

/** @deprecated */
@StageDef(
   version = 1,
   label = "Spark Evaluator",
   description = "Process Records in Spark",
   icon = "spark-logo-hd.png",
   beta = true,
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_YARN_STREAMING},
   upgraderDef = "upgrader/SparkDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_g1p_gqn_zx",
   privateClassLoader = true
)
@Deprecated
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class SparkDProcessor extends DProcessor {
   @ConfigDefBean
   public SparkProcessorConfigBean sparkProcessorConfigBean = new SparkProcessorConfigBean();
   private volatile DelegatingSparkProcessor processor;
   private final Semaphore created = new Semaphore(0);

   public Processor get() throws Exception {
      if (this.processor == null || this.processor.getUnderlyingProcessor() == null) {
         this.created.acquire();
      }

      return this.processor.getUnderlyingProcessor();
   }

   protected Processor createProcessor() {
      this.processor = new DelegatingSparkProcessor(this.sparkProcessorConfigBean, this.created);
      return this.processor;
   }
}
