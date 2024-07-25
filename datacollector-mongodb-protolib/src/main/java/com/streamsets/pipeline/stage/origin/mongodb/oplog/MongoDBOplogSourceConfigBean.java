package com.streamsets.pipeline.stage.origin.mongodb.oplog;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.common.mongodb.Errors;
import java.util.List;

public class MongoDBOplogSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Initial Timestamp (secs)",
      description = "Specify the initial timestamp in seconds. Leave -1 to opt out.",
      displayPosition = 1003,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB",
      min = -1L,
      elDefs = {TimeEL.class}
   )
   public int initialTs;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Initial Ordinal",
      description = "Specify the initial ordinal after timestamp. Leave -1 to Opt out.",
      displayPosition = 1004,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB",
      min = -1L,
      max = 2147483647L
   )
   public int initialOrdinal;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Operation Types",
      defaultValue = "[\"INSERT\", \"UPDATE\", \"DELETE\"]",
      description = "Oplog Operation types to read",
      displayPosition = 1005,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   @MultiValueChooserModel(OplogOpTypeChooserValues.class)
   public List filterOplogOpTypes;
   private static final String MONGO_DB_OPLOG_SOURCE_CONFIG_BEAN_PREFIX = "mongoDBOplogSourceConfigBean.";

   public void init(Stage.Context context, List issues) {
      if (this.initialTs == -1 && this.initialOrdinal != -1) {
         issues.add(context.createConfigIssue("MONGODB", "mongoDBOplogSourceConfigBean.initialTs", Errors.MONGODB_32, new Object[]{"Initial Timestamp", "Initial Ordinal"}));
      }

      if (this.initialTs != -1 && this.initialOrdinal == -1) {
         issues.add(context.createConfigIssue("MONGODB", "mongoDBOplogSourceConfigBean.initialOrdinal", Errors.MONGODB_32, new Object[]{"Initial Ordinal", "Initial Timestamp"}));
      }

   }
}
