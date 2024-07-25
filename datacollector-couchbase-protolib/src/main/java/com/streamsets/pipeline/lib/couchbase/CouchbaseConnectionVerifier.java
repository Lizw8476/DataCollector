package com.streamsets.pipeline.lib.couchbase;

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
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.lib.connection.couchbase.Groups;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "Couchbase Connection Verifier",
   description = "Verifies connections for Couchbase",
   upgraderDef = "upgrader/AwsS3ConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(Groups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_COUCHBASE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class CouchbaseConnectionVerifier extends ConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_COUCHBASE",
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
   public CouchbaseConnection connection;
   private CouchbaseAccessor accessor;

   protected List initConnection() {
      CouchbaseAdapter adapter = CouchbaseAdapterLoader.adapter();
      this.accessor = adapter.createAccessor(this.connection, this.getContext());
      return new ArrayList(this.accessor.init());
   }

   protected void destroyConnection() {
      this.accessor.close();
   }
}
