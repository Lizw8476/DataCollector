package com.streamsets.pipeline.stage.lib.kudu;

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
import com.streamsets.pipeline.stage.common.kudu.KuduConnection;
import com.streamsets.pipeline.stage.common.kudu.KuduConnectionGroups;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Kudu Connection Verifier",
   description = "Verifies connections for Kudu",
   upgraderDef = "upgrader/KuduConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(KuduConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_KUDU",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class KuduConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(KuduConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_KUDU",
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
   public KuduConnection connection;
   private KuduAccessor accessor;

   protected List initConnection() {
      this.accessor = new KuduAccessor(this.connection);
      return this.accessor.verify(this.getContext());
   }

   protected void destroyConnection() {
      this.accessor.close();
   }
}
