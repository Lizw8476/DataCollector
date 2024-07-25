package com.streamsets.pipeline.stage.origin.client.blob;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import com.streamsets.pipeline.lib.dirspooler.client.ErrorProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.PostProcessingConfigs;
import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;
import com.streamsets.pipeline.stage.conf.connection.BlobStorageConnection;
import com.streamsets.pipeline.stage.origin.client.AzureStorageClientSourceConfigBean;

public class BlobStorageClientSourceConfigBean extends AzureStorageClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_BLOB_STORAGE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "AZURE",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"AZURE"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public BlobStorageConnection connection;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Ignore Empty Blobs",
      defaultValue = "true",
      description = "Select to skip empty blobs. Folders are retrieved as empty blobs because Blob Storage has a flat structure without the concept of folders. However, all empty blobs are not folders.",
      displayPosition = 116,
      group = "#0",
      displayMode = DisplayMode.ADVANCED
   )
   public boolean ignoreEmptyBlobs;

   public String getProvider() {
      return "BLOB_STORAGE";
   }

   public String getLocation() {
      return this.connection.storageContainer.get();
   }

   public PostProcessingConfigs getPostProcessingConfig() {
      return this.postProcessingConfig;
   }

   public ErrorProcessingConfigs getErrorConfigs() {
      return this.errorConfig;
   }

   public ClientAccessor createClientAccessor() {
      return BlobStorageAccessor.builder().setConnection(this.connection).setContainer(this.connection.storageContainer.get()).setCommonPrefix(this.fileConfig.commonPrefix).setPrefixPattern(this.fileConfig.prefixPattern).setMaxResultsPerPage(this.maxResultsPerPage).setTimeout(this.timeout).setFileProcessingDelay((long)this.fileConfig.fileProcessingDelay).setIgnoreEmptyBlobs(this.ignoreEmptyBlobs).build();
   }
}
