package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.util.AvroJavaSnappyCodec;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.file.CodecFactory;
import org.apache.avro.file.DataFileWriter;
import org.apache.avro.generic.GenericDatumWriter;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumWriter;

public class AvroDataOutputStreamGenerator extends BaseAvroDataGenerator {
   private OutputStream outputStream;
   private String compressionCodec;
   private DataFileWriter dataFileWriter;

   public AvroDataOutputStreamGenerator(boolean schemaInHeader, OutputStream outputStream, String compressionCodec, Schema schema, Map defaultValueMap, String schemaSubject, AvroSchemaHelper schemaHelper, int schemaId) throws IOException {
      super(schemaInHeader, schema, defaultValueMap, schemaHelper, schemaSubject, schemaId);
      this.compressionCodec = compressionCodec;
      this.outputStream = outputStream;
      if (!schemaInHeader) {
         this.initialize();
      }

   }

   protected void initializeWriter() throws IOException {
      DatumWriter datumWriter = new GenericDatumWriter(this.avroSchema);
      this.dataFileWriter = new DataFileWriter(datumWriter);
      this.dataFileWriter.setCodec(CodecFactory.fromString(this.compressionCodec)).create(this.avroSchema, this.outputStream).setFlushOnEveryBlock(false);
   }

   protected void writeRecord(Record record) throws IOException, DataGeneratorException {
      try {
         this.dataFileWriter.append((GenericRecord)AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).sdcRecordToAvro(record, this.avroSchema, this.defaultValueMap));
      } catch (StageException var3) {
         throw new DataGeneratorException(var3.getErrorCode(), var3.getParams());
      } catch (DataFileWriter.AppendWriteException var4) {
         throw new DataGeneratorException(AvroErrors.AVRO_GENERATOR_07, new Object[]{var4.toString(), var4});
      }
   }

   protected Flushable getFlushable() {
      return this.dataFileWriter;
   }

   protected Closeable getCloseable() {
      return this.dataFileWriter;
   }

   static {
      AvroJavaSnappyCodec.initialize();
   }
}
