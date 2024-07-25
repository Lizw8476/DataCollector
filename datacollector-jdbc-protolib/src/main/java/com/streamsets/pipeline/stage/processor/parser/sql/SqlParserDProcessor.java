package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 5,
   label = "SQL Parser",
   description = "Processor that can parse SQL insert, update, and delete queries",
   icon = "sql.png",
   recordsByRef = true,
   upgraderDef = "upgrader/SqlParserDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_pfr_wdc_tdb"
)
@GenerateResourceBundle
@ConfigGroups(Groups.class)
public class SqlParserDProcessor extends DProcessor {
   @ConfigDefBean
   public SqlParserConfigBean configBean = new SqlParserConfigBean();

   protected Processor createProcessor() {
      return new SqlParserProcessor(this.configBean);
   }
}
