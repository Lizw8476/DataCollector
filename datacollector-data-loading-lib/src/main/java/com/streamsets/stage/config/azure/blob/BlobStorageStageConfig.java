package com.streamsets.stage.config.azure.blob;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.conf.connection.AzureConnection;
import com.streamsets.pipeline.stage.conf.connection.BlobStorageConnection;
import com.streamsets.stage.config.azure.AzureAccessor;
import com.streamsets.stage.config.azure.AzureStageConfig;

public class BlobStorageStageConfig extends AzureStageConfig {
   private static final String BLOB_STORAGE_STAGE_CONFIG = "config.blobStorageStage";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_BLOB_STORAGE",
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
   public BlobStorageConnection connection;

   public AzureConnection getConnection() {
      return this.connection;
   }

   public AzureAccessor getAccessor() {
      return BlobStorageAccessor.builder().setConnection(this.connection).build();
   }

   protected String getStageConfigPath() {
      return "config.blobStorageStage";
   }
}
