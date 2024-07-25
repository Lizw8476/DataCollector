package com.streamsets.datacollector.security;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   SECURITY_001("PEM contains invalid base 64 data: {}"),
   SECURITY_002("Could not create a X.509 certificate out of the PEM: {}"),
   SECURITY_003("Could not add X.509 certificate to KeyStore: {}"),
   SECURITY_004("Could not save KeyStore to file: {}"),
   SECURITY_005("Could not create KeyStore file: {}"),
   SECURITY_006("Could not create a Private Key out of the PEM: {}");

   private final String msg;

   private Errors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{SECURITY_001, SECURITY_002, SECURITY_003, SECURITY_004, SECURITY_005, SECURITY_006};
   }
}
