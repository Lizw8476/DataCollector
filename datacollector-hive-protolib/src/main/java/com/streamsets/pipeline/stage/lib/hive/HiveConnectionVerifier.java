package com.streamsets.pipeline.stage.lib.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.common.hive.HiveConnection;
import com.streamsets.pipeline.stage.common.hive.HiveConnectionGroups;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveConnectionException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Hive Connection Verifier",
   description = "Verifies connection to Hive",
   upgraderDef = "upgrader/HiveConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(HiveConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_HIVE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class HiveConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(HiveConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_HIVE",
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
   public HiveConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      String prefix = "connection";
      HiveConnectionManager connectionManager = new HiveConnectionManager();

      try {
         connectionManager.init(this.connection, this.getContext(), "", issues);
         if (connectionManager.isHiveConnectionStale()) {
            throw new HiveConnectionException(Errors.HIVE_34, "", new Object[]{""});
         }
      } catch (Exception var8) {
         LOG.debug(Errors.HIVE_34.getMessage(), var8.getMessage(), var8);
         issues.add(((Source.Context)this.getContext()).createConfigIssue(HiveConnectionGroups.HIVE.name(), prefix, Errors.HIVE_34, new Object[]{var8.toString(), var8}));
      } finally {
         connectionManager.destroy();
      }

      return issues;
   }
}
