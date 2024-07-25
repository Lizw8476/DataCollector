package com.streamsets.pipeline.lib;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum ControlHubErrors implements ErrorCode {
   CONTROL_HUB_00("Error trying to recover from a Control Hub request"),
   CONTROL_HUB_01("Received void response from Control Hub"),
   CONTROL_HUB_02("Control Hub security token expired or invalid: {}"),
   CONTROL_HUB_03("Client error occurred with status \"{} {}\" due to {}"),
   CONTROL_HUB_04("Unexpected exception from Control Hub"),
   CONTROL_HUB_05("Failed to retrieve job metrics: {}"),
   CONTROL_HUB_06("Unexpected exception from Control Hub: {}"),
   CONTROL_HUB_07("Request timeout occurred with status \"{} {}\" due to {}"),
   CONTROL_HUB_08("Incorrect Control Hub username or password: {}"),
   CONTROL_HUB_09("Failed to retrieve the current status of the job with ID \"{}\": {}"),
   CONTROL_HUB_10("Failed to retrieve the status of the jobs with IDs {}: {} "),
   CONTROL_HUB_11("Failed to retrieve the jobs matching \"{}\" using search mode \"{}\": {}"),
   CONTROL_HUB_12("Failed to start job \"{}\": {}"),
   CONTROL_HUB_13("Failed to create and start the job instances from the job template \"{}\": {} "),
   CONTROL_HUB_14("Failed to reset the offset of the job with ID \"{}\": {} "),
   CONTROL_HUB_15("Error processing the Control Hub URL \"{}\": {}"),
   CONTROL_HUB_16("Server error occurred with status \"{} {}\" due to {}"),
   CONTROL_HUB_17("Unexpected error occurred with status \"{} {}\" due to {}"),
   CONTROL_HUB_18("Protocol error executing Control Hub request: {}"),
   CONTROL_HUB_19("Unauthorized access, the credentials might have expired or be invalid: Status {} - {}"),
   CONTROL_HUB_20("Failed to get information from Control Hub: {}");

   private final String message;

   private ControlHubErrors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static ControlHubErrors[] $values() {
      return new ControlHubErrors[]{CONTROL_HUB_00, CONTROL_HUB_01, CONTROL_HUB_02, CONTROL_HUB_03, CONTROL_HUB_04, CONTROL_HUB_05, CONTROL_HUB_06, CONTROL_HUB_07, CONTROL_HUB_08, CONTROL_HUB_09, CONTROL_HUB_10, CONTROL_HUB_11, CONTROL_HUB_12, CONTROL_HUB_13, CONTROL_HUB_14, CONTROL_HUB_15, CONTROL_HUB_16, CONTROL_HUB_17, CONTROL_HUB_18, CONTROL_HUB_19, CONTROL_HUB_20};
   }
}
