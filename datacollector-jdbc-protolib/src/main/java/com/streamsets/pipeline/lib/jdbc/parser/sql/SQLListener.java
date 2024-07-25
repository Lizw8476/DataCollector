package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import plsql.plsqlBaseListener;
import plsql.plsqlParser;

public class SQLListener extends plsqlBaseListener {
   private final HashMap columns = new HashMap();
   private final Map whereValues = new HashMap();
   private static final String NULL_STRING = "NULL";
   private boolean insideStatement = false;
   private boolean caseSensitive = false;
   private boolean allowNulls = false;
   private boolean lobsEnabled = false;
   private Set columnsExpected;
   private String table;
   private String schema;
   private final Pattern tableSchemaPattern = Pattern.compile("\"(.*)\"\\.\"(.*)\"");
   private List columnNames;
   private static final Logger LOG = LoggerFactory.getLogger(SQLListener.class);

   public void enterUpdate_set_clause(plsqlParser.Update_set_clauseContext ctx) {
      plsqlParser.Column_based_update_set_clauseContext x;
      String key;
      for(Iterator var2 = ctx.column_based_update_set_clause().iterator(); var2.hasNext(); this.columns.put(key, this.formatValue(x.expression().getText().trim()))) {
         x = (plsqlParser.Column_based_update_set_clauseContext)var2.next();
         String identifier = x.column_name(0).getText().trim();

         try {
            key = this.formatName(identifier);
         } catch (UnparseableSQLException var7) {
            throw new StageException(JdbcErrors.JDBC_93, new Object[]{"UPDATE SET CLAUSE", identifier});
         }
      }

   }

   private void extractTableAndSchema(String tableSchema) throws UnparseableSQLException {
      Matcher m = this.tableSchemaPattern.matcher(tableSchema);
      if (m.matches()) {
         this.schema = m.group(1);
         this.table = m.group(2);
      } else {
         this.table = this.format(this.table);
      }

   }

   public void enterUpdate_statement(plsqlParser.Update_statementContext ctx) {
      if (this.table == null) {
         String tableSchema = ctx.general_table_ref().getText();

         try {
            this.extractTableAndSchema(tableSchema);
         } catch (UnparseableSQLException var4) {
            throw new StageException(JdbcErrors.JDBC_93, new Object[]{"UPDATE", tableSchema});
         }
      }

   }

   public void enterDelete_statement(plsqlParser.Delete_statementContext ctx) {
      if (this.table == null) {
         String tableSchema = ctx.general_table_ref().getText();

         try {
            this.extractTableAndSchema(tableSchema);
         } catch (UnparseableSQLException var4) {
            throw new StageException(JdbcErrors.JDBC_93, new Object[]{"DELETE", tableSchema});
         }
      }

   }

   public void enterInsert_into_clause(plsqlParser.Insert_into_clauseContext ctx) {
      if (this.table == null) {
         String tableSchema = ctx.general_table_ref().getText();

         try {
            this.extractTableAndSchema(tableSchema);
         } catch (UnparseableSQLException var4) {
            throw new StageException(JdbcErrors.JDBC_93, new Object[]{"INSERT", tableSchema});
         }
      }

      this.columnNames = ctx.column_name();
   }

   public void enterValues_clause(plsqlParser.Values_clauseContext ctx) {
      List expressions = ctx.expression_list().expression();

      for(int i = 0; i < expressions.size(); ++i) {
         String identifier = ((plsqlParser.Column_nameContext)this.columnNames.get(i)).getText().trim();

         String key;
         try {
            key = this.formatName(identifier);
         } catch (UnparseableSQLException var7) {
            throw new StageException(JdbcErrors.JDBC_93, new Object[]{"VALUES CLAUSE", identifier});
         }

         this.columns.put(key, this.formatValue(((plsqlParser.ExpressionContext)expressions.get(i)).getText().trim()));
      }

   }

   public void enterWhere_clause(plsqlParser.Where_clauseContext ctx) {
      this.insideStatement = true;
   }

   public void exitWhere_clause(plsqlParser.Where_clauseContext ctx) {
      this.insideStatement = false;
   }

   public void enterEquality_expression(plsqlParser.Equality_expressionContext ctx) {
      if (this.insideStatement) {
         String key = null;
         String val = null;
         ParseTree level0 = ctx.getChild(0);
         if (level0 != null) {
            ParseTree level1 = level0.getChild(0);
            if (level1 != null) {
               ParseTree keyNode = level1.getChild(0);
               if (keyNode != null) {
                  try {
                     key = this.formatName(keyNode.getText());
                  } catch (UnparseableSQLException var8) {
                     key = null;
                  }
               }

               ParseTree valNode = level1.getChild(2);
               if (valNode != null) {
                  val = valNode.getText();
               }
            }
         }

         if (key != null && (val != null || this.allowNulls && this.columnsExpected != null && this.columnsExpected.contains(key)) && !this.columns.containsKey(key)) {
            this.columns.put(key, this.formatValue(val));
         }

         if (key != null && !this.whereValues.containsKey(key)) {
            this.whereValues.put(key, this.formatValue(val));
         }
      }

   }

