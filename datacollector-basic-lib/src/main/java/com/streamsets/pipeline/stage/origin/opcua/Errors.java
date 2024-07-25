package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   OPC_UA_01("No desired OPC UA endpoints returned"),
   OPC_UA_02("Failed to connect : {}"),
   OPC_UA_03("Field cannot be empty"),
   OPC_UA_04("Failed to initialize Node IDs : {}"),
   OPC_UA_05("Failed to create Monitoring item for nodeId={} (status={})"),
   OPC_UA_06("Enable TLS for security policy: {}"),
   OPC_UA_07("No variable Node IDs found from provided root Node ID"),
   OPC_UA_08("Failed to refresh Node IDs: {})"),
   OPC_UA_09("Failed to process data : {}"),
   OPC_UA_10("Failed during browsing nodeId={} failed: {}"),
   OPC_UA_11("Failed to initialize Node IDs, values cannot be empty or null: {}"),
   OPC_UA_12("Failed to read data : {}"),
   OPC_UA_13("Failed to get the key from keystore: {}");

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
      return new Errors[]{OPC_UA_01, OPC_UA_02, OPC_UA_03, OPC_UA_04, OPC_UA_05, OPC_UA_06, OPC_UA_07, OPC_UA_08, OPC_UA_09, OPC_UA_10, OPC_UA_11, OPC_UA_12, OPC_UA_13};
   }
}
