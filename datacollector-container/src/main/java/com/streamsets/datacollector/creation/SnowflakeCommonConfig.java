package com.streamsets.datacollector.creation;

import com.streamsets.pipeline.api.CompositeConfigDef;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExplorerConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.CompositeConfigDef.Config;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.ExplorerConfigDef.Binding;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;

public class SnowflakeCommonConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SNOWFLAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      displayPosition = 15
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"null"}
)}
   )
   public SnowflakeConnection snowflakeConnection;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Override Role",
      defaultValue = "",
      displayPosition = 16,
      explorer = @ExplorerConfigDef(
   explorerType = "snowflake",
   explorerId = "overrideRole",
   binding = Binding.DRIVER,
   schemaElement = "role"
)
   )
   public String overrideRole;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Override Warehouse",
      defaultValue = "",
      displayPosition = 17,
      explorer = @ExplorerConfigDef(
   explorerType = "snowflake",
   explorerId = "overrideWarehouse",
   binding = Binding.DRIVER,
   schemaElement = "warehouse"
)
   )
   public String overrideWarehouse;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Override Database",
      defaultValue = "",
      displayPosition = 18,
      explorer = @ExplorerConfigDef(
   explorerType = "snowflake",
   explorerId = "overrideDbAndSchema",
   description = "Database and Schema",
   binding = Binding.DRIVER_PARENT,
   schemaElement = "database"
)
   )
   public String overrideDb;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Override Schema",
      defaultValue = "",
      displayPosition = 19,
      explorer = @ExplorerConfigDef(
   explorerType = "snowflake",
   explorerId = "overrideDbAndSchema",
   description = "Database and Schema",
   binding = Binding.DRIVER,
   schemaElement = "schema"
)
   )
   public String overrideSchema;
   @CompositeConfigDef(
      label = "Override Working Schema",
      description = "Override Database and Schema",
      displayPosition = 20,
      configs = {@Config(
   name = "overrideDb",
   separator = "."
), @Config(
   name = "overrideSchema"
)}
   )
   public Void cOverrideSchema;
}
