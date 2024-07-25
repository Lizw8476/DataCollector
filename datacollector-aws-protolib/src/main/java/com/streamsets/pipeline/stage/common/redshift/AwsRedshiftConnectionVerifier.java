package com.streamsets.pipeline.stage.common.redshift;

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
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Amazon Redshift Connection Verifier",
   description = "Verifies connections for Amazon Redshift",
   upgraderDef = "upgrader/AwsRedshiftConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(AwsRedshiftConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_AWS_REDSHIFT",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class AwsRedshiftConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(AwsRedshiftConnectionVerifier.class);
   private static final String POSTGRES_CONNECTION_STRING = "jdbc:postgresql://%s";
   private static final String POSTGRES_DRIVER = "org.postgresql.Driver";
   private static final String REDSHIFT_CONNECTION_STRING = "jdbc:redshift:iam://%s?AccessKeyID=%s&SecretAccessKey=%s&DbUser=%s&AutoCreate=%s%s";
   private static final String REDSHIFT_GROUPS_STRING = "&DbGroups=%s";
   private static final String REDSHIFT_DRIVER = "com.amazon.redshift.jdbc42.Driver";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_AWS_REDSHIFT",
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
   public AwsRedshiftConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      Properties props = new Properties();
      String jdbcConnectionString;
      String driverClassName;
      if (this.connection.awsConfig.credentialMode == AWSCredentialMode.WITH_IAM_ROLES) {
         props.setProperty("user", this.connection.dbUser.get());
         props.setProperty("password", this.connection.dbPass.get());
         driverClassName = "org.postgresql.Driver";
         jdbcConnectionString = String.format("jdbc:postgresql://%s", this.connection.endpoint);
      } else {
         driverClassName = "com.amazon.redshift.jdbc42.Driver";
         String dbGroups = this.connection.dbGroups.isEmpty() ? "" : String.format("&DbGroups=%s", String.join(", ", this.connection.dbGroups));
         jdbcConnectionString = String.format("jdbc:redshift:iam://%s?AccessKeyID=%s&SecretAccessKey=%s&DbUser=%s&AutoCreate=%s%s", this.connection.endpoint, this.connection.awsConfig.awsAccessKeyId.get(), this.connection.awsConfig.awsSecretAccessKey.get(), this.connection.dbUser.get(), this.connection.autoCreateUser, dbGroups);
      }

      try {
         Class.forName(driverClassName);
      } catch (Exception var7) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue("REDSHIFT", "connection", Errors.REDSHIFT_00, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            DriverManager.getConnection(jdbcConnectionString, props);
         } catch (SQLException var6) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue("REDSHIFT", "connection", Errors.REDSHIFT_01, new Object[]{var6.getLocalizedMessage()}));
         }
      }

      return issues;
   }
}
