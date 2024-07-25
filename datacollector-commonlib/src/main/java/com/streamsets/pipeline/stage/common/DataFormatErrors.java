package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.config.AvroSchemaLookupMode;

@GenerateResourceBundle
public enum DataFormatErrors implements ErrorCode {
   DATA_FORMAT_01("Max data object length cannot be less than 1"),
   DATA_FORMAT_03("Invalid XML element name or XPath expression '{}': {}"),
   DATA_FORMAT_04("Unsupported data format '{}'"),
   DATA_FORMAT_05("Unsupported charset '{}'"),
   DATA_FORMAT_06("Cannot create the parser factory: {}"),
   DATA_FORMAT_07("Protobuf Descriptor File (.desc) location must be specified. It must be relative to the resources directory"),
   DATA_FORMAT_08("Message type must be specified"),
   DATA_FORMAT_09("Protobuf Descriptor File '{}' does not exist"),
   DATA_FORMAT_10("Error getting descriptor for message '{}' using protobuf descriptor file '{}', reason: {}"),
   DATA_FORMAT_11(AvroSchemaLookupMode.AUTO.getLabel() + " is not supported for this stage"),
   DATA_FORMAT_12("Data format must be specified"),
   DATA_FORMAT_200("Field cannot be empty"),
   DATA_FORMAT_201("Cannot create the parser factory: {}"),
   DATA_FORMAT_202("Hadoop-LZO compression library (external library hadoop-lzo) has not been installed. Install library to create lzo compressed files."),
   DATA_FORMAT_203("Error loading library Hadoop-LZO: {}"),
   DATA_FORMAT_300("Error validating avro schema : {}"),
   DATA_FORMAT_301("Error getting default values from avro schema : {}"),
   DATA_FORMAT_302("Input data is not Base64 for record: {}"),
   DATA_FORMAT_303("Could not parse XML object '{}'"),
   DATA_FORMAT_304("Unmapped XPath namespace prefixes defined in record separator {}"),
   DATA_FORMAT_400("collectd Types DB '{}' not found"),
   DATA_FORMAT_401("collectd Auth File '{}' not found"),
   DATA_FORMAT_500("Line separator can only be either 1 or two characters, given '{}' ({} characters)");

   private final String msg;

   private DataFormatErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static DataFormatErrors[] $values() {
      return new DataFormatErrors[]{DATA_FORMAT_01, DATA_FORMAT_03, DATA_FORMAT_04, DATA_FORMAT_05, DATA_FORMAT_06, DATA_FORMAT_07, DATA_FORMAT_08, DATA_FORMAT_09, DATA_FORMAT_10, DATA_FORMAT_11, DATA_FORMAT_12, DATA_FORMAT_200, DATA_FORMAT_201, DATA_FORMAT_202, DATA_FORMAT_203, DATA_FORMAT_300, DATA_FORMAT_301, DATA_FORMAT_302, DATA_FORMAT_303, DATA_FORMAT_304, DATA_FORMAT_400, DATA_FORMAT_401, DATA_FORMAT_500};
   }
}
