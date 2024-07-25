package com.streamsets.pipeline.lib.generator.text;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.config.TextFieldMissingAction;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.io.Writer;

public class TextCharDataGenerator implements DataGenerator {
   private final String fieldPath;
   private final boolean recordSeparatorIfNull;
   private final Writer writer;
   private boolean closed;
   private final String recordSeparator;
   private final TextFieldMissingAction missingAction;

   public TextCharDataGenerator(Writer writer, String fieldPath, boolean recordSeparatorIfNull, String recordSeparator, TextFieldMissingAction missingAction) throws IOException {
      this.writer = writer;
      this.fieldPath = fieldPath;
      this.recordSeparatorIfNull = recordSeparatorIfNull;
      this.recordSeparator = recordSeparator;
      this.missingAction = missingAction;
   }

   String getFieldPath() {
      return this.fieldPath;
   }

   boolean isRecordSeparatorIfNull() {
      return this.recordSeparatorIfNull;
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.closed) {
         throw new IOException("Generator has been closed");
      } else {
         Field field = record.get(this.fieldPath);
         boolean fieldWritten = false;
         if (field != null && field.getValue() != null) {
            String value;
            try {
               value = field.getValueAsString();
            } catch (Exception var6) {
               throw new DataGeneratorException(Errors.TEXT_GENERATOR_00, new Object[]{record.getHeader().getSourceId(), this.fieldPath});
            }

            this.writer.write(value);
            fieldWritten = true;
         } else {
            switch (this.missingAction) {
               case IGNORE:
                  break;
               case ERROR:
                  throw new DataGeneratorException(Errors.TEXT_GENERATOR_01, new Object[]{record.getHeader().getSourceId(), this.fieldPath});
               default:
                  throw new IllegalStateException("Unknown missing action: " + this.missingAction);
            }
         }

         if ((fieldWritten || this.recordSeparatorIfNull) && this.recordSeparator != null) {
            this.writer.write(this.recordSeparator);
         }

      }
   }

   public void flush() throws IOException {
      if (this.closed) {
         throw new IOException("Generator has been closed");
      } else {
         this.writer.flush();
      }
   }

   public void close() throws IOException {
      this.closed = true;
      this.writer.close();
   }
}
