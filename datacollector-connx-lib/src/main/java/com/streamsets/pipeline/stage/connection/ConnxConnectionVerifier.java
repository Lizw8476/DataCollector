package com.streamsets.pipeline.stage.connection;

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
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.stage.connx.ConnxConnection;
import com.streamsets.pipeline.stage.connx.ConnxConnectionGroups;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "ConnX Connection Verifier",
   description = "Verifies connections for ConnX",
   upgraderDef = "upgrader/ConnxConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(ConnxConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_CONNX",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class ConnxConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(ConnxConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_CONNX",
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
   public ConnxConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Properties connectionProps = new Properties();
      if (this.connection.useCredentials) {
         connectionProps.put("user", this.connection.username.get());
         connectionProps.put("password", this.connection.password.get());
      }

      connectionProps.put("ssl", String.valueOf(this.connection.useSSL()));

      try {
         Connection conn = DriverManager.getConnection(this.connection.getConnectionString(), connectionProps);

         try {
            LOG.debug("Successfully connected to the database at {}", this.connection.getConnectionString());
         } catch (Throwable var7) {
            if (conn != null) {
               try {
                  conn.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (conn != null) {
            conn.close();
         }
      } catch (Exception var8) {
         LOG.debug(JdbcErrors.JDBC_00.getMessage(), new Object[]{this.connection.getConnectionString(), var8.getMessage(), var8});
         issues.add(((Source.Context)this.getContext()).createConfigIssue("JDBC", "connection", JdbcErrors.JDBC_00, new Object[]{var8.toString(), var8}));
      }

      return issues;
   }
}
