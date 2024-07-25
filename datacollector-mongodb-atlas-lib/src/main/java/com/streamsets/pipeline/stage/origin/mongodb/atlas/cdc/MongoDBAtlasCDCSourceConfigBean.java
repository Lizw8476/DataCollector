package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.mongodb.atlas.MongoDBAtlasAbstractSourceConfigBean;
import java.util.List;

public class MongoDBAtlasCDCSourceConfigBean extends MongoDBAtlasAbstractSourceConfigBean {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "CHANGE_STREAM",
      label = "Read Changes From",
      description = "Changes can be read from Mongo Change Streams (default) or directly from the Oplog",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ValueChooserModel(MongoDBAtlasOriginTypeChooserValues.class)
   public MongoDBAtlasOriginType cdcOriginType;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Include Namespaces",
      description = "If filled in, stream will be filtered for changes to specified collections only. Specify in <database>.<collection> format",
      displayPosition = 1005,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   public List includeCollections;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Operation Types",
      defaultValue = "[\"INSERT\", \"UPDATE\", \"DELETE\"]",
      description = "Operation types to read.",
      displayPosition = 1005,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @MultiValueChooserModel(CDCOpTypeChooserValues.class)
   public List filterCDCOpTypes;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "FALSE",
      label = "Get full record for updates",
      description = "If checked, any update change will do a lookup to retrieve the entire record rather than passing only the updated fields",
      displayPosition = 1006,
      displayMode = DisplayMode.ADVANCED,
      group = "MONGODB_ATLAS"
   )
   public boolean getFullRecordForUpdates;

   public void init(Stage.Context context, List issues) {
   }
}
