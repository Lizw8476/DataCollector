package com.streamsets.pipeline.stage.lib.hive;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.Maps;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.lib.hive.cache.PartitionInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveType;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveTypeInfo;
import com.streamsets.pipeline.stage.processor.hive.HMPDataFormat;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HiveQueryExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(HiveQueryExecutor.class);
   private static final String ALTER_TABLE = "ALTER TABLE %s";
   private static final String CREATE_TABLE = "CREATE %s TABLE %s";
   private static final String DESC = "DESC %s";
   private static final String DESC_FORMATTED = "DESC formatted %s ";
   private static final String DESC_FORMATTED_PARTITION = "DESC formatted %s partition";
   private static final String DESCRIBE_DATABASE = "DESCRIBE DATABASE `%s`";
   private static final String SHOW_TABLES = "SHOW TABLES in %s like '%s'";
   private static final String PARTITIONED_BY = "PARTITIONED BY";
   private static final String ADD_COLUMNS = "ADD COLUMNS";
   private static final String ADD_PARTITION = "ADD PARTITION";
   private static final String SHOW_PARTITIONS = "SHOW PARTITIONS %s";
   private static final String SHOW_TBLPROPERTIES = "SHOW TBLPROPERTIES %s";
   private static final String PARTITION_FIELD_EQUALS_NON_QUOTES_VAL = "`%s`=%s";
   private static final String PARTITION_FIELD_EQUALS_QUOTES_VAL = "`%s`='%s'";
   private static final String TBL_PROPERTIES = "TBLPROPERTIES";
   private static final String AVRO_SCHEMA_URL = "avro.schema.url";
   private static final String STORED_AS_AVRO = "STORED AS AVRO";
   private static final String STORED_AS_PARQUET = "STORED AS PARQUET";
   private static final String OLD_WAY_AVRO_ROW_STORAGE_INPUT_OUPTUT_FORMAT = " ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.avro.AvroSerDe' STORED AS INPUTFORMAT 'org.apache.hadoop.hive.ql.io.avro.AvroContainerInputFormat' OUTPUTFORMAT 'org.apache.hadoop.hive.ql.io.avro.AvroContainerOutputFormat'";
   private static final String LOCATION = "LOCATION";
   private static final String SET = "SET";
   private static final String EXTERNAL = "EXTERNAL";
   private static final String RESULT_SET_COL_NAME = "col_name";
   private static final String RESULT_SET_DATA_TYPE = "data_type";
   private static final String RESULT_SET_PROP_NAME = "prpt_name";
   private static final String RESULT_SET_PROP_VALUE = "prpt_value";
   private static final String RESULT_SET_LOCATION = "location";
   private static final String LOCATION_INFORMATION_IN_RESULT_SET = "Location:";
   private static final String DETAILED_PARTITION_INFORMATION = "# Detailed Partition Information";
   private static final String SERDE_LIBRARY_IN_RESULT_SET = "SerDe Library:";
   private static final String STORAGE_INFORMATION = "# Storage Information";
   private final HiveConfigBean hiveConfigBean;
   private final Meter selectMeter;
   private final Timer selectTimer;
   private final Meter updateMeter;
   private final Timer updateTimer;

   public HiveQueryExecutor(HiveConfigBean hiveConfigBean, Stage.Context context) {
      this.hiveConfigBean = hiveConfigBean;
      this.selectMeter = context.createMeter("Select Queries");
      this.selectTimer = context.createTimer("Select Queries");
      this.updateMeter = context.createMeter("Update Queries");
      this.updateTimer = context.createTimer("Update Queries");
   }

   private static void buildNameTypeFormatWithElements(StringBuilder sb, LinkedHashMap linkedHashMap) {
      boolean needComma = false;

      for(Iterator var3 = linkedHashMap.entrySet().iterator(); var3.hasNext(); needComma = true) {
         Map.Entry keyVal = (Map.Entry)var3.next();
         if (needComma) {
            sb.append(",");
         }

         String columnName = (String)keyVal.getKey();
         HiveTypeInfo hiveTypeInfo = (HiveTypeInfo)keyVal.getValue();
         sb.append(hiveTypeInfo.getHiveType().getSupport().generateColumnTypeDefinition(hiveTypeInfo, columnName));
      }

   }

   private static void buildPartitionNameValuePair(StringBuilder sb, LinkedHashMap partitionValueMap, Map partitionTypeMap) {
      boolean needComma = false;

      for(Iterator var4 = partitionValueMap.entrySet().iterator(); var4.hasNext(); needComma = true) {
         Map.Entry partitionValEntry = (Map.Entry)var4.next();
         if (needComma) {
            sb.append(",");
         }

         HiveType partitionType = partitionTypeMap.containsKey(partitionValEntry.getKey()) ? ((HiveTypeInfo)partitionTypeMap.get(partitionValEntry.getKey())).getHiveType() : HiveType.STRING;
         String format = partitionType == HiveType.STRING ? "`%s`='%s'" : "`%s`=%s";
         sb.append(String.format(format, partitionValEntry.getKey(), partitionValEntry.getValue()));
      }

   }

   private static String buildAvroSchemaTableProperty(String schemaPath) {
      StringBuilder sb = new StringBuilder();
      sb.append("'");
      sb.append("avro.schema.url");
      sb.append("'");
      sb.append("=");
      sb.append("'");
      sb.append(schemaPath);
      sb.append("'");
      return sb.toString();
   }

   private static void buildCreateTableQuery(StringBuilder sb, String qualifiedTableName, LinkedHashMap columnTypeMap, LinkedHashMap partitionTypeMap, boolean isInternal) {
      sb.append(String.format("CREATE %s TABLE %s", isInternal ? "" : "EXTERNAL", qualifiedTableName));
      sb.append(" ");
      sb.append("(");
      buildNameTypeFormatWithElements(sb, columnTypeMap);
      sb.append(")");
      sb.append(" ");
      if (!partitionTypeMap.isEmpty()) {
         sb.append("PARTITIONED BY");
         sb.append("(");
         buildNameTypeFormatWithElements(sb, partitionTypeMap);
         sb.append(")");
      }

   }

   private static String buildCreateTableQueryNew(String qualifiedTableName, String location, LinkedHashMap columnTypeMap, LinkedHashMap partitionTypeMap, boolean isInternal, HMPDataFormat dataFormat) {
      StringBuilder sb = new StringBuilder();
      buildCreateTableQuery(sb, qualifiedTableName, columnTypeMap, partitionTypeMap, isInternal);
      sb.append(" ");
      if (dataFormat == HMPDataFormat.PARQUET) {
         sb.append("STORED AS PARQUET");
      } else if (dataFormat == HMPDataFormat.AVRO) {
         sb.append("STORED AS AVRO");
      }

      sb.append(" ");
      sb.append("LOCATION");
      sb.append(" ");
      sb.append("'");
      sb.append(location);
      sb.append("'");
      return sb.toString();
   }

   private static String buildCreateTableQueryOld(String qualifiedTableName, String location, LinkedHashMap columnTypeMap, LinkedHashMap partitionTypeMap, String schemaPath, boolean isInternal) {
      StringBuilder sb = new StringBuilder();
      buildCreateTableQuery(sb, qualifiedTableName, columnTypeMap, partitionTypeMap, isInternal);
      sb.append(" ");
      sb.append(" ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.avro.AvroSerDe' STORED AS INPUTFORMAT 'org.apache.hadoop.hive.ql.io.avro.AvroContainerInputFormat' OUTPUTFORMAT 'org.apache.hadoop.hive.ql.io.avro.AvroContainerOutputFormat'");
      sb.append(" ");
      sb.append("LOCATION");
      sb.append(" ");
      sb.append("'");
      sb.append(location);
      sb.append("'");
      sb.append("TBLPROPERTIES");
      sb.append("(");
      sb.append(buildAvroSchemaTableProperty(schemaPath));
      sb.append(")");
      return sb.toString();
   }

   private static String buildAddColumnsQuery(String qualifiedTableName, LinkedHashMap columnTypeMap) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("ALTER TABLE %s", qualifiedTableName));
      sb.append(" ");
      sb.append("ADD COLUMNS");
      sb.append(" ");
      sb.append("(");
      buildNameTypeFormatWithElements(sb, columnTypeMap);
      sb.append(")");
      return sb.toString();
   }

   private static String buildPartitionAdditionQuery(String qualifiedTableName, LinkedHashMap partitionColumnValMap, Map partitionTypeMap, String partitionPath) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("ALTER TABLE %s", qualifiedTableName));
      sb.append(" ");
      sb.append("ADD PARTITION");
      sb.append(" ");
      sb.append("(");
      buildPartitionNameValuePair(sb, partitionColumnValMap, partitionTypeMap);
      sb.append(")");
      sb.append(" ");
      if (partitionPath != null) {
         sb.append("LOCATION");
         sb.append(" ");
         sb.append("'");
         sb.append(partitionPath);
         sb.append("'");
      }

      return sb.toString();
   }

   private static String buildDescExtendedPartitionQuery(String qualifiedTableName, LinkedHashMap partitionValues) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("DESC formatted %s partition", qualifiedTableName));
      sb.append(" ");
      sb.append("(");
      buildPartitionNameValuePair(sb, partitionValues, new LinkedHashMap());
      sb.append(")");
      return sb.toString();
   }

   private static String buildSetTablePropertiesQuery(String qualifiedTableName, String schemaPath) {
      StringBuilder sb = new StringBuilder();
      sb.append(String.format("ALTER TABLE %s", qualifiedTableName));
      sb.append(" ");
      sb.append("SET");
      sb.append(" ");
      sb.append("TBLPROPERTIES");
      sb.append(" ");
      sb.append("(");
      sb.append(buildAvroSchemaTableProperty(schemaPath));
      sb.append(")");
      return sb.toString();
   }

   private static String buildShowPartitionsQuery(String qualifiedTableName) {
      return String.format("SHOW PARTITIONS %s", qualifiedTableName);
   }

   private static String buildDescTableQuery(String qualifiedTableName) {
      return String.format("DESC %s", qualifiedTableName);
   }

   private static String buildDescribeDatabase(String dbName) {
      return String.format("DESCRIBE DATABASE `%s`", dbName);
   }

   @VisibleForTesting
   public static String buildShowTableQuery(String qualifiedTableName) {
      String[] dbTable = qualifiedTableName.split("\\.");
      String db = dbTable[0];
      String table = dbTable[1].replace("`", "");
      return String.format("SHOW TABLES in %s like '%s'", db, table);
   }

   public boolean executeShowTableQuery(String qualifiedTableName) throws StageException {
      String sql = buildShowTableQuery(qualifiedTableName);
      return (Boolean)this.executeQuery(sql, new WithResultSet() {
         public Boolean run(ResultSet rs) throws SQLException, StageException {
            return rs.next();
         }
      });
   }

   public void executeCreateTableQuery(String qualifiedTableName, String tableLocation, LinkedHashMap columnTypeMap, LinkedHashMap partitionTypeMap, boolean useAsAvro, String schemaLocation, boolean isInternal, HMPDataFormat dataFormat) throws StageException {
      String sql = null;
      if (dataFormat == HMPDataFormat.PARQUET) {
         sql = buildCreateTableQueryNew(qualifiedTableName, tableLocation, columnTypeMap, partitionTypeMap, isInternal, dataFormat);
      } else {
         Utils.checkArgument(useAsAvro || schemaLocation != null, "Invalid configuration for table creation in use As Avro");
         sql = useAsAvro ? buildCreateTableQueryNew(qualifiedTableName, tableLocation, columnTypeMap, partitionTypeMap, isInternal, dataFormat) : buildCreateTableQueryOld(qualifiedTableName, tableLocation, columnTypeMap, partitionTypeMap, schemaLocation, isInternal);
      }

      this.execute(sql);
   }

   public void executeAlterTableAddColumnsQuery(String qualifiedTableName, LinkedHashMap columnTypeMap) throws StageException {
      String sql = buildAddColumnsQuery(qualifiedTableName, columnTypeMap);
      this.execute(sql);
   }

   public void executeAlterTableAddPartitionQuery(String qualifiedTableName, LinkedHashMap partitionNameValueMap, Map partitionTypeMap, String partitionPath) throws StageException {
      String sql = buildPartitionAdditionQuery(qualifiedTableName, partitionNameValueMap, partitionTypeMap, partitionPath);
      this.execute(sql);
   }

   public void executeAlterTableSetTblPropertiesQuery(String qualifiedTableName, String partitionPath) throws StageException {
      String sql = buildSetTablePropertiesQuery(qualifiedTableName, partitionPath);
      this.execute(sql);
   }

   public Set executeShowPartitionsQuery(String qualifiedTableName) throws StageException {
      String sql = buildShowPartitionsQuery(qualifiedTableName);
      return (Set)this.executeQuery(sql, new WithResultSet() {
         public Set run(ResultSet rs) throws SQLException, StageException {
            Set partitionValuesSet = new HashSet();

            while(rs.next()) {
               String partitionInfoString = rs.getString(1);
               String[] partitionInfoSplit = partitionInfoString.split("/");
               LinkedHashMap vals = new LinkedHashMap();
               String[] var6 = partitionInfoSplit;
               int var7 = partitionInfoSplit.length;

               for(int var8 = 0; var8 < var7; ++var8) {
                  String partitionValInfo = var6[var8];
                  String[] partitionNameVal = partitionValInfo.split("=");
                  vals.put(partitionNameVal[0], partitionNameVal[1]);
               }

               partitionValuesSet.add(new PartitionInfoCacheSupport.PartitionValues(vals));
            }

            return partitionValuesSet;
         }
      });
   }

   @VisibleForTesting
   protected Pair extractTypeInfo(ResultSet rs) throws StageException {
      LinkedHashMap columnTypeInfo = new LinkedHashMap();
      Map temporaryMap = new LinkedHashMap();
      boolean processedColumnInfo = false;

      try {
         while(rs.next()) {
            String columnName = rs.getString("col_name");
            if (columnName == null) {
               break;
            }

            if (!columnName.startsWith("#") && !columnName.isEmpty()) {
               String columnTypeString = rs.getString("data_type");
               HiveTypeInfo hiveTypeInfo = HiveType.prefixMatch(columnTypeString).getSupport().generateHiveTypeInfoFromResultSet(columnTypeString);
               temporaryMap.put(columnName, hiveTypeInfo);
            } else if (!processedColumnInfo && !temporaryMap.isEmpty()) {
               processedColumnInfo = true;
               columnTypeInfo.putAll(temporaryMap);
               temporaryMap = new LinkedHashMap();
            }
         }
      } catch (SQLException var8) {
         LOG.error("SQL Exception: " + var8.getMessage() + " {}", var8);
         throw new HiveStageCheckedException(Errors.HIVE_20, new Object[]{"", var8.getMessage()});
      }

      LinkedHashMap partitionTypeInfo;
      if (columnTypeInfo.isEmpty()) {
         columnTypeInfo.putAll(temporaryMap);
         partitionTypeInfo = new LinkedHashMap();
      } else {
         partitionTypeInfo = new LinkedHashMap(temporaryMap);
      }

      Map strictlyColumnInfo = Maps.difference(columnTypeInfo, partitionTypeInfo).entriesOnlyOnLeft();
      return Pair.of(new LinkedHashMap(strictlyColumnInfo), partitionTypeInfo);
   }

   public Pair executeDescTableQuery(String qualifiedTableName) throws StageException {
      String sql = buildDescTableQuery(qualifiedTableName);
      return (Pair)this.executeQuery(sql, this::extractTypeInfo);
   }

   public String executeDescribeDatabase(String dbName) throws StageException {
      String sql = buildDescribeDatabase(dbName);
      return (String)this.executeQuery(sql, (rs) -> {
         if (!rs.next()) {
            throw new HiveStageCheckedException(Errors.HIVE_35, new Object[]{"Database doesn't exists."});
         } else {
            return HiveMetastoreUtil.stripHdfsHostAndPort(rs.getString("location"));
         }
      });
   }

   public String executeDescFormattedExtractSerdeLibrary(final String qualifiedTableName) throws StageException {
      final String sql = String.format("DESC formatted %s ", qualifiedTableName);
      return (String)this.executeQuery(sql, new WithResultSet() {
         public String run(ResultSet rs) throws SQLException, StageException {
            String serdeLibrary = null;
            boolean isStorageInfoSeen = false;

            while(rs.next()) {
               String col_name = rs.getString("col_name").trim();
               if (col_name.equals("# Storage Information")) {
                  isStorageInfoSeen = true;
               }

               if (isStorageInfoSeen && col_name.startsWith("SerDe Library:")) {
                  serdeLibrary = rs.getString("data_type");
                  break;
               }
            }

            if (serdeLibrary == null) {
               throw new HiveStageCheckedException(Errors.HIVE_20, new Object[]{sql, Utils.format("Serde Library not found for table {}", new Object[]{qualifiedTableName})});
            } else {
               return serdeLibrary;
            }
         }
      });
   }

   public String executeDescFormattedPartitionAndGetLocation(final String qualifiedTableName, LinkedHashMap partitionValues) throws StageException {
      final String sql = buildDescExtendedPartitionQuery(qualifiedTableName, partitionValues);
      return (String)this.executeQuery(sql, new WithResultSet() {
         public String run(ResultSet rs) throws SQLException, StageException {
            String location = null;
            boolean isDetailedPartitionInformationRowSeen = false;

            while(rs.next()) {
               String col_name = rs.getString("col_name").trim();
               if (col_name.equals("# Detailed Partition Information")) {
                  isDetailedPartitionInformationRowSeen = true;
               }

               if (isDetailedPartitionInformationRowSeen && col_name != null && col_name.startsWith("Location:")) {
                  location = HiveMetastoreUtil.stripHdfsHostAndPort(rs.getString("data_type"));
                  break;
               }
            }

            if (location == null) {
               throw new HiveStageCheckedException(Errors.HIVE_20, new Object[]{sql, Utils.format("Location information not found for partitions in table {}", new Object[]{qualifiedTableName})});
            } else {
               return location;
            }
         }
      });
   }

   public Pair executeShowTBLPropertiesQuery(String qualifiedTableName) throws StageException {
      String sql = String.format("SHOW TBLPROPERTIES %s", qualifiedTableName);
      return (Pair)this.executeQuery(sql, new WithResultSet() {
         public Pair run(ResultSet rs) throws SQLException {
            boolean isExternal = false;
            boolean useAsAvro = true;

            while(rs.next()) {
               String propName = rs.getString("prpt_name");
               String propValue = rs.getString("prpt_value");
               if (propName.toUpperCase().equals("EXTERNAL")) {
                  isExternal = Boolean.valueOf(propValue);
               } else if (propName.equals("avro.schema.url")) {
                  useAsAvro = false;
               }
            }

            return Pair.of(isExternal, useAsAvro);
         }
      });
   }

   private void execute(String query) throws StageException {
      LOG.debug("Executing SQL: {}", query);
      Timer.Context t = this.updateTimer.time();
      boolean var13 = false;

      try {
         var13 = true;
         Statement statement = this.hiveConfigBean.getHiveConnection().createStatement();

         try {
            statement.execute(query);
         } catch (Throwable var15) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var14) {
                  var15.addSuppressed(var14);
               }
            }

            throw var15;
         }

         if (statement != null) {
            statement.close();
            var13 = false;
         } else {
            var13 = false;
         }
      } catch (Exception var16) {
         LOG.error("Exception while processing query: {}", query, var16);
         throw new HiveStageCheckedException(Errors.HIVE_20, new Object[]{query, var16.getMessage()});
      } finally {
         if (var13) {
            long time = t.stop();
            LOG.debug("Query '{}' took {} nanoseconds", query, time);
            this.updateMeter.mark();
         }
      }

      long time = t.stop();
      LOG.debug("Query '{}' took {} nanoseconds", query, time);
      this.updateMeter.mark();
   }

   private Object executeQuery(String query, WithResultSet execution) throws StageException {
      LOG.debug("Executing SQL:  {}", query);
      Timer.Context t = this.selectTimer.time();
      boolean var20 = false;

      Object var8;
      try {
         var20 = true;
         Statement statement = this.hiveConfigBean.getHiveConnection().createStatement();

         try {
            ResultSet rs = statement.executeQuery(query);

            try {
               long time = t.stop();
               LOG.debug("Query '{}' took {} nanoseconds", query, time);
               t = null;
               var8 = execution.run(rs);
            } catch (Throwable var23) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var22) {
                     var23.addSuppressed(var22);
                  }
               }

               throw var23;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var24) {
            if (statement != null) {
               try {
                  statement.close();
               } catch (Throwable var21) {
                  var24.addSuppressed(var21);
               }
            }

            throw var24;
         }

         if (statement != null) {
            statement.close();
            var20 = false;
         } else {
            var20 = false;
         }
      } catch (Exception var25) {
         LOG.error("Exception while processing query: {}", query, var25);
         throw new HiveStageCheckedException(Errors.HIVE_20, new Object[]{query, var25.getMessage()});
      } finally {
         if (var20) {
            if (t != null) {
               long time = t.stop();
               LOG.debug("Query '{}' took {} nanoseconds", query, time);
            }

            this.selectMeter.mark();
         }
      }

      if (t != null) {
         long time = t.stop();
         LOG.debug("Query '{}' took {} nanoseconds", query, time);
      }

      this.selectMeter.mark();
      return var8;
   }

   private interface WithResultSet {
      Object run(ResultSet var1) throws SQLException, StageException;
   }
}
