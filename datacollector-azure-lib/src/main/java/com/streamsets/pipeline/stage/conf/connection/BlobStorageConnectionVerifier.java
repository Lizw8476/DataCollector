package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.client.blob.BlobStorageAccessor;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Azure Blob Storage Connection Verifier",
   description = "Verifies connection to Azure Blob Storage",
   upgraderDef = "upgrader/BlobStorageConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AzureConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_BLOB_STORAGE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class BlobStorageConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(BlobStorageConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_BLOB_STORAGE",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public BlobStorageConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      String commonPrefix = "/";
      BlobStorageAccessor accessor = BlobStorageAccessor.builder().setConnection(this.connection).setContainer(this.connection.storageContainer.get()).setCommonPrefix(commonPrefix).setPrefixPattern("").setMaxResultsPerPage(10).setTimeout(-1L).setFileProcessingDelay(0L).setIgnoreEmptyBlobs(true).build();
      accessor.init(this.getContext(), issues);
      return issues;
   }
}
