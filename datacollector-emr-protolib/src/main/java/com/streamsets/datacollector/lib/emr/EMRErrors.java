package com.streamsets.datacollector.lib.emr;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum EMRErrors implements ErrorCode {
   EMR_0001("Assume Role is not supported on EMR yet"),
   EMR_0100("Invalid EMR configuration: {}"),
   EMR_0500("Invalid region specified: {}"),
   EMR_0510("Invalid access key id/secret"),
   EMR_0515("Invalid access key id"),
   EMR_0520("Invalid access key id/secret (signature does not match)"),
   EMR_0550("Error attempting to validate S3 URI: {}"),
   EMR_1100("Invalid {}: {}"),
   EMR_1110("{} bucket does not exist: {}"),
   EMR_1200("Cluster ID not found: {}"),
   EMR_1250("Invalid Cluster ID: {}"),
   EMR_1300("The maximum number of bootstrap actions is 16, but was {}"),
   EMR_1310("At least 1 bootstrap action is required"),
   EMR_1320("Location cannot be empty"),
   EMR_1330("Script cannot be empty"),
   EMR_1400("Invalid Step Concurrency: {}. A value greater than 1 is only supported for EMR 5.28 and later versions, but the configured EMR version was {}"),
   EMR_1500("Application ID not found: {}"),
   EMR_1510("Invalid Application ID: {}"),
   EMR_1600("Product ID not found: {}"),
   EMR_1610("Invalid Permissions for Service Catalog");

   private final String msg;

   private EMRErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static EMRErrors[] $values() {
      return new EMRErrors[]{EMR_0001, EMR_0100, EMR_0500, EMR_0510, EMR_0515, EMR_0520, EMR_0550, EMR_1100, EMR_1110, EMR_1200, EMR_1250, EMR_1300, EMR_1310, EMR_1320, EMR_1330, EMR_1400, EMR_1500, EMR_1510, EMR_1600, EMR_1610};
   }
}
