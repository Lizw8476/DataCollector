package com.streamsets.pipeline.stage.destination.client.blob;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import com.streamsets.pipeline.lib.el.DataUnitsEL;
import com.streamsets.pipeline.stage.conf.connection.BlobStorageConnection;

public class BlobStorageTargetConfigBean {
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
      type = Type.MODEL,
      defaultValue = "BLOCK",
      label = "Blob Type",
      displayPosition = 10,
      group = "BLOB"
   )
   @ValueChooserModel(BlobTypeChooserValues.class)
   public BlobType blobType;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Overwrite",
      description = "Overwrite existing blob if it exists.",
      displayPosition = 20,
      group = "BLOB"
   )
   public boolean overwrite;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "sdc-",
      label = "Blob Prefix",
      description = "Prefix to add to the blob name.",
      displayPosition = 30,
      group = "BLOB"
   )
   public String blobPrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "",
      label = "Blob Suffix",
      description = "Suffix to add to the blob name.",
      displayPosition = 40,
      group = "BLOB"
   )
   public String blobSuffix;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "${128 * MiB}",
      label = "Blob Size",
      description = "Size of the blob in bytes. Used if overwrite is selected or if the blob does not exist.",
      displayPosition = 50,
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      dependsOn = "blobType",
      triggeredByValue = {"PAGE"},
      group = "BLOB"
   )
   public long blobSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "${4 * KiB}",
      label = "Page Size",
      description = "Size of the page in bytes. Must be a multiple of 512.",
      displayPosition = 60,
      elDefs = {DataUnitsEL.class},
      evaluation = Evaluation.IMPLICIT,
      dependsOn = "blobType",
      triggeredByValue = {"PAGE"},
      group = "BLOB"
   )
   public int pageSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Start Offset",
      description = "Offset in the page to start writing from. Must be a multiple of 512.",
      displayPosition = 70,
      dependsOn = "blobType",
      triggeredByValue = {"PAGE"},
      group = "BLOB"
   )
   public long startOffset;

   public BlobStorageAccessor createClientAccessor() {
      return BlobStorageAccessor.builder().setConnection(this.connection).setContainer(this.connection.storageContainer.get()).build();
   }

   public BlobStorageAccessorTarget createBlobStorageAccessorTarget(BlobStorageAccessor blobStorageAccessor) {
      return this.blobType.createBlobStorageAccessorTarget(this, blobStorageAccessor);
   }
}
