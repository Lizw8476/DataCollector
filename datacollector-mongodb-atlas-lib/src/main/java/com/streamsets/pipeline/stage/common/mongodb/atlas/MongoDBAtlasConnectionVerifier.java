package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.mongodb.MongoException;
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
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 1,
   label = "MongoDB Atlas Connection Verifier",
   description = "Verifies connections for MongoDB Atlas",
   upgraderDef = "upgrader/MongoDBConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(MongoDBConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_MONGODB_ATLAS",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class MongoDBAtlasConnectionVerifier extends ConnectionVerifier {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_MONGODB_ATLAS",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "MONGODB_ATLAS",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"MONGODB_ATLAS", "CREDENTIALS", "ADVANCED"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public MongoDBAtlasConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      MongoDBAtlasCoreConfigBean configBean = new MongoDBAtlasCoreConfigBean();
      configBean.connection = this.connection;
      configBean.connectionPoolConnectionMaxWaitTime = 5000;
      configBean.clusterServerSelectionTimeout = 5000;
      configBean.database = "local";
      configBean.collection = "";

      try {
         MongoDBAtlasClientUtils.create(this.getContext(), configBean).verifyConnectivity(issues);
      } catch (MongoException var4) {
         issues.add(MongoDBAtlasErrorInterpreter.getInterpreter().interpret(this.getContext(), configBean, var4).asConfigIssue());
      }

      return issues;
   }
}
