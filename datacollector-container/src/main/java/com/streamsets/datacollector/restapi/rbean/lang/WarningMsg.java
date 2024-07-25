package com.streamsets.datacollector.restapi.rbean.lang;

import com.streamsets.pipeline.api.ErrorCode;

public class WarningMsg extends BaseMsg {
   public WarningMsg(ErrorCode code, Object... args) {
      this(null, code, args);
   }

   public WarningMsg(RType reference, ErrorCode code, Object... args) {
      super(BaseMsg.Type.WARNING, code, args);
   }
}
