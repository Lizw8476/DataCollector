package com.streamsets.pipeline.lib.opcuaclient.connection;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.eclipse.milo.opcua.stack.core.security.SecurityPolicy;

@GenerateResourceBundle
public enum SecurityPolicyValues implements Label {
   NONE("None", SecurityPolicy.None),
   BASIC_128_RSA_15("Basic128Rsa15", SecurityPolicy.Basic128Rsa15),
   BASIC_256("Basic256", SecurityPolicy.Basic256),
   BASIC_256_SHA_256("Basic256Sha256", SecurityPolicy.Basic256Sha256);

   private final String label;
   private final SecurityPolicy securityPolicy;

   private SecurityPolicyValues(String label, SecurityPolicy securityPolicy) {
      this.label = label;
      this.securityPolicy = securityPolicy;
   }

   public String getLabel() {
      return this.label;
   }

   public SecurityPolicy getSecurityPolicy() {
      return this.securityPolicy;
   }

   // $FF: synthetic method
   private static SecurityPolicyValues[] $values() {
      return new SecurityPolicyValues[]{NONE, BASIC_128_RSA_15, BASIC_256, BASIC_256_SHA_256};
   }
}
