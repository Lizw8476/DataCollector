package com.streamsets.pipeline.stage.teradata.destination.triggers;

import com.streamsets.pipeline.stage.teradata.destination.TeradataContext;
import com.streamsets.pipeline.stage.teradata.destination.utils.SqlUtils;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class InsertIntoTrigger extends TeradataTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(InsertIntoTrigger.class);

   public InsertIntoTrigger(TeradataContext teradataContext, StageConfigs stageConfigs, int threadNumber) {
      super(teradataContext, stageConfigs, threadNumber);
   }

   protected String getSqlTrigger(TableDef tableDef, String foreignTable) {
      return SqlUtils.getInsertIntoTableDdl(tableDef.getDatabase(), tableDef.getName(), tableDef.getDatabase(), foreignTable, tableDef.getColumns(), tableDef.isCaseSensitive());
   }
}
