package com.streamsets.pipeline.stage.devtest;

import com.codahale.metrics.Meter;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@GenerateResourceBundle
@StageDef(
   version = 1,
   label = "Dev Random Record Source",
   description = "Generates records with the specified field names, using Long data. For development only.",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.EDGE},
   icon = "dev.png",
   recordsByRef = true,
   upgraderDef = "upgrader/RandomSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht"
)
public class RandomSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(RandomSource.class);
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "a,b,c",
      label = "Fields to Generate",
      displayMode = DisplayMode.BASIC,
      description = "Name of the Long fields to generate. Enter a comma separated list."
   )
   public String fields;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Delay Between Batches",
      description = "Milliseconds to wait before sending the next batch",
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = 2147483647L
   )
   public int delay;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "922337203685",
      label = "Max Records to Generate",
      displayMode = DisplayMode.ADVANCED,
      min = 0L,
      max = Long.MAX_VALUE
   )
   public long maxRecordsToGenerate;
   private int batchCount;
   private int batchSize;
   private String[] fieldArr;
   private Random random;
   private Random randomNulls;
   private String[] lanes;
   private Meter randomMeter;
   private long recordsProduced;

   protected List init() {
      List issues = super.init();
      this.fieldArr = this.fields.split(",");
      this.random = new Random();
      this.randomNulls = new Random();
      this.lanes = (String[])((Source.Context)this.getContext()).getOutputLanes().toArray(new String[((Source.Context)this.getContext()).getOutputLanes().size()]);
      this.randomMeter = ((Source.Context)this.getContext()).createMeter("randomizer");
      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      this.batchSize = maxBatchSize;
      if (this.batchCount++ % (this.random.nextInt(maxBatchSize) + 1) == 0) {
         this.batchSize = this.random.nextInt(maxBatchSize + 1);
      }

      if (this.delay > 0) {
         ((Source.Context)this.getContext()).localIdleCall(() -> {
            return ThreadUtil.sleep((long)this.delay);
         }, (ix) -> {
            return true;
         }, "thread.sleep({})", new Object[]{this.delay});
      }

      for(int i = 0; i < this.batchSize && this.recordsProduced < this.maxRecordsToGenerate; ++i) {
         batchMaker.addRecord(this.createRecord(lastSourceOffset, i), new String[]{this.lanes[i % this.lanes.length]});
         ++this.recordsProduced;
      }

      return "random";
   }

   private Record createRecord(String lastSourceOffset, int batchOffset) {
      Record record = ((Source.Context)this.getContext()).createRecord("random:" + batchOffset);
      Map map = new LinkedHashMap();
      String[] var5 = this.fieldArr;
      int var6 = var5.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         String field = var5[var7];
         float randomFloat = this.randomNulls.nextFloat();
         if ((double)randomFloat < 0.3) {
            map.put(field, Field.create(com.streamsets.pipeline.api.Field.Type.INTEGER, null));
            this.randomMeter.mark(0L);
         } else {
            int randomValue = this.random.nextInt();
            map.put(field, Field.create(randomValue));
            this.randomMeter.mark((long)randomValue);
         }
      }

      record.set(Field.create(map));
      return record;
   }
}
