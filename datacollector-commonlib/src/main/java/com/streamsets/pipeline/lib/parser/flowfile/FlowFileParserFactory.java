package com.streamsets.pipeline.lib.parser.flowfile;

import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.lib.FlowFileVersion;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.apache.nifi.util.FlowFileUnpackager;
import org.apache.nifi.util.FlowFileUnpackagerV1;
import org.apache.nifi.util.FlowFileUnpackagerV2;
import org.apache.nifi.util.FlowFileUnpackagerV3;

public class FlowFileParserFactory extends DataParserFactory {
   public static final Map CONFIGS = new HashMap();
   public static final Set MODES = Collections.emptySet();
   public static final String CONTENT_PARSER_FACTORY = "contentParserFactory";
   public static final String FLOWFILE_VERSION = "flowfileVersion";
   private final DataParserFactory contentParserFactory;
   private final FlowFileUnpackager unpacker;

   public FlowFileParserFactory(DataFactory.Settings settings) {
      super(settings);
      this.contentParserFactory = (DataParserFactory)settings.getConfig("contentParserFactory");
      FlowFileVersion version = (FlowFileVersion)settings.getConfig("flowfileVersion");
      switch (version) {
         case FLOWFILE_V1:
            this.unpacker = new FlowFileUnpackagerV1();
            break;
         case FLOWFILE_V2:
            this.unpacker = new FlowFileUnpackagerV2();
            break;
         case FLOWFILE_V3:
            this.unpacker = new FlowFileUnpackagerV3();
            break;
         default:
            throw new UnsupportedOperationException("Unsupported FlowFile Version");
      }

   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new FlowFileParser(this.getSettings().getContext(), id, is, this.unpacker, this.contentParserFactory);
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException(Utils.format("{} does not support character based data", new Object[]{this.getClass().getName()}));
   }

   static {
      CONFIGS.put("contentParserFactory", new Object());
      CONFIGS.put("flowfileVersion", FlowFileVersion.FLOWFILE_V3);
   }
}
