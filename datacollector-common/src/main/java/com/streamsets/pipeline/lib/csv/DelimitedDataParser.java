package com.streamsets.pipeline.lib.csv;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;

public interface DelimitedDataParser extends Closeable {
   default long skipLines(Reader reader, int lines) throws IOException {
      int count = 0;

      for(int skipped = 0; skipped < lines; ++count) {
         int c = reader.read();
         if (c == -1) {
            throw new IOException(Utils.format("Could not skip '{}' lines, reached EOF", new Object[]{lines}));
         }

         if (c == 10) {
            ++skipped;
         }
      }

      return (long)count;
   }

   String[] getHeaders() throws IOException;

   String[] read() throws IOException;

   long getReaderPosition();

   void close() throws IOException;
}
