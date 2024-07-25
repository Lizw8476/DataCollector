package com.streamsets.pipeline.stage.config.elasticsearch;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   ELASTICSEARCH_00("Could not parse the index template expression: {}"),
   ELASTICSEARCH_01("Could not evaluate the index template expression: {}"),
   ELASTICSEARCH_02("Could not parse the type template expression: {}"),
   ELASTICSEARCH_03("Could not evaluate the type template expression: {}"),
   ELASTICSEARCH_04("Could not parse the docId template expression: {}"),
   ELASTICSEARCH_05("Could not evaluate the docId template expression: {}"),
   ELASTICSEARCH_06("HTTP URI cannot be empty"),
   ELASTICSEARCH_07("Invalid URI, it must be (http(s)://)<HOSTNAME>(:<PORT>) but was: '{}'"),
   ELASTICSEARCH_08("Port value out of range: '{}'"),
   ELASTICSEARCH_09("Unable to authenticate user [{}] for REST request [{}]"),
   ELASTICSEARCH_10("TrustStore path is provided but not TrustStore password"),
   ELASTICSEARCH_11("TrustStore path is set but points to a non-existing file: {}"),
   ELASTICSEARCH_12("Could not configure SSL ({})"),
   ELASTICSEARCH_13("Operation not supported: {}"),
   ELASTICSEARCH_14("Unknown action for unsupported operation: {}"),
   ELASTICSEARCH_15("Could not write record '{}' ({})"),
   ELASTICSEARCH_16("Could not index record '{}': {}"),
   ELASTICSEARCH_17("Could not index '{}' records: {}"),
   ELASTICSEARCH_18("Could not evaluate the time driver expression: {}"),
   ELASTICSEARCH_19("Document ID expression must be provided to use {} operation"),
   ELASTICSEARCH_20("User cannot be empty"),
   ELASTICSEARCH_21("Could not find _scroll_id field in response to query."),
   ELASTICSEARCH_22("Failed to fetch batch ({})"),
   ELASTICSEARCH_23("Cursor expired, please Reset Origin and restart the pipeline."),
   ELASTICSEARCH_24("Offset field '{}' not found in parsed record."),
   ELASTICSEARCH_25("Incremental mode requires the query to contain ${OFFSET} in at least one field"),
   ELASTICSEARCH_26("Changing the parallelism from '{}' to '{}' slices requires resetting the origin as it recomputes shards."),
   ELASTICSEARCH_27("Could not parse the parent ID template expression: {}"),
   ELASTICSEARCH_28("Could not evaluate the parent ID template expression: {}"),
   ELASTICSEARCH_29("Could not parse the routing template expression: {}"),
   ELASTICSEARCH_30("Could not evaluate the routing template expression: {}"),
   ELASTICSEARCH_31("Can't resolve password for TrustStore: {}"),
   ELASTICSEARCH_32("Can't resolve user: {}"),
   ELASTICSEARCH_33("Endpoint cannot be empty"),
   ELASTICSEARCH_34("Invalid Json format [{}] ({})"),
   ELASTICSEARCH_35("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   ELASTICSEARCH_36("Could not parse the additional properties expression: {}"),
   ELASTICSEARCH_37("Could not evaluate the additional properties expression: {}"),
   ELASTICSEARCH_38("Can't resolve password: {}"),
   ELASTICSEARCH_39("Invalid user name or password"),
   ELASTICSEARCH_40("User name and password cannot be null"),
   ELASTICSEARCH_41("Invalid query: {}"),
   ELASTICSEARCH_42("Could not get response body"),
   ELASTICSEARCH_43("Could not connect to the server(s) [{}] ({})"),
   ELASTICSEARCH_44("Invalid REST request [{}]"),
   ELASTICSEARCH_45("Unexpected server response: {} {} {}"),
   ELASTICSEARCH_46("User [{}] is not authorized to send REST request [{}]"),
   ELASTICSEARCH_47("Unable to authenticate for REST request [{}]"),
   ELASTICSEARCH_48("User is not authorized to send REST request [{}]"),
   ELASTICSEARCH_49("Unexpected JSON response [{}]"),
   ELASTICSEARCH_50("Invalid path [{}] ({})"),
   ELASTICSEARCH_51("No PathEscape implementation found"),
   ELASTICSEARCH_52("There should be only one implementation of PathEscape"),
   ELASTICSEARCH_53("Port value should be a number: '{}'"),
   ELASTICSEARCH_54("Mappings configuration is required"),
   ELASTICSEARCH_55("Invalid scroll timeout: {}");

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
      return new Errors[]{ELASTICSEARCH_00, ELASTICSEARCH_01, ELASTICSEARCH_02, ELASTICSEARCH_03, ELASTICSEARCH_04, ELASTICSEARCH_05, ELASTICSEARCH_06, ELASTICSEARCH_07, ELASTICSEARCH_08, ELASTICSEARCH_09, ELASTICSEARCH_10, ELASTICSEARCH_11, ELASTICSEARCH_12, ELASTICSEARCH_13, ELASTICSEARCH_14, ELASTICSEARCH_15, ELASTICSEARCH_16, ELASTICSEARCH_17, ELASTICSEARCH_18, ELASTICSEARCH_19, ELASTICSEARCH_20, ELASTICSEARCH_21, ELASTICSEARCH_22, ELASTICSEARCH_23, ELASTICSEARCH_24, ELASTICSEARCH_25, ELASTICSEARCH_26, ELASTICSEARCH_27, ELASTICSEARCH_28, ELASTICSEARCH_29, ELASTICSEARCH_30, ELASTICSEARCH_31, ELASTICSEARCH_32, ELASTICSEARCH_33, ELASTICSEARCH_34, ELASTICSEARCH_35, ELASTICSEARCH_36, ELASTICSEARCH_37, ELASTICSEARCH_38, ELASTICSEARCH_39, ELASTICSEARCH_40, ELASTICSEARCH_41, ELASTICSEARCH_42, ELASTICSEARCH_43, ELASTICSEARCH_44, ELASTICSEARCH_45, ELASTICSEARCH_46, ELASTICSEARCH_47, ELASTICSEARCH_48, ELASTICSEARCH_49, ELASTICSEARCH_50, ELASTICSEARCH_51, ELASTICSEARCH_52, ELASTICSEARCH_53, ELASTICSEARCH_54, ELASTICSEARCH_55};
   }
}
