package com.streamsets.pipeline.lib.parser.net.netflow;

import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.lib.data.DataFactory;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.InputStream;
import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang.StringUtils;

public class NetflowDataParserFactory extends DataParserFactory {
   private static final String KEY_PREFIX = "netflow.";
   public static final String MAX_TEMPLATE_CACHE_SIZE_KEY = "netflow.maxTemplateCacheSize";
   public static final String TEMPLATE_CACHE_TIMEOUT_MS_KEY = "netflow.templateCacheTimeoutMs";
   public static final String OUTPUT_VALUES_MODE_KEY = "netflow.outputValuesMode";
   public static final String DEFAULT_MAX_TEMPLATE_CACHE_SIZE_STR = "-1";
   public static final String DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS_STR = "-1";
   public static final String DEFAULT_OUTPUT_VALUES_MODE_STR = "RAW_AND_INTERPRETED";
   public static final int DEFAULT_MAX_TEMPLATE_CACHE_SIZE = Integer.parseInt("-1");
   public static final int DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS = Integer.parseInt("-1");
   public static final OutputValuesMode DEFAULT_OUTPUT_VALUES_MODE = OutputValuesMode.valueOf("RAW_AND_INTERPRETED");
   public static final String OUTPUT_VALUES_MODE_LABEL = "Record Generation Mode";
   public static final String OUTPUT_VALUES_MODE_TOOLTIP = "Determines the data that is included in the record generated from a flow. Only applies to NetFlow 9.";
   public static final String MAX_TEMPLATE_CACHE_SIZE_LABEL = "Max Templates in Cache";
   public static final String MAX_TEMPLATE_CACHE_SIZE_TOOLTIP = "Controls the maximum number of templates to cache from all sources. Additional templates received when this limit is reached cause the eviction of existing templates, least recently used first. Leave as -1 for unlimited. Only applies to NetFlow 9.";
   public static final String TEMPLATE_CACHE_TIMEOUT_MS_LABEL = "Template Cache Timeout (ms)";
   public static final String TEMPLATE_CACHE_TIMEOUT_MS_TOOLTIP = "Controls the maximum length of time flow templates are cached, after last being used to parse a data flow. Leave as -1 for unlimited (never expires). Only applies to NetFlow 9.";
   public static final Map CONFIGS;
   public static final Set MODES = ImmutableSet.of();

   public NetflowDataParserFactory(DataFactory.Settings settings) {
      super(settings);
   }

   public DataParser getParser(String id, InputStream is, String offset) throws DataParserException {
      return new NetflowDataParser(this.getSettings().getContext(), id, is, StringUtils.isNumeric(offset) ? Long.parseLong(offset) : null, this.getSettings().getMaxRecordLen(), this.getSettings().getCharset(), (OutputValuesMode)CONFIGS.get("netflow.outputValuesMode"), (Integer)CONFIGS.get("netflow.maxTemplateCacheSize"), (Integer)CONFIGS.get("netflow.templateCacheTimeoutMs"));
   }

   public DataParser getParser(String id, Reader reader, long offset) throws DataParserException {
      throw new UnsupportedOperationException("NetflowDataParserFactory does not support character-based input");
   }

   public static void validateConfigs(ProtoConfigurableEntity.Context context, List issues, String group, String configPrefix, int maxTemplateCacheSize, int templateCacheTimeoutMs) {
      validateConfigs(context, issues, group, configPrefix, maxTemplateCacheSize, templateCacheTimeoutMs, "maxTemplateCacheSize", "templateCacheTimeoutMs");
   }

   public static void validateConfigs(ProtoConfigurableEntity.Context context, List issues, String group, String configPrefix, int maxTemplateCacheSize, int templateCacheTimeoutMs, String maxTemplateCacheSizeField, String templateCacheTimeoutMsField) {
      if (maxTemplateCacheSize < -1 || maxTemplateCacheSize == 0) {
         issues.add(context.createConfigIssue(group, configPrefix + maxTemplateCacheSizeField, Errors.NETFLOW_15, new Object[0]));
      }

      if (templateCacheTimeoutMs < -1 || templateCacheTimeoutMs == 0) {
         issues.add(context.createConfigIssue(group, configPrefix + templateCacheTimeoutMsField, Errors.NETFLOW_16, new Object[0]));
      }

   }

   static {
      Map configs = new HashMap();
      configs.put("netflow.maxTemplateCacheSize", DEFAULT_MAX_TEMPLATE_CACHE_SIZE);
      configs.put("netflow.templateCacheTimeoutMs", DEFAULT_TEMPLATE_CACHE_TIMEOUT_MS);
      configs.put("netflow.outputValuesMode", DEFAULT_OUTPUT_VALUES_MODE);
      CONFIGS = Collections.unmodifiableMap(configs);
   }
}
