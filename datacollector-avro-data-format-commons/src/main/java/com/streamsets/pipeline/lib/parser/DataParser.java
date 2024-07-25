package com.streamsets.pipeline.lib.parser;

import com.streamsets.pipeline.api.Record;
import java.io.Closeable;
import java.io.IOException;

public interface DataParser extends Closeable {
   Record parse() throws IOException, DataParserException;

   String getOffset() throws DataParserException, IOException;

   void setTruncated();

   void close() throws IOException;
}
