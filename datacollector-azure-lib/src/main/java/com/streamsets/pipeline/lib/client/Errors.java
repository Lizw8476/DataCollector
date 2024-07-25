package com.streamsets.pipeline.lib.client;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum Errors implements ErrorCode {
   ADLS_00("Error connecting to Azure: '{}'"),
   ADLS_01("Cannot access container '{}': '{}'"),
   ADLS_02("Error while retrieving input stream for object with key '{}' from '{}': '{}'"),
   ADLS_03("Error Handling cannot be {} when Post-Processing is {}"),
   ADLS_04("Unsupported Post-Processing option. Data Lake Storage Gen2 libraries do not allow copying files. Use Blob Storage to use this option."),
   ADLS_05("Path '{}' not found in Data Lake Storage Gen2"),
   ADLS_06("Unsupported spooling operation ordering '{}'"),
   ADLS_07("Unsupported archive operation '{}'"),
   ADLS_10("Error while copying object with key '{}' from container '{}' to container '{}' with new prefix '{}': '{}'"),
   ADLS_11("Error while moving object with key '{}' from container '{}' to container '{}' with new prefix '{}': '{}'"),
   ADLS_12("Error while deleting object with key '{}' from container '{}': '{}'"),
   ADLS_13("Error while retrieving output stream for object with key '{}' from '{}': '{}'"),
   ADLS_14("Error writing record: '{}'"),
   ADLS_15("Error while creating blob with key '{}' from '{}': blob size must be a multiple of 512"),
   ADLS_16("Cannot compute a valid page range. Increase blob and/or page size to provide enough space for current batch size"),
   ADLS_17("Invalid {} value. Must be a multiple of 512");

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
      return new Errors[]{ADLS_00, ADLS_01, ADLS_02, ADLS_03, ADLS_04, ADLS_05, ADLS_06, ADLS_07, ADLS_10, ADLS_11, ADLS_12, ADLS_13, ADLS_14, ADLS_15, ADLS_16, ADLS_17};
   }
}
