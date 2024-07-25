package com.streamsets.pipeline.lib.datawarehouse.error;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum AzureStorageErrors implements ErrorCode {
   AZURE_STORAGE_00("Upload to Azure Storage failed '{}', {}"),
   AZURE_STORAGE_01("Stage defines an invalid URL '{}'"),
   AZURE_STORAGE_02("Azure Synapse load request failed: '{}'"),
   AZURE_STORAGE_03("Field '{}' has newline characters"),
   AZURE_STORAGE_04("Could not clean up the staged file: {}"),
   AZURE_STORAGE_05("Could not access the Azure container associated with the storage: {}"),
   AZURE_STORAGE_06("Stage File Name Prefix cannot start with '/'"),
   AZURE_STORAGE_07("Could not get a Stage File Writer instance to write the records: '{}'"),
   AZURE_STORAGE_08("Could not obtain any valid '{}'"),
   AZURE_STORAGE_09("Storage account not found: {}"),
   AZURE_STORAGE_10("Invalid Account Key"),
   AZURE_STORAGE_11("Could not load file to Azure Storage: {}"),
   AZURE_STORAGE_12("Could not delete '{}:{}' file from Azure Storage: {}"),
   AZURE_STORAGE_13("Invalid URL: {}"),
   AZURE_STORAGE_14("OAuth Authorization failed due to an error fetching token: {}"),
   AZURE_STORAGE_15("Failed to access Azure Storage: {}"),
   AZURE_STORAGE_16("Invalid SAS Token: {}"),
   AZURE_STORAGE_17("Azure Active Directory User authentication for COPY statement can only be used if Azure Synapse Authentication is also set to Azure Active Directory Authentication"),
   AZURE_STORAGE_18("Invalid directory template expression: '{}'");

   private final String msg;

   private AzureStorageErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static AzureStorageErrors[] $values() {
      return new AzureStorageErrors[]{AZURE_STORAGE_00, AZURE_STORAGE_01, AZURE_STORAGE_02, AZURE_STORAGE_03, AZURE_STORAGE_04, AZURE_STORAGE_05, AZURE_STORAGE_06, AZURE_STORAGE_07, AZURE_STORAGE_08, AZURE_STORAGE_09, AZURE_STORAGE_10, AZURE_STORAGE_11, AZURE_STORAGE_12, AZURE_STORAGE_13, AZURE_STORAGE_14, AZURE_STORAGE_15, AZURE_STORAGE_16, AZURE_STORAGE_17, AZURE_STORAGE_18};
   }
}
