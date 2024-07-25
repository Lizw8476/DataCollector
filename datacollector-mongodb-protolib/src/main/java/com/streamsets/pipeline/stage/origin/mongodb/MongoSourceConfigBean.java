package com.streamsets.pipeline.stage.origin.mongodb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBConfig;

public class MongoSourceConfigBean {
   @ConfigDefBean(
      groups = {"MONGODB", "CREDENTIALS", "ADVANCED"}
   )
   public MongoDBConfig mongoConfig;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Capped Collection",
      description = "Un-check this box if querying an uncapped collection.",
      displayPosition = 1001,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB"
   )
   public boolean isCapped;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "2015-01-01 00:00:00",
      label = "Initial Offset",
      description = "Must be provided in timestamp format: YYYY-MM-DD HH:mm:ss if offset field is ObjectId type. If offset field is String type, provide an initial string. Oldest data to be retrieved.",
      displayPosition = 1002,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public String initialOffset;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "OBJECTID",
      label = "Offset Field Type",
      description = "Offset field type. Currently ObjectId and String types are supported.",
      displayPosition = 1003,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   @ValueChooserModel(OffsetFieldTypeChooserValues.class)
   public OffsetFieldType offsetType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "_id",
      label = "Offset Field",
      description = "Field checked to track current offset.",
      displayPosition = 1010,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public String offsetField;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Batch Size (records)",
      defaultValue = "1000",
      required = true,
      min = 2L,
      displayPosition = 1011,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB"
   )
   public int batchSize;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Batch Wait Time [s]",
      defaultValue = "${5 * SECONDS}",
      required = true,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 1012,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB"
   )
   public long maxBatchWaitTime;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SECONDARY_PREFERRED",
      label = "Read Preference",
      description = "Sets the read preference",
      group = "MONGODB",
      displayPosition = 1013,
      displayMode = DisplayMode.ADVANCED
   )
   @ValueChooserModel(ReadPreferenceChooserValues.class)
   public ReadPreferenceLabel readPreference;
}
