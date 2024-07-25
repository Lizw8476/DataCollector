package com.streamsets.pipeline.lib.generator.sdcrecord;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordWriter;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import java.io.IOException;

public class SdcRecordDataGenerator implements DataGenerator {
   private final RecordWriter writer;
   private final ContextExtensions context;

   public SdcRecordDataGenerator(RecordWriter writer, ContextExtensions context) throws IOException {
      this.writer = writer;
      this.context = context;
   }

   public void write(Record record) throws IOException {
      if (null != this.context.getSampler()) {
         this.context.getSampler().sample(record);
      }

      this.writer.write(record);
   }

   public void flush() throws IOException {
      this.writer.flush();
   }

   public void close() throws IOException {
      this.writer.close();
   }
}
