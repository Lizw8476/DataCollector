package com.streamsets.pipeline.api.ext;

import com.streamsets.pipeline.api.Record;
import java.io.Closeable;
import java.io.IOException;

public interface JsonRecordWriter extends Closeable {
   void write(Record var1) throws IOException;

   void flush() throws IOException;
}
