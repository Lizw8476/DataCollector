package com.streamsets.pipeline.lib.generator.parquet;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.avro.BaseAvroDataGenerator;
import com.streamsets.pipeline.lib.parser.parquet.ParquetBufferedReader;
import com.streamsets.pipeline.lib.util.AvroSchemaHelper;
import com.streamsets.pipeline.lib.util.AvroTypeUtilInterface;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;
import org.apache.parquet.avro.AvroParquetWriter;
import org.apache.parquet.avro.AvroSchemaConverter;
import org.apache.parquet.column.ParquetProperties;
import org.apache.parquet.hadoop.ParquetFileWriter;
import org.apache.parquet.hadoop.ParquetWriter;
import org.apache.parquet.hadoop.ParquetFileWriter.Mode;
import org.apache.parquet.hadoop.metadata.CompressionCodecName;
import org.apache.parquet.schema.MessageType;
import org.apache.parquet.schema.MessageTypeParser;

public class ParquetDataGenerator extends BaseAvroDataGenerator {
   private static final String PARQUET_SCHEMA_HEADER = "parquetSchema";
   private static final AvroSchemaConverter AVRO_SCHEMA_CONVERTER = new AvroSchemaConverter();
   private ParquetWriter.Builder builder = null;
   private ParquetWriter writer = null;
   private ParquetFileWriter fileWriter = null;
   private final OutputStream os;
   private final Map optional;
   private final ParquetByteArrayOutputStream parquetByteArrayOutputStream = new ParquetByteArrayOutputStream();
   private final DestinationParquetSchemaSource destinationParquetSchemaSource;
   private MessageType parquetSchema;
   private final AvroTypeUtilInterface avroUtil;
   private boolean nullableFields;

