package com.streamsets.pipeline.stage.lib.hive;

import com.google.common.base.Joiner;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.stage.common.hive.HiveConnection;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCache;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCacheType;
import com.streamsets.pipeline.stage.lib.hive.cache.TBLPropertiesInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.TypeInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveType;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveTypeInfo;
import com.streamsets.pipeline.stage.processor.hive.HMPDataFormat;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.security.PrivilegedExceptionAction;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.security.UserGroupInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HiveMetastoreUtil {
   private static final Logger LOG = LoggerFactory.getLogger(HiveMetastoreUtil.class.getCanonicalName());
   private static final String PARTITION_PATH = "/%s=%s";
   private static final String AVRO_SCHEMA_EXT = ".avsc";
   public static final String DATA_FORMAT = "dataFormat";
   public static final String DEFAULT_DATA_FORMAT;
   public static final String LOCATION_FIELD = "location";
   public static final String TABLE_FIELD = "table";
   public static final String PARTITION_FIELD = "partitions";
   public static final String PARTITION_NAME = "name";
   public static final String COLUMN_NAME = "name";
   public static final String COLUMNS_FIELD = "columns";
   public static final String INTERNAL_FIELD = "internal";
   public static final String CUSTOM_LOCATION = "customLocation";
   public static final boolean DEFAULT_CUSTOM_LOCATION = true;
   public static final String PARTITION_VALUE = "value";
   public static final String AVRO_SCHEMA = "avro_schema";
   private static final Joiner JOINER;
   public static final String VERSION = "version";
   public static final String METADATA_RECORD_TYPE = "type";
   public static final String SCHEMA_CHANGE_METADATA_RECORD_VERSION = "2";
   public static final String PARTITION_ADDITION_METADATA_RECORD_VERSION = "3";
   public static final String HIVE_OBJECT_ESCAPE = "`";
   public static final String COLUMN_TYPE = "`%s` %s COMMENT \"%s\"";
   public static final String DATABASE_FIELD = "database";
   public static final String SEP = "/";
   public static final String EQUALS = "=";
   public static final String DEFAULT_DBNAME = "default";
   public static final String OPEN_BRACKET = "(";
   public static final String CLOSE_BRACKET = ")";
   public static final String COMMA = ",";
   public static final String SPACE = " ";
   public static final String SINGLE_QUOTE = "'";
   public static final String TYPE_INFO = "typeInfo";
   public static final String TYPE = "type";
   public static final String EXTRA_INFO = "extraInfo";
   public static final String COMMENT = "comment";
   public static final String AVRO_SCHEMA_FILE_FORMAT = "avro_schema_%s_%s_%s.avsc";
   public static final String AVRO_SERDE = "org.apache.hadoop.hive.serde2.avro.AvroSerDe";
   public static final String PARQUET_SERDE = "org.apache.hadoop.hive.ql.io.parquet.serde.ParquetHiveSerDe";
   private static final ThreadLocal datetimeFormat;
   private static final ThreadLocal timeFormat;
   private static final String UNSUPPORTED_PARTITION_VALUE_REGEX = "(.*)[\\\\\"'/?*%?^=\\[\\]]+(.*)";
   private static final Pattern UNSUPPORTED_PARTITION_VALUE_PATTERN;
   private static final Pattern OBJECT_NAME_PATTERN;
   private static final Pattern COMMENT_PATTERN;

   private HiveMetastoreUtil() {
   }

   public static String resolveEL(ELEval elEval, ELVars variables, String val) throws ELEvalException {
      return (String)elEval.eval(variables, val, String.class);
   }

   private static void extractInnerMapFromTheList(Record metadataRecord, String listFieldName, String innerPairFirstFieldName, String innerPairSecondFieldName, boolean isSecondFieldHiveType, LinkedHashMap returnValMap, HiveStageCheckedException exception) throws HiveStageCheckedException {
      boolean throwException = false;

      try {
         if (metadataRecord.has("/" + listFieldName)) {
            Field columnField = metadataRecord.get("/" + listFieldName);
            List columnList = columnField.getValueAsList();
            String innerPairFirstField;
            Object retVal;
            if (columnList != null) {
               for(Iterator var10 = columnList.iterator(); var10.hasNext(); returnValMap.put(innerPairFirstField, retVal)) {
                  Field listElementField = (Field)var10.next();
                  if (listElementField.getType() != Type.MAP && listElementField.getType() != Type.LIST_MAP) {
                     throwException = true;
                     break;
                  }

                  LinkedHashMap innerPair = listElementField.getValueAsListMap();
                  innerPairFirstField = ((Field)innerPair.get(innerPairFirstFieldName)).getValueAsString();
                  if (isSecondFieldHiveType) {
                     Field hiveTypeInfoField = (Field)innerPair.get(innerPairSecondFieldName);
                     HiveType hiveType = HiveType.getHiveTypeFromString(((Field)hiveTypeInfoField.getValueAsMap().get("type")).getValueAsString());
                     retVal = hiveType.getSupport().generateHiveTypeInfoFromMetadataField(hiveTypeInfoField);
                  } else {
                     retVal = ((Field)innerPair.get(innerPairSecondFieldName)).getValueAsString();
                  }
               }
            }
         } else if (!listFieldName.equals("partitions")) {
            throwException = true;
         }
      } catch (Exception var17) {
         LOG.error("Can't parse metadata record", var17);
         throwException = true;
         exception.initCause(var17);
      }

      if (throwException) {
         throw exception;
      }
   }

   private static Field generateInnerFieldFromTheList(LinkedHashMap original, String innerPairFirstFieldName, String innerPairSecondFieldName, boolean isSecondFieldHiveType) throws HiveStageCheckedException {
      List columnList = new LinkedList();

      LinkedHashMap entry;
      for(Iterator var5 = original.entrySet().iterator(); var5.hasNext(); columnList.add(Field.createListMap(entry))) {
         Map.Entry pair = (Map.Entry)var5.next();
         entry = new LinkedHashMap();
         entry.put(innerPairFirstFieldName, Field.create((String)pair.getKey()));
         if (isSecondFieldHiveType) {
            HiveTypeInfo hiveTypeInfo = (HiveTypeInfo)pair.getValue();
            entry.put(innerPairSecondFieldName, hiveTypeInfo.getHiveType().getSupport().generateHiveTypeInfoFieldForMetadataRecord(hiveTypeInfo));
         } else {
            entry.put(innerPairSecondFieldName, Field.create(pair.getValue().toString()));
         }
      }

      return !columnList.isEmpty() ? Field.create(columnList) : null;
   }

   public static String getQualifiedTableName(String dbName, String tableName) {
      return dbName != null && !dbName.isEmpty() ? JOINER.join(escapeHiveObjectName(dbName), escapeHiveObjectName(tableName), new Object[0]) : escapeHiveObjectName(tableName);
   }

   private static String escapeHiveObjectName(String name) {
      return "`" + name + "`";
   }

   public static LinkedHashMap getColumnNameType(Record metadataRecord) throws HiveStageCheckedException {
      LinkedHashMap columnNameType = new LinkedHashMap();
      extractInnerMapFromTheList(metadataRecord, "columns", "name", "typeInfo", true, columnNameType, new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"columns", metadataRecord}));
      return columnNameType;
   }

   public static LinkedHashMap getPartitionNameType(Record metadataRecord) throws HiveStageCheckedException {
      LinkedHashMap partitionNameType = new LinkedHashMap();
      extractInnerMapFromTheList(metadataRecord, "partitions", "name", "typeInfo", true, partitionNameType, new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"partitions", metadataRecord}));
      return partitionNameType;
   }

   public static LinkedHashMap getPartitionNameValue(Record metadataRecord) throws HiveStageCheckedException {
      LinkedHashMap partitionNameValue = new LinkedHashMap();
      extractInnerMapFromTheList(metadataRecord, "partitions", "name", "value", false, partitionNameValue, new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"partitions", metadataRecord}));
      return partitionNameValue;
   }

   public static boolean isSchemaChangeRecord(Record metadataRecord) {
      return HiveMetastoreUtil.MetadataRecordType.TABLE.name().equals(metadataRecord.get("/type").getValueAsString());
   }

   public static void validateMetadataRecordForRecordTypeAndVersion(Record metadataRecord) throws HiveStageCheckedException {
      if (!metadataRecord.has("/type")) {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"type", metadataRecord});
      } else if (!metadataRecord.has("/version")) {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"version", metadataRecord});
      }
   }

   public static void validateTblPropertiesInfo(HMPDataFormat hmpDataFormat, TBLPropertiesInfoCacheSupport.TBLPropertiesInfo tblPropertiesInfo, String qualifiedTableName) throws HiveStageCheckedException {
      if (hmpDataFormat == HMPDataFormat.AVRO && !tblPropertiesInfo.getSerdeLibrary().equals("org.apache.hadoop.hive.serde2.avro.AvroSerDe")) {
         throw new HiveStageCheckedException(Errors.HIVE_32, new Object[]{qualifiedTableName, tblPropertiesInfo.getSerdeLibrary(), hmpDataFormat.getLabel()});
      } else if (hmpDataFormat == HMPDataFormat.PARQUET && !tblPropertiesInfo.getSerdeLibrary().equals("org.apache.hadoop.hive.ql.io.parquet.serde.ParquetHiveSerDe")) {
         throw new HiveStageCheckedException(Errors.HIVE_32, new Object[]{qualifiedTableName, tblPropertiesInfo.getSerdeLibrary(), hmpDataFormat.getLabel()});
      }
   }

   public static String getTableName(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.has("/table")) {
         return metadataRecord.get("/table").getValueAsString();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"table", metadataRecord});
      }
   }

   public static String getDatabaseName(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.has("/database")) {
         String dbName = metadataRecord.get("/database").getValueAsString();
         return dbName.isEmpty() ? "default" : dbName;
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"database", metadataRecord});
      }
   }

   public static boolean getInternalField(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.has("/internal")) {
         return metadataRecord.get("/internal").getValueAsBoolean();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"internal", metadataRecord});
      }
   }

   public static String getLocation(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.has("/location")) {
         return metadataRecord.get("/location").getValueAsString();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"location", metadataRecord});
      }
   }

   public static boolean getCustomLocation(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.get("/version").getValueAsInteger() < 3) {
         return true;
      } else if (metadataRecord.has("/customLocation")) {
         return metadataRecord.get("/customLocation").getValueAsBoolean();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"customLocation", metadataRecord});
      }
   }

   public static String getAvroSchema(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.has("/avro_schema")) {
         return metadataRecord.get("/avro_schema").getValueAsString();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"avro_schema", metadataRecord});
      }
   }

   public static String getDataFormat(Record metadataRecord) throws HiveStageCheckedException {
      if (metadataRecord.get("/version").getValueAsInteger() == 1) {
         return DEFAULT_DATA_FORMAT;
      } else if (metadataRecord.has("/dataFormat")) {
         return metadataRecord.get("/dataFormat").getValueAsString();
      } else {
         throw new HiveStageCheckedException(Errors.HIVE_17, new Object[]{"dataFormat", metadataRecord});
      }
   }

   public static Field newPartitionMetadataFieldBuilder(String database, String tableName, LinkedHashMap partitionList, String location, boolean customLocation, HMPDataFormat dataFormat) throws HiveStageCheckedException {
      LinkedHashMap metadata = new LinkedHashMap();
      metadata.put("version", Field.create("3"));
      metadata.put("type", Field.create(HiveMetastoreUtil.MetadataRecordType.PARTITION.name()));
      metadata.put("database", Field.create(database));
      metadata.put("table", Field.create(tableName));
      metadata.put("location", Field.create(location));
      metadata.put("customLocation", Field.create(customLocation));
      metadata.put("dataFormat", Field.create(dataFormat.name()));
      metadata.put("partitions", generateInnerFieldFromTheList(partitionList, "name", "value", false));
      return Field.createListMap(metadata);
   }

   public static Field newSchemaMetadataFieldBuilder(String database, String tableName, LinkedHashMap columnList, LinkedHashMap partitionTypeList, boolean internal, String location, String avroSchema, HMPDataFormat dataFormat) throws HiveStageCheckedException {
      LinkedHashMap metadata = new LinkedHashMap();
      metadata.put("version", Field.create("2"));
      metadata.put("type", Field.create(HiveMetastoreUtil.MetadataRecordType.TABLE.name()));
      metadata.put("database", Field.create(database));
      metadata.put("table", Field.create(tableName));
      metadata.put("location", Field.create(location));
      metadata.put("dataFormat", Field.create(dataFormat.name()));
      metadata.put("columns", generateInnerFieldFromTheList(columnList, "name", "typeInfo", true));
      if (partitionTypeList != null && !partitionTypeList.isEmpty()) {
         metadata.put("partitions", generateInnerFieldFromTheList(partitionTypeList, "name", "typeInfo", true));
      }

      metadata.put("internal", Field.create(internal));
      metadata.put("avro_schema", Field.create(avroSchema));
      return Field.createListMap(metadata);
   }

   private static int resolveScaleOrPrecisionExpression(String type, ELEval elEval, ELVars variables, String defaultScaleEL, String fieldPath) throws ELEvalException, HiveStageCheckedException {
      String value = defaultScaleEL;
      if (elEval != null) {
         value = (String)elEval.eval(variables, defaultScaleEL, String.class);
      }

      try {
         return Integer.parseInt(value);
      } catch (NumberFormatException var7) {
         throw new HiveStageCheckedException(Errors.HIVE_29, new Object[]{type, fieldPath, defaultScaleEL, value, var7});
      }
   }

   private static void validateScaleAndPrecision(String fieldName, Field field, int precision, int scale) throws HiveStageCheckedException {
      if (precision > 38) {
         throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_07, new Object[]{precision, "precision", fieldName, 1});
      } else if (scale > 38) {
         throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_07, new Object[]{scale, "scale", fieldName, 0});
      } else if (precision < 1) {
         throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_07, new Object[]{precision, "precision", fieldName, 1});
      } else if (scale < 0) {
         throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_07, new Object[]{scale, "scale", fieldName, 0});
      } else if (scale > precision) {
         throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_08, new Object[]{scale, fieldName, precision});
      } else {
         BigDecimal value = field.getValueAsDecimal();
         if (value != null) {
            if (value.scale() > scale) {
               throw new HiveStageCheckedException(Errors.HIVE_26, new Object[]{value, fieldName, "scale", value.scale(), scale});
            }

            if (value.precision() > precision) {
               throw new HiveStageCheckedException(Errors.HIVE_26, new Object[]{value, fieldName, "precision", value.precision(), precision});
            }
         }

      }
   }

   private static Date getDateForTimeZone(TimeZone timeZone, Field field) throws HiveStageCheckedException {
      switch (field.getType()) {
         case DATETIME:
            Date fieldValue = field.getValueAsDate();
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(fieldValue);
            calendar.setTimeZone(timeZone);
            return calendar.getTime();
         default:
            throw new HiveStageCheckedException(Errors.HIVE_41, new Object[]{field.getType().name()});
      }
   }

   public static LinkedHashMap convertRecordToHMSType(Record record, ELEval scaleEL, ELEval precisionEL, ELEval commentEL, String scaleExpression, String precisionExpression, String commentExpression, ELVars variables, boolean convertTimesToString, TimeZone timeZone) throws HiveStageCheckedException, ELEvalException {
      if (!record.get().getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         throw new HiveStageCheckedException(Errors.HIVE_33, new Object[]{record.getHeader().getSourceId(), record.get().getType().toString()});
      } else {
         LinkedHashMap columns = new LinkedHashMap();
         Map list = record.get().getValueAsMap();

         Map.Entry pair;
         HiveTypeInfo hiveTypeInfo;
         for(Iterator var12 = list.entrySet().iterator(); var12.hasNext(); columns.put(((String)pair.getKey()).toLowerCase(), hiveTypeInfo)) {
            pair = (Map.Entry)var12.next();
            if (StringUtils.isEmpty((CharSequence)pair.getKey())) {
               throw new HiveStageCheckedException(Errors.HIVE_01, new Object[]{"Field name is empty"});
            }

            Field currField = (Field)pair.getValue();
            switch (currField.getType()) {
               case DATETIME:
                  if (convertTimesToString) {
                     currField = Field.create(Type.STRING, currField.getValue() == null ? null : ((SimpleDateFormat)datetimeFormat.get()).format(currField.getValueAsDate()));
                  } else {
                     currField = Field.create(Type.DATETIME, currField.getValue() == null ? null : getDateForTimeZone(timeZone, currField));
                  }
                  break;
               case SHORT:
                  currField = Field.create(Type.INTEGER, currField.getValue());
                  break;
               case CHAR:
                  currField = Field.create(currField.getValueAsString());
                  break;
               case TIME:
                  currField = Field.create(Type.STRING, currField.getValue() == null ? null : ((SimpleDateFormat)timeFormat.get()).format(currField.getValueAsTime()));
            }

            FieldPathEL.setFieldInContext(variables, (String)pair.getKey());
            String comment = (String)commentEL.eval(variables, commentExpression, String.class);
            if (!COMMENT_PATTERN.matcher(comment).matches()) {
               throw new HiveStageCheckedException(com.streamsets.pipeline.stage.processor.hive.Errors.HIVE_METADATA_11, new Object[]{pair.getKey(), comment});
            }

            pair.setValue(currField);
            HiveType hiveType = HiveType.getHiveTypeforFieldType(currField.getType());
            if (hiveType == HiveType.DECIMAL) {
               int precision = resolveScaleOrPrecisionExpression("precision", precisionEL, variables, precisionExpression, (String)pair.getKey());
               int scale = resolveScaleOrPrecisionExpression("scale", scaleEL, variables, scaleExpression, (String)pair.getKey());
               validateScaleAndPrecision((String)pair.getKey(), currField, precision, scale);
               hiveTypeInfo = hiveType.getSupport().generateHiveTypeInfoFromRecordField(currField, comment, precision, scale);
               if (currField.getValue() != null) {
                  pair.setValue(Field.create(currField.getValueAsDecimal().setScale(scale)));
               }
            } else {
               hiveTypeInfo = hiveType.getSupport().generateHiveTypeInfoFromRecordField(currField, comment);
            }
         }

         return columns;
      }
   }

   public static boolean hasUnsupportedChar(String value) {
      return UNSUPPORTED_PARTITION_VALUE_PATTERN.matcher(value).matches();
   }

   public static boolean validateObjectName(String objName) {
      return OBJECT_NAME_PATTERN.matcher(objName).matches();
   }

   public static String generateAvroSchema(Map typeInfo, String qualifiedName) throws HiveStageCheckedException {
      Utils.checkNotNull(typeInfo, "Error TypeInfo cannot be null");
      AvroHiveSchemaDetector gen = new AvroHiveSchemaDetector(qualifiedName.replace("`", ""));

      try {
         return gen.inferSchema(typeInfo);
      } catch (StageException var4) {
         throw new HiveStageCheckedException(var4.getErrorCode(), var4.getParams());
      }
   }

   public static void validatePartitionInformation(TypeInfoCacheSupport.TypeInfo typeInfo, LinkedHashMap partitionValMap, String qualifiedTableName) throws HiveStageCheckedException {
      Set partitionNamesInHive = typeInfo.getPartitionTypeInfo().keySet();
      Set partitionNames = partitionValMap.keySet();
      if (partitionNamesInHive.size() != partitionNames.size() || !partitionNamesInHive.containsAll(partitionNames)) {
         LOG.error(Utils.format("Partition mismatch. In Hive: {}, In Record : {}", new Object[]{partitionNamesInHive.size(), partitionNames.size()}));
         throw new HiveStageCheckedException(Errors.HIVE_27, new Object[]{qualifiedTableName});
      }
   }

   public static String generatePartitionPath(LinkedHashMap partitions) {
      StringBuilder builder = new StringBuilder();
      Iterator var2 = partitions.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry pair = (Map.Entry)var2.next();
         builder.append(String.format("/%s=%s", pair.getKey(), pair.getValue()));
      }

      return builder.toString();
   }

   public static String serializeSchemaToHDFS(UserGroupInformation loginUGI, final FileSystem fs, String location, String schemaFolder, String databaseName, String tableName, final String schemaJson) throws StageException {
      String folderLocation;
      if (schemaFolder.startsWith("/")) {
         folderLocation = schemaFolder;
      } else {
         folderLocation = location + "/" + schemaFolder;
      }

      final Path schemasFolderPath = new Path(folderLocation);
      final String path = folderLocation + "/" + String.format("avro_schema_%s_%s_%s.avsc", databaseName, tableName, UUID.randomUUID().toString());

      try {
         loginUGI.doAs(new PrivilegedExceptionAction() {
            public Void run() throws Exception {
               if (!fs.exists(schemasFolderPath)) {
                  fs.mkdirs(schemasFolderPath);
               }

               Path schemaFilePath = new Path(path);
               if (!fs.exists(schemaFilePath)) {
                  FSDataOutputStream os = fs.create(schemaFilePath);

                  try {
                     byte[] schemaBytes = schemaJson.getBytes("UTF-8");
                     os.write(schemaBytes, 0, schemaBytes.length);
                  } catch (Throwable var6) {
                     if (os != null) {
                        try {
                           os.close();
                        } catch (Throwable var5) {
                           var6.addSuppressed(var5);
                        }
                     }

                     throw var6;
                  }

                  if (os != null) {
                     os.close();
                  }

                  return null;
               } else {
                  HiveMetastoreUtil.LOG.error(Utils.format("Already schema file {} exists in HDFS", new Object[]{path}));
                  throw new IOException("Already schema file exists");
               }
            }
         });
         return path;
      } catch (Exception var11) {
         LOG.error("Error in Writing Schema to HDFS: " + var11.toString(), var11);
         throw new StageException(Errors.HIVE_18, new Object[]{path, var11.getMessage()});
      }
   }

   public static String jdbcUrlSafeForUser(HiveConnection connection) {
      return jdbcUrlSafeForUser(connection.getHiveJDBCUrl());
   }

   public static String jdbcUrlSafeForUser(String hiveJDBCUrl) {
      return hiveJDBCUrl.split(";")[0];
   }

   public static String stripHdfsHostAndPort(String location) throws StageException {
      Utils.checkNotNull(location, "HDFS Partition location can't be null");
      Utils.checkArgument(!location.isEmpty(), "HDFS location cannot be empty");

      try {
         String path = (new URI(location)).getPath();
         return (String)Utils.checkNotNull(path, "HDFS Partition path can't be null");
      } catch (URISyntaxException var2) {
         throw new StageException(Errors.HIVE_36, new Object[]{location, var2.getMessage(), var2});
      }
   }

   public static HMSCacheSupport.HMSCacheInfo getCacheInfo(HMSCache hmsCache, HMSCacheType cacheType, String qualifiedName, HiveQueryExecutor queryExecutor) throws StageException {
      HMSCacheSupport.HMSCacheInfo cacheInfo = hmsCache.getIfPresent(cacheType, qualifiedName);
      if (cacheType != HMSCacheType.AVRO_SCHEMA_INFO && cacheInfo == null) {
         cacheInfo = hmsCache.getOrLoad(cacheType, qualifiedName, queryExecutor);
      }

      return cacheInfo;
   }

   static {
      DEFAULT_DATA_FORMAT = HMPDataFormat.AVRO.getLabel();
      JOINER = Joiner.on(".");
      datetimeFormat = ThreadLocal.withInitial(() -> {
         return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
      });
      timeFormat = ThreadLocal.withInitial(() -> {
         return new SimpleDateFormat("HH:mm:ss");
      });
      UNSUPPORTED_PARTITION_VALUE_PATTERN = Pattern.compile("(.*)[\\\\\"'/?*%?^=\\[\\]]+(.*)");
      OBJECT_NAME_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
      COMMENT_PATTERN = Pattern.compile("[^\"]*");
   }

   public static enum MetadataRecordType {
      TABLE,
      PARTITION;

      // $FF: synthetic method
      private static MetadataRecordType[] $values() {
         return new MetadataRecordType[]{TABLE, PARTITION};
      }
   }
}
