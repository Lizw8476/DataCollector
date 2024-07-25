package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.DatabricksErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.deltalake.DatabricksDeltaLakeConnection;
import com.streamsets.pipeline.stage.common.deltalake.DatabricksDeltaLakeGroups;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ConfigGroups(DatabricksDeltaLakeGroups.class)
@StageDef(
   version = 1,
   label = "Databricks Delta Lake Connection Verifier",
   description = "Verifies connections for Databricks Delta Lake",
   upgraderDef = "upgrader/com.streamsets.pipeline.stage.destination.DatabricksDeltaLakeConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_DATABRICKS_DELTA_LAKE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class DatabricksDeltaLakeConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(DatabricksDeltaLakeConnectionVerifier.class);
   private static final String CONNECTION_STRING_PATH = "config.destinationConfig.connection.connectionString";
   private static final String TOKEN_PATH = "config.destinationConfig.connection.password";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_DATABRICKS_DELTA_LAKE",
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
   public DatabricksDeltaLakeConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Properties connectionProps = new Properties();
      connectionProps.put("user", "token");

      try {
         connectionProps.put("password", this.connection.password.get());
      } catch (StageException var10) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "config.destinationConfig.connection.password", var10.getErrorCode(), var10.getParams()));
      } catch (Exception var11) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
         LOG.error(ErrorLogFormatter.formatException(DatabricksErrors.DELTA_LAKE_57, var11, new Object[]{errorInformation}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "config.destinationConfig.connection.password", DatabricksErrors.DELTA_LAKE_57, new Object[]{errorInformation, var11}));
      }

      HikariConfig hikariConfig = new HikariConfig();
      hikariConfig.setDriverClassName("com.databricks.client.jdbc.Driver");
      hikariConfig.setJdbcUrl(this.connection.connectionString);
      hikariConfig.setDataSourceProperties(connectionProps);
      hikariConfig.setMinimumIdle(1);

      try {
         HikariDataSource dataSource = new HikariDataSource(hikariConfig);

         try {
            LOG.debug("Successfully connected to the database at {}", this.connection.connectionString);
         } catch (Throwable var8) {
            try {
               dataSource.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }

            throw var8;
         }

         dataSource.close();
      } catch (Exception var9) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
         ErrorCode errorCode = DatabricksErrorCodeRetriever.getInstance().getErrorCodeFromException(var9);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var9, new Object[]{errorInformation}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "config.destinationConfig.connection.connectionString", errorCode, new Object[]{errorInformation, var9}));
      }

      return issues;
   }
}
