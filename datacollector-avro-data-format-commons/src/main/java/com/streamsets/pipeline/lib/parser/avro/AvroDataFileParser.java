package com.streamsets.pipeline.lib.parser.avro;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.util.AvroJavaSnappyCodec;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.DatumReader;

public class AvroDataFileParser extends AbstractDataParser {
   private static final String OFFSET_SEPARATOR = "::";
   private final File file;
   private final SeekableOverrunFileInputStream sin;
   private long previousSync;
   private long recordCount;
   private final DataFileReader dataFileReader;
   private boolean eof;
   private ProtoConfigurableEntity.Context context;
   private String avroSchemaString;
   private final boolean skipUnionIndexes;

   public AvroDataFileParser(ProtoConfigurableEntity.Context context, Schema schema, File file, String readerOffset, int maxObjectLength, boolean skipUnionIndexes) throws IOException {
      this.context = context;
      this.file = file;
      this.skipUnionIndexes = skipUnionIndexes;
      DatumReader datumReader = new GenericDatumReader(schema, schema, GenericData.get());
      this.sin = new SeekableOverrunFileInputStream(new FileInputStream(file), maxObjectLength, true);
      this.dataFileReader = new DataFileReader(this.sin, datumReader);
      if (readerOffset != null && !readerOffset.isEmpty() && !"0".equals(readerOffset)) {
         String[] split = readerOffset.split("::");
         if (split.length == 3) {
            this.previousSync = Long.parseLong(split[1]);
            this.recordCount = Long.parseLong(split[2]);
            this.seekToOffset();
         } else {
            if (split.length != 2) {
               throw new IllegalArgumentException(Utils.format("Invalid offset {}", new Object[]{readerOffset}));
            }

            this.previousSync = Long.parseLong(split[0]);
            this.recordCount = Long.parseLong(split[1]);
            this.seekToOffset();
         }
      } else {
         this.recordCount = 0L;
         this.previousSync = this.dataFileReader.previousSync();
      }

   }

   public Record parse() throws IOException, DataParserException {
      if (this.dataFileReader.hasNext()) {
         this.sin.resetCount();
         if (this.dataFileReader.previousSync() > this.previousSync) {
            this.previousSync = this.dataFileReader.previousSync();
            this.recordCount = 0L;
         }

         GenericRecord avroRecord = (GenericRecord)this.dataFileReader.next();
         ++this.recordCount;
         Record record = this.context.createRecord(this.file.getName() + "::" + this.previousSync + "::" + this.recordCount);
         record.set(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).avroToSdcField(record, avroRecord.getSchema(), avroRecord, this.skipUnionIndexes));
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
      this.dataFileReader.seek(this.previousSync);

      for(int count = 0; (long)count < this.recordCount && this.dataFileReader.hasNext(); ++count) {
         this.sin.resetCount();
         this.dataFileReader.next();
      }

   }

   public String getOffset() throws DataParserException {
      return this.eof ? String.valueOf(-1) : this.previousSync + "::" + this.recordCount;
   }

   public void close() throws IOException {
      this.dataFileReader.close();
   }

   static {
      AvroJavaSnappyCodec.initialize();
   }
}
