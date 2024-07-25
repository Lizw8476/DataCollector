package com.streamsets.datacollector.http;

import io.airlift.compress.snappy.SnappyFramedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.ext.ReaderInterceptor;
import javax.ws.rs.ext.ReaderInterceptorContext;

public class SnappyReaderInterceptor implements ReaderInterceptor {
   static final String CONTENT_ENCODING = "Content-Encoding";
   static final String SNAPPY = "snappy";

   public Object aroundReadFrom(ReaderInterceptorContext context) throws IOException, WebApplicationException {
      if (context.getHeaders().containsKey("Content-Encoding") && ((List)context.getHeaders().get("Content-Encoding")).contains("snappy")) {
         InputStream originalInputStream = context.getInputStream();
         context.setInputStream(new SnappyFramedInputStream(originalInputStream, true));
      }

      return context.proceed();
   }
}
