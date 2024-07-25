package com.streamsets.datacollector.restapi.rbean.lang;

import com.streamsets.pipeline.api.ErrorCode;

public class NotificationMsg extends BaseMsg {
   public NotificationMsg(ErrorCode code, Object... args) {
      this(null, code, args);
   }

   public NotificationMsg(RType reference, ErrorCode code, Object... args) {
      super(BaseMsg.Type.NOTIFICATION, code, args);
   }
}
