package com.streamsets.pipeline.lib.csv;

import com.streamsets.pipeline.api.impl.Utils;
import com.univocity.parsers.common.TextParsingException;
import com.univocity.parsers.csv.CsvFormat;
import com.univocity.parsers.csv.CsvParserSettings;
import java.io.IOException;
import java.io.Reader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CsvUnivocityDelimitedParser implements DelimitedDataParser {
   private static final Logger LOG = LoggerFactory.getLogger(CsvUnivocityDelimitedParser.class);
   private final com.univocity.parsers.csv.CsvParser parser;
   private final String[] headers;

   public CsvUnivocityDelimitedParser(Reader reader, char quoteChar, char escapeChar, String fieldSeparator, char commentChar, String lineSeparator, boolean headerRow, int skipStartLines, int maxColumns, int maxCharsPerColumn, boolean skipEmptyLines, long initialPosition) throws IOException {
      LOG.debug("Using Univocity CSV Parser");
      CsvFormat csvFormat = new CsvFormat();
      csvFormat.setDelimiter(fieldSeparator);
      csvFormat.setQuote(quoteChar);
      csvFormat.setQuoteEscape(escapeChar);
      csvFormat.setComment(commentChar);
      csvFormat.setLineSeparator(lineSeparator);
      CsvParserSettings settings = new CsvParserSettings();
      settings.setFormat(csvFormat);
      settings.setHeaderExtractionEnabled(headerRow);
      settings.setMaxColumns(maxColumns);
      settings.setMaxCharsPerColumn(maxCharsPerColumn);
      settings.setSkipEmptyLines(skipEmptyLines);
      if (skipStartLines > 0) {
         settings.setNumberOfRowsToSkip((long)skipStartLines);
      }

      this.parser = new com.univocity.parsers.csv.CsvParser(settings);
      this.parser.beginParsing(reader);
      if (headerRow) {
         try {
            this.headers = this.parser.getContext().parsedHeaders();
         } catch (TextParsingException var18) {
            throw new IOException(Utils.format("Failed to read headers: {}", new Object[]{var18.toString()}), var18);
         }
      } else {
         this.headers = null;
      }

      if (initialPosition != 0L) {
         long lastLocation = -1L;

         while(this.getReaderPosition() < initialPosition && lastLocation != this.getReaderPosition()) {
            lastLocation = this.getReaderPosition();
            this.parser.getContext().skipLines(1L);
         }

         if (initialPosition != this.getReaderPosition()) {
            throw new RuntimeException(Utils.format("Initial position {} isn't valid offset of a new line, closest new records starts on location {}", new Object[]{initialPosition, this.getReaderPosition()}));
         }
      }

   }

   public String[] getHeaders() throws IOException {
      return this.headers;
   }

   public String[] read() throws IOException {
      try {
         return this.parser.parseNext();
      } catch (TextParsingException var2) {
         throw new IOException(Utils.format("Failed to parse next record: {}", new Object[]{var2.toString()}), var2);
      }
   }

   public long getReaderPosition() {
      return this.parser.getContext().currentChar();
   }

   public void close() throws IOException {
      if (this.parser != null) {
         this.parser.stopParsing();
      }

   }
}
