package com.streamsets.pipeline.lib.parser.delimited;

import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.CsvHeader;
import com.streamsets.pipeline.config.CsvRecordType;
import com.streamsets.pipeline.lib.csv.CsvMultiCharDelimitedParser;
import com.streamsets.pipeline.lib.csv.CsvUnivocityDelimitedParser;
import com.streamsets.pipeline.lib.csv.DelimitedDataParser;
import com.streamsets.pipeline.lib.csv.OverrunCsvParser;
import com.streamsets.pipeline.lib.parser.AbstractDataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.ParserRuntimeException;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DelimitedCharDataParser extends AbstractDataParser {
   private final ProtoConfigurableEntity.Context context;
   private final String readerId;
   private final DelimitedDataParser parser;
   private final DelimitedDataParserSettings settings;
   private int extraColumnCounter = 1;
   private List headers;
   private boolean eof;
   private static final int PRECOMPUTED_INDEXES_SIZE = Integer.parseInt(System.getProperty("com.streamsets.pipeline.lib.parser.delimited.DelimitedCharDataParser.PRECOMPUTED_INDEXES_SIZE", "1000"));
   private static final String[] PRECOMPUTED_INDEXES;

   public DelimitedCharDataParser(ProtoConfigurableEntity.Context context, String readerId, OverrunReader reader, long readerOffset, DelimitedDataParserSettings settings) throws IOException {
      this.context = context;
      this.readerId = readerId;
      this.settings = settings;
      CsvHeader header = settings.getHeader();
      switch (settings.getParser()) {
         case UNIVOCITY:
            this.parser = new CsvUnivocityDelimitedParser(reader, settings.getUnivocityQuote(), settings.getUnivocityEscape(), settings.getUnivocityFieldSeparator(), settings.getUnivocityCommentChar(), settings.getUnivocityLineSeparator(), EnumSet.of(CsvHeader.WITH_HEADER, CsvHeader.IGNORE_HEADER).contains(header), settings.getSkipStartLines(), settings.getUnivocityMaxColumns(), settings.getUnivocityMaxCharsPerColumn(), settings.getUnivocitySkipEmptyLines(), readerOffset);
            break;
         case LEGACY_PARSER:
            this.parser = this.getLegacyParser(reader, readerOffset, settings, header);
            break;
         default:
            throw new IOException(Utils.format("Unknown parser {}", new Object[]{settings.getParser()}));
      }

      String[] hs = this.parser.getHeaders();
      if (hs != null) {
         int var11;
         if (header == CsvHeader.WITH_HEADER) {
            HashSet headerNames = new HashSet();
            this.headers = new ArrayList();
            String[] var10 = hs;
            var11 = hs.length;

            for(int var12 = 0; var12 < var11; ++var12) {
               String h = var10[var12];
               if (h != null && headerNames.contains(h)) {
                  if (!(context instanceof Stage.Context)) {
                     throw new DataParserException(Errors.DELIMITED_PARSER_03, new Object[]{h});
                  }

                  ((Stage.Context)context).reportError(Errors.DELIMITED_PARSER_02, new Object[]{h});
               }

               headerNames.add(h);
               this.headers.add(Field.create(h));
            }
         } else if (header != CsvHeader.IGNORE_HEADER) {
            this.headers = new ArrayList();
            String[] var14 = hs;
            int var15 = hs.length;

            for(var11 = 0; var11 < var15; ++var11) {
               String h = var14[var11];
               this.headers.add(Field.create(h));
            }
         }
      }

   }

   private DelimitedDataParser getLegacyParser(OverrunReader reader, long readerOffset, DelimitedDataParserSettings settings, CsvHeader header) throws IOException {
      if (!Strings.isNullOrEmpty(settings.getMultiCharacterFieldDelimiter())) {
         return new CsvMultiCharDelimitedParser(reader, settings.getMultiCharacterQuoteChar(), settings.getMultiCharacterEscapeChar(), settings.getMultiCharacterFieldDelimiter(), settings.getMaxObjectLen(), settings.getMaxObjectLen(), EnumSet.of(CsvHeader.WITH_HEADER, CsvHeader.IGNORE_HEADER).contains(header), readerOffset, settings.getSkipStartLines(), settings.getMultiCharacterLineDelimiter());
      } else {
         switch (header) {
            case WITH_HEADER:
            case IGNORE_HEADER:
               settings.setFormat(settings.getFormat().withHeader((String[])null).withSkipHeaderRecord(true));
               break;
            case NO_HEADER:
               settings.setFormat(settings.getFormat().withHeader((String[])null).withSkipHeaderRecord(false));
               break;
            default:
               throw new ParserRuntimeException(Utils.format("Unknown header error: {}", new Object[]{header}));
         }

         return new OverrunCsvParser(reader, settings.getFormat(), readerOffset, settings.getSkipStartLines(), settings.getMaxObjectLen());
      }
   }

   public Record parse() throws IOException, DataParserException {
      Record record = null;
      long offset = this.parser.getReaderPosition();
      String[] columns = this.parser.read();
      if (columns != null) {
         record = this.createRecord(offset, columns);
      } else {
         this.eof = true;
      }

      return record;
   }

   protected Record createRecord(long offset, String[] columns) throws DataParserException {
      Record record = this.context.createRecord(this.readerId + "::" + offset);
      int i;
      if (this.headers != null && this.settings.allowExtraColumns()) {
         int numColumns = columns.length;

         for(i = this.headers.size(); i < numColumns; ++i) {
            this.headers.add(Field.create(String.format("%s%02d", this.settings.getExtraColumnPrefix(), this.extraColumnCounter++)));
         }
      }

      if (this.headers != null && columns.length > this.headers.size()) {
         record.set(Field.create(Type.MAP, ImmutableMap.builder().put("columns", this.getListField(columns)).put("headers", Field.create(Type.LIST, this.headers)).build()));
         throw new RecoverableDataParserException(record, Errors.DELIMITED_PARSER_01, new Object[]{offset, columns.length, this.headers.size()});
      } else {
         Field header;
         if (this.settings.getRecordType() == CsvRecordType.LIST) {
            List row = new ArrayList();

            for(i = 0; i < columns.length; ++i) {
               Map cell = new HashMap();
               header = this.headers != null ? (Field)this.headers.get(i) : null;
               if (header != null) {
                  cell.put("header", header);
               }

               Field value = this.getField(columns[i]);
               cell.put("value", value);
               row.add(Field.create(cell));
            }

            record.set(Field.create(row));
         } else {
            LinkedHashMap listMap = new LinkedHashMap(columns.length);

            for(i = 0; i < columns.length; ++i) {
               header = this.headers != null ? (Field)this.headers.get(i) : null;
               String key;
               if (header != null) {
                  key = header.getValueAsString();
               } else if (i < PRECOMPUTED_INDEXES_SIZE) {
                  key = PRECOMPUTED_INDEXES[i];
               } else {
                  key = Integer.toString(i);
               }

               listMap.put(key, this.getField(columns[i]));
            }

            record.set(Field.createListMap(listMap));
         }

         return record;
      }
   }

   private Field getListField(String... values) {
      ImmutableList.Builder listBuilder = ImmutableList.builder();
      String[] var3 = values;
      int var4 = values.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         String value = var3[var5];
         listBuilder.add(Field.create(Type.STRING, value));
      }

      return Field.create(Type.LIST, listBuilder.build());
   }

   private Field getField(String value) {
      return this.settings.parseNull() && this.settings.getNullConstant() != null && this.settings.getNullConstant().equals(value) ? Field.create(Type.STRING, null) : Field.create(Type.STRING, value);
   }

   public String getOffset() {
      return this.eof ? String.valueOf(-1) : String.valueOf(this.parser.getReaderPosition());
   }

   public void close() throws IOException {
      this.parser.close();
   }

   static {
      PRECOMPUTED_INDEXES = new String[PRECOMPUTED_INDEXES_SIZE];

      for(int i = 0; i < PRECOMPUTED_INDEXES_SIZE; ++i) {
         PRECOMPUTED_INDEXES[i] = String.valueOf(i);
      }

   }
}
