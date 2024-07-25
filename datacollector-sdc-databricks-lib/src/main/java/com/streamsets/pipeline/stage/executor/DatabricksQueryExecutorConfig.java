package com.streamsets.pipeline.stage.executor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.DatabricksErrorCodeRetriever;
import com.streamsets.pipeline.lib.jdbc.HikariPoolConfigBean;
import com.streamsets.pipeline.stage.common.s3.AwsS3Connection;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.conf.connection.OAuthProviderType;
import com.streamsets.pipeline.stage.config.StageDriverProperties;
import com.streamsets.pipeline.stage.executor.jdbc.Groups;
import com.streamsets.pipeline.stage.executor.jdbc.JdbcQueryExecutorConfig;
import java.util.List;

public class DatabricksQueryExecutorConfig extends JdbcQueryExecutorConfig {
   private static final String BASE_CONFIG_PATH = "config.";
   private static final String ACCOUNT_NAME_PATH = "config.accountName";
   private static final String ACCOUNT_NAME_SUFFIX = ".dfs.core.windows.net";
   @ConfigDefBean
   public DatabricksHikariPoolConfigBean hikariConfigBean;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.LIST,
      mode = Mode.SQL,
      label = "Spark SQL Query",
      description = "Spark SQL Queries to execute for each incoming record/event.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      displayPosition = 46,
      group = "JDBC"
   )
   public List queries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Batch Commit",
      description = "Whether the executor should commit each batch or not",
      defaultValue = "false",
      displayPosition = 52,
      group = "ADVANCED"
   )
   public boolean batchCommit = false;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      defaultValue = "AWS_S3",
      type = Type.MODEL,
      label = "Storage Location",
      description = "Storage location to connect to and copy data from",
      displayPosition = -1000,
      group = "STORAGE"
   )
   @ValueChooserModel(StorageLocationChooserValues.class)
   public StorageLocation storageLocation;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AWS_S3",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "STORAGE",
      dependencies = {@Dependency(
   configName = "storageLocation",
   triggeredByValues = {"AWS_S3"}
)},
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String s3ConnectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"STORAGE", "STORAGE"},
      dependencies = {@Dependency(
   configName = "s3ConnectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public AwsS3Connection s3Connection;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ADLS_GEN2",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "STORAGE",
      dependencies = {@Dependency(
   configName = "storageLocation",
   triggeredByValues = {"ADLS_GEN2"}
)},
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String adlsGen2ConnectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"STORAGE"},
      dependencies = {@Dependency(
   configName = "adlsGen2ConnectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ADLSGen2Connection adlsGen2Connection;

   public List getQueries() {
      return this.queries;
   }

   public void init(Stage.Context context, List issues) {
      super.init(context, issues);
      if (this.storageLocation.equals(StorageLocation.ADLS_GEN2) && this.adlsGen2Connection.authMethod.equals(OAuthProviderType.SHARED_KEY) && !this.adlsGen2Connection.getAccountFqdn().endsWith(".dfs.core.windows.net")) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "config.accountName", DatabricksErrors.DATABRICKS_00, new Object[0]));
      }

   }

   public void defineErrorCodeRetriever() {
      this.setErrorCodeRetriever(DatabricksErrorCodeRetriever.getInstance());
   }

   protected void addDriverAdditionalProperties() {
      this.getHikariConfigBean().addExtraDriverProperties(StageDriverProperties.get(this.storageLocation.name(), this.adlsGen2Connection, this.s3Connection));
   }

   protected void overrideDefaultValues() {
      this.getHikariConfigBean().setAutoCommit(true);
      this.setBatchCommit(false);
   }

   public HikariPoolConfigBean getHikariConfigBean() {
      return this.hikariConfigBean;
   }
}
