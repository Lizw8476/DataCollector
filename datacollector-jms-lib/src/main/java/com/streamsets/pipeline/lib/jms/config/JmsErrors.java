package com.streamsets.pipeline.lib.jms.config;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum JmsErrors implements ErrorCode {
   JMS_00("Could not create initial context '{}' with provider URL '{}' : {}"),
   JMS_01("Could not create connection factory '{}' : {}"),
   JMS_02("Unable to create connection using '{}': {}"),
   JMS_03("Unable to create connection using '{}' with credentials: {}"),
   JMS_04("Unable to start connection: {}"),
   JMS_05("Unable to find destination '{}': {}"),
   JMS_06("Unable to create session: {}"),
   JMS_07("Error relieved on message consume: {}"),
   JMS_08("Commit threw error: {}"),
   JMS_09("Rollback threw error: {}"),
   JMS_10("Unknown message type '{}'"),
   JMS_11("Unable to create consumer: {}"),
   JMS_12("Could not write record: {}"),
   JMS_13("Could not produce message: {}"),
   JSM_14("Can't create producer: {}"),
   JMS_20("After error '{}' parsing message, another error '{}' was encountered while trying to serialize message '{}' of container '{}'"),
   JMS_21("Cannot parse record from message '{}': {}"),
   JMS_22("Unsupported charset '{}'"),
   JMS_30("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}");

   private final String msg;

   private JmsErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static JmsErrors[] $values() {
      return new JmsErrors[]{JMS_00, JMS_01, JMS_02, JMS_03, JMS_04, JMS_05, JMS_06, JMS_07, JMS_08, JMS_09, JMS_10, JMS_11, JMS_12, JMS_13, JSM_14, JMS_20, JMS_21, JMS_22, JMS_30};
   }
}
