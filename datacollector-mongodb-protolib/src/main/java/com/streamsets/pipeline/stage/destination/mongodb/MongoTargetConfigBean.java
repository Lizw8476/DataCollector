package com.streamsets.pipeline.stage.destination.mongodb;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.mongodb.MongoDBConfig;
import java.util.List;

public class MongoTargetConfigBean {
   @ConfigDefBean(
      groups = {"MONGODB", "CREDENTIALS", "ADVANCED"}
   )
   public MongoDBConfig mongoConfig;
   @ConfigDef(
      type = Type.LIST,
      label = "Unique Key Field",
      description = "Unique key field(s) is required for update and replace while optional for inserts and deletes",
      required = false,
      displayPosition = 1000,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public List uniqueKeyField;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Upsert",
      defaultValue = "false",
      description = "Sets the Upsert flag for Update and Replace operations",
      required = true,
      displayPosition = 1010,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public boolean isUpsert;
   @ConfigDef(
      type = Type.MODEL,
      label = "Write Concern",
      description = "Sets the write concern",
      defaultValue = "JOURNALED",
      required = true,
      displayPosition = 1020,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   @ValueChooserModel(WriteConcernChooserValues.class)
   public WriteConcernLabel writeConcern;
   @ConfigDef(
      type = Type.BOOLEAN,
      label = "Improve Type Conversion",
      defaultValue = "true",
      description = "Uses a better handling of types. Specifically, when using dates and decimals.",
      required = true,
      displayPosition = 1030,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB"
   )
   public boolean improveTypeConversion;

   public MongoTargetConfigBean() {
      this.writeConcern = WriteConcernLabel.JOURNALED;
   }
}
