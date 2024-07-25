package com.streamsets.pipeline.lib.parser.parquet;

import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.Errors;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.parquet.io.InputFile;

public class ParquetDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = Collections.emptySet();
   private static final String KEY_PREFIX = "parquet.";
   public static final String SCHEMA_SKIP_AVRO_INDEXES_KEY = "parquet.skipAvroIndexes";
   public static final boolean SCHEMA_SKIP_AVRO_INDEXES_DEFAULT = false;
   private final boolean skipAvroUnionIndexes;

   public ParquetDataParserFactory(DataFactory.Settings settings) {
      super(settings);
      this.skipAvroUnionIndexes = (Boolean)settings.getConfig("parquet.skipAvroIndexes");
   }

   public DataParser getParser(String id, File file, String offset) throws DataParserException {
      try {
         return new ParquetDataParser(this.getSettings().getContext(), id, file, Long.parseLong(offset), this.skipAvroUnionIndexes);
      } catch (IOException var5) {
         throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var5.getMessage(), var5});
      }
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      try {
         return new ParquetDataParser(this.getSettings().getContext(), id, is, Long.parseLong(offset), this.skipAvroUnionIndexes);
      } catch (IOException var5) {
         throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var5.getMessage(), var5});
      }
   }

   public DataParser getParser(String id, InputFile in, String offset) throws DataParserException {
      try {
         return new ParquetDataParser(this.getSettings().getContext(), id, in, Long.parseLong(offset), this.skipAvroUnionIndexes);
      } catch (IOException var5) {
         throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var5.getMessage(), var5});
      }
   }

   public DataParser getParser(String id, Map metadata, FileRef fileRef) throws DataParserException {
      try {
         return new ParquetDataParser(this.getSettings().getContext(), id, metadata, fileRef, this.skipAvroUnionIndexes);
      } catch (IOException var5) {
         throw new DataParserException(Errors.DATA_PARSER_01, new Object[]{var5.getMessage(), var5});
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   static {
      CONFIGS.put("parquet.skipAvroIndexes", false);
   }
}
