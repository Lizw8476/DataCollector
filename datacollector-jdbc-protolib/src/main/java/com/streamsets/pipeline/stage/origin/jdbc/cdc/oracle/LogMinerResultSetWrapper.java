package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain.OracleCDCSourceMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.Container;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogMinerResultSetWrapper {
   private static final Logger LOG = LoggerFactory.getLogger(LogMinerResultSetWrapper.class);
   private static final String SCN_COLUMN = "SCN";
   private static final String USERNAME_COLUMN = "USERNAME";
   private static final String OPERATION_CODE_COLUMN = "OPERATION_CODE";
   private static final String TIMESTAMP_COLUMN = "TIMESTAMP";
   private static final String SQL_REDO_COLUMN = "SQL_REDO";
   private static final String TABLE_NAME_COLUMN = "TABLE_NAME";
   private static final String COMMIT_SCN_COLUMN = "COMMIT_SCN";
   private static final String COMMIT_SCN_COLUMN_OLD = "CSCN";
   private static final String SEQUENCE_COLUMN = "SEQUENCE#";
   private static final String CSF_COLUMN = "CSF";
   private static final String XIDUSN_COLUMN = "XIDUSN";
   private static final String XIDSLT_COLUMN = "XIDSLT";
   private static final String XIDSQN_COLUMN = "XIDSQN";
   private static final String RS_ID_COLUMN = "RS_ID";
   private static final String SSN_COLUMN = "SSN";
   private static final String SEG_OWNER_COLUMN = "SEG_OWNER";
   private static final String ROLLBACK_COLUMN = "ROLLBACK";
   private static final String ROW_ID_COLUMN = "ROW_ID";
   private static final String REDO_VALUE = "REDO_VALUE";
   private static final String UNDO_VALUE = "UNDO_VALUE";
   private static final String SRC_CON_UID = "SRC_CON_UID";
   private ResultSet resultSet;
   private int databaseVersion;
   private Container container;

   public LogMinerResultSetWrapper(ResultSet rs, int databaseVersion, Container container) {
      this.resultSet = rs;
      this.databaseVersion = databaseVersion;
      this.container = container;
   }

   public boolean next() throws SQLException {
      try {
         return this.resultSet.next();
      } catch (SQLRecoverableException var2) {
         LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage() + "LogMinerResultSetWrapper.next()");
         return false;
      }
   }

   public void close() throws SQLException {
      try {
         this.resultSet.close();
      } catch (SQLRecoverableException var2) {
         LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage() + "LogMinerResultSetWrapper.close()");
      }

   }

   public void cancel() throws SQLException {
      try {
         this.resultSet.getStatement().cancel();
      } catch (SQLRecoverableException var2) {
         LOG.warn(OracleCDCSourceMessage.SQL_RECOVERABLE_EXCEPTION_MESSAGE.getMessage() + "LogMinerResultSetWrapper.cancel()");
      }

   }

   public boolean isClosed() throws SQLException {
      return this.resultSet.isClosed();
   }

   public void setFetchSize(int rows) throws SQLException {
      this.resultSet.setFetchSize(rows);
   }

   public LogMinerRecord getRecord() throws SQLException {
      return new LogMinerRecord(this.resultSet.getBigDecimal("SCN"), this.resultSet.getString("USERNAME"), this.resultSet.getShort("OPERATION_CODE"), this.resultSet.getString("TIMESTAMP"), this.resultSet.getString("SQL_REDO"), this.resultSet.getString("TABLE_NAME"), this.resultSet.getBigDecimal(this.databaseVersion >= 11 ? "COMMIT_SCN" : "CSCN"), this.resultSet.getInt("SEQUENCE#"), this.resultSet.getLong("XIDUSN"), this.resultSet.getString("XIDSLT"), this.resultSet.getString("XIDSQN"), this.resultSet.getString("RS_ID"), this.resultSet.getObject("SSN"), this.resultSet.getString("SEG_OWNER"), this.resultSet.getInt("ROLLBACK"), this.resultSet.getString("ROW_ID"), this.resultSet.getInt("CSF") != 1, this.resultSet.getBigDecimal("REDO_VALUE"), this.resultSet.getBigDecimal("UNDO_VALUE"), this.resultSet.getTimestamp("TIMESTAMP"), this.container == null ? null : this.resultSet.getBigDecimal("SRC_CON_UID"));
   }
}
