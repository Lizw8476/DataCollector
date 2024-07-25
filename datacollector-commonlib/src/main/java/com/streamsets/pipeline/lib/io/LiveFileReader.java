package com.streamsets.pipeline.lib.io;

import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.Charset;

public interface LiveFileReader extends Closeable {
   LiveFile getLiveFile();

   Charset getCharset();

   long getOffset();

   boolean hasNext() throws IOException;

   LiveFileChunk next(long var1) throws IOException;

   void close() throws IOException;
}
