package com.streamsets.pipeline.lib.parser.json;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class JsonDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS = Collections.emptyMap();
   public static final Set MODES = ImmutableSet.of(JsonMode.class);

   public JsonDataParserFactory(DataFactory.Settings settings) {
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

      try {
         return new JsonCharDataParser(this.getSettings().getContext(), id, reader, offset, ((JsonMode)this.getSettings().getMode(JsonMode.class)).getFormat(), this.getSettings().getMaxRecordLen());
      } catch (IOException var6) {
         throw new DataParserException(Errors.JSON_PARSER_00, new Object[]{id, offset, var6.toString(), var6});
      }
   }
}
