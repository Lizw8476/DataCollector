package com.streamsets.pipeline.stage.conf.connection;

public final class ADLSGen2Properties {
   public static final String HDFS_URL = "abfss://%s@%s.dfs.core.windows.net%s";
   public static final String TENANT_ID_PLACEHOLDER = "<tenant-id>";
   public static final String DEFAULT_ENDPOINT_URL = "https://login.microsoftonline.com/<tenant-id>/oauth2/token";
   public static final String AUTH_TOKEN_URL = "https://login.microsoftonline.com/<tenant-id>/oauth2/token".replace("<tenant-id>", "%s");
   public static final String ARM_TOKEN_URL = "http://169.254.169.254/metadata/identity/oauth2/token";
   public static final String FS_AZURE_ACCOUNT_AUTH_TYPE_PROPERTY_NAME = "fs.azure.account.auth.type";
   public static final String FS_AZURE_ACCOUNT_AUTH_TYPE_DEFAULT_VALUE = "OAuth";
   public static final String FS_AZURE_ACCOUNT_TOKEN_PROVIDER_TYPE_PROPERTY_NAME = "fs.azure.account.oauth.provider.type";
   public static final String FS_AZURE_ACCOUNT_OAUTH_CLIENT_ENDPOINT = "fs.azure.account.oauth2.client.endpoint";
   public static final String FS_AZURE_ACCOUNT_OAUTH_CLIENT_ID = "fs.azure.account.oauth2.client.id";
   public static final String FS_AZURE_ACCOUNT_OAUTH_CLIENT_SECRET = "fs.azure.account.oauth2.client.secret";
   public static final String FS_AZURE_ACCOUNT_OAUTH_MSI_ENDPOINT = "fs.azure.account.oauth2.msi.endpoint";
   public static final String FS_AZURE_ACCOUNT_SHARED_KEY_PROPERTY_NAME = "fs.azure.account.key.%s";
   public static final String PROTOCOL_ACCOUNT = "https://%s";
   public static final String ACCOUNT_FQDN_DFS = ".dfs.core.windows.net";
   public static final String ACCOUNT_FQDN_BLOB = ".blob.core.windows.net";
   public static final String ACCOUNT_FQDN_DFS_GOV = ".dfs.core.usgovcloudapi.net";
   public static final String ACCOUNT_FQDN_BLOB_GOV = ".blob.core.usgovcloudapi.net";

   private ADLSGen2Properties() {
   }
}
