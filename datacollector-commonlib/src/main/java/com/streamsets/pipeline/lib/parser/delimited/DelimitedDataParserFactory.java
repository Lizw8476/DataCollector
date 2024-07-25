package com.streamsets.pipeline.lib.parser.delimited;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvMode;
import com.streamsets.pipeline.config.CsvParser;
import com.streamsets.pipeline.config.CsvRecordType;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Map;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;

public class DelimitedDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS;
   public static final Set MODES;
   static final char BOM = '\ufeff';

   public DelimitedDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return this.createParser(id, this.createReader(is), Long.parseLong(offset));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return this.createParser(id, this.createReader(reader), offset);
   }

   private DataParser createParser(String id, OverrunReader reader, long offset) throws DataParserException {
      Utils.checkState(reader.getPos() == 0L, Utils.formatL("reader must be in position '0', it is at '{}'", new Object[]{reader.getPos()}));
      DelimitedDataParserSettings.Builder builder = DelimitedDataParserSettings.builder();
      CSVFormat csvFormat;
      switch ((CsvMode)this.getSettings().getMode(CsvMode.class)) {
         case CUSTOM:
            csvFormat = CSVFormat.DEFAULT.withDelimiter((Character)this.getSettings().getConfig("delimiterChar")).withEscape((Character)this.getSettings().getConfig("escapeChar")).withQuote((Character)this.getSettings().getConfig("quoteChar")).withIgnoreEmptyLines((Boolean)this.getSettings().getConfig("ignoreEmptyLines"));
            if ((Boolean)this.getSettings().getConfig("commentAllowed")) {
               csvFormat = csvFormat.withCommentMarker((Character)this.getSettings().getConfig("commentMarker"));
            }
            break;
         case MULTI_CHARACTER:
            csvFormat = null;
            builder = builder.withMultiCharacterFieldDelimiter((String)this.getSettings().getConfig("multiCharacterFieldDelimiter")).withMultiCharEscapeChar((Character)this.getSettings().getConfig("escapeChar")).withMultiCharQuoteChar((Character)this.getSettings().getConfig("quoteChar")).withMultiCharacterLineDelimiter((String)this.getSettings().getConfig("multiCharacterLineDelimiter"));
            break;
         default:
            csvFormat = ((CsvMode)this.getSettings().getMode(CsvMode.class)).getFormat();
      }

      try {
         DelimitedDataParserSettings settings = builder.withParser(CsvParser.valueOf((String)this.getSettings().getConfig("parser"))).withSkipStartLines((Integer)this.getSettings().getConfig("skipStartLines")).withFormat(csvFormat).withHeader((CsvHeader)this.getSettings().getMode(CsvHeader.class)).withMaxObjectLen(this.getSettings().getMaxRecordLen()).withRecordType((CsvRecordType)this.getSettings().getMode(CsvRecordType.class)).withParseNull((Boolean)this.getSettings().getConfig("parseNull")).withNullConstant((String)this.getSettings().getConfig("nullConstant")).withAllowExtraColumns((Boolean)this.getSettings().getConfig("allowExtraColumns")).withExtraColumnPrefix((String)this.getSettings().getConfig("extraColumnPrefix")).withUnivocityFieldSeparator((String)this.getSettings().getConfig("univocityFieldSeparator")).withUnivocityQuote((Character)this.getSettings().getConfig("univocityQuote")).withUnivocityEscape((Character)this.getSettings().getConfig("univocityEscape")).withUnivocityMaxColumns((Integer)this.getSettings().getConfig("univocityMaxColumns")).withUnivocityMaxCharsPerColumn((Integer)this.getSettings().getConfig("univocityMaxCharsPerColumn")).withUnivocitySkipEmptyLines((Boolean)this.getSettings().getConfig("univocitySkipEmptyLines")).withUnivocityCommentChar((Character)this.getSettings().getConfig("univocityCommentChar")).withUnivocityLineSeparator((String)this.getSettings().getConfig("univocityLineSeparator")).build();
         if (this.getSettings().getCharset().name().equals("UTF-8")) {
            reader.mark(1);
            if ('\ufeff' != (char)reader.read()) {
               reader.reset();
            }
         }

         return new DelimitedCharDataParser(this.getSettings().getContext(), id, reader, offset, settings);
      } catch (IOException var8) {
         throw new DataParserException(Errors.DELIMITED_PARSER_00, new Object[]{id, offset, var8.toString(), var8});
      }
   }

   static {
      CONFIGS = ImmutableMap.builder().put("parser", CsvParser.UNIVOCITY.name()).put("delimiterChar", '|').put("escapeChar", '\\').put("quoteChar", '"').put("skipStartLines", 0).put("parseNull", false).put("nullConstant", "\\\\N").put("commentAllowed", false).put("commentMarker", '#').put("ignoreEmptyLines", true).put("allowExtraColumns", false).put("extraColumnPrefix", "_extra_").put("univocityFieldSeparator", ",").put("univocityQuote", '"').put("univocityEscape", '\\').put("univocityMaxColumns", 1000).put("univocityMaxCharsPerColumn", 1000).put("univocitySkipEmptyLines", true).put("univocityCommentChar", '\u0000').put("univocityLineSeparator", "\n").put("multiCharacterFieldDelimiter", "||").put("multiCharacterLineDelimiter", "\n").build();
      MODES = ImmutableSet.of(CsvMode.class, CsvHeader.class, CsvRecordType.class);
   }
}
