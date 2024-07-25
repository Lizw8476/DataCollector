package com.streamsets.pipeline.stage.conf.connection;

import com.azure.storage.common.policy.RequestRetryOptions;
import com.azure.storage.common.policy.RetryPolicyType;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.apache.commons.lang3.StringUtils;

@LimitedPrivate
@Unstable
public abstract class AzureConnection {
   public static final String CREDENTIAL_RUNNER_PREFIX = "ClientSecretCredential Runner - ";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "example-blob-container",
      label = "Storage Container / File System",
      description = "Name of the storage container or file system in the storage account",
      displayPosition = 2,
      group = "#0"
   )
   public CredentialValue storageContainer;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Application ID",
      description = "Azure application id",
      displayPosition = 5,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"CLIENT", "AMI"}
   )
   public CredentialValue clientId;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Endpoint Type",
      description = "Azure Endpoint type",
      defaultValue = "ID",
      displayPosition = 6,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"CLIENT"}
   )
   @ValueChooserModel(EndpointTypeValues.class)
   public EndpointType endpointType;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Tenant ID",
      description = "Azure tenant ID",
      displayPosition = 7,
      group = "#0",
      dependsOn = "endpointType",
      triggeredByValue = {"ID"}
   )
   public CredentialValue tenantId;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "https://login.microsoftonline.com/<tenant-id>/oauth2/token",
      label = "Endpoint URL",
      description = "Azure endpoint URL",
      displayPosition = 7,
      group = "#0",
      dependsOn = "endpointType",
      triggeredByValue = {"URL"}
   )
   public String endpointURL;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application Key",
      description = "Azure application key",
      displayPosition = 8,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"CLIENT"}
   )
   public CredentialValue clientKey;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Account Shared Key",
      description = "Azure storage account shared key",
      displayPosition = 8,
      group = "#0",
      dependsOn = "authMethod",
      triggeredByValue = {"SHARED_KEY"}
   )
   public CredentialValue accountKey;

   public abstract String getAccountFqdn();

   public String getEndpointURL() {
      return this.endpointType == EndpointType.URL ? this.endpointURL : String.format(ADLSGen2Properties.AUTH_TOKEN_URL, this.tenantId.get());
   }

   public String getTenantId() {
      String id = null;
      if (this.endpointType == EndpointType.ID) {
         id = this.tenantId.get();
      } else if (this.endpointType == EndpointType.URL) {
         String[] bound = "https://login.microsoftonline.com/<tenant-id>/oauth2/token".split("<tenant-id>");
         id = StringUtils.substringBetween(this.endpointURL, bound[0], bound[1]);
      }

      return id;
   }

   public String getAccountName() {
      String trailingFullDomain = "";
      String account = this.getAccountFqdn();
      if (account.contains(".dfs.core.windows.net")) {
         trailingFullDomain = ".dfs.core.windows.net";
      } else if (account.contains(".blob.core.windows.net")) {
         trailingFullDomain = ".blob.core.windows.net";
      } else if (account.contains(".dfs.core.usgovcloudapi.net")) {
         trailingFullDomain = ".dfs.core.usgovcloudapi.net";
      } else if (account.contains(".blob.core.usgovcloudapi.net")) {
         trailingFullDomain = ".blob.core.usgovcloudapi.net";
      }

      return account.replace(trailingFullDomain, "");
   }

   public String getAzureServiceUrl() throws StageException {
      return String.format("https://%s", this.getAccountFqdn());
   }

   public RequestRetryOptions getRequestRetryOptions() {
      return new RequestRetryOptions(RetryPolicyType.EXPONENTIAL, 4, null, Duration.of(4L, ChronoUnit.SECONDS), Duration.of(120L, ChronoUnit.SECONDS), null);
   }
}
