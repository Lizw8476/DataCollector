package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.Record;
import java.io.Closeable;
import java.io.IOException;

public interface DataGenerator extends Closeable {
   void write(Record var1) throws IOException, DataGeneratorException;

   void flush() throws IOException;

   void close() throws IOException;
}
