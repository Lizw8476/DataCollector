package com.streamsets.lib.security.http;

public enum CredentialDeploymentStatus {
   CREDENTIAL_NOT_USED_ALREADY_DEPLOYED,
   CREDENTIAL_USED_AND_DEPLOYED;

   // $FF: synthetic method
   private static CredentialDeploymentStatus[] $values() {
      return new CredentialDeploymentStatus[]{CREDENTIAL_NOT_USED_ALREADY_DEPLOYED, CREDENTIAL_USED_AND_DEPLOYED};
   }
}
