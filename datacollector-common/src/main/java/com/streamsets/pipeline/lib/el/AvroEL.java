package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericDatumReader;
import org.apache.avro.generic.GenericRecord;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.DatumReader;
import org.apache.avro.io.DecoderFactory;

public class AvroEL {
   @ElFunction(
      prefix = "avro",
      name = "decode",
      description = "Returns an avro record using the specified schema and the byte array"
   )
   public static GenericRecord decode(@ElParam("schema") String schema, @ElParam("bytes") byte[] avroBytes) throws IOException {
      Schema.Parser parser = new Schema.Parser();
      Schema avroSchema = parser.parse(schema);
      DatumReader datumReader = new GenericDatumReader(avroSchema);
      BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(new ByteArrayInputStream(avroBytes), null);
      GenericData.Record avroRecord = new GenericData.Record(avroSchema);
      return (GenericRecord)datumReader.read(avroRecord, decoder);
   }
}
