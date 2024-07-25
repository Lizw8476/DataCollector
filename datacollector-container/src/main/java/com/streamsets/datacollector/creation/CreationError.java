package com.streamsets.datacollector.creation;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum CreationError implements ErrorCode {
   CREATION_000("Failed to instantiate {} '{}' [ERROR]: {}"),
   CREATION_001("Failed to instantiate config bean '{}' [ERROR]: {}"),
   CREATION_002("Configuration definition missing '{}', there is a library/stage mismatch [ERROR]"),
   CREATION_003("Failed to access config bean [ERROR]: {}"),
   CREATION_004("Could not set default value to configuration [ERROR]: {}"),
   CREATION_005("Could not resolve implicit EL expression '{}': {}"),
   CREATION_006("Stage definition not found Library '{}' Stage '{}' Version '{}'"),
   CREATION_007("Stage definition Library '{}' Stage '{}' Version '{}' is for error stages only"),
   CREATION_008("Stage definition Library '{}' Stage '{}' Version '{}' is not for error stages"),
   CREATION_009("Pipeline error handling is not configured"),
   CREATION_010("Configuration value '{}' is not a valid '{}' enum value: {}"),
   CREATION_011("Configuration value '{}' is not string, it is a '{}'"),
   CREATION_012("Configuration value '{}' is not character, it is a '{}'"),
   CREATION_013("Configuration value '{}' is not boolean, it is a '{}'"),
   CREATION_014("Configuration value '{}' is not number, it is a '{}'"),
   CREATION_015("Configuration value '{}' cannot be converted to '{}', it must be a number between {} and {}: {}"),
   CREATION_016("Could not obtain Java default value: {}"),
   CREATION_017("Stage definition Library '{}' Stage '{}' Version '{}' can not be used for pipeline lifecycle event handling"),
   CREATION_018("Configuration value '{}' should be a String or a CredentialValue, it is a '{}'"),
   CREATION_020("Configuration value is not a LIST"),
   CREATION_021("LIST configuration has a NULL value"),
   CREATION_030("Configuration value is not a MAP"),
   CREATION_031("MAP configuration value has invalid values type '{}'"),
   CREATION_032("MAP configuration has a NULL key"),
   CREATION_033("MAP configuration has a NULL value"),
   CREATION_040("ComplexField configuration is not a LIST, it is a '{}'"),
   CREATION_041("Failed to instantiate ComplexField bean '{}' [ERROR]: {}"),
   CREATION_042("ComplexField configuration value is invalid: {}"),
   CREATION_043("ComplexField could not load class '{}' in class loader {}"),
   CREATION_050("Configuration value cannot be NULL"),
   CREATION_051("Configuration type '{}' is invalid [ERROR]"),
   CREATION_060("Could not set configuration value '{}' [ERROR]: {}"),
   CREATION_070("Invalid execution mode '{}'"),
   CREATION_071("Execution mode not set"),
   CREATION_072("Stage library {} is a legacy library and must be installed separately"),
   CREATION_080("Configuration value is required for Webhook URL"),
   CREATION_0900("Can't parse stage definition: {}"),
   CREATION_1000("Invalid cluster manager type '{}'"),
   CREATION_1102("Retrieved connection type is '{}' which does not match the connection type from the stage configuration ('{}')"),
   CREATION_1104("There was a problem retrieving the connection, status '{}' error '{}'"),
   CREATION_1105("This pipeline is using connections, which requires that Control Hub is enabled"),
   CREATION_1106("Could not determine Connection ID: {}");

   private final String msg;

   private CreationError(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static CreationError[] $values() {
      return new CreationError[]{CREATION_000, CREATION_001, CREATION_002, CREATION_003, CREATION_004, CREATION_005, CREATION_006, CREATION_007, CREATION_008, CREATION_009, CREATION_010, CREATION_011, CREATION_012, CREATION_013, CREATION_014, CREATION_015, CREATION_016, CREATION_017, CREATION_018, CREATION_020, CREATION_021, CREATION_030, CREATION_031, CREATION_032, CREATION_033, CREATION_040, CREATION_041, CREATION_042, CREATION_043, CREATION_050, CREATION_051, CREATION_060, CREATION_070, CREATION_071, CREATION_072, CREATION_080, CREATION_0900, CREATION_1000, CREATION_1102, CREATION_1104, CREATION_1105, CREATION_1106};
   }
}
