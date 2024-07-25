package com.streamsets.lib.security.http;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class CredentialsBeanJson {
   private final String token;
   private final String principal;
   private final String keytab;
   private final String tokenSignature;
   private final String dpmUrl;
   private final List labels;
   private final String deploymentId;

   public CredentialsBeanJson(@JsonProperty("token") String token, @JsonProperty("principal") String principal, @JsonProperty("keytab") String keytab, @JsonProperty("tokenSignature") String tokenSignature, @JsonProperty("dpmUrl") String dpmUrl, @JsonProperty("labels") List labels, @JsonProperty("deploymentId") String deploymentId) {
      this.token = token;
      this.principal = principal;
      this.keytab = keytab;
      this.tokenSignature = tokenSignature;
      this.dpmUrl = dpmUrl;
      this.labels = labels;
      this.deploymentId = deploymentId;
   }

   public String getToken() {
      return this.token;
   }

   public String getKeytab() {
      return this.keytab;
   }

   public String getPrincipal() {
      return this.principal;
   }

   public String getTokenSignature() {
      return this.tokenSignature;
   }

   public String getDpmUrl() {
      return this.dpmUrl;
   }

   public List getLabels() {
      return this.labels;
   }

   public String getDeploymentId() {
      return this.deploymentId;
   }
}
