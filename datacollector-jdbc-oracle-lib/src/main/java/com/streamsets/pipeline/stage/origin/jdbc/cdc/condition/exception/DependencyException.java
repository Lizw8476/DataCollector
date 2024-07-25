package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception;

import java.util.ArrayList;

public class DependencyException extends RuntimeException {
   private ArrayList errorCodes;

   public DependencyException(ArrayList errorCodes) {
      this.errorCodes = errorCodes;
   }

   public ArrayList getErrorCodes() {
      return this.errorCodes;
   }
}
