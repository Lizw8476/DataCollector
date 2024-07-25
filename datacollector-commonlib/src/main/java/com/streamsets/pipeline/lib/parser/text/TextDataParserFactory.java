package com.streamsets.pipeline.lib.parser.text;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.pool2.impl.GenericObjectPool;

public class TextDataParserFactory extends DataParserFactory {
   public static final String MULTI_LINE_KEY = "multiLines";
   public static final boolean MULTI_LINE_DEFAULT = false;
   public static final String USE_CUSTOM_DELIMITER_KEY = "useCustomDelimiter";
   public static final boolean USE_CUSTOM_DELIMITER_DEFAULT = false;
   public static final String CUSTOM_DELIMITER_KEY = "customDelimiter";
   public static final String CUSTOM_DELIMITER_DEFAULT = "\\r\\n";
   public static final String INCLUDE_CUSTOM_DELIMITER_IN_TEXT_KEY = "includeCustomDelimiterInText";
   public static final boolean INCLUDE_CUSTOM_DELIMITER_IN_TEXT_DEFAULT = false;
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES;
   public static final String TEXT_FIELD_NAME = "text";
   static final String TRUNCATED_FIELD_NAME = "truncated";
   private final GenericObjectPool stringBuilderPool;

   public TextDataParserFactory(DataFactory.Settings settings) {
      super(settings);
      this.stringBuilderPool = this.getStringBuilderPool(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return this.createParser(id, this.createReader(is), Long.parseLong(offset));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      return this.createParser(id, this.createReader(reader), offset);
   }

   public void destroy() {
      if (this.stringBuilderPool != null) {
         this.stringBuilderPool.clear();
         this.stringBuilderPool.close();
      }

      super.destroy();
   }

   private DataParser createParser(String id, OverrunReader reader, long offset) throws DataParserException {
      Utils.checkState(reader.getPos() == 0L, Utils.formatL("reader must be in position '0', it is at '{}'", new Object[]{reader.getPos()}));

      try {
         return new TextCharDataParser(this.getSettings().getContext(), id, (Boolean)this.getSettings().getConfig("multiLines"), (Boolean)this.getSettings().getConfig("useCustomDelimiter"), StringEscapeUtils.unescapeJava((String)this.getSettings().getConfig("customDelimiter")), (Boolean)this.getSettings().getConfig("includeCustomDelimiterInText"), reader, offset, this.getSettings().getMaxRecordLen(), "text", "truncated", this.stringBuilderPool);
      } catch (IOException var6) {
         throw new DataParserException(Errors.TEXT_PARSER_00, new Object[]{id, offset, var6.toString(), var6});
      }
   }

   @VisibleForTesting
   GenericObjectPool getStringBuilderPool() {
      return this.stringBuilderPool;
   }

   static {
      CONFIGS.put("multiLines", false);
      CONFIGS.put("useCustomDelimiter", false);
      CONFIGS.put("customDelimiter", "\\r\\n");
      CONFIGS.put("includeCustomDelimiterInText", false);
      MODES = Collections.emptySet();
   }
}
