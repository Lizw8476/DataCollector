package com.streamsets.pipeline.stage.conf.connection;

import com.streamsets.pipeline.api.Label;

public enum BlobStorageAuthenticationType implements Label {
   CLIENT("OAuth with Service Principal"),
   AMI("Azure Managed Identity"),
   SHARED_KEY("Shared Key"),
   SAS_TOKEN("SAS Token");

   private final String label;

   private BlobStorageAuthenticationType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BlobStorageAuthenticationType[] $values() {
      return new BlobStorageAuthenticationType[]{CLIENT, AMI, SHARED_KEY, SAS_TOKEN};
   }
}
