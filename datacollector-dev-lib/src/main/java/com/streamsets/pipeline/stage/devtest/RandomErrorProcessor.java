package com.streamsets.pipeline.stage.devtest;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

@GenerateResourceBundle
@StageDef(
   version = 2,
   label = "Dev Random Error",
   description = "Generates error records and silently discards records as specified.",
   icon = "dev.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EMR_BATCH, ExecutionMode.EDGE},
   upgrader = RandomErrorProcessorUpgrader.class,
   upgraderDef = "upgrader/RandomErrorProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
public class RandomErrorProcessor extends SingleLaneProcessor {
   private Random random;
   private int batchCount;
   private double batchThreshold1;
   private double batchThreshold2;
   private DefaultErrorRecordHandler errorHandler;
   @ConfigDef(
      label = "Discard Some Records",
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      description = "Silently discard some records "
   )
   public boolean discardSomeRecords;

   protected List init() {
      List issues = super.init();
      this.random = new Random();
      this.errorHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (this.batchCount++ % 500 == 0) {
         this.batchThreshold1 = this.random.nextDouble();
         this.batchThreshold2 = this.batchThreshold1 * (1.0 + this.random.nextDouble());
      }

      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         double action = this.random.nextDouble();
         if (this.discardSomeRecords) {
            if (action < this.batchThreshold1) {
               batchMaker.addRecord((Record)it.next());
            } else if (action < this.batchThreshold2) {
               this.errorHandler.onError(new OnRecordErrorException((Record)it.next(), RandomProcessorErrors.RANDOM_01, new Object[0]));
            } else {
               it.next();
            }
         } else if (action < this.batchThreshold1) {
            batchMaker.addRecord((Record)it.next());
         } else {
            this.errorHandler.onError(new OnRecordErrorException((Record)it.next(), RandomProcessorErrors.RANDOM_01, new Object[0]));
         }
      }

      if ((double)this.random.nextFloat() < 0.5) {
         Exception ex = new RuntimeException(RandomProcessorErrors.RANDOM_02.getMessage());
         ((Processor.Context)this.getContext()).reportError(RandomProcessorErrors.RANDOM_02, new Object[]{"randomId", ex.getMessage(), ex});
      }

   }
}
