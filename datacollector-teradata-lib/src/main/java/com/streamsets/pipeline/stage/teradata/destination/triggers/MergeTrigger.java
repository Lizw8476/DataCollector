package com.streamsets.pipeline.stage.teradata.destination.triggers;

import com.streamsets.pipeline.stage.teradata.destination.TeradataContext;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.MergeGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeTrigger extends TeradataTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(MergeTrigger.class);
   private final MergeGenerator mergeGenerator;

   public MergeTrigger(TeradataContext teradataContext, StageConfigs stageConfigs, MergeGenerator mergeGenerator, int threadNumber) {
      super(teradataContext, stageConfigs, threadNumber);
      this.mergeGenerator = mergeGenerator;
   }

   protected String getSqlTrigger(TableDef tableDef, String foreignTable) {
      return this.mergeGenerator.generate(tableDef, foreignTable);
   }
}
