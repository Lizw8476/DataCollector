package com.streamsets.datacollector.record.io;

import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.json.OverrunJsonObjectReaderImpl;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.RecordJson;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.JsonObjectReader;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.api.ext.io.CountingReader;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class SdcJsonRecordReader implements RecordReader {
   private final JsonObjectReader reader;

   public SdcJsonRecordReader(InputStream inputStream, long initialPosition, int maxObjectLen) throws IOException {
      this.reader = new OverrunJsonObjectReaderImpl(new OverrunReader(new CountingReader(new InputStreamReader(inputStream, "UTF-8")), OverrunReader.getDefaultReadLimit(), false, false), initialPosition, maxObjectLen, Mode.MULTIPLE_OBJECTS, RecordJson.class, ObjectMapperFactory.get());
   }

   public String getEncoding() {
      return RecordEncoding.JSON1.name();
   }

   public long getPosition() {
      return this.reader.getReaderPosition();
   }

   public Record readRecord() throws IOException {
      Object record = this.reader.read();
      return record == JsonObjectReader.EOF ? null : BeanHelper.unwrapRecord((RecordJson)record);
   }

   public void close() throws IOException {
      this.reader.close();
   }
}
