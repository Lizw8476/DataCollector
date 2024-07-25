package com.streamsets.pipeline.lib.parser.net.syslog;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SYSLOG_00("Corrupt message: '{}'"),
   SYSLOG_01("Corrupt message: invalid priority: {}: '{}'"),
   SYSLOG_02("Corrupt message: no data except priority: '{}'"),
   SYSLOG_03("Corrupt message: missing hostname: '{}'"),
   SYSLOG_04("Corrupt message: bad timestamp format: '{}'"),
   SYSLOG_05("Corrupt message: bad timestamp format: {}: '{}'"),
   SYSLOG_06("Corrupt message: bad timestamp format, no timezone: '{}'"),
   SYSLOG_07("Corrupt message: bad timestamp format, fractional portion: '{}'"),
   SYSLOG_08("Corrupt message: bad timestamp format, invalid timezone: '{}'"),
   SYSLOG_09("Not a valid RFC5424 timestamp: '{}'"),
   SYSLOG_10("Not a valid RFC3164 timestamp: '{}'"),
   SYSLOG_20("Error parsing Syslog message: '{}'");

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
      return new Errors[]{SYSLOG_00, SYSLOG_01, SYSLOG_02, SYSLOG_03, SYSLOG_04, SYSLOG_05, SYSLOG_06, SYSLOG_07, SYSLOG_08, SYSLOG_09, SYSLOG_10, SYSLOG_20};
   }
}
