package com.streamsets.pipeline.lib.tls;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum TlsConfigErrors implements ErrorCode {
   TLS_01("{}store file does not exist at {}"),
   TLS_02("{} is a not valid path for {}store because it contains an empty space."),
   TLS_05("Key store and/or trust store file must be specified."),
   TLS_20("Error attempting to create {}store instance: {}"),
   TLS_21("Error attempting to load {}store at {}: {}"),
   TLS_22("Error attempting to load key manager algorithm {}: {}"),
   TLS_23("Error attempting to initialize key store with key manager: {}"),
   TLS_50("Error attempting to load trust manager algorithm {}: {}"),
   TLS_51("Error attempting to initialize trust store with key manager: {}"),
   TLS_60("Certificate Chain must contain at least one certificate");

   private final String msg;

   private TlsConfigErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static TlsConfigErrors[] $values() {
      return new TlsConfigErrors[]{TLS_01, TLS_02, TLS_05, TLS_20, TLS_21, TLS_22, TLS_23, TLS_50, TLS_51, TLS_60};
   }
}
