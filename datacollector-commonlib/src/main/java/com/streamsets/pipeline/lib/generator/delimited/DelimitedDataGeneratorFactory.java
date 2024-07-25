package com.streamsets.pipeline.lib.generator.delimited;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.QuoteMode;

public class DelimitedDataGeneratorFactory extends DataGeneratorFactory {
   static final String KEY_PREFIX = "delimited.";
   static final String HEADER_DEFAULT = "header";
   public static final String HEADER_KEY = "delimited.header";
   static final String VALUE_DEFAULT = "value";
   public static final String VALUE_KEY = "delimited.value";
   public static final String REPLACE_NEWLINES_KEY = "delimited.replaceNewLines";
   static final boolean REPLACE_NEWLINES_DEFAULT = true;
   public static final String REPLACE_NEWLINES_STRING_KEY = "delimited.replaceNewLinesString";
   static final String REPLACE_NEWLINES_STRING_DEFAULT = " ";
   public static final Map CONFIGS;
   public static final Set MODES;
   private final CsvHeader header;
   private final String headerKey;
   private final String valueKey;
   private final boolean replaceNewLines;
   private final String replaceNewLinesString;

   public DelimitedDataGeneratorFactory(DataFactory.Settings settings) {
      super(settings);
      this.header = (CsvHeader)settings.getMode(CsvHeader.class);
      this.headerKey = (String)settings.getConfig("delimited.header");
      this.valueKey = (String)settings.getConfig("delimited.value");
      this.replaceNewLines = (Boolean)settings.getConfig("delimited.replaceNewLines");
      this.replaceNewLinesString = (String)settings.getConfig("delimited.replaceNewLinesString");
   }

   public DataGenerator getGenerator(OutputStream os) throws IOException {
      DataFactory.Settings settings = this.getSettings();
      CsvMode mode = (CsvMode)settings.getMode(CsvMode.class);
      Object dataGenerator;
      if (mode == CsvMode.MULTI_CHARACTER) {
         DelimitedMultiCharFormat format = new DelimitedMultiCharFormat((String)settings.getConfig("multiCharacterFieldDelimiter"), (String)settings.getConfig("multiCharacterLineDelimiter"), (Character)settings.getConfig("quoteChar"), (QuoteMode)settings.getConfig("quoteMode"), (Character)settings.getConfig("escapeChar"));
         dataGenerator = new DelimitedMultiCharDataGenerator(this.createWriter(os), format, this.header, this.headerKey, this.valueKey, this.replaceNewLines ? this.replaceNewLinesString : null);
      } else {
         CSVFormat csvFormat = mode.getFormat();
         if (mode == CsvMode.CUSTOM) {
            csvFormat = CSVFormat.DEFAULT.withRecordSeparator((String)settings.getConfig("separatorString")).withDelimiter((Character)settings.getConfig("delimiterChar")).withEscape((Character)settings.getConfig("escapeChar")).withQuote((Character)settings.getConfig("quoteChar")).withQuoteMode((QuoteMode)settings.getConfig("quoteMode"));
         }

         dataGenerator = new DelimitedCharDataGenerator(this.createWriter(os), csvFormat, this.header, this.headerKey, this.valueKey, this.replaceNewLines ? this.replaceNewLinesString : null);
      }

      return (DataGenerator)dataGenerator;
   }

   static {
      Map configs = new HashMap();
      configs.put("delimited.header", "header");
      configs.put("delimited.value", "value");
      configs.put("delimited.replaceNewLines", true);
      configs.put("delimited.replaceNewLinesString", " ");
      configs.put("separatorString", "\r\n");
      configs.put("delimiterChar", '|');
      configs.put("escapeChar", '\\');
      configs.put("quoteChar", '"');
      configs.put("quoteMode", QuoteMode.MINIMAL);
      configs.put("multiCharacterFieldDelimiter", "||");
      configs.put("multiCharacterLineDelimiter", "\n");
      CONFIGS = Collections.unmodifiableMap(configs);
      MODES = ImmutableSet.of(CsvMode.class, CsvHeader.class);
   }
}
