package com.streamsets.pipeline.lib.csv;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.io.AbstractOverrunDelimitedReader;
import com.streamsets.pipeline.lib.io.OverrunCustomDelimiterReader;
import com.streamsets.pipeline.lib.io.OverrunLineReader;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.jparsec.Parser;
import org.jparsec.Parsers;
import org.jparsec.error.ParserException;
import org.jparsec.pattern.CharPredicates;
import org.jparsec.pattern.Patterns;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CsvMultiCharDelimitedParser implements DelimitedDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(CsvMultiCharDelimitedParser.class);
   private final Reader inputReader;
   private final AbstractOverrunDelimitedReader wrappingReader;
   private final Parser parser;
   private final char quoteChar;
   private final char escapeChar;
   private final String fieldSeparator;
   private final String lineSeparator;
   private final StringBuilder inputBuffer = new StringBuilder();
   private final int maxInputBufferSize;
   private final int maxRecordSize;
   private final String[] headers;
   private final long readerPositionAfterHeaders;

   public static CsvMultiCharDelimitedParser createNonReaderParser(char quoteChar, char escapeChar, String fieldSeparator) {
      return new CsvMultiCharDelimitedParser(null, quoteChar, escapeChar, fieldSeparator, 4096, -1, false, 0L, 0, "\n");
   }

   public static CsvMultiCharDelimitedParser createNonReaderParser(char quoteChar, char escapeChar, String fieldSeparator, int maxInputBufferSize) {
      return new CsvMultiCharDelimitedParser(null, quoteChar, escapeChar, fieldSeparator, maxInputBufferSize, -1, false, 0L, 0, "\n");
   }

   public CsvMultiCharDelimitedParser(Reader reader, char quoteChar, char escapeChar, String fieldSeparator, int maxInputBufferSize, int maxRecordSize, boolean headerRow, long initialPosition, int skipStartLines, String lineSeparator) {
      this.inputReader = reader;
      if (this.inputReader != null) {
         if (!StringUtils.equals(lineSeparator, "\n") && !StringUtils.equals(lineSeparator, "\r\n")) {
            this.wrappingReader = new OverrunCustomDelimiterReader(this.inputReader, maxRecordSize, lineSeparator, false, quoteChar, escapeChar);
         } else {
            this.wrappingReader = new OverrunLineReader(this.inputReader, maxRecordSize, quoteChar, escapeChar);
         }
      } else {
         this.wrappingReader = null;
      }

      this.quoteChar = quoteChar;
      this.escapeChar = escapeChar;
      this.fieldSeparator = fieldSeparator;
      this.maxInputBufferSize = maxInputBufferSize;
      this.maxRecordSize = maxRecordSize;
      this.lineSeparator = lineSeparator;
      this.parser = this.fields();
      if (initialPosition == 0L) {
         if (headerRow) {
            Utils.checkNotNull(this.wrappingReader, "wrappingReader");

            try {
               this.headers = this.read();
            } catch (IOException var16) {
               throw new RuntimeException(String.format("IOException attempting to parse header row: %s", var16.getMessage()), var16);
            }
         } else {
            this.headers = null;
         }

         for(int i = 0; i < skipStartLines; ++i) {
            try {
               int numRead = this.wrappingReader.readLine(new StringBuilder());
               if (LOG.isTraceEnabled()) {
                  LOG.trace("Read {} bytes in skipping line number {}", numRead, i);
               }
            } catch (IOException var17) {
               throw new RuntimeException(String.format("IOException attempting to skip %d out of %d lines in reader: %s", i, skipStartLines, var17.getMessage()), var17);
            }
         }
      } else {
         if (headerRow) {
            try {
               this.headers = this.read();
               initialPosition -= this.getUnadjustedReaderPosition();
            } catch (IOException var15) {
               throw new RuntimeException(String.format("IOException attempting to parse header row: %s", var15.getMessage()), var15);
            }
         } else {
            this.headers = null;
         }

         try {
            IOUtils.skipFully(this.wrappingReader, initialPosition);
         } catch (IOException var14) {
            throw new RuntimeException(String.format("IOException attempting to call IOUtils.skipFully to skip %d bytes (initialPosition): %s", initialPosition, var14.getMessage()), var14);
         }
      }

      this.readerPositionAfterHeaders = this.getUnadjustedReaderPosition();
   }

   public String[] getHeaders() throws IOException {
      return this.headers;
   }

   public String[] read() throws IOException {
      Utils.checkState(this.wrappingReader != null, "wrappingReader is null");
      this.wrappingReader.mark(this.maxInputBufferSize);
      int numRead = this.wrappingReader.readLine(this.inputBuffer);
      if (LOG.isTraceEnabled()) {
         LOG.trace("Read {} characters in call to wrappingReader.readLine; current inputBuffer: {}", numRead, this.inputBuffer.toString());
      }

      if (numRead < 0) {
         return null;
      } else {
         try {
            List parsed = (List)this.parser.parse(this.inputBuffer.toString());
            if (parsed == null) {
               this.wrappingReader.reset();
               return null;
            } else {
               this.inputBuffer.setLength(0);
               return (String[])parsed.toArray(new String[parsed.size()]);
            }
         } catch (ParserException var3) {
            this.wrappingReader.reset();
            throw var3;
         }
      }
   }

   public long getReaderPosition() {
      return this.getUnadjustedReaderPosition() - this.readerPositionAfterHeaders;
   }

   public long getUnadjustedReaderPosition() {
      return this.wrappingReader != null ? this.wrappingReader.getPos() : 0L;
   }

   public void close() throws IOException {
      if (this.wrappingReader != null) {
         this.wrappingReader.close();
      }

   }

   public List parseStandaloneLine(String line) throws ParserException {
      int inputBufferSize = this.inputBuffer.length();
      if (inputBufferSize > this.maxInputBufferSize) {
         throw new RuntimeException(String.format("Input buffer size was %d, but max size is %d; failing with input seen so far: %s", inputBufferSize, this.maxInputBufferSize, this.inputBuffer.toString()));
      } else {
         String tryParse;
         if (inputBufferSize > 0) {
            tryParse = this.inputBuffer.toString() + line;
         } else {
            tryParse = line;
         }

         if (tryParse == null) {
            return null;
         } else {
            try {
               List parseResult = (List)this.parser.parse(tryParse);
               this.inputBuffer.setLength(0);
               return parseResult;
            } catch (ParserException var5) {
               this.inputBuffer.append(line);
               this.inputBuffer.append(this.lineSeparator);
               return null;
            }
         }
      }
   }

   @VisibleForTesting
   Parser fields() {
      return this.field().sepBy(this.fieldSeparator().toScanner("field separator"));
   }

   @VisibleForTesting
   Parser field() {
      String esc = Pattern.quote(String.valueOf(this.escapeChar));
      String quot = Pattern.quote(String.valueOf(this.quoteChar));
      String fieldSep = Pattern.quote(this.fieldSeparator);
      return this.quotedField().map((s) -> {
         return s.replaceAll(esc + "([" + esc + quot + "])", "$1");
      }).or(this.bareField()).map((s) -> {
         return s.replaceAll(esc + "(" + fieldSep + ")", "$1");
      });
   }

   @VisibleForTesting
   Parser<String> quotedField() {
      Parser quote = this.quote().toScanner("quote");
      return Parsers.between(quote, this.quotedString().source(), quote);
   }

   @VisibleForTesting
   Parser<String> bareField() {
      return Patterns.sequence(new org.jparsec.pattern.Pattern[]{Patterns.not(this.quote()), Patterns.sequence(new org.jparsec.pattern.Pattern[]{this.escape(), this.fieldSeparator()}).or(Patterns.and(new org.jparsec.pattern.Pattern[]{Patterns.notString(this.fieldSeparator), Patterns.not(Patterns.sequence(new org.jparsec.pattern.Pattern[]{Patterns.not(this.escape()), this.quote()})), Patterns.not(this.lineSeparator())})).many()}).toScanner("bare field").source();
   }

   @VisibleForTesting
   Parser quotedString() {
      return Patterns.or(new org.jparsec.pattern.Pattern[]{Patterns.sequence(new org.jparsec.pattern.Pattern[]{this.escape(), this.quote()}), Patterns.sequence(new org.jparsec.pattern.Pattern[]{this.escape(), this.escape()}), Patterns.sequence(new org.jparsec.pattern.Pattern[]{this.escape(), this.fieldSeparator()}), Patterns.many(CharPredicates.and(CharPredicates.notChar(this.quoteChar), CharPredicates.notChar(this.escapeChar)))}).many().toScanner("quoted string");
   }

   @VisibleForTesting
   org.jparsec.pattern.Pattern quote() {
      return Patterns.isChar(this.quoteChar);
   }

   @VisibleForTesting
   org.jparsec.pattern.Pattern escape() {
      return Patterns.isChar(this.escapeChar);
   }

   @VisibleForTesting
   org.jparsec.pattern.Pattern fieldSeparator() {
      return Patterns.string(this.fieldSeparator);
   }

   @VisibleForTesting
   org.jparsec.pattern.Pattern lineSeparator() {
      return Patterns.string(this.lineSeparator);
   }
}
