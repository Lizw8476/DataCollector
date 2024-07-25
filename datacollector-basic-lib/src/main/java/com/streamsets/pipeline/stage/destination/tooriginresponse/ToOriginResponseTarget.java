package com.streamsets.pipeline.stage.destination.tooriginresponse;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.RecordTarget;
import java.util.Map;

public class ToOriginResponseTarget extends RecordTarget {
   private final int statusCode;
   private final Map<String, String> headers;

   ToOriginResponseTarget(int statusCode, Map headers) {
      this.statusCode = statusCode;
      this.headers = headers;
   }

   protected void write(Record record) {
      record.getHeader().setAttribute("responseStatusCode", String.valueOf(this.statusCode));
      if (this.headers != null) {
         this.headers.forEach((k, v) -> {
            record.getHeader().setAttribute("responseHeader_" + k, v);
         });
      }

      ((Target.Context)this.getContext()).toSourceResponse(record);
   }
}
