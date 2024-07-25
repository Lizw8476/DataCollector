package com.streamsets.datacollector;

import com.streamsets.datacollector.runner.BatchListener;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.PipeRunner;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmbeddedDataCollectorFactory {
   private static final Logger LOG = LoggerFactory.getLogger(EmbeddedDataCollectorFactory.class);
   public static final String SPARK_DPROCESSOR_CLASS = "com.streamsets.pipeline.stage.processor.spark.SparkDProcessor";

   private EmbeddedDataCollectorFactory() {
   }

   public static PipelineStartResult startPipeline(final Runnable postBatchRunnable) throws Exception {
      EmbeddedDataCollector embeddedDataCollector = new EmbeddedDataCollector();
      embeddedDataCollector.init();
      embeddedDataCollector.startPipeline();
      long startTime = System.currentTimeMillis();

      long endTime;
      long diff;
      for(diff = 0L; embeddedDataCollector.getPipeline() == null && diff < 60000L; diff = endTime - startTime) {
         LOG.debug("Waiting for pipeline to be created");
         Thread.sleep(100L);
         endTime = System.currentTimeMillis();
      }

      if (diff > 60000L) {
         throw new IllegalStateException(Utils.format("Pipeline has not started even after waiting '{}'", new Object[]{diff}));
      } else {
         Pipeline realPipeline = embeddedDataCollector.getPipeline();
         List sparkProcessors = new ArrayList();
         List pipes = ((PipeRunner)realPipeline.getRunners().get(0)).getPipes();
         Iterator var11 = pipes.iterator();

         while(var11.hasNext()) {
            Pipe pipe = (Pipe)var11.next();
            Stage stage = pipe.getStage().getStage();
            if (stage.getClass().getCanonicalName().equals("com.streamsets.pipeline.stage.processor.spark.SparkDProcessor")) {
               LOG.info("Added Spark Processor for " + stage.toString());
               if (!sparkProcessors.contains(stage)) {
                  sparkProcessors.add(stage);
               }
            }
         }

         realPipeline.getRunner().registerListener(new BatchListener() {
            public void preBatch() {
            }

            public void postBatch() {
               postBatchRunnable.run();
            }
         });
         return new PipelineStartResult(realPipeline.getSource(), sparkProcessors);
      }
   }
}
