package com.streamsets.pipeline.lib.parser.binary;

import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.Map;
import java.util.Set;

public class BinaryDataParserFactory extends DataParserFactory {
   public static final Map CONFIGS = Collections.emptyMap();
   public static final Set MODES = Collections.emptySet();

   public BinaryDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new BinaryDataParser(this.getSettings().getContext(), is, id, this.getSettings().getMaxRecordLen());
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }
}
