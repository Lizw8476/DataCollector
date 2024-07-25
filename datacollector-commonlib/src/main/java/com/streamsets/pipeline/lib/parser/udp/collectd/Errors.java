package com.streamsets.pipeline.lib.parser.udp.collectd;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   COLLECTD_00("Corrupt message: '{}'"),
   COLLECTD_01("Unsupported Value type: {}"),
   COLLECTD_02("Signature verification failed. {}"),
   COLLECTD_03("Decryption failed: {}");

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
      return new Errors[]{COLLECTD_00, COLLECTD_01, COLLECTD_02, COLLECTD_03};
   }
}
