package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;
import java.util.List;

public class MongoDBAtlasTargetConfigBean extends MongoDBAtlasCoreConfigBean {
   @ConfigDef(
      type = Type.MODEL,
      label = "Unique Keys",
      description = "Required for update and replace operations. Optional for inserts and deletes.",
      required = false,
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ListBeanModel
   public List uniqueKeys;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Upsert",
      defaultValue = "false",
      description = "Deselect to fail updates if the records do not exist.  Select to turn updates into inserts if records do not exist.",
      required = true,
      displayPosition = 1010,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public boolean isUpsert;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Ordered Write",
      defaultValue = "true",
      description = "When selected the destination performs ordered writes and stops the pipeline upon error, but impacts performance. Otherwise, order is not guaranteed and record errors do not stop the pipeline.",
      required = true,
      displayPosition = 1020,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public boolean isOrdered;
}
