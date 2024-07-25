package com.streamsets.datacollector.record.io;

import com.fasterxml.jackson.core.JsonGenerator;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.RecordWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SdcJsonRecordWriter implements RecordWriter {
   private static final Logger LOG = LoggerFactory.getLogger(SdcJsonRecordWriter.class);
   private final Writer writer;
   private final JsonGenerator generator;
   private boolean closed;

   public SdcJsonRecordWriter(OutputStream outputStream) throws IOException {
      this.writer = new OutputStreamWriter(outputStream, "UTF-8");
      this.generator = ObjectMapperFactory.getOneLine().getFactory().createGenerator(this.writer);
   }

   public String getEncoding() {
      return RecordEncoding.JSON1.name();
   }

   public void write(Record record) throws IOException {
      if (this.closed) {
         throw new IOException("writer has been closed");
      } else {
         this.generator.writeObject(BeanHelper.wrapRecord(record));
         this.generator.writeRaw('\n');
      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("writer has been closed");
      } else {
         this.writer.flush();
      }
   }

   public void close() {
      this.closed = true;

      try {
         this.writer.close();
      } catch (IOException var2) {
         LOG.warn("Error on close: {}", var2, var2);
      }

   }
}
