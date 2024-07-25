package com.streamsets.datacollector.http;

import io.airlift.compress.snappy.SnappyFramedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.ext.WriterInterceptor;
import javax.ws.rs.ext.WriterInterceptorContext;

public class SnappyWriterInterceptor implements WriterInterceptor {
   static final String CONTENT_ENCODING = "Content-Encoding";
   static final String SNAPPY = "snappy";

   public void aroundWriteTo(WriterInterceptorContext context) throws IOException, WebApplicationException {
      context.getHeaders().add("Content-Encoding", "snappy");
      OutputStream outputStream = context.getOutputStream();
      context.setOutputStream(new SnappyFramedOutputStream(outputStream));
      context.proceed();
   }
}
