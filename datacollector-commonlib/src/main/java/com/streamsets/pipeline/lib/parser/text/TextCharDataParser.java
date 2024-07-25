package com.streamsets.pipeline.lib.parser.text;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.io.AbstractOverrunDelimitedReader;
import com.streamsets.pipeline.lib.io.OverrunCustomDelimiterReader;
import com.streamsets.pipeline.lib.io.OverrunLineReader;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TextCharDataParser extends AbstractDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(TextCharDataParser.class);
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final boolean collapseAllLines;
   private final AbstractOverrunDelimitedReader reader;
   private final int maxObjectLen;
   private final String fieldTextName;
   private final String fieldTruncatedName;
   private final StringBuilder recordIdSb;
   private final int recordIdOffset;
   private final GenericObjectPool stringBuilderPool;
   private final StringBuilder stringBuilder;
   private boolean eof;

   public TextCharDataParser(ProtoConfigurableEntity.Context context, String readerId, boolean collapseAllLines, boolean useCustomDelimiter, String customDelimiter, boolean includeCustomDelimiterInText, OverrunReader reader, long readerOffset, int maxObjectLen, String fieldTextName, String fieldTruncatedName, GenericObjectPool stringBuilderPool) throws IOException {
      this.context = context;
      this.readerId = readerId;
      this.collapseAllLines = collapseAllLines;
      this.reader = (AbstractOverrunDelimitedReader)(!collapseAllLines && useCustomDelimiter ? new OverrunCustomDelimiterReader(reader, maxObjectLen, customDelimiter, includeCustomDelimiterInText) : new OverrunLineReader(reader, maxObjectLen));
      this.maxObjectLen = maxObjectLen;
      this.fieldTextName = fieldTextName;
      this.fieldTruncatedName = fieldTruncatedName;
      reader.setEnabled(false);
      IOUtils.skipFully(reader, readerOffset);
      reader.setEnabled(true);
      this.stringBuilderPool = stringBuilderPool;

      try {
         this.stringBuilder = (StringBuilder)stringBuilderPool.borrowObject();
         LOG.debug("Borrowed string builder from pool. Num Active {}, Num Idle {}", this.stringBuilderPool.getNumActive(), this.stringBuilderPool.getNumIdle());
      } catch (Exception var15) {
         throw new IOException(Utils.format("Error borrowing string builder object from pool : {}", new Object[]{var15.toString()}), var15);
      }

      this.recordIdSb = new StringBuilder(readerId.length() + 15);
      this.recordIdSb.append(readerId).append("::");
      this.recordIdOffset = this.recordIdSb.length();
   }

   private boolean isOverMaxObjectLen(int len) {
      return this.maxObjectLen > -1 && len > this.maxObjectLen;
   }

   private boolean isTruncated(int len) {
      return this.isOverMaxObjectLen(len) || this.truncated;
   }

   public Record parse() throws IOException, DataParserException {
      Record record;
      if (this.collapseAllLines) {
         record = this.parseAll();
      } else {
         record = this.parseLine();
      }

      return record;
   }

   public Record parseAll() throws IOException, DataParserException {
      Record record = null;
      this.reader.resetCount();
      long offset = this.reader.getPos();
      this.stringBuilder.setLength(0);

      while(this.reader.readLine(this.stringBuilder) > -1) {
         this.stringBuilder.append('\n');
      }

      if (this.stringBuilder.length() > 0) {
         record = this.context.createRecord(this.readerId + "::" + offset);
         Map map = new HashMap();
         map.put(this.fieldTextName, Field.create(this.stringBuilder.toString()));
         if (this.isTruncated(this.stringBuilder.length())) {
            map.put(this.fieldTruncatedName, Field.create(true));
         }

         record.set(Field.create(map));
      }

      this.eof = true;
      return record;
   }

   public Record parseLine() throws IOException, DataParserException {
      this.reader.resetCount();
      long offset = this.reader.getPos();
      this.stringBuilder.setLength(0);
      int read = this.reader.readLine(this.stringBuilder);
      Record record = null;
      if (read > -1) {
         this.recordIdSb.setLength(this.recordIdOffset);
         this.recordIdSb.append(offset);
         record = this.context.createRecord(this.recordIdSb.toString());
         Map map = new HashMap();
         map.put(this.fieldTextName, Field.create(this.stringBuilder.toString()));
         if (this.isTruncated(read)) {
            map.put(this.fieldTruncatedName, Field.create(true));
         }

         record.set(Field.create(map));
      } else {
         this.eof = true;
      }

      return record;
   }

   public String getOffset() {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.reader.getPos());
   }

   public void close() throws IOException {
      this.stringBuilderPool.returnObject(this.stringBuilder);
      LOG.debug("Returned string builder to pool. Num Active {}, Num Idle {}", this.stringBuilderPool.getNumActive(), this.stringBuilderPool.getNumIdle());
      this.reader.close();
   }
}
