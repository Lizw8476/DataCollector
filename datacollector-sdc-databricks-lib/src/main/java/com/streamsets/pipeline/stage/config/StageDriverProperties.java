package com.streamsets.pipeline.stage.config;

import com.amazonaws.util.StringUtils;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.common.s3.AwsS3Connection;
import com.streamsets.pipeline.stage.conf.connection.ADLSGen2Connection;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;
import java.util.HashMap;
import java.util.Map;

public class StageDriverProperties {
   private static final String USER_AGENT = "User-Agent";
   private static final String STREAMSETS = "streamsets";

   private StageDriverProperties() {
   }

   public static Map get(String stageLocation, ADLSGen2Connection connection, AwsS3Connection s3Connection) {
      Map extraDriverProperties = new HashMap();
      extraDriverProperties.put("User-Agent", "streamsets");
      switch (stageLocation) {
         case "AWS_S3":
            CredentialValue s3AccessKey = s3Connection.awsConfig.awsAccessKeyId;
            CredentialValue s3SecretKey = s3Connection.awsConfig.awsSecretAccessKey;
            if (!s3Connection.awsConfig.credentialMode.equals(AWSCredentialMode.WITH_IAM_ROLES) && s3AccessKey != null && !StringUtils.isNullOrEmpty(s3AccessKey.get()) && s3SecretKey != null && !StringUtils.isNullOrEmpty(s3SecretKey.get())) {
               extraDriverProperties.put("fs.s3n.awsAccessKeyId", s3AccessKey.get());
               extraDriverProperties.put("fs.s3n.awsSecretAccessKey", s3SecretKey.get());
            }
            break;
         case "ADLS_GEN2":
            switch (connection.authMethod) {
               case SHARED_KEY:
                  extraDriverProperties.put(String.format("fs.azure.account.key.%s", connection.getAccountFqdn()), connection.accountKey.get());
                  break;
               case CLIENT:
                  extraDriverProperties.put("fs.azure.account.auth.type", "OAuth");
                  extraDriverProperties.put("fs.azure.account.oauth.provider.type", "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider");
                  extraDriverProperties.put("fs.azure.account.oauth2.client.id", connection.clientId.get());
                  extraDriverProperties.put("fs.azure.account.oauth2.client.secret", connection.clientKey.get());
                  extraDriverProperties.put("fs.azure.account.oauth2.client.endpoint", connection.getEndpointURL());
               case AMI:
            }
         case "GCS":
         case "NONE":
      }

      return extraDriverProperties;
   }
}
