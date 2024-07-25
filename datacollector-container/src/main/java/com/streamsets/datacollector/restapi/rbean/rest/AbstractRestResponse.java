package com.streamsets.datacollector.restapi.rbean.rest;

import com.streamsets.datacollector.restapi.rbean.lang.BaseMsg;
import com.streamsets.datacollector.restapi.rbean.lang.NotificationMsg;
import com.streamsets.datacollector.restapi.rbean.lang.RType;
import com.streamsets.datacollector.restapi.rbean.lang.WarningMsg;

public abstract class AbstractRestResponse<B, R extends AbstractRestResponse> extends RType<R> {
   public static final String ENVELOPE_VERSION = "1";
   public static final int HTTP_OK = 200;
   public static final int HTTP_CREATED = 201;
   public static final int HTTP_NO_CONTENT = 204;
   private final String type;
   private int httpStatusCode = 200;
   private B data;

   public AbstractRestResponse(String type) {
      this.type = type;
   }

   public String getEnvelopeVersion() {
      return "1";
   }

   public String getType() {
      return this.type;
   }

   public int getHttpStatusCode() {
      return this.httpStatusCode;
   }

   public R setHttpStatusCode(int httpStatusCode) {
      this.httpStatusCode = httpStatusCode;
      return (R) this;
   }

   BaseMsg[] getMessagesArray() {
      return getMessages().toArray(new BaseMsg[getMessages().size()]);
   }

   public R addMessage(WarningMsg warning) {
      return (R) super.addMessage(warning);
   }

   public R addMessage(NotificationMsg notification) {
      return (R) super.addMessage(notification);
   }


   public B getData() {
      return this.data;
   }

   public AbstractRestResponse setData(B data) {
      this.data = data;
      return this;
   }
}
