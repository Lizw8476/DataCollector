package com.streamsets.pipeline.solr.api;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   SOLR_00("Solr URI cannot be empty"),
   SOLR_01("ZooKeeper Connection String cannot be empty"),
   SOLR_02("Fields value cannot be empty"),
   SOLR_03("Could not connect to the Solr instance: {}"),
   SOLR_04("Could not write record '{}': {}"),
   SOLR_05("Could not index '{}' records: {}"),
   SOLR_06("Record is missing mapped fields: {}"),
   SOLR_07("Record is missing required fields: {}"),
   SOLR_08("Record is missing optional fields: {}"),
   SOLR_09("Record Field type in '{}' is not correct. It must be MAP or LIST_MAP but it is '{}'"),
   SOLR_10("Record does not contain any value in path: {}"),
   SOLR_11("Fields path cannot be empty"),
   SOLR_12("Mapping is missing Solr required fields: {}"),
   SOLR_13("Mapping is missing Solr optional fields: {}"),
   SOLR_14("Connection timeout cannot be negative"),
   SOLR_15("Socket timeout cannot be negative");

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
      return new Errors[]{SOLR_00, SOLR_01, SOLR_02, SOLR_03, SOLR_04, SOLR_05, SOLR_06, SOLR_07, SOLR_08, SOLR_09, SOLR_10, SOLR_11, SOLR_12, SOLR_13, SOLR_14, SOLR_15};
   }
}
