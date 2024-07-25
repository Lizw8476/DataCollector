package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.lib.util.SchemaRegistryException;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import org.apache.avro.Schema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseAvroDataGenerator implements DataGenerator {
   private static Logger LOG = LoggerFactory.getLogger(BaseAvroDataGenerator.class);
   public static final String AVRO_SCHEMA_HEADER = "avroSchema";
   protected boolean schemaInRecord;
   protected int schemaHashCode;
   protected Schema avroSchema;
   protected int schemaId;
   protected Map defaultValueMap;
   protected final String schemaSubject;
   protected final AvroSchemaHelper schemaHelper;
   private State state;

   protected abstract void initializeWriter() throws IOException;

   protected void postInitialize() throws IOException {
   }

   protected abstract void writeRecord(Record var1) throws IOException, DataGeneratorException;

   protected abstract Flushable getFlushable();

   protected abstract Closeable getCloseable();

   public BaseAvroDataGenerator(boolean schemaInRecord, Schema avroSchema, Map defaultValueMap, AvroSchemaHelper schemaHelper, String schemaSubject, int schemaId) throws IOException {
      this.state = BaseAvroDataGenerator.State.CREATED;
      this.schemaInRecord = schemaInRecord;
      this.avroSchema = avroSchema;
      this.defaultValueMap = defaultValueMap;
      this.schemaSubject = schemaSubject;
      this.schemaHelper = schemaHelper;
      this.schemaId = schemaId;
   }

   protected void initialize() throws IOException {
      this.initializeWriter();
      if (this.schemaInRecord && this.schemaHelper != null && this.schemaHelper.hasRegistryClient()) {
         try {
            this.schemaId = this.schemaHelper.registerSchema(this.avroSchema, this.schemaSubject);
         } catch (SchemaRegistryException var2) {
            throw new IOException("Can't initialize writer: " + var2.toString(), var2);
         }
      }

      this.state = BaseAvroDataGenerator.State.OPENED;
      this.postInitialize();
   }

   protected void initializeSchemaFromRecord(Record record) throws IOException, DataGeneratorException {
      String jsonSchema = this.getSchemaFromRecord(record);
      this.schemaHashCode = jsonSchema.hashCode();
      this.avroSchema = AvroTypeUtilInterface.parseSchema(jsonSchema);
      this.defaultValueMap = AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).getDefaultValuesFromSchema(this.avroSchema, new HashSet());
      this.initialize();
   }

   public void write(Record record) throws IOException, DataGeneratorException {
      if (this.schemaInRecord) {
         if (this.state == BaseAvroDataGenerator.State.CREATED) {
            this.initializeSchemaFromRecord(record);
         } else {
            String newAvroSchema = this.getSchemaFromRecord(record);
            if (this.schemaHashCode != newAvroSchema.hashCode()) {
               LOG.error("Record {} has a different schema. Expected: {}  Actual(Initialized): {}", new Object[]{record.getHeader().getSourceId(), this.avroSchema.toString(), newAvroSchema});
               throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_04, new Object[]{record.getHeader().getSourceId(), this.avroSchema.toString(), newAvroSchema});
            }
         }
      }

      if (this.state == BaseAvroDataGenerator.State.CLOSED) {
         throw new IOException("generator has been closed");
      } else {
         this.writeRecord(record);
      }
   }

   protected String getSchemaFromRecord(Record record) {
      return AvroTypeUtilInterface.getAvroSchemaFromHeader(record, "avroSchema");
   }

   public void flush() throws IOException {
      if (this.state == BaseAvroDataGenerator.State.CLOSED) {
         throw new IOException("generator has been closed");
      } else {
         if (this.state == BaseAvroDataGenerator.State.OPENED) {
            this.getFlushable().flush();
         }

      }
   }

   public void close() throws IOException {
      if (this.state != BaseAvroDataGenerator.State.CLOSED) {
         if (this.state == BaseAvroDataGenerator.State.OPENED) {
            try {
               this.getFlushable().flush();
            } finally {
               this.getCloseable().close();
            }
         }

         this.state = BaseAvroDataGenerator.State.CLOSED;
      }
   }

   static enum State {
      CREATED,
      OPENED,
      CLOSED;

      // $FF: synthetic method
      private static State[] $values() {
         return new State[]{CREATED, OPENED, CLOSED};
      }
   }
}
