package com.streamsets.pipeline.lib.jdbc.schemawriter;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcType;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcTypeInfo;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class H2SchemaWriter extends JdbcAbstractSchemaWriter {
   private static final Map jdbcTypeToName;
   private static final int MAX_SCALE = 1000000;
   private static final int MAX_PRECISION = 1000000;

   public H2SchemaWriter(HikariDataSource dataSource) {
      super(dataSource);
   }

   protected String makeAlterTableSqlString(String schema, String tableName, LinkedHashMap columnDiff) {
      String tableSchema = schema == null ? this.getDefaultSchema() : schema;
      StringBuilder sqlString = new StringBuilder();
      boolean first = true;

      Map.Entry entry;
      for(Iterator var7 = columnDiff.entrySet().iterator(); var7.hasNext(); sqlString.append(tableName).append(" ").append("ADD COLUMN").append(" ").append((String)entry.getKey()).append(" ").append(((JdbcTypeInfo)entry.getValue()).toString()).append(";")) {
         entry = (Map.Entry)var7.next();
         if (first) {
            first = false;
         } else {
            sqlString.append("\n");
         }

         sqlString.append("ALTER TABLE").append(" ");
         if (tableSchema != null) {
            sqlString.append(tableSchema);
            sqlString.append(".");
         }
      }

      return sqlString.toString();
   }

   protected int getMaxScale() {
      return 1000000;
   }

   protected int getMaxPrecision() {
      return 1000000;
   }

   public String getColumnTypeName(JdbcType jdbcType) {
      return (String)jdbcTypeToName.get(jdbcType);
   }

   public static String getConnectionPrefix() {
      return "jdbc:h2:";
   }

   static {
      jdbcTypeToName = ImmutableMap.builder().put(JdbcType.BIGINT, "bigint").put(JdbcType.FLOAT, "real").put(JdbcType.DOUBLE, "double precision").put(JdbcType.DECIMAL, "numeric").put(JdbcType.INTEGER, "integer").put(JdbcType.CHAR, "character").put(JdbcType.VARCHAR, "character varying").put(JdbcType.DATE, "date").put(JdbcType.TIME, "time").put(JdbcType.TIMESTAMP, "timestamp").put(JdbcType.BINARY, "bytea").put(JdbcType.BOOLEAN, "boolean").build();
   }
}
