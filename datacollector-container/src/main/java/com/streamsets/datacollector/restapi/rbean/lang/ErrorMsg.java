package com.streamsets.datacollector.restapi.rbean.lang;

import com.streamsets.pipeline.api.ErrorCode;

public class ErrorMsg extends BaseMsg {
   private BaseMsg cause;

   public ErrorMsg(ErrorCode code, Object... args) {
      this(null, code, args);
   }

   public ErrorMsg(RType reference, ErrorCode code, Object... args) {
      super(BaseMsg.Type.ERROR, code, args);
      if (args != null && args.length > 0 && args[args.length - 1] instanceof BaseMsg) {
         this.cause = (BaseMsg)args[args.length - 1];
      }

   }

   public BaseMsg getCause() {
      return this.cause;
   }

   public String toString() {
      return this.getCause() == null ? super.toString() : super.toString() + " Cause: " + this.getCause();
   }
}
