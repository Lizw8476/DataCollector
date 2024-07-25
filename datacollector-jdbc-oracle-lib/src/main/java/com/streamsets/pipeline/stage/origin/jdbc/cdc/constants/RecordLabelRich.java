package com.streamsets.pipeline.stage.origin.jdbc.cdc.constants;

public abstract class RecordLabelRich {
   public static enum Body {
      TABLE_SPECIFICATION("/metadataValues/tableSpecification"),
      PRIMARY_KEY_SPECIFICATION("/metadataValues/primaryKeySpecification"),
      DIGITS_STRUCTURE("/metadataValues/digitsStructure"),
      PRECISION("precision"),
      SCALE("scale"),
      USER("/logValues/user"),
      TRANSACTION("/logValues/transaction"),
      SCHEMA("/logValues/schema"),
      TABLE("/logValues/table"),
      OPERATION_NAME("/logValues/operationName"),
      OPERATION_CODE("/logValues/operationCode"),
      ROW("/logValues/row"),
      INSTANT("/logValues/instant"),
      CHANGE("/logValues/oracle/change"),
      RECORD_SET_ID("/logValues/oracle/recordSetId"),
      SQL_SEQUENCE_NUMBER("/logValues/oracle/sqlSequenceNumber"),
      SEQUENCE("/logValues/oracle/sequence"),
      ORDINAL_ORACLE("/logValues/oracle/ordinalOracle"),
      ORDINAL_COLLECTOR("/logValues/oracle/ordinalCollector"),
      REDO_VALUE("/logValues/oracle/redoValue"),
      UNDO_VALUE("/logValues/oracle/undoValue"),
      REDO_STATEMENT("/logValues/oracle/redoStatement"),
      UNDO_STATEMENT("/logValues/oracle/undoStatement"),
      OLD_VALUES("/oldValues"),
      NEW_VALUES("/newValues"),
      OLD_HEX_VALUES("/oldHexadecimalValues"),
      NEW_HEX_VALUES("/newHexadecimalValues"),
      OLD_RAW_VALUES("/oldRawValues"),
      NEW_RAW_VALUES("/newRawValues"),
      OLD_PSEUDO_COLUMN_VALUES("/oldPseudoColumnValues"),
      NEW_PSEUDO_COLUMN_VALUES("/newPseudoColumnValues"),
      PRIMARY_KEY_OLD_VALUES("/primaryKeyOldValues"),
      PRIMARY_KEY_NEW_VALUES("/primaryKeyNewValues"),
      LOB_LENGTH("/logValues/oracle/lobLength"),
      LOB_OFFSET("/logValues/oracle/lobOffset"),
      LOB_OPERATION("/logValues/oracle/lobOperation");

      public final String path;

      private Body(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Body[] $values() {
         return new Body[]{TABLE_SPECIFICATION, PRIMARY_KEY_SPECIFICATION, DIGITS_STRUCTURE, PRECISION, SCALE, USER, TRANSACTION, SCHEMA, TABLE, OPERATION_NAME, OPERATION_CODE, ROW, INSTANT, CHANGE, RECORD_SET_ID, SQL_SEQUENCE_NUMBER, SEQUENCE, ORDINAL_ORACLE, ORDINAL_COLLECTOR, REDO_VALUE, UNDO_VALUE, REDO_STATEMENT, UNDO_STATEMENT, OLD_VALUES, NEW_VALUES, OLD_HEX_VALUES, NEW_HEX_VALUES, OLD_RAW_VALUES, NEW_RAW_VALUES, OLD_PSEUDO_COLUMN_VALUES, NEW_PSEUDO_COLUMN_VALUES, PRIMARY_KEY_OLD_VALUES, PRIMARY_KEY_NEW_VALUES, LOB_LENGTH, LOB_OFFSET, LOB_OPERATION};
      }

      public static enum Attribute {
         SUPPORT("support"),
         PRESENCE("presence"),
         PRECISION("precision"),
         SCALE("scale");

         public final String attribute;

         private Attribute(String attribute) {
            this.attribute = attribute;
         }

         // $FF: synthetic method
         private static Attribute[] $values() {
            return new Attribute[]{SUPPORT, PRESENCE, PRECISION, SCALE};
         }
      }
   }

