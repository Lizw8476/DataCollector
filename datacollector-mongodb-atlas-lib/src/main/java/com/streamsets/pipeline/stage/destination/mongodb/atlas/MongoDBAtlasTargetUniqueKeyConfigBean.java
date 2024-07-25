package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;

public class MongoDBAtlasTargetUniqueKeyConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "_id",
      label = "Collection Path",
      description = "Path for unique key field in MongoDB",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public String collectionPath;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Incoming Record Path",
      description = "Path for unique key in the incoming record. Leave blank if it matches the Collection path.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      group = "MONGODB_ATLAS"
   )
   public String recordPath = "";
}
