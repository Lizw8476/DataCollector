package com.streamsets.pipeline.lib.connection.snowflake.connection;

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
import com.streamsets.pipeline.lib.connection.snowpipe.SnowpipeConnection;
import com.streamsets.pipeline.lib.connection.snowpipe.SnowpipeConnectionGroups;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Snowpipe Connection Verifier",
   description = "Verifies connections for Snowpipe",
   upgraderDef = "upgrader/SnowpipeConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(SnowpipeConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_SNOWPIPE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class SnowpipeConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(SnowpipeConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_SNOWPIPE",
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
   public SnowpipeConnection connection;

   protected List initConnection() {
      return Collections.emptyList();
   }
}
