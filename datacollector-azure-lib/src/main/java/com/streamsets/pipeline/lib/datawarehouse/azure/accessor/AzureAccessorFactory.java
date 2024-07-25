package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.conf.datalake.AzureStorageType;

public class AzureAccessorFactory {
   private final AzureCredentialConfigs credentialConfigs;
   private final AzureConnectionConfigs connectionConfigs;
   private final Target.Context context;

   public static Builder builder() {
      return new Builder();
   }

   AzureAccessorFactory(AzureCredentialConfigs credentialConfigs, AzureConnectionConfigs connectionConfigs, Target.Context context) {
      this.credentialConfigs = credentialConfigs;
      this.connectionConfigs = connectionConfigs;
      this.context = context;
   }

   public AzureAccessor getAzureAccessor() {
      Object accessor;
      if (this.connectionConfigs.getStorageType() == AzureStorageType.ADLSG2) {
         accessor = new AzureDfsAccessor(this.credentialConfigs, this.connectionConfigs, this.context);
      } else {
         accessor = new AzureBlobAccessor(this.credentialConfigs, this.connectionConfigs, this.context);
      }

      return (AzureAccessor)accessor;
   }

   public static class Builder {
      private AzureCredentialConfigs credentialConfigs;
      private AzureConnectionConfigs connectionConfigs;
      private Target.Context context;

      private Builder() {
      }

      public Builder setCredentialConfigs(AzureCredentialConfigs credentialConfigs) {
         this.credentialConfigs = credentialConfigs;
         return this;
      }

      public Builder setConnectionConfigs(AzureConnectionConfigs connectionConfigs) {
         this.connectionConfigs = connectionConfigs;
         return this;
      }

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public AzureAccessorFactory build() {
         Utils.checkNotNull(this.credentialConfigs, "credentialConfigs");
         Utils.checkNotNull(this.connectionConfigs, "connectionConfigs");
         return new AzureAccessorFactory(this.credentialConfigs, this.connectionConfigs, this.context);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }
}
