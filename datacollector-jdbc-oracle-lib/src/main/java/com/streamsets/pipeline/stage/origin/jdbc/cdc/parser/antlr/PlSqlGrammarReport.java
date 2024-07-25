package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryActionType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;

public class PlSqlGrammarReport {
   public OracleDictionaryOperationType tableOperation;
   public OracleDictionaryActionType tableAction;
   public TableObject sourceTable;
   public TableObject targetTable;
   public ColumnOperationType columnOperation;
   public boolean edited;

   public PlSqlGrammarReport() {
      this.tableAction = OracleDictionaryActionType.CHANGE;
      this.edited = false;
   }

   public static enum ColumnOperationType {
      ADD_COLUMN,
      MODIFY_COLUMN,
      RENAME_COLUMN,
      DROP_COLUMN;

      // $FF: synthetic method
      private static ColumnOperationType[] $values() {
         return new ColumnOperationType[]{ADD_COLUMN, MODIFY_COLUMN, RENAME_COLUMN, DROP_COLUMN};
      }
   }
}
