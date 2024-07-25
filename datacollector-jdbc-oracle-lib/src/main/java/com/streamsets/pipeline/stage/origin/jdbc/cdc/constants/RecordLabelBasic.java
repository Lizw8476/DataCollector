package com.streamsets.pipeline.stage.origin.jdbc.cdc.constants;

public abstract class RecordLabelBasic {
   public static enum Body {
      REDO_STATEMENT("/sql");

      public final String path;

      private Body(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Body[] $values() {
         return new Body[]{REDO_STATEMENT};
      }

      public static enum Attribute {
         PRECISION("precision"),
         SCALE("scale");

         public final String attribute;

         private Attribute(String attribute) {
            this.attribute = attribute;
         }

         // $FF: synthetic method
         private static Attribute[] $values() {
            return new Attribute[]{PRECISION, SCALE};
         }
      }
   }

   private abstract static class BodyPrefix {
   }

   public static enum Header {
      JDBC_TABLE_SPECIFICATION("jdbc.tableSpecification"),
      JDBC_PRIMARY_KEY_SPECIFICATION("jdbc.primaryKeySpecification"),
      JDBC_PRIMARY_KEY_COLUMN_OLD_VALUE("jdbc.primaryKey.before.%s"),
      JDBC_PRIMARY_KEY_COLUMN_NEW_VALUE("jdbc.primaryKey.after.%s"),
      JDBC_NUMERIC_PRECISION("jdbc.%s.precision"),
      JDBC_NUMERIC_SCALE("jdbc.%s.scale"),
      JDBC_VENDOR("jdbc.vendor"),
      ORACLE_REDO_LOG_USER("oracle.cdc.user"),
      ORACLE_REDO_LOG_TRANSACTION("oracle.cdc.xid"),
      ORACLE_REDO_LOG_SCHEMA("schema"),
      ORACLE_REDO_LOG_TABLE("oracle.cdc.table"),
      ORACLE_REDO_LOG_OPERATION_NAME("oracle.cdc.operation"),
      ORACLE_REDO_LOG_OPERATION_CODE("sdc.operation.type"),
      ORACLE_PSEUDO_COLUMN("oracle.pseudocolumn.%s"),
      ORACLE_REDO_LOG_ROW("oracle.cdc.rowId"),
      ORACLE_REDO_LOG_PRECISION_TIMESTAMP("oracle.cdc.precisionTimestamp"),
      ORACLE_REDO_LOG_TIMESTAMP("oracle.cdc.timestamp"),
      ORACLE_REDO_LOG_CHANGE("oracle.cdc.scn"),
      ORACLE_REDO_LOG_RECORD_SET_ID("oracle.cdc.RS_ID"),
      ORACLE_REDO_LOG_SQL_SEQUENCE_NUMBER("oracle.cdc.SSN"),
      ORACLE_REDO_LOG_SEQUENCE("SEQ"),
      ORACLE_REDO_LOG_SEQUENCE_ORACLE("oracle.cdc.sequence.oracle"),
      ORACLE_REDO_LOG_SEQUENCE_COLLECTOR("oracle.cdc.sequence.internal"),
      ORACLE_REDO_LOG_ROLLBACK_FLAG("oracle.cdc.rollback"),
      ORACLE_REDO_LOG_REDO_VALUE("oracle.cdc.redoValue"),
      ORACLE_REDO_LOG_UNDO_VALUE("oracle.cdc.undoValue"),
      ORACLE_REDO_LOG_REDO_STATEMENT("oracle.cdc.query"),
      ORACLE_REDO_LOG_UNDO_STATEMENT("oracle.cdc.undoQuery"),
      ORACLE_LOB_COLUMN("oracle.cdc.lobColumn"),
      ORACLE_LOB_LENGTH("oracle.cdc.lobLength"),
      ORACLE_LOB_OFFSET("oracle.cdc.lobOffset"),
      ORACLE_LOB_OPERATION("oracle.cdc.lobOperation");

      public final String path;

      private Header(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Header[] $values() {
         return new Header[]{JDBC_TABLE_SPECIFICATION, JDBC_PRIMARY_KEY_SPECIFICATION, JDBC_PRIMARY_KEY_COLUMN_OLD_VALUE, JDBC_PRIMARY_KEY_COLUMN_NEW_VALUE, JDBC_NUMERIC_PRECISION, JDBC_NUMERIC_SCALE, JDBC_VENDOR, ORACLE_REDO_LOG_USER, ORACLE_REDO_LOG_TRANSACTION, ORACLE_REDO_LOG_SCHEMA, ORACLE_REDO_LOG_TABLE, ORACLE_REDO_LOG_OPERATION_NAME, ORACLE_REDO_LOG_OPERATION_CODE, ORACLE_PSEUDO_COLUMN, ORACLE_REDO_LOG_ROW, ORACLE_REDO_LOG_PRECISION_TIMESTAMP, ORACLE_REDO_LOG_TIMESTAMP, ORACLE_REDO_LOG_CHANGE, ORACLE_REDO_LOG_RECORD_SET_ID, ORACLE_REDO_LOG_SQL_SEQUENCE_NUMBER, ORACLE_REDO_LOG_SEQUENCE, ORACLE_REDO_LOG_SEQUENCE_ORACLE, ORACLE_REDO_LOG_SEQUENCE_COLLECTOR, ORACLE_REDO_LOG_ROLLBACK_FLAG, ORACLE_REDO_LOG_REDO_VALUE, ORACLE_REDO_LOG_UNDO_VALUE, ORACLE_REDO_LOG_REDO_STATEMENT, ORACLE_REDO_LOG_UNDO_STATEMENT, ORACLE_LOB_COLUMN, ORACLE_LOB_LENGTH, ORACLE_LOB_OFFSET, ORACLE_LOB_OPERATION};
      }
   }

   private abstract static class HeaderPrefix {
      private static final String SDC_PREFIX = "sdc.";
      private static final String JDBC_PREFIX = "jdbc.";
      private static final String ORACLE_PREFIX = "oracle.";
      private static final String ORACLE_CDC_PREFIX = "oracle.cdc.";
   }
}
