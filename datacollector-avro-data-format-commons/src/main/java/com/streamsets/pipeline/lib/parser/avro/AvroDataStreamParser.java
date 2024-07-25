package com.streamsets.pipeline.lib.parser.avro;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.io.OverrunInputStream;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.IOException;
import java.io.InputStream;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileStream;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;

public class AvroDataStreamParser extends AbstractDataParser {
   private static final String OFFSET_SEPARATOR = "::";
   private final Schema avroSchema;
   private String avroSchemaString;
   private final String streamName;
   private long recordCount;
   private final DatumReader datumReader;
   private final DataFileStream dataFileStream;
   private final OverrunInputStream overrunInputStream;
   private boolean eof;
   private ProtoConfigurableEntity.Context context;
   private final boolean skipAvroUnionIndexes;

   public AvroDataStreamParser(ProtoConfigurableEntity.Context context, Schema schema, String streamName, InputStream inputStream, long recordCount, int maxObjectLength, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.avroSchema = schema;
      this.streamName = streamName;
      this.recordCount = recordCount;
      this.datumReader = new GenericDatumReader(this.avroSchema, this.avroSchema, GenericData.get());
      this.overrunInputStream = new OverrunInputStream(inputStream, maxObjectLength, true);
      this.dataFileStream = new DataFileStream(this.overrunInputStream, this.datumReader);
      this.seekToOffset();
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
   }

   public Record parse() throws IOException, DataParserException {
      if (this.dataFileStream.hasNext()) {
         this.overrunInputStream.resetCount();
         GenericRecord avroRecord = (GenericRecord)this.dataFileStream.next();
         ++this.recordCount;
         Record record = this.context.createRecord(this.streamName + "::" + this.recordCount);
         record.set(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).avroToSdcField(record, avroRecord.getSchema(), avroRecord, this.skipAvroUnionIndexes));
         if (this.avroSchemaString == null) {
            this.avroSchemaString = avroRecord.getSchema().toString();
         }

         record.getHeader().setAttribute("avroSchema", this.avroSchemaString);
         return record;
      } else {
         this.eof = true;
         return null;
      }
   }

   private void seekToOffset() throws IOException {
      for(int count = 0; (long)count < this.recordCount && this.dataFileStream.hasNext(); ++count) {
         this.overrunInputStream.resetCount();
         this.dataFileStream.next();
      }

   }

   public String getOffset() throws DataParserException {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.recordCount);
   }

   public void close() throws IOException {
      this.dataFileStream.close();
   }
}
