package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   FORCE_00("A configuration is invalid because: {}"),
   FORCE_01("Error creating Bulk API job: {}"),
   FORCE_02("Error getting Bulk API batch info: {}"),
   FORCE_03("Batch failed: {}"),
   FORCE_04("Record read failed: {}"),
   FORCE_05("Get query result failed: {}"),
   FORCE_06("Can't find offset column '{}' in result header: {}"),
   FORCE_07("SOQL query must include '{}' in WHERE clause and in ORDER BY clause before other columns."),
   FORCE_08("Error querying SOAP API: {}"),
   FORCE_09("Streaming API Error: {}"),
   FORCE_10("Thread interrupted: {}"),
   FORCE_11("Writing record id '{}' failed due to: {}"),
   FORCE_12("Invalid SObject name template expression '{}': {}"),
   FORCE_13("Error writing to Salesforce: {}"),
   FORCE_14("Failed to create delimited data generator : {}"),
   FORCE_15("No results for query: '{}'"),
   FORCE_16("Failed to evaluate expression: '{}'"),
   FORCE_17("Exception executing query: '{}' - '{}'"),
   FORCE_18("Since the default value of '{}' is not empty, its data type cannot be '" + DataType.USE_SALESFORCE_TYPE.getLabel() + "'."),
   FORCE_19("Error getting user info: {}"),
   FORCE_20("Failed to parse Salesforce field '{}' to SDC field with value {}."),
   FORCE_21("Can't get metadata for object: {}"),
   FORCE_22("Can't find offset column {} in the returned data. Ensure it is present in the query."),
   FORCE_23("Unsupported operation in record header: {}"),
   FORCE_24("Invalid External ID Field expression '{}': {}"),
   FORCE_25("Preview timed out before the origin retrieved data. Try increasing the timeout."),
   FORCE_26("Pipeline was stopped as the origin was retrieving data."),
   FORCE_27("Error parsing SOQL query: {}"),
   FORCE_28("Error retrieving data: {}"),
   FORCE_29("Malformed ID: {}"),
   FORCE_30("Invalid field name: {}"),
   FORCE_31("SOQL query can't include ORDER BY clause when PK Chunking is enabled."),
   FORCE_32("SOQL query can't use Id field in a WHERE clause when PK Chunking is enabled."),
   FORCE_33("Can't repeat an incremental query when PK Chunking is enabled."),
   FORCE_34("Can't create HTTP client"),
   FORCE_35("Record ID missing"),
   FORCE_36("Exception creating XMLEventReader"),
   FORCE_37("Exception reading XML Stream"),
   FORCE_38("No type on XML Record"),
   FORCE_39("Unexpected end of XML Stream"),
   FORCE_40("CDC record is missing ChangeEventHeader"),
   FORCE_41("Unexpected event type in XML Stream: {}"),
   FORCE_42("Can only follow one level of external ID relationship: {}"),
   FORCE_43("Can't find type for field name: {}"),
   FORCE_44("Can't find Id field for field name: {}"),
   FORCE_45("Can't retrieve record with id: {}"),
   FORCE_46("Can't get schema with Id: {}"),
   FORCE_47("Failed to log in to Salesforce with provided credentials."),
   FORCE_48("Problem generating JWT. Ensure consumer key, secret, and private key are correctly formatted."),
   FORCE_49("Failure to obtain session ID from Salesforce. Ensure that your app is authorized."),
   FORCE_50("Unexpected error generating Salesforce client: {}"),
   FORCE_51("Wrong API version number"),
   FORCE_52("Bulk API Job finished with unexpected state: {} - {} - {}"),
   FORCE_53("Error building record creator"),
   FORCE_54("Failed to read headers: {}"),
   FORCE_55("Error in Bulk 2 Reader thread"),
   FORCE_56("Bulk 2 Reader thread interrupted"),
   FORCE_57("Bulk 2 Writer thread interrupted"),
   FORCE_58("Exception reading CSV Data"),
   FORCE_59("Exception writing to Salesforce: {}, {}"),
   FORCE_60("HTTP Error writing to Salesforce: {} - {} - {}"),
   FORCE_61("Tried to set job {} to state {}, but it's state is {}"),
   FORCE_62("Exception starting HTTP client: {}"),
   FORCE_63("Failed to get job query result after {} attempts."),
   FORCE_64("Error buffering response input stream"),
   FORCE_65("Unexpected error processing lookup record"),
   FORCE_66("Error reading input stream for writer response"),
   FORCE_67("Relationship {} from object {} has no related objects."),
   FORCE_68("Relationship {} from object {} relates to more than one object, consider using a junction object instead.");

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
      return new Errors[]{FORCE_00, FORCE_01, FORCE_02, FORCE_03, FORCE_04, FORCE_05, FORCE_06, FORCE_07, FORCE_08, FORCE_09, FORCE_10, FORCE_11, FORCE_12, FORCE_13, FORCE_14, FORCE_15, FORCE_16, FORCE_17, FORCE_18, FORCE_19, FORCE_20, FORCE_21, FORCE_22, FORCE_23, FORCE_24, FORCE_25, FORCE_26, FORCE_27, FORCE_28, FORCE_29, FORCE_30, FORCE_31, FORCE_32, FORCE_33, FORCE_34, FORCE_35, FORCE_36, FORCE_37, FORCE_38, FORCE_39, FORCE_40, FORCE_41, FORCE_42, FORCE_43, FORCE_44, FORCE_45, FORCE_46, FORCE_47, FORCE_48, FORCE_49, FORCE_50, FORCE_51, FORCE_52, FORCE_53, FORCE_54, FORCE_55, FORCE_56, FORCE_57, FORCE_58, FORCE_59, FORCE_60, FORCE_61, FORCE_62, FORCE_63, FORCE_64, FORCE_65, FORCE_66, FORCE_67, FORCE_68};
   }
}
