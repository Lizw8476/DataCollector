package com.streamsets.pipeline.lib.connection.snowflake.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnectionGroups;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.HikariDataSourceBuilder;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Snowflake Connection Verifier",
   description = "Verifies connections for Snowflake",
   upgraderDef = "upgrader/SnowflakeConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(SnowflakeConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_SNOWFLAKE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class SnowflakeConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_SNOWFLAKE",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"DESTINATION"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SnowflakeConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      HikariDataSourceBuilder dataSourceBuilder = new HikariDataSourceBuilder();

      try {
         HikariDataSource dataSource = dataSourceBuilder.setContext((Stage.Context)null).setSnowflakeConnection(this.connection).setDatabase(null).setWarehouse(null).setSchemaName(null).setConnectionPoolSize(1).build();

         try {
            Connection snowflakeConnection = dataSource.getConnection();

            try {
               Statement statement = snowflakeConnection.createStatement();

               try {
                  String entityName;
                  if (StringUtils.isNotBlank(this.connection.warehouse)) {
                     String entityName = SqlSchemaUtils.getQuotedEntityName(this.connection.warehouse, false);
                     entityName = "use warehouse " + entityName;

                     try {
                        statement.executeQuery(entityName);
                     } catch (SQLException var16) {
                        String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_86, var16, new Object[]{entityName, errorInformation}));
                        issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "connection.warehouse", Errors.SNOWFLAKE_86, new Object[]{entityName, errorInformation}));
                     }
                  }

                  boolean wrongDatabase = true;
                  String query;
                  String errorInformation;
                  if (StringUtils.isNotBlank(this.connection.database)) {
                     entityName = SqlSchemaUtils.getQuotedEntityName(this.connection.database, false);
                     query = "use database " + entityName;

                     try {
                        statement.executeQuery(query);
                        wrongDatabase = false;
                     } catch (SQLException var15) {
                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var15);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_87, var15, new Object[]{query, errorInformation}));
                        issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "connection.database", Errors.SNOWFLAKE_87, new Object[]{query, errorInformation}));
                     }
                  }

                  if (!wrongDatabase && StringUtils.isNotBlank(this.connection.schema)) {
                     entityName = SqlSchemaUtils.getQuotedEntityName(this.connection.schema, false);
                     query = "use schema " + entityName;

                     try {
                        statement.executeQuery(query);
                     } catch (SQLException var14) {
                        errorInformation = ErrorInformationRetriever.retrieveErrorCause(var14);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_88, var14, new Object[]{query, errorInformation}));
                        issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", "connection.schema", Errors.SNOWFLAKE_88, new Object[]{query, errorInformation}));
                     }
                  }
               } catch (Throwable var17) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var13) {
                        var17.addSuppressed(var13);
                     }
                  }

                  throw var17;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var18) {
               if (snowflakeConnection != null) {
                  try {
                     snowflakeConnection.close();
                  } catch (Throwable var12) {
                     var18.addSuppressed(var12);
                  }
               }

               throw var18;
            }

            if (snowflakeConnection != null) {
               snowflakeConnection.close();
            }
         } catch (Throwable var19) {
            if (dataSource != null) {
               try {
                  dataSource.close();
               } catch (Throwable var11) {
                  var19.addSuppressed(var11);
               }
            }

            throw var19;
         }

         if (dataSource != null) {
            dataSource.close();
         }
      } catch (Exception var20) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var20);
         LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var20, new Object[]{errorInformation}));
         issues.add(((Source.Context)this.getContext()).createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_17, new Object[]{errorInformation}));
      }

      return issues;
   }
}
