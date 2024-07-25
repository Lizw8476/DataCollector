package com.streamsets.pipeline.stage.conf.datalake;

import com.streamsets.pipeline.api.Label;

public enum StagingToDwhAuthMethod implements Label {
   SAS("Shared Access Signature (SAS)"),
   SERVICE_PRINCIPALS("Azure Active Directory with Service Principal"),
   STORAGE_ACCOUNT_KEY("Storage Account Key"),
   MANAGED_IDENTITY("Managed Identity (VNet Service Endpoints)"),
   AAD_USER("Azure Active Directory User");

   private final String label;

   private StagingToDwhAuthMethod(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static StagingToDwhAuthMethod[] $values() {
      return new StagingToDwhAuthMethod[]{SAS, SERVICE_PRINCIPALS, STORAGE_ACCOUNT_KEY, MANAGED_IDENTITY, AAD_USER};
   }
}
