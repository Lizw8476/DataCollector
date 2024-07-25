package com.streamsets.pipeline.lib.parser.binary;

import com.google.common.io.ByteStreams;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.io.LimitedInputStream;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.io.InputStream;

public class BinaryDataParser extends AbstractDataParser {
   private final ProtoConfigurableEntity.Context context;
   private final InputStream is;
   private final String id;
   private final int maxDataLength;
   private boolean parsed;
   private boolean closed;
   private long offset;

   public BinaryDataParser(ProtoConfigurableEntity.Context context, InputStream is, String id, int maxDataLength) {
      this.context = context;
      this.is = is;
      this.id = id;
      this.maxDataLength = maxDataLength;
   }

   public Record parse() throws IOException, DataParserException {
      if (this.closed) {
         throw new IOException("The parser is closed");
      } else {
         Record record = null;
         if (!this.parsed) {
            record = this.context.createRecord(this.id);
            record.set(Field.create(this.getDataToParse()));
            this.parsed = true;
         }

         return record;
      }
   }

   public String getOffset() {
      return String.valueOf(this.offset);
   }

   public void close() throws IOException {
      this.is.close();
      this.closed = true;
   }

   public byte[] getDataToParse() throws IOException, DataParserException {
      byte[] bytes = ByteStreams.toByteArray(new LimitedInputStream(this.is, (long)this.maxDataLength));
      if (this.maxDataLength == bytes.length && this.is.read() != -1) {
         throw new DataParserException(Errors.BINARY_PARSER_00, new Object[]{this.id, this.maxDataLength});
      } else {
         this.offset = (long)bytes.length;
         return bytes;
      }
   }
}
