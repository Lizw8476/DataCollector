package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;

public class MongoDBAtlasAbstractSourceConfigBean extends MongoDBAtlasCoreConfigBean {
   public boolean isCapped;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "_id",
      label = "Offset Field",
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public String offsetField;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Initial Offset",
      description = "Must be provided in timestamp format: YYYY-MM-DD HH:mm:ss if offset field is ObjectId type. If offset field is String type, provide an initial string. Oldest data to be retrieved.",
      defaultValue = "",
      displayPosition = 1002,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public String initialOffset;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Auto flatten nested structures",
      description = "Will flatten sub-structures into one record with field names containing dot natation of the path",
      defaultValue = "false",
      required = false,
      displayPosition = 1010,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB_ATLAS"
   )
   public boolean flatten = false;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Batch Size (records)",
      description = "Number of records to read per batch.",
      defaultValue = "1000",
      required = true,
      min = 1L,
      displayPosition = 1011,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB_ATLAS"
   )
   public int batchSize;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Batch Wait Time (sec)",
      description = "Maximum time to wait for additional records before sending the current batch downstream. Only applicable for Capped collections with Tailable cursors.",
      defaultValue = "${5 * SECONDS}",
      required = true,
      elDefs = {TimeEL.class},
      displayPosition = 1012,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB_ATLAS"
   )
   public long maxBatchWaitTime;
   @ConfigDef(
      type = Type.MODEL,
      label = "Capped Collection Cursor Type",
      description = "Style of cursor to use for Capped collections",
      defaultValue = "TAILABLE",
      required = false,
      displayPosition = 1013,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   @ValueChooserModel(CappedCursorTypeChooserValues.class)
   public CappedCursorType cappedCursorType;
}
