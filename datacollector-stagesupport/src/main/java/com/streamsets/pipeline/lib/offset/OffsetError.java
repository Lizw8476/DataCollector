package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum OffsetError implements ErrorCode {
   OFFSET_000("Offset class {} cannot be instantiated"),
   OFFSET_001("Class {} cannot be loaded as an offset: {}"),
   OFFSET_002("Unable to deserialize offset {}"),
   OFFSET_003("No offset entity class for target offset class {} and version {}: {}"),
   OFFSET_004("Json offset without its corresponding offset version attribute: {}"),
   OFFSET_005("Unregistered current offset {}"),
   OFFSET_006("Unregistered offset version {} for current stage {}"),
   OFFSET_007("Error mapping offset model to offset object class {}: {}"),
   OFFSET_008("Error serializing offset {}"),
   OFFSET_009("Current offset object class {} cannot have the OffsetMetadata annotation"),
   OFFSET_010("Offset class {} was expected to have no method: {}"),
   OFFSET_011("Unregistered offset class {} for current class {}"),
   OFFSET_012("Offset class {} being the last version of root offset class{} has not the mandatory OffsetMetadata annotation"),
   OFFSET_013("Potential endless loop identified in the offset upgrade chain of root offset class {}"),
   OFFSET_014("Current offset object class {} must extend and offset class being its actual version"),
   OFFSET_015("Version class {} of chain of current offset class {} has not its expected generic parameters"),
   OFFSET_016("Offset class {} must have its first parametrized type {} linked to its following version"),
   OFFSET_017("Offset class {} must have its first parametrized type {} equal to the class itself"),
   OFFSET_018("Offset class {} has a second parametrized type {} inducing an endeless versions chain loop"),
   OFFSET_019("Offset class {} in chain of root offset class {} must extend Offset: {}"),
   OFFSET_020("Error copying field {} from offset class {} to offset class {}"),
   OFFSET_021("Offset handler class {} cannot be instantiated"),
   OFFSET_022("Class {} cannot be loaded as an offset handler: {}"),
   OFFSET_023("String offset for offset class {} could not be deserialized neither with the current nor the legacy mode: {}");

   private final String message;

   private OffsetError(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static OffsetError[] $values() {
      return new OffsetError[]{OFFSET_000, OFFSET_001, OFFSET_002, OFFSET_003, OFFSET_004, OFFSET_005, OFFSET_006, OFFSET_007, OFFSET_008, OFFSET_009, OFFSET_010, OFFSET_011, OFFSET_012, OFFSET_013, OFFSET_014, OFFSET_015, OFFSET_016, OFFSET_017, OFFSET_018, OFFSET_019, OFFSET_020, OFFSET_021, OFFSET_022, OFFSET_023};
   }
}
