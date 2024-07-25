package com.streamsets.pipeline.stage.origin.remote;

class CustomException extends Exception {
   public CustomException(String errorMessage) {
      super(errorMessage);
   }
}
