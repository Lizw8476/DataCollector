package com.streamsets.pipeline.lib.parser.log;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.io.IOUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class LogCharDataParser extends AbstractDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(LogCharDataParser.class);
   static final String TEXT_FIELD_NAME = "originalLine";
   static final String TRUNCATED_FIELD_NAME = "truncated";
   static final String PARSED_FIELD_NAME = "parsedLine";
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final OverrunReader reader;
   private final int maxObjectLen;
   private final StringBuilder currentLine;
   private final StringBuilder previousLine;
   private final boolean retainOriginalText;
   private final Map fieldsFromPrevLine;
   private final int maxStackTraceLines;
   private int previousRead;
   private long currentOffset;
   private final GenericObjectPool currentLineBuilderPool;
   private final GenericObjectPool previousLineBuilderPool;

   public LogCharDataParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, int maxObjectLen, boolean retainOriginalText, int maxStackTraceLines, GenericObjectPool currentLineBuilderPool, GenericObjectPool previousLineBuilderPool) throws IOException {
      this.context = context;
      this.readerId = readerId;
      this.reader = reader;
      this.maxObjectLen = maxObjectLen;
      this.retainOriginalText = retainOriginalText;
      reader.setEnabled(false);
      IOUtils.skipFully(reader, readerOffset);
      reader.setEnabled(true);
      this.fieldsFromPrevLine = new LinkedHashMap();
      this.currentOffset = readerOffset;
      this.maxStackTraceLines = maxStackTraceLines;
      this.currentLineBuilderPool = currentLineBuilderPool;

      try {
         this.currentLine = (StringBuilder)currentLineBuilderPool.borrowObject();
         this.currentLine.setLength(0);
         LOG.debug("Borrowed current line string builder from pool. Num Active {}, Num Idle {}", this.currentLineBuilderPool.getNumActive(), this.currentLineBuilderPool.getNumIdle());
      } catch (Exception var13) {
         throw new IOException(Utils.format("Error borrowing current line string builder object from pool : {}", new Object[]{var13.toString()}), var13);
      }

      this.previousLineBuilderPool = previousLineBuilderPool;

      try {
         this.previousLine = (StringBuilder)previousLineBuilderPool.borrowObject();
         this.previousLine.setLength(0);
         LOG.debug("Borrowed previous line string builder from pool. Num Active {}, Num Idle {}", this.previousLineBuilderPool.getNumActive(), this.previousLineBuilderPool.getNumIdle());
      } catch (Exception var12) {
         throw new IOException(Utils.format("Error borrowing previous line string builder object from pool : {}", new Object[]{var12.toString()}), var12);
      }
   }

   private boolean isOverMaxObjectLen(int len) {
      return this.maxObjectLen > -1 && len > this.maxObjectLen;
   }

   private boolean isTruncated(int len) {
      return this.isOverMaxObjectLen(len) || this.truncated;
   }

   public Record parse() throws IOException, DataParserException {
      this.reader.resetCount();
      Record record = null;
      if (this.previousLine.length() == 0 && this.previousRead == -1) {
         this.currentOffset = -1L;
         return record;
      } else {
         if (this.previousLine.length() > 0) {
            record = this.createRecordFromPreviousLine();
            this.currentOffset = this.reader.getPos();
            if (this.previousRead == -1) {
               this.currentOffset = -1L;
            }
         }

         this.currentLine.setLength(0);
         Map fieldsFromLogLine = new LinkedHashMap();
         StringBuilder stackTrace = new StringBuilder();
         int read = this.readAhead(fieldsFromLogLine, stackTrace);
         if (record == null) {
            record = this.context.createRecord(this.readerId + "::" + this.currentOffset);
            Map map = new HashMap();
            if (this.retainOriginalText) {
               map.put("originalLine", Field.create(this.currentLine.toString()));
            }

            if (this.isTruncated(read)) {
               map.put("truncated", Field.create(true));
            }

            if (fieldsFromLogLine.isEmpty()) {
               map.put("parsedLine", Field.create(this.currentLine.toString()));
            } else {
               map.putAll(fieldsFromLogLine);
            }

            record.set(Field.create(map));
            this.currentOffset = this.reader.getPos();
            if (read == -1) {
               this.currentOffset = -1L;
            }

            this.fieldsFromPrevLine.clear();
            this.previousLine.setLength(0);
            this.fieldsFromPrevLine.putAll(fieldsFromLogLine);
            this.previousLine.append(this.currentLine.toString());
            this.previousRead = read;
            this.currentLine.setLength(0);
            fieldsFromLogLine.clear();
            stackTrace.setLength(0);
            read = this.readAhead(fieldsFromLogLine, stackTrace);
         }

         if (stackTrace.length() > 0) {
            Field messageField = record.get("/message");
            Field newLine;
            if (messageField != null) {
               newLine = Field.create(messageField.getValueAsString() + "\n" + stackTrace.toString());
               record.set("/message", newLine);
            }

            if (record.has("/originalLine")) {
               Field originalLine = record.get("/originalLine");
               newLine = Field.create(originalLine.getValueAsString() + "\n" + stackTrace.toString());
               record.set("/originalLine", newLine);
            }

            if (read == -1) {
               this.currentOffset = -1L;
            }
         }

         this.fieldsFromPrevLine.clear();
         this.previousLine.setLength(0);
         this.fieldsFromPrevLine.putAll(fieldsFromLogLine);
         this.previousLine.append(this.currentLine.toString());
         this.previousRead = read;
         return record;
      }
   }

   private Record createRecordFromPreviousLine() {
      Record record = this.context.createRecord(this.readerId + "::" + this.currentOffset);
      Map map = new HashMap();
      if (this.retainOriginalText) {
         map.put("originalLine", Field.create(this.currentLine.toString()));
      }

      if (this.isTruncated(this.previousRead)) {
         map.put("truncated", Field.create(true));
      }

      map.putAll(this.fieldsFromPrevLine);
      record.set(Field.create(map));
      return record;
   }

   private int readAhead(Map fieldsFromLogLine, StringBuilder stackTrace) throws DataParserException, IOException {
      StringBuilder multilineLog = new StringBuilder();
      int read = this.readLine(multilineLog);
      int numberOfLinesRead = 0;

      while(read > -1) {
         try {
            Map stringFieldMap = this.parseLogLine(multilineLog);
            fieldsFromLogLine.putAll(stringFieldMap);
            this.currentLine.append(multilineLog);
            break;
         } catch (DataParserException var7) {
            if (this.previousLine.length() == 0 || this.maxStackTraceLines == -1) {
               throw var7;
            }

            if (numberOfLinesRead < this.maxStackTraceLines) {
               if (numberOfLinesRead != 0) {
                  stackTrace.append("\n");
               }

               stackTrace.append(multilineLog.toString());
            }

            ++numberOfLinesRead;
            multilineLog.setLength(0);
            read = this.readLine(multilineLog);
         }
      }

      return read;
   }

   protected abstract Map<String, Field> parseLogLine(StringBuilder var1) throws DataParserException;

   public String getOffset() {
      return String.valueOf(this.currentOffset);
   }

   public void close() throws IOException {
      this.currentLineBuilderPool.returnObject(this.currentLine);
      LOG.debug("Returned current line string builder to pool. Num Active {}, Num Idle {}", this.currentLineBuilderPool.getNumActive(), this.currentLineBuilderPool.getNumIdle());
      this.previousLineBuilderPool.returnObject(this.previousLine);
      LOG.debug("Returned previous line string builder to pool. Num Active {}, Num Idle {}", this.previousLineBuilderPool.getNumActive(), this.previousLineBuilderPool.getNumIdle());
      this.reader.close();
   }

   int readLine(StringBuilder sb) throws IOException {
      int c = this.reader.read();

      int count;
      for(count = c == -1 ? -1 : 0; c > -1 && !this.isOverMaxObjectLen(count) && !this.checkEolAndAdjust(c); c = this.reader.read()) {
         ++count;
         sb.append((char)c);
      }

      if (this.isOverMaxObjectLen(count)) {
         sb.setLength(sb.length() - 1);

         while(c > -1 && c != 10 && c != 13) {
            ++count;
            c = this.reader.read();
         }

         this.checkEolAndAdjust(c);
      }

      return count;
   }

   boolean checkEolAndAdjust(int c) throws IOException {
      boolean eol = false;
      if (c == 10) {
         eol = true;
      } else if (c == 13) {
         eol = true;
         this.reader.mark(1);
         c = this.reader.read();
         if (c != 10) {
            this.reader.reset();
         }
      }

      return eol;
   }
}
