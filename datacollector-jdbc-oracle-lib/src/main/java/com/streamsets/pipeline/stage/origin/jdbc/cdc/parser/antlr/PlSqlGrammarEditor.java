package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.description.OracleCDCOriginDatabaseFilterConfigurationBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TablePrimaryKeyColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryActionType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.apache.commons.lang3.StringUtils;

public class PlSqlGrammarEditor {
   private final OracleCDCOriginRealm realm;
   private final TableObject tableObject;
   private final LogMinerContent row;
   private final String statement;
   private final PlSqlGrammarReport report = new PlSqlGrammarReport();

   public PlSqlGrammarEditor(OracleCDCOriginRealm realm, TableObject tableObject, LogMinerContent row, String statement) {
      this.realm = realm;
      this.tableObject = tableObject;
      this.row = row;
      this.statement = statement;
   }

   public void enterCreate_table(PlSqlParser.Create_tableContext context) throws PlSqlGrammarInfo {
      if (this.report.tableOperation != null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1096, new Object[]{this.report.tableOperation.statement, this.statement});
      } else if (context.relational_table() == null) {
         throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1100, new Object[]{this.statement});
      } else {
         this.report.tableOperation = OracleDictionaryOperationType.CREATE_TABLE;
         this.report.sourceTable = this.extractTableObject(context.tableview_name());
      }
   }

   public void exitCreate_table(PlSqlParser.Create_tableContext context) {
      if (!this.checkTableObjectMatches(this.report.sourceTable)) {
         throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1116, new Object[]{this.statement});
      } else {
         this.report.edited = true;
      }
   }

   public void enterAlter_table(PlSqlParser.Alter_tableContext context) {
      if (this.report.tableOperation != null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1097, new Object[]{this.report.tableOperation.statement, this.statement});
      } else {
         this.report.tableOperation = OracleDictionaryOperationType.ALTER_TABLE;
         this.report.sourceTable = this.extractTableObject(context.tableview_name());
         this.report.targetTable = new TableObject(this.report.sourceTable);
      }
   }

   public void exitAlter_table(PlSqlParser.Alter_tableContext context) {
      if (!this.checkTableObjectMatches(this.report.sourceTable)) {
         if (!this.checkTableObjectMatches(this.report.targetTable)) {
            throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1117, new Object[]{this.statement});
         } else {
            throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1121, new Object[]{this.report.sourceTable, this.report.targetTable, this.statement});
         }
      } else if (this.tableObject == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1109, new Object[]{this.row});
      } else {
         if (!this.checkTableObjectMatches(this.report.targetTable)) {
            LogVault.warn(Utils.format(OracleCDCOriginError.ORACLE_CDC_1122.getMessage(), new Object[]{this.report.sourceTable, this.report.targetTable, this.row}));
         }

         this.report.edited = true;
      }
   }

   public void enterDrop_table(PlSqlParser.Drop_tableContext context) {
      if (this.report.tableOperation != null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1098, new Object[]{this.report.tableOperation.statement, this.statement});
      } else {
         this.report.tableOperation = OracleDictionaryOperationType.DROP_TABLE;
         this.report.sourceTable = this.extractTableObject(context.tableview_name());
      }
   }

   public void exitDrop_table(PlSqlParser.Drop_tableContext context) {
      if (!this.checkTableObjectMatches(this.report.sourceTable)) {
         throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1118, new Object[]{this.statement});
      } else {
         this.report.edited = true;
      }
   }

   public void enterTruncate_table(PlSqlParser.Truncate_tableContext context) {
      if (this.report.tableOperation != null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1099, new Object[]{this.report.tableOperation.statement, this.statement});
      } else {
         this.report.tableOperation = OracleDictionaryOperationType.TRUNCATE_TABLE;
         this.report.sourceTable = this.extractTableObject(context.tableview_name());
      }
   }

   public void exitTruncate_table(PlSqlParser.Truncate_tableContext context) {
      if (!this.checkTableObjectMatches(this.report.sourceTable)) {
         throw new PlSqlGrammarInfo(OracleCDCOriginError.ORACLE_CDC_1119, new Object[]{this.statement});
      } else {
         this.report.edited = true;
      }
   }

   public void enterAlter_table_properties(PlSqlParser.Alter_table_propertiesContext context) {
      if (context.RENAME() != null && context.TO() != null) {
         this.report.tableAction = OracleDictionaryActionType.RENAME;
         this.report.targetTable = this.extractTableObject(context.tableview_name());
      }

   }

   public void exitAlter_table_properties(PlSqlParser.Alter_table_propertiesContext context) {
   }

   public void enterAdd_column_clause(PlSqlParser.Add_column_clauseContext context) {
      this.report.columnOperation = PlSqlGrammarReport.ColumnOperationType.ADD_COLUMN;
      context.children.forEach((columnContext) -> {
         TableColumn column;
         if (columnContext instanceof PlSqlParser.Column_definitionContext) {
            column = this.extractColumnDefinition((PlSqlParser.Column_definitionContext)columnContext);
            this.report.targetTable.addColumn(column);
         } else if (columnContext instanceof PlSqlParser.Virtual_column_definitionContext) {
            column = this.extractColumnDefinition((PlSqlParser.Virtual_column_definitionContext)columnContext);
            this.report.targetTable.addColumn(column);
         }

      });
      context.column_definition().forEach((columnDefinitionContext) -> {
         TableColumn column = this.extractColumnDefinition(columnDefinitionContext);
         this.report.targetTable.addColumn(column);
      });
   }

   public void exitAdd_column_clause(PlSqlParser.Add_column_clauseContext context) {
      this.report.columnOperation = null;
   }

   public void enterModify_column_clauses(PlSqlParser.Modify_column_clausesContext context) {
      this.report.columnOperation = PlSqlGrammarReport.ColumnOperationType.MODIFY_COLUMN;
      context.modify_col_properties().forEach((modifyColPropertiesContext) -> {
         TableColumn column = this.extractColumnDefinition(modifyColPropertiesContext);
         this.report.targetTable.modifyColumn(column);
      });
   }

   public void exitModify_column_clauses(PlSqlParser.Modify_column_clausesContext context) {
      this.report.columnOperation = null;
   }

   public void enterRename_column_clause(PlSqlParser.Rename_column_clauseContext context) {
      this.report.columnOperation = PlSqlGrammarReport.ColumnOperationType.RENAME_COLUMN;
      String oldColumnName = PlSqlGrammarEditorHelper.extractName(this.realm, context.old_column_name().getText());
      String newColumnName = PlSqlGrammarEditorHelper.extractName(this.realm, context.new_column_name().getText());
      this.report.targetTable.renameColumn(oldColumnName, newColumnName);
   }

   public void exitRename_column_clause(PlSqlParser.Rename_column_clauseContext context) {
      this.report.columnOperation = null;
   }

   public void enterDrop_column_clause(PlSqlParser.Drop_column_clauseContext context) {
      this.report.columnOperation = PlSqlGrammarReport.ColumnOperationType.DROP_COLUMN;
      context.column_name().forEach((columnNameContext) -> {
         String columnName = this.extractColumnName(columnNameContext);
         this.report.targetTable.dropColumn(columnName);
      });
   }

   public void exitDrop_column_clause(PlSqlParser.Drop_column_clauseContext context) {
      this.report.columnOperation = null;
   }

   public void enterConstraint_clauses(PlSqlParser.Constraint_clausesContext context) {
      if (context.ADD() != null) {
         context.out_of_line_constraint().forEach((outOfLineConstraintContext) -> {
            if (outOfLineConstraintContext.PRIMARY() != null && outOfLineConstraintContext.KEY() != null) {
               this.report.targetTable.getPrimary().clear();
               outOfLineConstraintContext.column_name().forEach((columnNameContext) -> {
                  String primary = this.extractColumnName(columnNameContext);
                  TablePrimaryKeyColumn column = new TablePrimaryKeyColumn();
                  column.setName(primary);
                  column.setPosition((long)(this.report.targetTable.getPrimary().size() + 1));
                  this.report.targetTable.getPrimary().put(column.getPosition(), column);
               });
            }

         });
      } else if (context.MODIFY() != null && context.PRIMARY() != null && context.KEY() != null) {
         this.report.targetTable.getPrimary().clear();
         context.column_name().forEach((columnNameContext) -> {
            String primary = this.extractColumnName(columnNameContext);
            TablePrimaryKeyColumn column = new TablePrimaryKeyColumn();
            column.setName(primary);
            column.setPosition((long)(this.report.targetTable.getPrimary().size() + 1));
            this.report.targetTable.getPrimary().put(column.getPosition(), column);
         });
      }

   }

   public void exitConstraint_clauses(PlSqlParser.Constraint_clausesContext context) {
   }

   public void enterDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext context) {
      if (context.PRIMARY() != null) {
         this.report.targetTable.getPrimary().clear();
         context.column_name().forEach((columnNameContext) -> {
            this.extractColumnName(columnNameContext);
         });
      }

   }

   public void exitDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext context) {
   }

   public void enterColumn_definition(PlSqlParser.Column_definitionContext context) {
      if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE) {
         TableColumn column = this.extractColumnDefinition(context);
         column.setId((long)(this.report.sourceTable.getColumns().size() + 1));
         this.report.sourceTable.getColumns().put(column.getId(), column);
      }

   }

   public void exitColumn_definition(PlSqlParser.Column_definitionContext context) {
   }

   public void enterVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext context) {
      if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE) {
         TableColumn column = this.extractColumnDefinition(context);
         column.setId((long)(this.report.sourceTable.getColumns().size() + 1));
         this.report.sourceTable.getColumns().put(column.getId(), column);
      }

   }

   public void exitVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext context) {
   }

   public void enterInline_constraint(PlSqlParser.Inline_constraintContext context) {
   }

   public void exitInline_constraint(PlSqlParser.Inline_constraintContext context) {
      if (context.PRIMARY() != null) {
         String primary = null;
         if (context.getParent() instanceof PlSqlParser.Column_definitionContext) {
            PlSqlParser.Column_definitionContext columnDefinitionContext = (PlSqlParser.Column_definitionContext)context.getParent();
            primary = this.extractColumnName(columnDefinitionContext.column_name());
         } else if (context.getParent() instanceof PlSqlParser.Modify_col_propertiesContext) {
            PlSqlParser.Modify_col_propertiesContext modifyColPropertiesContext = (PlSqlParser.Modify_col_propertiesContext)context.getParent();
            primary = this.extractColumnName(modifyColPropertiesContext.column_name());
         }

         TablePrimaryKeyColumn column;
         if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE) {
            column = new TablePrimaryKeyColumn();
            column.setName(primary);
            column.setPosition((long)(this.report.sourceTable.getPrimary().size() + 1));
            this.report.sourceTable.getPrimary().put(column.getPosition(), column);
         } else if (this.report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE) {
            this.report.targetTable.getPrimary().clear();
            column = new TablePrimaryKeyColumn();
            column.setName(primary);
            column.setPosition((long)(this.report.targetTable.getPrimary().size() + 1));
            this.report.targetTable.getPrimary().put(column.getPosition(), column);
         }
      }

   }

   public void enterOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext context) {
   }

   public void exitOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext context) {
      if (context.PRIMARY() != null) {
         LinkedList key = (LinkedList)context.column_name().stream().map(this::extractColumnName).collect(Collectors.toCollection(LinkedList::new));
         key.forEach((primary) -> {
            if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE) {
               TablePrimaryKeyColumn column = new TablePrimaryKeyColumn();
               column.setName(primary);
               column.setPosition((long)(this.report.sourceTable.getPrimary().size() + 1));
               this.report.sourceTable.getPrimary().put(column.getPosition(), column);
            }

         });
      }

   }

   public void visitErrorNode(ErrorNode node) {
      throw new StageException(null, new Object[]{"Non parseable SQL statement", node.toString()});
   }

   public TableObject extractTableObject(PlSqlParser.Tableview_nameContext context) {
      TableObject table = new TableObject();
      this.populateTableObject(context, table);
      this.normalizeTableObject(context, table);
      this.validateTableObject(context, table);
      this.preloadTableObject(context, table);
      return table;
   }

   public void populateTableObject(PlSqlParser.Tableview_nameContext context, TableObject table) {
      if (context.id_expression() != null) {
         table.setName(context.id_expression().getText());
         table.setSchema(context.identifier().getText());
         table.setObject(this.row.getDataObject().longValue());
      } else {
         table.setName(context.identifier().id_expression().getText());
         table.setObject(this.row.getDataObject().longValue());
      }

      table.setChange(this.row.getChange().longValue());
      table.setInstant(this.row.getTimestamp());
   }

   public void normalizeTableObject(PlSqlParser.Tableview_nameContext context, TableObject table) {
      if (StringUtils.isEmpty(table.getSchema())) {
         if (StringUtils.isNotEmpty(this.row.getSegmentOwner()) && !this.row.getSegmentOwner().equals("UNKNOWN")) {
            table.setSchema(this.row.getSegmentOwner());
         } else if (StringUtils.isNotEmpty(this.row.getUserName()) && !this.row.getUserName().equals("UNKNOWN")) {
            table.setSchema(this.row.getUserName());
         }
      }

      table.setSchema(PlSqlGrammarEditorHelper.extractName(this.realm, table.getSchema()));
      table.setName(PlSqlGrammarEditorHelper.extractName(this.realm, table.getName()));
   }

   public void validateTableObject(PlSqlParser.Tableview_nameContext context, TableObject table) {
      if (table.getSchema() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1115, new Object[]{table.getSchema(), table.getName(), this.row});
      } else if (table.getName() == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1120, new Object[]{table.getSchema(), table.getName(), this.row});
      } else if (!table.getSchema().equals(this.row.getSegmentOwner()) && !this.row.getSegmentOwner().equals("UNKNOWN")) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1101, new Object[]{table.getSchema(), this.row.getSegmentOwner(), this.row});
      } else if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE && !table.getName().equals(this.row.getTableName()) && !this.row.getTableName().equals("UNKNOWN")) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1102, new Object[]{table.getName(), this.row.getTableName(), this.row});
      } else {
         if (this.report.tableOperation == OracleDictionaryOperationType.CREATE_TABLE) {
            if (this.tableObject != null) {
               LogVault.warn(Utils.format(OracleCDCOriginError.ORACLE_CDC_1113.getMessage(), new Object[]{this.row, table, this.tableObject}));
            }
         } else if (this.tableObject != null) {
            if (!table.getSchema().equals(this.tableObject.getSchema())) {
               LogVault.warn(Utils.format(OracleCDCOriginError.ORACLE_CDC_1110.getMessage(), new Object[]{this.row, table, this.tableObject}));
            }

            if (!table.getName().equals(this.tableObject.getName())) {
               LogVault.warn(Utils.format(OracleCDCOriginError.ORACLE_CDC_1111.getMessage(), new Object[]{this.row, table, this.tableObject}));
            }

            if (!table.getObject().equals(this.tableObject.getObject())) {
               LogVault.warn(Utils.format(OracleCDCOriginError.ORACLE_CDC_1112.getMessage(), new Object[]{this.row, table, this.tableObject}));
            }
         }

         if (this.tableObject != null && this.tableObject.getChange() >= this.row.getChange().longValue()) {
            LogVault.debug(OracleCDCOriginError.ORACLE_CDC_1114.getMessage(), this.row, table, this.tableObject);
         }

      }
   }

   public void preloadTableObject(PlSqlParser.Tableview_nameContext context, TableObject currentTable) {
      if (this.report.tableOperation == OracleDictionaryOperationType.ALTER_TABLE) {
         TableObject formerTable = this.realm.getDatabaseCatalog().getDictionary().retrieveClosestTable(currentTable);
         if (formerTable != null) {
            formerTable.getColumns().forEach((position, column) -> {
               LogVault.trace((String)"Preloading table column < {} > for table {}", (Object)column, (Object)formerTable);
               currentTable.getColumns().put(position, new TableColumn(column));
            });
            formerTable.getPrimary().forEach((position, primary) -> {
               currentTable.getPrimary().put(position, new TablePrimaryKeyColumn(primary));
            });
         }
      }

   }

   private boolean checkTableObjectMatches(TableObject table) {
      boolean matched = false;
      Iterator var3 = this.realm.getConfiguration().oracle.databaseFilter.iterator();

      while(var3.hasNext()) {
         OracleCDCOriginDatabaseFilterConfigurationBean filter = (OracleCDCOriginDatabaseFilterConfigurationBean)var3.next();
         if (filter.schemasInclusionPatternCompiled.matcher(table.getSchema()).matches() && !filter.schemasExclusionPatternCompiled.matcher(table.getSchema()).matches() && filter.tablesInclusionPatternCompiled.matcher(table.getName()).matches() && !filter.tablesExclusionPatternCompiled.matcher(table.getName()).matches()) {
            matched = true;
            break;
         }
      }

      return matched;
   }

   public TableColumn extractColumnDefinition(PlSqlParser.Column_definitionContext context) {
      TableColumn column = new TableColumn();
      column.setName(this.extractColumnName(context.column_name()));
      column.setType(this.extractColumnType(context).toUpperCase());
      if (context.datatype() != null) {
         this.extractColumnNumbers(context.datatype(), column);
      }

      return column;
   }

   public TableColumn extractColumnDefinition(PlSqlParser.Virtual_column_definitionContext context) {
      TableColumn column = new TableColumn();
      column.setName(this.extractColumnName(context.column_name()));
      column.setType(this.extractColumnType(context).toUpperCase());
      if (context.datatype() != null) {
         this.extractColumnNumbers(context.datatype(), column);
      }

      return column;
   }

   public TableColumn extractColumnDefinition(PlSqlParser.Modify_col_propertiesContext context) {
      TableColumn column = new TableColumn();
      column.setName(this.extractColumnName(context.column_name()));
      column.setType(this.extractColumnType(context));
      if (context.datatype() != null) {
         this.extractColumnNumbers(context.datatype(), column);
      }

      return column;
   }

   public String extractColumnName(PlSqlParser.Column_nameContext context) {
      String columnName;
      if (context.id_expression() != null && context.id_expression().size() > 0) {
         columnName = context.id_expression(context.id_expression().size() - 1).getText();
      } else {
         columnName = context.identifier().id_expression().getText();
      }

      columnName = PlSqlGrammarEditorHelper.extractName(this.realm, columnName);
      return columnName;
   }

   private String extractColumnType(PlSqlParser.Column_definitionContext context) {
      String type = null;
      ParserRuleContext columnType = null;
      if (context.datatype() == null) {
         if (context.type_name() != null) {
            columnType = context.type_name();
         }
      } else {
         columnType = context.datatype();
      }

      if (columnType != null) {
         int start = ((ParserRuleContext)columnType).start.getStartIndex();
         int stop = ((ParserRuleContext)columnType).stop.getStopIndex();
         Interval interval = new Interval(start, stop);
         type = ((ParserRuleContext)columnType).start.getInputStream().getText(interval);
      }

      return type;
   }

   private String extractColumnType(PlSqlParser.Virtual_column_definitionContext context) {
      String type = null;
      ParserRuleContext columnType = null;
      columnType = context.datatype();
      if (columnType != null) {
         int start = columnType.start.getStartIndex();
         int stop = columnType.stop.getStopIndex();
         Interval interval = new Interval(start, stop);
         type = columnType.start.getInputStream().getText(interval);
      }

      return type;
   }

   private String extractColumnType(PlSqlParser.Modify_col_propertiesContext context) {
      String type = null;
      ParserRuleContext columnType = context.datatype();
      if (columnType != null) {
         int start = columnType.start.getStartIndex();
         int stop = columnType.stop.getStopIndex();
         Interval interval = new Interval(start, stop);
         type = columnType.start.getInputStream().getText(interval);
      }

      return type;
   }

   private void extractColumnNumbers(PlSqlParser.DatatypeContext context, TableColumn column) {
      Integer length = null;
      Integer precision = null;
      Integer scale = null;
      if (context.native_datatype_element() != null) {
         PlSqlParser.Precision_partContext precisionPartContext = context.precision_part();
         if (context.native_datatype_element().BINARY_DOUBLE() == null && context.native_datatype_element().BINARY_FLOAT() == null && context.native_datatype_element().DECIMAL() == null && context.native_datatype_element().DOUBLE() == null && context.native_datatype_element().FLOAT() == null && context.native_datatype_element().INT() == null && context.native_datatype_element().INTEGER() == null && context.native_datatype_element().NUMBER() == null && context.native_datatype_element().NUMERIC() == null && context.native_datatype_element().REAL() == null && context.native_datatype_element().SMALLINT() == null) {
            if (context.native_datatype_element().CHARACTER() == null && context.native_datatype_element().CHAR() == null && context.native_datatype_element().national_character() == null && context.native_datatype_element().national_char() == null && context.native_datatype_element().NCHAR() == null && context.native_datatype_element().char_varying() == null && context.native_datatype_element().character_varying() == null && context.native_datatype_element().VARCHAR() == null && context.native_datatype_element().VARCHAR2() == null && context.native_datatype_element().national_char_varying() == null && context.native_datatype_element().national_character_varying() == null && context.native_datatype_element().nchar_varying() == null && context.native_datatype_element().NVARCHAR2() == null) {
               if (context.native_datatype_element().DATE() == null && context.native_datatype_element().TIMESTAMP() == null) {
                  length = this.extractColumnLength(precisionPartContext);
               } else {
                  scale = this.extractColumnPrecision(precisionPartContext);
               }
            } else {
               length = this.extractColumnLength(precisionPartContext);
            }
         } else {
            precision = this.extractColumnPrecision(precisionPartContext);
            scale = this.extractColumnScale(precisionPartContext);
         }
      } else if (context.INTERVAL() != null && context.DAY() != null && context.TO() != null && context.SECOND() != null) {
         Iterator var8 = context.expression().iterator();

         while(var8.hasNext()) {
            PlSqlParser.ExpressionContext expressionContext = (PlSqlParser.ExpressionContext)var8.next();
            if (expressionContext.getSourceInterval().startsAfter(context.TO().getSourceInterval())) {
               scale = Integer.valueOf(expressionContext.getText());
            } else {
               precision = Integer.valueOf(expressionContext.getText());
            }
         }
      } else if (context.INTERVAL() != null && context.YEAR() != null && context.TO() != null && context.MONTH() != null && !context.expression().isEmpty()) {
         precision = Integer.valueOf(context.expression(0).getText());
      }

      if (length != null) {
         column.setLength((long)length);
      }

      if (precision != null) {
         column.setPrecision((long)precision);
      }

      if (scale != null) {
         column.setScale((long)scale);
      }

   }

   private Integer extractColumnLength(PlSqlParser.Precision_partContext context) {
      return this.extractColumnPrecision(context);
   }

   private Integer extractColumnPrecision(PlSqlParser.Precision_partContext context) {
      return context == null ? null : (context.ASTERISK() != null ? null : Integer.valueOf(context.numeric(0).getText()));
   }

   private Integer extractColumnScale(PlSqlParser.Precision_partContext context) {
      return context == null ? null : (context.numeric().size() > 1 ? Integer.valueOf(context.numeric(1).getText()) : (context.numeric_negative() != null ? Integer.valueOf(context.numeric_negative().getText()) : null));
   }

   public PlSqlGrammarReport getReport() {
      return this.report;
   }
}