   public void enterBlock(plsqlParser.BlockContext ctx) {
      LobOperationHandler lobEraseOperation;
      switch (BlockType.getType(ctx)) {
         case LOB_WRITE_BLOCK:
            if (this.lobsEnabled) {
               try {
                  lobEraseOperation = new LobOperationHandler(ctx);
                  lobEraseOperation.parse();
                  this.columns.put(lobEraseOperation.getColumnName(), lobEraseOperation.getColumnValueAsString());
                  lobEraseOperation.addMetaColumns(this.columns);
                  break;
               } catch (UnparseableSQLException | NullPointerException var5) {
                  LOG.error(var5.getMessage());
                  LOG.info("Delegate block parsing to parent class.");
               }
            }
         case LOB_TRIM_BLOCK:
            if (this.lobsEnabled) {
               try {
                  lobEraseOperation = new LobOperationHandler(ctx);
                  lobEraseOperation.parse();
                  lobEraseOperation.addMetaColumns(this.columns);
                  break;
               } catch (UnparseableSQLException var4) {
               }
            }
         case LOB_ERASE_BLOCK:
            if (this.lobsEnabled) {
               try {
                  lobEraseOperation = new LobOperationHandler(ctx);
                  lobEraseOperation.parse();
                  lobEraseOperation.addMetaColumns(this.columns);
                  break;
               } catch (UnparseableSQLException var3) {
               }
            }
         case GENERIC_BLOCK:
         default:
            super.enterBlock(ctx);
      }

   }

   private String formatName(String columnName) throws UnparseableSQLException {
      String returnValue = this.format(columnName);
      return this.caseSensitive ? returnValue : returnValue.toUpperCase();
   }

   private String formatValue(String value) {
      if (value != null && !"NULL".equalsIgnoreCase(value)) {
         String returnValue;
         try {
            returnValue = this.format(value);
         } catch (UnparseableSQLException var4) {
            returnValue = null;
         }

         return returnValue.replaceAll("''", "'");
      } else {
         return null;
      }
   }

   @VisibleForTesting
   public String format(String columnName) throws UnparseableSQLException {
      if (columnName == null) {
         throw new UnparseableSQLException(JdbcErrors.JDBC_92.getMessage());
      } else {
         byte stripCount;
         if (columnName.startsWith("\"'")) {
            stripCount = 2;
         } else {
            if (!columnName.startsWith("\"") && !columnName.startsWith("'")) {
               return columnName;
            }

            stripCount = 1;
         }

         return columnName.substring(stripCount, columnName.length() - stripCount);
      }
   }

   public void reset() {
      this.columns.clear();
      this.whereValues.clear();
      this.columnsExpected = null;
      this.columnNames = null;
      this.table = null;
      this.schema = null;
      this.insideStatement = false;
   }

   public Map getColumns() {
      return this.columns;
   }

   public Map getWhereValues() {
      return this.whereValues;
   }

   public String getTable() {
      return this.table;
   }

   public String getSchema() {
      return this.schema;
   }

   public void setCaseSensitive() {
      this.caseSensitive = true;
   }

   public void allowNulls() {
      this.allowNulls = true;
   }

   public void setColumns(Set columns) {
      this.columnsExpected = columns;
   }

   public void enableLobs() {
      this.lobsEnabled = true;
   }

   public void visitErrorNode(ErrorNode node) {
      throw new SQLParseException("visit error node", node.toString());
   }

   public void enterError_logging_clause(plsqlParser.Error_logging_clauseContext ctx) {
      throw new SQLParseException("enter clause", ctx.toString());
   }

   public void exitError_logging_clause(plsqlParser.Error_logging_clauseContext ctx) {
      throw new SQLParseException("exit clause", ctx.toString());
   }

   public void enterError_logging_into_part(plsqlParser.Error_logging_into_partContext ctx) {
      throw new SQLParseException("enter part", ctx.toString());
   }

   public void exitError_logging_into_part(plsqlParser.Error_logging_into_partContext ctx) {
      throw new SQLParseException("exit part", ctx.toString());
   }

   public void enterError_logging_reject_part(plsqlParser.Error_logging_reject_partContext ctx) {
      throw new SQLParseException("enter reject part", ctx.toString());
   }

   public void exitError_logging_reject_part(plsqlParser.Error_logging_reject_partContext ctx) {
      throw new SQLParseException("exit reject part", ctx.toString());
   }
}
