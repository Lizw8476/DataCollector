package com.streamsets.datacollector.creation;

import com.streamsets.pipeline.api.Label;

public enum ErrorInformationLevel implements Label {
   FULL_ERROR_INFORMATION("Send all error details (can include sensitive information)"),
   NO_ERROR_DETAILS("Send only the error code"),
   NO_ERROR_INFORMATION("Send error notification, with no details");

   private final String name;

   private ErrorInformationLevel(String name) {
      this.name = name;
   }

   public String getLabel() {
      return this.name;
   }

   // $FF: synthetic method
   private static ErrorInformationLevel[] $values() {
      return new ErrorInformationLevel[]{FULL_ERROR_INFORMATION, NO_ERROR_DETAILS, NO_ERROR_INFORMATION};
   }
}
