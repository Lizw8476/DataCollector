package com.streamsets.pipeline.lib.parser.sdcrecord;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.api.ext.Sampler;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.io.InputStream;

public class SdcRecordDataParser extends AbstractDataParser {
   private final RecordReader recordReader;
   private boolean eof;
   private final ProtoConfigurableEntity.Context context;

   public SdcRecordDataParser(ProtoConfigurableEntity.Context context, InputStream inputStream, long readerOffset, int maxObjectLen) throws IOException {
      this.context = context;
      this.recordReader = ((ContextExtensions)context).createRecordReader(inputStream, readerOffset, maxObjectLen);
   }

   public Record parse() throws IOException, DataParserException {
      Record record = this.recordReader.readRecord();
      this.eof = record == null;
      if (null != record) {
         Sampler sampler = ((ContextExtensions)this.context).getSampler();
         if (null != sampler) {
            sampler.sample(record);
         }
      }

      return record;
   }

   public String getOffset() {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.recordReader.getPosition());
   }

   public void close() throws IOException {
      this.recordReader.close();
   }
}