   public ParquetDataGenerator(DestinationParquetSchemaSource destinationParquetSchemaSource, MessageType parquetSchema, Map defaultValueMap, AvroSchemaHelper schemaHelper, String schemaSubject, boolean nullableFields, int schemaId, OutputStream os, Map optional) throws IOException {
      super(destinationParquetSchemaSource != DestinationParquetSchemaSource.INLINE, parquetSchema == null ? null : (new AvroSchemaConverter()).convert(parquetSchema), defaultValueMap, schemaHelper, schemaSubject, schemaId);
      this.destinationParquetSchemaSource = destinationParquetSchemaSource;
      this.os = os;
      this.optional = optional;
      this.parquetSchema = parquetSchema;
      this.nullableFields = nullableFields;
      if (!this.schemaInRecord) {
         this.initialize();
      }

      this.avroUtil = AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion());
   }

   private void initFileWriter() throws IOException {
      int blockSize = this.optional.containsKey("parquet.rowGroupSize") ? Integer.parseInt((String)this.optional.get("parquet.rowGroupSize")) : 134217728;
      int pageSize = this.optional.containsKey("parquet.pageSize") ? Integer.parseInt((String)this.optional.get("parquet.pageSize")) : 1048576;
      this.fileWriter = new ParquetFileWriter(new ParquetBufferedWriter(this.os), this.parquetSchema, Mode.OVERWRITE, (long)blockSize, pageSize);
      this.fileWriter.start();
   }

   private void initParquetBuilder() {
      this.builder = AvroParquetWriter.builder(new ParquetBufferedWriter(this.parquetByteArrayOutputStream)).withSchema(this.avroSchema);
      if (this.optional.containsKey("parquet.compressionCodec")) {
         this.builder.withCompressionCodec((CompressionCodecName)this.optional.get("parquet.compressionCodec"));
      }

      if (this.optional.containsKey("parquet.formatVersion")) {
         this.builder.withWriterVersion((ParquetProperties.WriterVersion)this.optional.get("parquet.formatVersion"));
      }

      if (this.optional.containsKey("parquet.rowGroupSize")) {
         this.builder.withRowGroupSize(Integer.parseInt((String)this.optional.get("parquet.rowGroupSize")));
      }

      if (this.optional.containsKey("parquet.pageSize")) {
         this.builder.withPageSize(Integer.parseInt((String)this.optional.get("parquet.pageSize")));
      }

      if (this.optional.containsKey("parquet.maxPaddingSize")) {
         this.builder.withMaxPaddingSize(Integer.parseInt((String)this.optional.get("parquet.maxPaddingSize")));
      }

      if (this.optional.containsKey("parquet.dictionaryEncoding")) {
         this.builder.withDictionaryEncoding((Boolean)this.optional.get("parquet.dictionaryEncoding"));
      }

      if (this.optional.containsKey("parquet.dictionaryPageSize")) {
         this.builder.withDictionaryPageSize(Integer.parseInt((String)this.optional.get("parquet.dictionaryPageSize")));
      }

   }

   protected void initializeWriter() throws IOException {
      if (this.fileWriter == null) {
         this.initFileWriter();
      }

      if (this.builder == null) {
         this.initParquetBuilder();
      }

      this.writer = this.builder.build();
   }

   protected void writeRecord(Record record) throws IOException, DataGeneratorException {
      this.writer.write(this.avroUtil.sdcRecordToAvro(record, this.avroSchema, this.defaultValueMap));
   }

   protected Flushable getFlushable() {
      return () -> {
         if (this.parquetByteArrayOutputStream.size() > 0) {
            this.writer.close();
            this.fileWriter.appendFile(new ParquetBufferedReader(new ByteArrayInputStream(this.parquetByteArrayOutputStream.getBuffer(), 0, this.parquetByteArrayOutputStream.size())));
            this.os.flush();
            this.parquetByteArrayOutputStream.reset();
            this.initializeWriter();
         }

      };
   }

   protected Closeable getCloseable() {
      return () -> {
         this.getFlushable().flush();
         this.fileWriter.end(new HashMap());
      };
   }

   protected void initializeSchemaFromRecord(Record record) throws IOException, DataGeneratorException {
      switch (this.destinationParquetSchemaSource) {
         case HEADER:
            String schemaString = this.getSchemaFromRecord(record);
            this.schemaHashCode = schemaString.hashCode();
            this.parquetSchema = MessageTypeParser.parseMessageType(schemaString);
            this.avroSchema = AVRO_SCHEMA_CONVERTER.convert(this.parquetSchema);
            break;
         case INFER:
            this.avroSchema = inferAvroSchemaFromRecord(record, this.nullableFields);
            this.parquetSchema = AVRO_SCHEMA_CONVERTER.convert(this.avroSchema);
            this.schemaHashCode = this.avroSchema.toString().hashCode();
      }

      this.defaultValueMap = new HashMap();
      this.initialize();
   }

   protected String getSchemaFromRecord(Record record) {
      String parquetSchemaStr = null;
      switch (this.destinationParquetSchemaSource) {
         case HEADER:
            parquetSchemaStr = record.getHeader().getAttribute("parquetSchema");
            if (parquetSchemaStr == null || parquetSchemaStr.isEmpty()) {
               throw new DataGeneratorException(Errors.PARQUET_GENERATOR_00, new Object[]{record.getHeader().getSourceId()});
            }
            break;
         case INFER:
            parquetSchemaStr = this.avroSchema.toString();
      }

      return parquetSchemaStr;
   }

   private static Schema inferAvroSchemaFromRecord(Record record, boolean nullableFields) {
      Schema schema = ParquetSchemaGenerator.generate(record);
      if (nullableFields) {
         List fields = new ArrayList();
         Iterator var4 = schema.getFields().iterator();

         while(var4.hasNext()) {
            Schema.Field field = (Schema.Field)var4.next();
            Schema.Field nullableField = new Schema.Field(field.name(), Schema.createUnion(new Schema[]{Schema.create(Type.NULL), field.schema()}), field.doc(), field.defaultVal());
            fields.add(nullableField);
         }

         schema = Schema.createRecord(schema.getName(), schema.getDoc(), schema.getNamespace(), schema.isError(), fields);
      }

      return schema;
   }

   static class ParquetByteArrayOutputStream extends ByteArrayOutputStream {
      public byte[] getBuffer() {
         return this.buf;
      }
   }
}