   private abstract static class BodyPrefix {
      private static final String METADATA_PREFIX = "/metadataValues/";
      private static final String CDC_PREFIX = "/logValues/";
      private static final String CDC_ORACLE_PREFIX = "/logValues/oracle/";
   }

   public static enum Header {
      TABLE_SPECIFICATION("jdbc.tableSpecification"),
      PRIMARY_KEY_SPECIFICATION("jdbc.primaryKeySpecification"),
      PRIMARY_KEY_COLUMN_OLD_VALUE("jdbc.primaryKey.before.%s"),
      PRIMARY_KEY_COLUMN_NEW_VALUE("jdbc.primaryKey.after.%s"),
      NUMERIC_PRECISION("jdbc.%s.precision"),
      NUMERIC_SCALE("jdbc.%s.scale"),
      JDBC_VENDOR("jdbc.vendor"),
      USER("jdbc.cdc.user"),
      TRANSACTION("jdbc.cdc.transaction"),
      SCHEMA("jdbc.cdc.schema"),
      TABLE("jdbc.cdc.table"),
      OPERATION_NAME("jdbc.cdc.operationName"),
      OPERATION_CODE("jdbc.cdc.operationCode"),
      INSTANT("jdbc.cdc.instant"),
      ROW("jdbc.cdc.oracle.row"),
      PSEUDO_COLUMN_OLD_VALUE("jdbc.cdc.oracle.pseudocolumn.new.%s"),
      PSEUDO_COLUMN_NEW_VALUE("jdbc.cdc.oracle.pseudocolumn.old.%s"),
      CHANGE("jdbc.cdc.oracle.change"),
      RECORD_SET_ID("jdbc.cdc.oracle.recordSetId"),
      SQL_SEQUENCE_NUMBER("jdbc.cdc.oracle.sqlSequenceNumber"),
      SEQUENCE("jdbc.cdc.oracle.sequence"),
      ORDINAL_ORACLE("jdbc.cdc.oracle.ordinalOracle"),
      ORDINAL_COLLECTOR("jdbc.cdc.oracle.ordinalCollector"),
      REDO_VALUE("jdbc.cdc.oracle.redoValue"),
      UNDO_VALUE("jdbc.cdc.oracle.undoValue"),
      REDO_STATEMENT("jdbc.cdc.oracle.redoStatement"),
      UNDO_STATEMENT("jdbc.cdc.oracle.undoStatement"),
      LOB_COLUMN("jdbc.cdc.oracle.lobColumn"),
      LOB_LENGTH("jdbc.cdc.oracle.lobLength"),
      LOB_OFFSET("jdbc.cdc.oracle.lobOffset"),
      LOB_OPERATION("jdbc.cdc.oracle.lobOperation");

      public final String path;

      private Header(String path) {
         this.path = path;
      }

      // $FF: synthetic method
      private static Header[] $values() {
         return new Header[]{TABLE_SPECIFICATION, PRIMARY_KEY_SPECIFICATION, PRIMARY_KEY_COLUMN_OLD_VALUE, PRIMARY_KEY_COLUMN_NEW_VALUE, NUMERIC_PRECISION, NUMERIC_SCALE, JDBC_VENDOR, USER, TRANSACTION, SCHEMA, TABLE, OPERATION_NAME, OPERATION_CODE, INSTANT, ROW, PSEUDO_COLUMN_OLD_VALUE, PSEUDO_COLUMN_NEW_VALUE, CHANGE, RECORD_SET_ID, SQL_SEQUENCE_NUMBER, SEQUENCE, ORDINAL_ORACLE, ORDINAL_COLLECTOR, REDO_VALUE, UNDO_VALUE, REDO_STATEMENT, UNDO_STATEMENT, LOB_COLUMN, LOB_LENGTH, LOB_OFFSET, LOB_OPERATION};
      }
   }

   private abstract static class HeaderPrefix {
      private static final String JDBC_PREFIX = "jdbc.";
      private static final String CDC_PREFIX = "jdbc.cdc.";
      private static final String CDC_ORACLE_PREFIX = "jdbc.cdc.oracle.";
   }
}
