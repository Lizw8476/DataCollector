package com.streamsets.pipeline.stage.common.mongodb;

import com.mongodb.MongoClientOptions;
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
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.io.IOUtils;

@StageDef(
   version = 1,
   label = "MongoDB Connection Verifier",
   description = "Verifies connections for MongoDB",
   upgraderDef = "upgrader/MongoDBConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(MongoDBConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_MONGODB",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class MongoDBConnectionVerifier extends ConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_MONGODB",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "MONGODB",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"MONGODB", "CREDENTIALS", "ADVANCED"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MongoDBConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();

      List credentials;
      try {
         credentials = MongoDBUtil.createCredentials(this.connection, this.connection.authSource.isEmpty() ? "admin" : this.connection.authSource);
      } catch (StageException var5) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.MONGODB.name(), "connection.connectionString", Errors.MONGODB_34, new Object[]{var5.toString()}));
         return issues;
      }

      MongoClientOptions.Builder optionBuilder = (new MongoClientOptions.Builder()).sslEnabled(this.connection.sslEnabled).sslInvalidHostNameAllowed(this.connection.sslInvalidHostNameAllowed);
      MongoDBManager mongoDBManager = new MongoDBManager(this.getContext(), issues, this.connection.connectionString, credentials, optionBuilder, false);
      IOUtils.closeQuietly(mongoDBManager);
      return issues;
   }
}
