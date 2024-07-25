package com.streamsets.pipeline.stage.destination.utils;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UnityCatalogUtils {
   private static final String TABLE_NAME_REGEX_UNITY_CATALOG = "^[^.]*\\.[^.]*\\.[^.]*$";
   private static final Pattern PATTERN_CATALOG_AND_SCHEMA = Pattern.compile("^[^.]*\\.[^.]*[^.]");
   private static final Pattern PATTERN_TABLE_NAME_UNITY_CATALOG = Pattern.compile("^[^.]*\\.[^.]*\\.[^.]*$");
   private static final Logger LOG = LoggerFactory.getLogger(UnityCatalogUtils.class);
   private static String START_WITH_AZURE_URI_PATH = "abfss://";
   private static String START_WITH_AWS_URI_PATH = "s3://";

   public static boolean isUnityCatalogValidLocation(String storageLocation) {
      return storageLocation.startsWith(START_WITH_AZURE_URI_PATH) || storageLocation.startsWith(START_WITH_AWS_URI_PATH);
   }

   public static boolean isUnityCatalogValidTableName(String tableName) {
      return PATTERN_TABLE_NAME_UNITY_CATALOG.matcher(tableName).matches();
   }

   public static Optional getUnityCatalogAndSchema(String tableName) {
      Optional catalogAndSchemaName = Optional.empty();
      Matcher matcher = PATTERN_CATALOG_AND_SCHEMA.matcher(tableName);
      if (!matcher.find()) {
         LOG.warn("Invalid table name for external location using unity catalog: {}", tableName);
      } else {
         catalogAndSchemaName = Optional.of(matcher.group());
      }

      return catalogAndSchemaName;
   }
}
