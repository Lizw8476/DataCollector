package com.streamsets.pipeline.lib.jdbc.schemawriter;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcType;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Map;

public class PostgresSchemaWriter extends JdbcAbstractSchemaWriter {
   public static final Map jdbcTypeToName;
   private static final int MAX_PRECISION = 16383;
   private static final int MAX_SCALE = 131072;
   private static final String DEFAULT_SCHEMA = "public";

   public PostgresSchemaWriter(HikariDataSource dataSource) {
      super(dataSource);
   }

   protected int getMaxScale() {
      return 131072;
   }

   protected int getMaxPrecision() {
      return 16383;
   }

   public String getColumnTypeName(JdbcType jdbcType) {
      return (String)jdbcTypeToName.get(jdbcType);
   }

   public static String getConnectionPrefix() {
      return "jdbc:postgresql:";
   }

   public String getDefaultSchema() {
      return "public";
   }

   static {
      jdbcTypeToName = ImmutableMap.builder().put(JdbcType.BIGINT, "bigint").put(JdbcType.FLOAT, "real").put(JdbcType.DOUBLE, "double precision").put(JdbcType.DECIMAL, "numeric").put(JdbcType.SHORT, "smallint").put(JdbcType.INTEGER, "integer").put(JdbcType.CHAR, "character").put(JdbcType.VARCHAR, "character varying").put(JdbcType.DATE, "date").put(JdbcType.TIME, "time").put(JdbcType.TIMESTAMP, "timestamp").put(JdbcType.TIMESTAMP_WITH_TIME_ZONE, "timestamp with time zone").put(JdbcType.BINARY, "bytea").put(JdbcType.BOOLEAN, "boolean").build();
   }
}
