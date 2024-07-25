package com.streamsets.lib.security.http;

import java.util.Map;

public class ForbiddenException extends RuntimeException {
   private Map errorInfo;

   public ForbiddenException(Map errorInfo) {
      super(errorInfo.toString());
      this.errorInfo = errorInfo;
   }

   public Map getErrorInfo() {
      return this.errorInfo;
   }
}
