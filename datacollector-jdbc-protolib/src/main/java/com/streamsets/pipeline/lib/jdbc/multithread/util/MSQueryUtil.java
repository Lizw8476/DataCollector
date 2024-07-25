package com.streamsets.pipeline.lib.jdbc.multithread.util;

import com.google.common.base.Joiner;
import com.google.common.base.Strings;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.CDCTableConfigBean;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MSQueryUtil {
   private static final Logger LOG = LoggerFactory.getLogger(MSQueryUtil.class);
   static final String CT_TABLE_NAME = "CT";
   static final String TABLE_NAME = "P";
   public static final String SYS_CHANGE_VERSION = "SYS_CHANGE_VERSION";
   public static final int SYS_CHANGE_VERSION_TYPE = -5;
   public static final String CDC_START_LSN = "__$start_lsn";
   public static final String CDC_END_LSN = "__$end_lsn";
   public static final String CDC_SEQVAL = "__$seqval";
   public static final String CDC_OPERATION = "__$operation";
   public static final String CDC_UPDATE_MASK = "__$update_mask";
   public static final String CDC_COMMAND_ID = "__$command_id";
   public static final String CDC_TXN_WINDOW = "__$sdc.txn_window";
   public static final String CDC_SOURCE_SCHEMA_NAME = "schema_name";
   public static final String CDC_SOURCE_TABLE_NAME = "table_name";
   public static final String CDC_CAPTURE_INSTANCE_NAME = "capture_instance_name";
   private static final String IF_EXISTENCE_CDC_TABLE_QUERY = "IF EXISTS (SELECT OBJECT_ID FROM cdc.change_tables WHERE capture_instance='%s')";
   private static final String BEGIN_QUERY = "BEGIN";
   private static final String END_QUERY = "END";
   private static final String CHANGE_TRACKING_TABLE_QUERY = "SELECT min_valid_version \nFROM sys.change_tracking_tables t\nWHERE t.object_id = OBJECT_ID('%s.%s')";
   private static final String CHANGE_TRACKING_CURRENT_VERSION_QUERY = "SELECT CHANGE_TRACKING_CURRENT_VERSION()";
   private static final String INIT_CHANGE_TRACKING_QUERY = "DECLARE @synchronization_version BIGINT = %1$s;\n\nSELECT * \nFROM %2$s AS P\nRIGHT OUTER JOIN CHANGETABLE(CHANGES %2$s, @synchronization_version) AS CT\n%3$s\n%4$s";
   private static final String CHANGE_TRACKING_QUERY = "SELECT * \nFROM %1$s AS P\nRIGHT OUTER JOIN CHANGETABLE(CHANGES %1$s, %2$s) AS CT\n%3$s\n%4$s\n%5$s\n";
   public static final String SOURCE_SCHEMA_NAME = "source_schema_name";
   public static final String SOURCE_NAME = "source_name";
   public static final String CREATE_DATE = "create_date";
   public static final String CAPTURE_INSTANCE_NAME = "capture_instance";
   private static final String CHANGE_TABLES_QUERY = "SELECT capture_instance, object_schema_name(source_object_id) AS source_schema_name, object_name(source_object_id) AS source_name, create_date FROM cdc.change_tables %s";
   private static final String SELECT_CT_CLAUSE = "SELECT * FROM CHANGETABLE(CHANGES %s, %s) AS CT %s %s";
   private static final String SELECT_ALL_ROWS_CLAUSE = "SELECT * ";
   private static final String FROM_CLAUSE = "FROM cdc.[fn_cdc_get_all_changes_%s] (@start_lsn, @to_lsn, N'all update old') ";
   private static final String FROM_TABLE_CLAUSE = "FROM cdc.[%s_CT] ";
   private static final Joiner COMMA_SPACE_JOINER = Joiner.on(", ");
   private static final Joiner AND_JOINER = Joiner.on(" AND ");
   private static final String COLUMN_GREATER_THAN_VALUE = "%s > '%s' ";
   private static final String BINARY_COLUMN_GREATER_THAN_CLAUSE = "%s > CAST(0x%s AS BINARY(10)) ";
   private static final String COLUMN_EQUALS_VALUE = "%s = %s ";
   private static final String BINARY_COLUMN_EQUALS_CLAUSE = "%s = CAST(0x%s AS BINARY(10)) ";
   private static final String ON_CLAUSE = " ON %s";
   private static final String WHERE_CLAUSE = "WHERE %s ";
   private static final String ORDER_BY_CLAUSE = " ORDER BY %s ";
   private static final String OR_CLAUSE = "(%s) OR (%s) ";
   private static final String AND_CLAUSE = "(%s) AND (%s) ";
   private static final String AND_CLAUSE2 = "(%s) AND (%s) AND (%s)";

   private MSQueryUtil() {
   }

   public static String getCurrentVersion() {
      return "SELECT CHANGE_TRACKING_CURRENT_VERSION()";
   }

   public static String getMinVersion(String schema, String table) {
      return String.format("SELECT min_valid_version \nFROM sys.change_tracking_tables t\nWHERE t.object_id = OBJECT_ID('%s.%s')", schema, table);
   }

   public static String buildQuery(Map offsetMap, int fetchSize, String tableName, Collection offsetColumns, boolean includeJoin, long offset) {
      boolean isInitial = true;
      List greaterCondition = new ArrayList();
      List equalCondition = new ArrayList();
      List orderCondition = new ArrayList();
      orderCondition.add("SYS_CHANGE_VERSION");
      Iterator var11 = offsetColumns.iterator();

      String greater;
      while(var11.hasNext()) {
         greater = (String)var11.next();
         if (!greater.equals("SYS_CHANGE_VERSION")) {
            equalCondition.add(String.format("%s = %s ", "CT.[" + greater + "]", "P.[" + greater + "]"));
            orderCondition.add("CT.[" + greater + "]");
            if (!Strings.isNullOrEmpty((String)offsetMap.get(greater))) {
               greaterCondition.add(String.format("%s > '%s' ", "CT.[" + greater + "]", offsetMap.get(greater)));
               isInitial = false;
            }
         }
      }

      String equal = String.format(" ON %s", AND_JOINER.join(equalCondition));
      greater = "";
      String orderby = "";
      if (!isInitial) {
         greaterCondition.add(String.format("%s = %s ", "CT.SYS_CHANGE_VERSION", offsetMap.get("SYS_CHANGE_VERSION")));
         String condition1 = AND_JOINER.join(greaterCondition);
         String condition2 = String.format("%s > '%s' ", "CT.SYS_CHANGE_VERSION", offsetMap.get("SYS_CHANGE_VERSION"));
         greater = String.format("WHERE %s ", condition2);
         if (fetchSize != 0) {
            orderby = String.format(" ORDER BY %s ", COMMA_SPACE_JOINER.join(orderCondition));
            greater = String.format("WHERE %s ", String.format("(%s) OR (%s) ", condition1, condition2));
         }

         String offsetMapSysChangeVersionValue = (String)offsetMap.get("SYS_CHANGE_VERSION");
         if (!offsetMapSysChangeVersionValue.equals("0")) {
            offset = Long.parseLong(offsetMapSysChangeVersionValue);
         }

         if (includeJoin) {
            return String.format("SELECT * \nFROM %1$s AS P\nRIGHT OUTER JOIN CHANGETABLE(CHANGES %1$s, %2$s) AS CT\n%3$s\n%4$s\n%5$s\n", tableName, offset, equal.trim(), greater.trim(), orderby.trim()).trim();
         } else {
            return String.format("SELECT * FROM CHANGETABLE(CHANGES %s, %s) AS CT %s %s", tableName, offset, greater.trim(), orderby.trim()).trim();
         }
      } else if (includeJoin) {
         return String.format("DECLARE @synchronization_version BIGINT = %1$s;\n\nSELECT * \nFROM %2$s AS P\nRIGHT OUTER JOIN CHANGETABLE(CHANGES %2$s, @synchronization_version) AS CT\n%3$s\n%4$s", offset, tableName, equal.trim(), orderby.trim()).trim();
      } else {
         return String.format("SELECT * FROM CHANGETABLE(CHANGES %s, %s) AS CT %s %s", tableName, offset, greater.trim(), orderby.trim()).trim();
      }
   }

   public static String buildCDCSourceTableQuery(List cdcTableConfigBeanList) {
      List captureInstanceLike = new ArrayList();
      Iterator var2 = cdcTableConfigBeanList.iterator();

      while(var2.hasNext()) {
         CDCTableConfigBean cdcTableConfigBean = (CDCTableConfigBean)var2.next();
         captureInstanceLike.add(String.format("capture_instance like '%s'", cdcTableConfigBean.capture_instance));
      }

      String whereClause = String.format("WHERE %s ", String.join(" OR ", captureInstanceLike));
      return String.format("SELECT capture_instance, object_schema_name(source_object_id) AS source_schema_name, object_name(source_object_id) AS source_name, create_date FROM cdc.change_tables %s", whereClause);
   }

   public static String buildCDCQuery(Map offsetMap, String tableName, Map startOffset, boolean allowLateTable, boolean enableSchemaChanges, int fetchSize, boolean useTable, int txnWindow) {
      String captureInstanceName = tableName.substring("cdc.".length(), tableName.length() - "_CT".length());
      StringBuilder query = new StringBuilder();
      String declare_to_lsn2 = "";
      if (allowLateTable) {
         query.append(String.format("IF EXISTS (SELECT OBJECT_ID FROM cdc.change_tables WHERE capture_instance='%s')", captureInstanceName));
         query.append("\n");
         query.append("BEGIN");
         query.append("\n");
      }

      String declare_from_lsn;
      String where_clause;
      String condition;
      if (offsetMap.get("__$start_lsn") == null) {
         condition = "";
         if (startOffset.get("__$start_lsn") != null && !((String)startOffset.get("__$start_lsn")).equals("0")) {
            if (((String)startOffset.get("__$start_lsn")).equals("-1")) {
               declare_from_lsn = String.format("DECLARE @start_lsn binary(10) = sys.fn_cdc_get_max_lsn(); ");
               condition = "__$start_lsn >= @start_lsn and __$start_lsn <= @to_lsn";
            } else {
               declare_from_lsn = String.format("DECLARE @start_lsn binary(10) = 0x%s; ", startOffset.get("__$start_lsn"));
               condition = "__$start_lsn >= @start_lsn and __$start_lsn <= @to_lsn";
            }
         } else {
            declare_from_lsn = String.format("DECLARE @start_lsn binary(10) = sys.fn_cdc_get_min_lsn (N'%s')", captureInstanceName);
            condition = "__$start_lsn > @start_lsn and __$start_lsn <= @to_lsn";
         }

         where_clause = String.format("WHERE %s ", condition);
      } else if (((String)offsetMap.get("__$start_lsn")).equals("0")) {
         declare_from_lsn = String.format("DECLARE @start_lsn binary(10) = sys.fn_cdc_get_min_lsn (N'%s')", captureInstanceName);
         condition = "__$start_lsn > @start_lsn and __$start_lsn <= @to_lsn";
         where_clause = String.format("WHERE %s ", condition);
      } else {
         declare_from_lsn = String.format("DECLARE @start_lsn binary(10) = 0x%s; ", offsetMap.get("__$start_lsn"));
         condition = Strings.isNullOrEmpty((String)offsetMap.get("__$operation")) ? "2" : (String)offsetMap.get("__$operation");
         String condition1 = String.format("(%s) AND (%s) AND (%s)", String.format("%s = %s ", "__$start_lsn", "@start_lsn"), String.format("%s = CAST(0x%s AS BINARY(10)) ", "__$seqval", offsetMap.get("__$seqval")), String.format("%s > '%s' ", "__$operation", condition));
         condition1 = String.format("(%s) OR (%s) ", condition1, String.format("(%s) AND (%s) ", String.format("%s = %s ", "__$start_lsn", "@start_lsn"), String.format("%s > CAST(0x%s AS BINARY(10)) ", "__$seqval", offsetMap.get("__$seqval"))));
         String condition2 = "__$start_lsn > @start_lsn and __$start_lsn <= @to_lsn";
         where_clause = String.format("WHERE %s ", String.format("(%s) OR (%s) ", condition1, condition2));
      }

      String declare_to_lsn;
      if (txnWindow > 0) {
         declare_to_lsn = String.format("DECLARE @to_lsn binary(10) = sys.fn_cdc_map_time_to_lsn('largest less than or equal', DATEADD(second, %s, sys.fn_cdc_map_lsn_to_time(@start_lsn))); ", txnWindow);
         declare_to_lsn2 = String.format("IF @start_lsn = @to_lsn SET @to_lsn = sys.fn_cdc_get_max_lsn(); ");
      } else {
         declare_to_lsn = String.format("DECLARE @to_lsn binary(10) = sys.fn_cdc_get_max_lsn(); ");
      }

      query.append(declare_from_lsn);
      query.append(declare_to_lsn);
      query.append(declare_to_lsn2);
      query.append("SELECT * ");
      if (useTable) {
         query.append(String.format("FROM cdc.[%s_CT] ", captureInstanceName));
      } else {
         query.append(String.format("FROM cdc.[fn_cdc_get_all_changes_%s] (@start_lsn, @to_lsn, N'all update old') ", captureInstanceName));
      }

      query.append(where_clause);
      query.append(String.format(" ORDER BY %s ", COMMA_SPACE_JOINER.join(ImmutableList.of("__$start_lsn", "__$seqval", "__$operation"))));
      if (allowLateTable) {
         query.append("END");
      }

      if (enableSchemaChanges) {
         query.append("\n");
         query.append("DECLARE @schema_name VARCHAR(MAX);");
         query.append("\n");
         query.append("DECLARE @table_name VARCHAR(MAX);");
         query.append("\n");
         query.append("DECLARE @capture_instance_name VARCHAR(MAX);");
         query.append("\n");
         query.append("SELECT @schema_name=OBJECT_SCHEMA_NAME(source_object_id), @table_name=OBJECT_NAME(source_object_id), @capture_instance_name=capture_instance");
         query.append(" FROM cdc.change_tables");
         query.append(String.format(" WHERE capture_instance = '%s';", captureInstanceName));
         query.append("\n");
         query.append("EXEC('SELECT TOP 1 *  FROM (SELECT ''' + @schema_name + ''' AS schema_name, ''' + @table_name + ''' AS table_name, ''' + @capture_instance_name + ''' AS capture_instance_name) TMP LEFT OUTER JOIN ' + @schema_name + '.' + @table_name + ' ON TMP.schema_name<> NULL');");
      }

      return query.toString();
   }
}
