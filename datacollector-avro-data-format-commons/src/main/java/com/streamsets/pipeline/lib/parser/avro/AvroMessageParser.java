package com.streamsets.pipeline.lib.parser.avro;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.config.OriginAvroSchemaSource;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.service.avro.AvroServiceProvider;
import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.file.DataFileReader;
import org.apache.avro.file.SeekableByteArrayInput;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DatumReader;
import org.apache.avro.io.DecoderFactory;

public class AvroMessageParser extends AbstractDataParser {
   private final OriginAvroSchemaSource schemaSource;
   private DatumReader datumReader;
   private DataFileReader dataFileReader;
   private BinaryDecoder decoder;
   private GenericData.Record avroRecord;
   private boolean eof;
   private final ProtoConfigurableEntity.Context context;
   private final String messageId;
   private final boolean skipAvroUnionIndexes;

   public AvroMessageParser(ProtoConfigurableEntity.Context context, Schema schema, byte[] message, String messageId, OriginAvroSchemaSource schemaSource, boolean skipAvroUnionIndexes) throws IOException {
      this.context = context;
      this.messageId = messageId;
      this.schemaSource = schemaSource;
      this.skipAvroUnionIndexes = skipAvroUnionIndexes;
      this.datumReader = new GenericDatumReader(schema);
      if (schemaSource == OriginAvroSchemaSource.SOURCE) {
         this.dataFileReader = new DataFileReader(new SeekableByteArrayInput(message), this.datumReader);
      } else {
         this.decoder = DecoderFactory.get().binaryDecoder(new ByteArrayInputStream(message), null);
         this.avroRecord = new GenericData.Record(schema);
      }

   }

   public Record parse() throws IOException, DataParserException {
      Record record = null;
      GenericRecord genericRecord;
      if (this.schemaSource == OriginAvroSchemaSource.SOURCE) {
         genericRecord = this.parseMessageWithSchema();
      } else {
         genericRecord = this.parseMessageWithoutSchema();
      }

      if (genericRecord != null) {
         record = this.context.createRecord(this.messageId);
         record.set(AvroServiceProvider.getAvroTypeUtil(Schema.class.getPackage().getImplementationVersion()).avroToSdcField(record, genericRecord.getSchema(), genericRecord, this.skipAvroUnionIndexes));
         record.getHeader().setAttribute("avroSchema", genericRecord.getSchema().toString());
      }

      return record;
   }

   private GenericRecord parseMessageWithSchema() {
      if (this.dataFileReader.hasNext()) {
         return (GenericRecord)this.dataFileReader.next();
      } else {
         this.eof = true;
         return null;
      }
   }

   private GenericRecord parseMessageWithoutSchema() throws IOException {
      try {
         return (GenericRecord)this.datumReader.read(this.avroRecord, this.decoder);
      } catch (EOFException var2) {
         this.eof = true;
         return null;
      }
   }

   public String getOffset() throws DataParserException {
      return this.eof ? String.valueOf(-1) : this.messageId;
   }

   public void close() throws IOException {
      if (this.dataFileReader != null) {
         this.dataFileReader.close();
      }

   }
}
