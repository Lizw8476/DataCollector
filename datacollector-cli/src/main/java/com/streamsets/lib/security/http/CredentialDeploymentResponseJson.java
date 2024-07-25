package com.streamsets.lib.security.http;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class CredentialDeploymentResponseJson {
   private final String sdcId;
   private final CredentialDeploymentStatus credentialDeploymentStatus;

   @JsonCreator
   public CredentialDeploymentResponseJson(@JsonProperty("sdcId") String sdcId, @JsonProperty("credentialDeploymentStatus") CredentialDeploymentStatus credentialDeploymentStatus) {
      this.sdcId = sdcId;
      this.credentialDeploymentStatus = credentialDeploymentStatus;
   }

   public String getSdcId() {
      return this.sdcId;
   }

   public CredentialDeploymentStatus getCredentialDeploymentStatus() {
      return this.credentialDeploymentStatus;
   }
}
