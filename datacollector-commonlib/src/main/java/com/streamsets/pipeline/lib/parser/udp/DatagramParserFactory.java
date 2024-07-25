package com.streamsets.pipeline.lib.parser.udp;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DatagramMode;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.netflow.OutputValuesMode;
import com.streamsets.pipeline.lib.parser.udp.collectd.CollectdParser;
import com.streamsets.pipeline.lib.parser.udp.netflow.NetflowParser;
import com.streamsets.pipeline.lib.parser.udp.syslog.SyslogParser;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class DatagramParserFactory extends DataParserFactory {
   private static final String KEY_PREFIX = "collectd.";
   public static final String CONVERT_TIME_KEY = "collectd.convertTime";
   static final boolean CONVERT_TIME_DEFAULT = false;
   public static final String AUTH_FILE_PATH_KEY = "collectd.authFilePath";
   public static final String TYPES_DB_PATH_KEY = "collectd.typesDbPath";
   public static final String EXCLUDE_INTERVAL_KEY = "collectd.excludeInterval";
   static final boolean EXCLUDE_INTERVAL_DEFAULT = true;
   public static final Map CONFIGS;
   public static final Set MODES = ImmutableSet.of(DatagramMode.class);
   private final DatagramMode datagramMode;

   public DatagramParserFactory(DataFactory.Settings settings) {
      super(settings);
      this.datagramMode = (DatagramMode)settings.getMode(DatagramMode.class);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new DatagramParser(is, this.datagramMode, this.getDatagramParser(this.datagramMode, this.getSettings()));
   }

   private AbstractParser getDatagramParser(DatagramMode datagramMode, DataFactory.Settings settings) {
      Object parser;
      switch (datagramMode) {
         case SYSLOG:
            parser = new SyslogParser(settings.getContext(), settings.getCharset());
            break;
         case NETFLOW:
            parser = new NetflowParser(settings.getContext(), (OutputValuesMode)settings.getConfig("netflow.outputValuesMode"), (Integer)settings.getConfig("netflow.maxTemplateCacheSize"), (Integer)settings.getConfig("netflow.templateCacheTimeoutMs"));
            break;
         case COLLECTD:
            parser = new CollectdParser(settings.getContext(), (Boolean)settings.getConfig("collectd.convertTime"), (String)settings.getConfig("collectd.typesDbPath"), (Boolean)settings.getConfig("collectd.excludeInterval"), (String)settings.getConfig("collectd.authFilePath"), settings.getCharset());
            break;
         default:
            throw new IllegalStateException(Utils.format("Unexpected UDP Message type {}", new Object[]{datagramMode.name()}));
      }

      return (AbstractParser)parser;
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException();
   }

   static {
      Map configs = new HashMap();
      configs.put("collectd.convertTime", false);
      configs.put("collectd.authFilePath", "");
      configs.put("collectd.typesDbPath", "");
      configs.put("collectd.excludeInterval", true);
      configs.put("netflow.outputValuesMode", NetflowDataParserFactory.DEFAULT_OUTPUT_VALUES_MODE);
      configs.put("netflow.maxTemplateCacheSize", NetflowDataParserFactory.DEFAULT_MAX_TEMPLATE_CACHE_SIZE);
      configs.put("netflow.templateCacheTimeoutMs", NetflowDataParserFactory.DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS);
      CONFIGS = Collections.unmodifiableMap(configs);
   }
}
