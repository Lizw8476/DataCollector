package com.streamsets.pipeline.lib.parser.sdcrecord;

import com.streamsets.pipeline.api.impl.Utils;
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

public class SdcRecordDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS = Collections.emptyMap();
   public static final Set MODES = Collections.emptySet();

   public SdcRecordDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      try {
         return new SdcRecordDataParser(this.getSettings().getContext(), is, Long.parseLong(offset), this.getSettings().getMaxRecordLen());
      } catch (IOException var5) {
         throw new DataParserException(Errors.SDC_RECORD_PARSER_00, new Object[]{id, offset, var5.toString(), var5});
      }
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException(Utils.format("{} does not support character based data", new Object[]{this.getClass().getName()}));
   }
}
