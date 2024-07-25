package com.streamsets.stage.config.azure.datalake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.conf.connection.AzureConnection;
import com.streamsets.stage.config.azure.AzureAccessor;
import com.streamsets.stage.config.azure.AzureStageConfig;

public class DataLakeGen2StageConfig extends AzureStageConfig {
   private static final String DATA_LAKE_STAGE_CONFIG = "config.dataLakeGen2Stage";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ADLS_GEN2",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"#0"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ADLSGen2Connection connection;

   public AzureConnection getConnection() {
      return this.connection;
   }

   public AzureAccessor getAccessor() {
      return DataLakeGen2Accessor.builder().setConnection(this.connection).build();
   }

   protected String getStageConfigPath() {
      return "config.dataLakeGen2Stage";
   }
}
