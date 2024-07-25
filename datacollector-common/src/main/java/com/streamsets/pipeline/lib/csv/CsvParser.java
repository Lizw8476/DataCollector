package com.streamsets.pipeline.lib.csv;

import com.streamsets.pipeline.api.ext.io.CountingReader;
import com.streamsets.pipeline.api.ext.io.ObjectLengthException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CsvParser implements DelimitedDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(CsvParser.class);
   private long currentPos;
   private long skipLinesPosCorrection;
   private final CSVParser parser;
   private final CountingReader reader;
   private final int maxObjectLen;
   private Iterator iterator;
   private CSVRecord nextRecord;
   private final String[] headers;
   private boolean closed;

   public CsvParser(Reader reader, CSVFormat format, int maxObjectLen) throws IOException {
      this(new CountingReader(reader), format, maxObjectLen, 0L, 0);
   }

   public CsvParser(CountingReader reader, CSVFormat format, int maxObjectLen, long initialPosition, int skipStartLines) throws IOException {
      Utils.checkNotNull(reader, "reader");
      Utils.checkNotNull(reader.getPos() == 0L, "reader must be in position zero, the CsvParser will fast-forward to the initialPosition");
      Utils.checkNotNull(format, "format");
      Utils.checkArgument(initialPosition >= 0L, "initialPosition must be greater or equal than zero");
      Utils.checkArgument(skipStartLines >= 0, "skipStartLines must be greater or equal than zero");
      this.reader = reader;
      this.currentPos = initialPosition;
      this.maxObjectLen = maxObjectLen;
      if (initialPosition == 0L) {
         if (skipStartLines > 0) {
            this.skipLinesPosCorrection = this.skipLines(reader, skipStartLines);
            this.currentPos = this.skipLinesPosCorrection;
         }

         if (format.getSkipHeaderRecord()) {
            format = format.withSkipHeaderRecord(false);
            this.parser = new CSVParser(reader, format, 0L, 0L);
            try {
               this.headers = this.read();
            } catch (Exception e) {
               throw new IOException(e);
            }
         } else {
            this.parser = new CSVParser(reader, format, 0L, 0L);
            this.headers = null;
         }
      } else if (format.getSkipHeaderRecord()) {
         format = format.withSkipHeaderRecord(false);
         this.parser = new CSVParser(reader, format, 0L, 0L);
         try {
            this.headers = this.read();
         } catch (Exception e) {
            throw new IOException(e);
         }

         while(true) {
            try {
               if (!(this.getReaderPosition() < initialPosition && this.read() != null)) break;
            } catch (Exception e) {
               throw new IOException(e);
            }
         }

         if (this.getReaderPosition() != initialPosition) {
            throw new IOException(Utils.format("Could not position reader at position '{}', got '{}' instead", new Object[]{initialPosition, this.getReaderPosition()}));
         }
      } else {
         IOUtils.skipFully(reader, initialPosition);
         this.parser = new CSVParser(reader, format, initialPosition, 0L);
         this.headers = null;
      }

      this.fixNullHeaderNames();
   }

   private void fixNullHeaderNames() {
      if (this.headers != null) {
         for(int x = 0; x < this.headers.length; ++x) {
            if (StringUtils.isEmpty(this.headers[x])) {
               this.headers[x] = "empty-" + x;
            }
         }

      }
   }

   protected Reader getReader() {
      return this.reader;
   }

   protected CSVRecord nextRecord() throws IOException {
      try {
         return this.iterator.hasNext() ? (CSVRecord)this.iterator.next() : null;
      } catch (IllegalStateException var3) {
         Throwable cause = var3.getCause();
         if (cause instanceof IOException) {
            throw (IOException)cause;
         } else {
            throw var3;
         }
      }
   }

   public String[] getHeaders() throws IOException {
      return this.headers;
   }

   public long getReaderPosition() {
      return this.currentPos;
   }

   public String[] read() throws IOException {
      if (this.closed) {
         throw new IOException("Parser has been closed");
      } else {
         if (this.iterator == null) {
            this.iterator = this.parser.iterator();
            this.nextRecord = this.nextRecord();
         }

         CSVRecord record = this.nextRecord;
         if (this.nextRecord != null) {
            this.nextRecord = this.nextRecord();
         }

         long prevPos = this.currentPos;
         this.currentPos = this.nextRecord != null ? this.nextRecord.getCharacterPosition() + this.skipLinesPosCorrection : this.reader.getPos();
         if (this.maxObjectLen > -1 && this.currentPos - prevPos > (long)this.maxObjectLen) {
            ExceptionUtils.throwUndeclared(new ObjectLengthException(Utils.format("CSV Object at offset '{}' exceeds max length '{}'", new Object[]{prevPos, this.maxObjectLen}), prevPos));
         }

         return this.toArray(record);
      }
   }

   private String[] toArray(CSVRecord record) {
      String[] array = record == null ? null : new String[record.size()];
      if (array != null) {
         for(int i = 0; i < record.size(); ++i) {
            array[i] = record.get(i);
         }
      }

      return array;
   }

   public void close() throws IOException {
      try {
         try {
            if (this.reader != null) {
               this.reader.close();
            }
         } finally {
            this.parser.close();
         }
      } catch (IOException var10) {
         LOG.error("Error closing parser resources", var10);
      } finally {
         this.closed = true;
      }

   }
}
