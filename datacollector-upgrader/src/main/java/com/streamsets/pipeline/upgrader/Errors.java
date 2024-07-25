package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.ErrorCode;

public enum Errors implements ErrorCode {
   YAML_UPGRADER_01("Configuration '{}' could not parse value as JSON, error: {}"),
   YAML_UPGRADER_02("Configuration '{}' could not find in name pattern '{}' regex group '{}'"),
   YAML_UPGRADER_03("Configuration '{}' not found"),
   YAML_UPGRADER_04("Configuration '{}' has JSON data, replaceConfigValue ifOldValueMatches cannot be used"),
   YAML_UPGRADER_05("Configuration '{}' has JSON data, cannot be used as old value token replacement"),
   YAML_UPGRADER_06("Configuration '{}' could not be converted to List<Config>: {}"),
   YAML_UPGRADER_07("Could not get '{}' Yaml upgrader: {}"),
   YAML_UPGRADER_08("Invalid action in '{}' toVersion upgrader configuration for '{}' stage from '{}' "),
   YAML_UPGRADER_09("Invalid action in '{}' configuration for '{}' stage from '{}' "),
   YAML_UPGRADER_10("Invalid upgrader version '{}'"),
   YAML_UPGRADER_11("Nested iterations are not supported in '{}' toVersion upgrader configuration for '{}' stage from '{}' "),
   YAML_UPGRADER_12("Configuration '{}' EL '{}' evaluation error: {}"),
   YAML_UPGRADER_13("Cannot find service definition with name '{}' "),
   YAML_UPGRADER_14("Cannot set match index to non-integer value of '{}"),
   YAML_UPGRADER_15("Cannot set both newValue and newValueFromMatchIndex in same upgrader: setting == <{}> - new value == <{}> - new value from index match == <{}>"),
   YAML_UPGRADER_16("At least one of newValue and newValueFromMatchIndex must be set: setting == <{}> - new value == <{}> - new value from index match == <{}>");

   private final String message;

   private Errors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static Errors[] $values() {
      return new Errors[]{YAML_UPGRADER_01, YAML_UPGRADER_02, YAML_UPGRADER_03, YAML_UPGRADER_04, YAML_UPGRADER_05, YAML_UPGRADER_06, YAML_UPGRADER_07, YAML_UPGRADER_08, YAML_UPGRADER_09, YAML_UPGRADER_10, YAML_UPGRADER_11, YAML_UPGRADER_12, YAML_UPGRADER_13, YAML_UPGRADER_14, YAML_UPGRADER_15, YAML_UPGRADER_16};
   }
}
