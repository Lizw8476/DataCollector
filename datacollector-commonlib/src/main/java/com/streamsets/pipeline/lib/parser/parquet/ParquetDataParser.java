package com.streamsets.pipeline.lib.parser.parquet;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;
import org.apache.parquet.avro.AvroParquetReader;
import org.apache.parquet.hadoop.ParquetReader;
import org.apache.parquet.io.InputFile;

public class ParquetDataParser extends AbstractDataParser {
   private static final String OFFSET_SEPARATOR = "::";
   private final ProtoConfigurableEntity.Context context;
   private final String id;
   private final boolean skipAvroUnionIndexes;
   private final ParquetReader parquetReader;
   private boolean eof;
   private long recordCount;
   private String parquetSchemaString;

   public ParquetDataParser(ProtoConfigurableEntity.Context context, String id, InputStream in, long offset, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.id = id;
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
      this.parquetReader = AvroParquetReader.builder(new ParquetBufferedReader(in)).build();
      this.skip(offset);
      this.eof = in.available() < 1;
   }

   public ParquetDataParser(ProtoConfigurableEntity.Context context, String id, InputFile in, long offset, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.id = id;
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
      this.parquetReader = AvroParquetReader.builder(in).build();
      this.skip(offset);
      this.eof = in.getLength() < 1L;
   }

   public ParquetDataParser(ProtoConfigurableEntity.Context context, String id, File file, long offset, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.id = id;
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
      this.parquetReader = AvroParquetReader.builder(new ParquetRandomAccessReader(file)).build();
      this.skip(offset);
      this.eof = file.length() < 1L;
   }

   public ParquetDataParser(ProtoConfigurableEntity.Context context, String id, Map metadata, FileRef fileRef, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.id = id;
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
      ParquetBufferedReader parquetBufferedReader = new ParquetBufferedReader((InputStream)fileRef.createInputStream(context, InputStream.class));
      parquetBufferedReader.setLength((Long)metadata.get("size"));
      this.parquetReader = AvroParquetReader.builder(parquetBufferedReader).build();
      this.eof = parquetBufferedReader.getLength() < 1L;
   }

   public Record parse() throws IOException, DataParserException {
      Record record = null;
      GenericRecord genericRecord = (GenericRecord)this.parquetReader.read();
      this.eof = genericRecord == null;
      if (!this.eof) {
         record = this.context.createRecord(this.id + "::" + this.getOffset());
         record.set(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).avroToSdcField(record, genericRecord.getSchema(), genericRecord, this.skipAvroUnionIndexes));
         if (this.parquetSchemaString == null) {
            this.parquetSchemaString = genericRecord.getSchema().toString();
         }

         record.getHeader().setAttribute("parquetSchema", this.parquetSchemaString);
         ++this.recordCount;
      }

      return record;
   }

   public String getOffset() throws DataParserException, IOException {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.recordCount);
   }

   public void close() throws IOException {
      this.parquetReader.close();
   }

   private void skip(long n) throws IOException {
      while(n-- > 0L) {
         this.parquetReader.read();
         ++this.recordCount;
      }

   }
}
