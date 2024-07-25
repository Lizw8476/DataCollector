package com.streamsets.stage.config.utils;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.stage.origin.jdbc.CommonDatabaseHeader;
import com.streamsets.stage.config.DataLoadingErrors;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SqlSchemaUtils {
   private static final Logger LOG = LoggerFactory.getLogger(SqlSchemaUtils.class);
   private static final int PRECISION_DEFAULT_VALUE = 38;
   private static final int PRECISION_MAX_VALUE = 38;
   private static final int SCALE_DEFAULT_VALUE = 0;
   private static final int SCALE_MAX_VALUE = 37;
   private static final String PRECISION_HEADER = "precision";
   private static final String SCALE_HEADER = "scale";
   private static final JsonMapper MAPPER = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
   private static final long GET_CACHE_RETENTION = 30L;
   private static final LoadingCache jsonMapCache;

   private SqlSchemaUtils() {
   }

   public static List getPrimaryKeyFromJson(String json) {
      try {
         return new ArrayList(((Map)MAPPER.readValue(json, Map.class)).keySet());
      } catch (IOException var2) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_22, new Object[]{json});
      }
   }

   public static String getEntityName(String name, boolean upperCaseSchema) {
      return upperCaseSchema ? name.toUpperCase() : name;
   }

   public static String getQuotedEntityName(String name, boolean upperCaseSchema) {
      return "\"" + getEntityName(name, upperCaseSchema) + "\"";
   }

   public static String getSingleQuotedEntityName(String name, boolean upperCaseSchema) {
      return "'" + getEntityName(name, upperCaseSchema) + "'";
   }

   public static List getPrimaryKeyColumns(Record record) {
      Record.Header header = (Record.Header)Optional.ofNullable(record.getHeader()).orElseThrow(() -> {
         return new StageException(DataLoadingErrors.DATA_LOADING_33, new Object[0]);
      });
      String primaryKeyHeaderLabel = CommonDatabaseHeader.PRIMARY_KEY_SPECIFICATION.get();
      String primaryKeyJson = (String)Optional.ofNullable(header.getAttribute(primaryKeyHeaderLabel)).orElseThrow(() -> {
         return new StageException(DataLoadingErrors.DATA_LOADING_22, new Object[]{"null"});
      });
      return (List)jsonMapCache.getUnchecked(primaryKeyJson);
   }

   public static String getPkValue(Record record, String keyPart, boolean isUpperCaseSchema, boolean isOldValue) {
      CommonDatabaseHeader headerPattern = isOldValue ? CommonDatabaseHeader.PRIMARY_KEY_COLUMN_OLD_VALUE : CommonDatabaseHeader.PRIMARY_KEY_COLUMN_NEW_VALUE;
      String pkValue = record.getHeader().getAttribute(headerPattern.get(keyPart));
      if (isUpperCaseSchema && pkValue == null) {
         String pkHeader = (String)record.getHeader().getAttributeNames().stream().filter((k) -> {
            return StringUtils.equalsIgnoreCase(k, headerPattern.get(keyPart));
         }).findFirst().orElse("");
         pkValue = record.getHeader().getAttribute(pkHeader);
      }

      return pkValue;
   }

   public static int getPrecision(Field field) {
      int precision = 38;

      try {
         precision = Integer.parseInt(field.getAttribute("precision"));
      } catch (NumberFormatException var3) {
         LOG.warn("Could not parse precision from field header");
      }

      if (precision > 38 || precision <= 0) {
         precision = 38;
      }

      return precision;
   }

   public static int getScale(Field field) {
      int scale = 0;

      try {
         scale = Integer.parseInt(field.getAttribute("scale"));
      } catch (NumberFormatException var3) {
         LOG.warn("Could not parse scale from field header");
      }

      int precision = getPrecision(field);
      if (scale <= 37 && scale < precision) {
         if (scale <= 0) {
            scale = 0;
         }
      } else {
         scale = precision - 1;
      }

      return scale;
   }

   static {
      jsonMapCache = CacheBuilder.newBuilder().expireAfterAccess(30L, TimeUnit.MINUTES).build(CacheLoader.from(SqlSchemaUtils::getPrimaryKeyFromJson));
   }
}
