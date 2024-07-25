package com.streamsets.pipeline.stage.destination.cassandra;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   CASSANDRA_00("No valid contact points provided."),
   CASSANDRA_01("Contact node value cannot be empty"),
   CASSANDRA_02("Table name must be fully qualified with a key space."),
   CASSANDRA_03("Failed to establish connection to Cassandra: {}"),
   CASSANDRA_04("Couldn't resolve hostname for contact node [{}]."),
   CASSANDRA_05("Could not connect to Cassandra cluster: {}"),
   CASSANDRA_06("Could not prepare record id'{}' due to: {}"),
   CASSANDRA_07("Could not insert batch due to: {}"),
   CASSANDRA_08("Invalid column mappings specified. Table doesn't have columns: {}"),
   CASSANDRA_09("Could not insert batch which included record: '{}': {}"),
   CASSANDRA_10("Requested Auth Provider '{}' not available. Please ensure you have the DSE driver jar installed."),
   CASSANDRA_11("Request timeout: Request didn't finish after {} milliseconds"),
   CASSANDRA_12("Fully Qualified Table Name '{}' does not exist");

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
      return new Errors[]{CASSANDRA_00, CASSANDRA_01, CASSANDRA_02, CASSANDRA_03, CASSANDRA_04, CASSANDRA_05, CASSANDRA_06, CASSANDRA_07, CASSANDRA_08, CASSANDRA_09, CASSANDRA_10, CASSANDRA_11, CASSANDRA_12};
   }
}
