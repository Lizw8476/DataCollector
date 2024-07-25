package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import java.sql.JDBCType;
import java.util.Optional;

public enum OracleMasterDataType {
   CHAR {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.CHAR);
      }
   },
   VARCHAR2 {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.VARCHAR);
      }
   },
   NCHAR {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.NCHAR);
      }
   },
   NVARCHAR2 {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.NVARCHAR);
      }
   },
   NUMBER {
      public void solve(TableColumn column, OracleColumnType type) {
         if (column.getPrecision() == null) {
            if (column.getScale() == null) {
               type.setJdbc(JDBCType.NUMERIC);
            } else if (column.getScale() == 0L) {
               type.setJdbc(JDBCType.BIGINT);
               type.setLarge(true);
            } else {
               type.setJdbc(JDBCType.DECIMAL);
            }
         } else if (column.getScale() == null) {
            type.setJdbc(JDBCType.DECIMAL);
         } else if (column.getScale() == 0L) {
            if (column.getPrecision() < 3L) {
               type.setJdbc(JDBCType.TINYINT);
            } else if (column.getPrecision() < 5L) {
               type.setJdbc(JDBCType.SMALLINT);
            } else if (column.getPrecision() < 10L) {
               type.setJdbc(JDBCType.INTEGER);
            } else if (column.getPrecision() < 19L) {
               type.setJdbc(JDBCType.BIGINT);
            } else {
               type.setJdbc(JDBCType.DECIMAL);
               type.setLarge(true);
            }
         } else {
            type.setJdbc(JDBCType.DECIMAL);
            type.setScale(column.getScale().intValue());
         }

      }
   },
   DECIMAL {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.DECIMAL);
      }
   },
   FLOAT {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.FLOAT);
      }
   },
   DOUBLE {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.DOUBLE);
      }
   },
   BINARY_FLOAT {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.FLOAT);
         type.setBinary(true);
      }
   },
   BINARY_DOUBLE {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.DOUBLE);
         type.setBinary(true);
      }
   },
   DATE {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.DATE);
      }
   },
   TIMESTAMP {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.TIMESTAMP);
      }
   },
   TIMESTAMP_WITH_TIME_ZONE {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.TIMESTAMP_WITH_TIMEZONE);
         type.setLocal(false);
      }
   },
   TIMESTAMP_WITH_LOCAL_TIME_ZONE {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.TIMESTAMP_WITH_TIMEZONE);
         type.setLocal(true);
      }
   },
   BLOB {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.BLOB);
         type.setLarge(true);
      }
   },
   CLOB {
      public void solve(TableColumn column, OracleColumnType type) {
         type.setJdbc(JDBCType.CLOB);
         type.setLarge(true);
      }
   };

   private OracleMasterDataType() {
   }

   public static OracleColumnType variety(TableColumn column) {
      OracleColumnType columnType = new OracleColumnType();
      Optional dataType = OracleDataType.type(column.getType());
      if (dataType.isPresent()) {
         columnType.setType((OracleDataType)dataType.get());
         if (columnType.getType().master != null) {
            columnType.getType().master.solve(column, columnType);
         }
      }

      return columnType;
   }

   public abstract void solve(TableColumn var1, OracleColumnType var2);

   // $FF: synthetic method
   private static OracleMasterDataType[] $values() {
      return new OracleMasterDataType[]{CHAR, VARCHAR2, NCHAR, NVARCHAR2, NUMBER, DECIMAL, FLOAT, DOUBLE, BINARY_FLOAT, BINARY_DOUBLE, DATE, TIMESTAMP, TIMESTAMP_WITH_TIME_ZONE, TIMESTAMP_WITH_LOCAL_TIME_ZONE, BLOB, CLOB};
   }

   // $FF: synthetic method
   OracleMasterDataType(Object x2) {
      this();
   }
}
