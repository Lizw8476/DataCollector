package com.streamsets.pipeline.lib.http;

import io.airlift.compress.snappy.SnappyFramedInputStream;
import io.airlift.compress.snappy.SnappyFramedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import org.glassfish.jersey.spi.ContentEncoder;

public class SnappyEncoder extends ContentEncoder {
   public SnappyEncoder() {
      super(new String[]{"snappy"});
   }

   public InputStream decode(String contentEncoding, InputStream encodedStream) throws IOException {
      return new SnappyFramedInputStream(encodedStream, true);
   }

   public OutputStream encode(String contentEncoding, OutputStream entityStream) throws IOException {
      return new SnappyFramedOutputStream(entityStream);
   }
}
