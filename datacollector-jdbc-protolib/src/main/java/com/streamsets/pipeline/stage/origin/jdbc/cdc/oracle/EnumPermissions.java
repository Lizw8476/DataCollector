package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.lib.jdbc.JdbcErrors;

public enum EnumPermissions {
   REQ_000("ALTER SESSION", JdbcErrors.JDBC_619, JdbcErrors.JDBC_614, 0, Integer.MAX_VALUE, false),
   REQ_001("SELECT ANY TRANSACTION", JdbcErrors.JDBC_623, JdbcErrors.JDBC_614, 0, 11, false),
   REQ_002("SELECT ANY TABLE", JdbcErrors.JDBC_624, JdbcErrors.JDBC_614, 0, 11, false),
   REQ_003("LOGMINING", JdbcErrors.JDBC_621, JdbcErrors.JDBC_614, 12, Integer.MAX_VALUE, false),
   REQ_004("SET CONTAINER", JdbcErrors.JDBC_622, JdbcErrors.JDBC_614, 12, Integer.MAX_VALUE, true);

   private final String permission;
   private final JdbcErrors errorNoResult;
   private final JdbcErrors errorExceptSQL;
   private final Integer minVersion;
   private final Integer maxVersion;
   private boolean onlyMultitenant;

   private EnumPermissions(String permission, JdbcErrors errorNoResult, JdbcErrors errorExceptSQL, Integer minVersion, Integer maxVersion, boolean onlyMultitenant) {
      this.permission = permission;
      this.errorNoResult = errorNoResult;
      this.errorExceptSQL = errorExceptSQL;
      this.minVersion = minVersion;
      this.maxVersion = maxVersion;
      this.onlyMultitenant = onlyMultitenant;
   }

   public String getCode() {
      return this.name();
   }

   public String getPermission() {
      return this.permission;
   }

   public JdbcErrors getErrorNoResult() {
      return this.errorNoResult;
   }

   public JdbcErrors getErrorExceptSQL() {
      return this.errorExceptSQL;
   }

   public Integer getMinVersion() {
      return this.minVersion;
   }

   public Integer getMaxVersion() {
      return this.maxVersion;
   }

   public boolean getOnlyMultitenant() {
      return this.onlyMultitenant;
   }

   // $FF: synthetic method
   private static EnumPermissions[] $values() {
      return new EnumPermissions[]{REQ_000, REQ_001, REQ_002, REQ_003, REQ_004};
   }
}
