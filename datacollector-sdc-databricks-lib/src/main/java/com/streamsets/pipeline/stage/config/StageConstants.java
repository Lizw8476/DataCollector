package com.streamsets.pipeline.stage.config;

public final class StageConstants {
   public static final String AWS_ACCESS_KEY = "fs.s3n.awsAccessKeyId";
   public static final String AWS_SECRET_KEY = "fs.s3n.awsSecretAccessKey";
   public static final String AZURE_GEN2_AUTH_TYPE = "fs.azure.account.auth.type";
   public static final String AZURE_GEN2_OAUTH = "OAuth";
   public static final String AZURE_GEN2_OAUTH_PROV = "fs.azure.account.oauth.provider.type";
   public static final String AZURE_GEN2_OAUTH_CLASS = "org.apache.hadoop.fs.azurebfs.oauth2.ClientCredsTokenProvider";
   public static final String AZURE_GEN2_CLIENT_ID = "fs.azure.account.oauth2.client.id";
   public static final String AZURE_GEN2_CLIENT_KEY = "fs.azure.account.oauth2.client.secret";
   public static final String AZURE_GEN2_CLIENT_ENDPOINT = "fs.azure.account.oauth2.client.endpoint";
   public static final String AZURE_GEN2_STORAGE_ACCOUNT = "fs.azure.account.key.%s";

   private StageConstants() {
   }
}
