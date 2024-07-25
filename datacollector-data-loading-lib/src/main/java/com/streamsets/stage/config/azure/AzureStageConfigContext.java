package com.streamsets.stage.config.azure;

import com.google.common.base.Preconditions;

public class AzureStageConfigContext {
   private final String container;
   private final String blobPrefix;
   private final AzureAccessor azureAccessor;

   public static Builder builder() {
      return new Builder();
   }

   public AzureStageConfigContext(String container, String blobPrefix, AzureAccessor azureAccessor) {
      this.container = container;
      this.blobPrefix = blobPrefix;
      this.azureAccessor = azureAccessor;
   }

   public String getContainer() {
      return this.container;
   }

   public String getBlobPrefix() {
      return this.blobPrefix;
   }

   public AzureAccessor getAzureAccessor() {
      return this.azureAccessor;
   }

   public static class Builder {
      private String container;
      private String blobPrefix;
      private AzureAccessor azureAccessor;

      public Builder setContainer(String container) {
         this.container = container;
         return this;
      }

      public Builder setPrefix(String blobPrefix) {
         this.blobPrefix = blobPrefix;
         return this;
      }

      public Builder setAzureAccessor(AzureAccessor azureAccessor) {
         this.azureAccessor = azureAccessor;
         return this;
      }

      public AzureStageConfigContext build() {
         Preconditions.checkState(this.container != null, "container cannot be NULL");
         Preconditions.checkState(this.blobPrefix != null, "blobPrefix cannot be NULL");
         Preconditions.checkState(this.azureAccessor != null, "azureAccessor cannot be NULL");
         return new AzureStageConfigContext(this.container, this.blobPrefix, this.azureAccessor);
      }
   }
}
