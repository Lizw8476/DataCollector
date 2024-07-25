package com.streamsets.stage.config.azure;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum AzureErrors implements ErrorCode {
   AZURE_00("Invalid Credentials: {}"),
   AZURE_01("Could not load file to Azure Storage: {}"),
   AZURE_02("Could not delete '{}:{}' file from Azure Storage: {}"),
   AZURE_03("Invalid URL: {}"),
   AZURE_04("Invalid Account FQDN"),
   AZURE_05("Could not list files '{}:{}' from Azure Storage: {}"),
   AZURE_06("Could not download file '{}:{}' from Azure Storage: {}"),
   AZURE_07("Could not extract tenant id from endpoint URL '{}'");

   private final String msg;

   private AzureErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static AzureErrors[] $values() {
      return new AzureErrors[]{AZURE_00, AZURE_01, AZURE_02, AZURE_03, AZURE_04, AZURE_05, AZURE_06, AZURE_07};
   }
}
