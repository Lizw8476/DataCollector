package com.streamsets.pipeline.lib.generator.json;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import java.io.IOException;
import java.io.Writer;

public class JsonCharDataGenerator implements DataGenerator {
   private final JsonRecordWriter recordWriter;
   private final Mode mode;

   public JsonCharDataGenerator(ProtoConfigurableEntity.Context context, Writer writer, Mode mode) throws IOException {
      this.mode = mode;
      ContextExtensions ext = (ContextExtensions)context;
      this.recordWriter = ext.createJsonRecordWriter(writer, mode);
   }

   @VisibleForTesting
   boolean isArrayObjects() {
      return this.mode == Mode.ARRAY_OBJECTS;
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      try {
         this.recordWriter.write(record);
      } catch (IOException var3) {
         if (var3.getMessage().contains("FileRef")) {
            throw new DataGeneratorException(Errors.JSON_GENERATOR_01, new Object[0]);
         } else {
            throw var3;
         }
      }
   }

   public void flush() throws IOException {
      this.recordWriter.flush();
   }

   public void close() throws IOException {
      this.recordWriter.close();
   }
}
