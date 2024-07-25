package com.streamsets.pipeline.lib.generator.binary;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.io.OutputStream;
import org.apache.commons.io.IOUtils;

public class BinaryDataGenerator implements DataGenerator {
   private final String fieldPath;
   private boolean closed;
   private final OutputStream outputStream;

   public BinaryDataGenerator(OutputStream outputStream, String fieldPath) throws IOException {
      this.outputStream = outputStream;
      this.fieldPath = fieldPath;
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         Field field = record.get(this.fieldPath);
         if (field != null && field.getValue() != null) {
            byte[] value;
            try {
               value = field.getValueAsByteArray();
            } catch (IllegalArgumentException var6) {
               throw new DataGeneratorException(Errors.BINARY_GENERATOR_00, new Object[]{record.getHeader().getSourceId(), this.fieldPath});
            }

            try {
               IOUtils.write(value, this.outputStream);
            } catch (IOException var5) {
               throw new DataGeneratorException(Errors.BINARY_GENERATOR_01, new Object[]{record.getHeader().getSourceId(), var5.toString()});
            }
         }

      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("generator has been closed");
      } else {
         this.outputStream.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.outputStream.close();
   }

   public String getFieldPath() {
      return this.fieldPath;
   }
}
