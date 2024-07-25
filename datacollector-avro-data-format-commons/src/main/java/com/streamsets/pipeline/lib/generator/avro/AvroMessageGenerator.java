package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.DatumWriter;
import org.apache.avro.io.EncoderFactory;

public class AvroMessageGenerator extends BaseAvroDataGenerator {
   private DatumWriter datumWriter;
   private BinaryEncoder binaryEncoder;
   private final OutputStream outputStream;

   public AvroMessageGenerator(boolean schemaInHeader, OutputStream outputStream, Schema schema, Map defaultValueMap, String schemaSubject, AvroSchemaHelper schemaHelper, int schemaId) throws IOException {
      super(schemaInHeader, schema, defaultValueMap, schemaHelper, schemaSubject, schemaId);
      this.outputStream = outputStream;
      this.binaryEncoder = EncoderFactory.get().binaryEncoder(outputStream, null);
      if (!schemaInHeader) {
         this.initialize();
      }

   }

   protected void initializeWriter() {
      this.datumWriter = new GenericDatumWriter(this.avroSchema);
   }

   protected void postInitialize() throws IOException {
      if (this.schemaHelper != null && this.schemaHelper.hasRegistryClient() && this.schemaId > 0) {
         this.schemaHelper.writeSchemaId(this.outputStream, this.schemaId);
      }

   }

   public void writeRecord(Record record) throws IOException, DataGeneratorException {
      try {
         this.datumWriter.write(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).sdcRecordToAvro(record, this.avroSchema, this.defaultValueMap), this.binaryEncoder);
      } catch (StageException var3) {
         throw new DataGeneratorException(var3.getErrorCode(), var3.getParams());
      } catch (NullPointerException var4) {
         throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_07, new Object[]{var4.toString(), var4});
      }
   }

   protected Flushable getFlushable() {
      return this.binaryEncoder;
   }

   protected Closeable getCloseable() {
      return this.outputStream;
   }
}
