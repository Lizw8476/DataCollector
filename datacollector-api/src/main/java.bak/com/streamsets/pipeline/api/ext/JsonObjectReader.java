package com.streamsets.pipeline.api.ext;

import java.io.Closeable;
import java.io.IOException;

public interface JsonObjectReader extends Closeable {
   Object EOF = new Object();

   Object read() throws IOException;

   long getReaderPosition();

   default Class getExpectedClass() {
      return Object.class;
   }
}
