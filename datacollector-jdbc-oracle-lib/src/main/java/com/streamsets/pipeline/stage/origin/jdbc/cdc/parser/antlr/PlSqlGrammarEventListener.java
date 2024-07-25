package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.tree.ErrorNode;

public class PlSqlGrammarEventListener extends PlSqlParserBaseListener {
   private final PlSqlGrammarEditor editor;

   public PlSqlGrammarEventListener(PlSqlGrammarEditor editor) {
      this.editor = editor;
   }

   public void enterCreate_table(PlSqlParser.Create_tableContext context) {
      this.editor.enterCreate_table(context);
   }

   public void exitCreate_table(PlSqlParser.Create_tableContext context) {
      this.editor.exitCreate_table(context);
   }

   public void enterAlter_table(PlSqlParser.Alter_tableContext context) {
      this.editor.enterAlter_table(context);
   }

   public void exitAlter_table(PlSqlParser.Alter_tableContext context) {
      this.editor.exitAlter_table(context);
   }

   public void enterDrop_table(PlSqlParser.Drop_tableContext context) {
      this.editor.enterDrop_table(context);
   }

   public void exitDrop_table(PlSqlParser.Drop_tableContext context) {
      this.editor.exitDrop_table(context);
   }

   public void enterTruncate_table(PlSqlParser.Truncate_tableContext context) {
      this.editor.enterTruncate_table(context);
   }

   public void exitTruncate_table(PlSqlParser.Truncate_tableContext context) {
      this.editor.exitTruncate_table(context);
   }

   public void enterAlter_table_properties(PlSqlParser.Alter_table_propertiesContext context) {
      this.editor.enterAlter_table_properties(context);
   }

   public void exitAlter_table_properties(PlSqlParser.Alter_table_propertiesContext context) {
      this.editor.exitAlter_table_properties(context);
   }

   public void enterAdd_column_clause(PlSqlParser.Add_column_clauseContext context) {
      this.editor.enterAdd_column_clause(context);
   }

   public void exitAdd_column_clause(PlSqlParser.Add_column_clauseContext context) {
      this.editor.exitAdd_column_clause(context);
   }

   public void enterModify_column_clauses(PlSqlParser.Modify_column_clausesContext context) {
      this.editor.enterModify_column_clauses(context);
   }

   public void exitModify_column_clauses(PlSqlParser.Modify_column_clausesContext context) {
      this.editor.exitModify_column_clauses(context);
   }

   public void enterRename_column_clause(PlSqlParser.Rename_column_clauseContext context) {
      this.editor.enterRename_column_clause(context);
   }

   public void exitRename_column_clause(PlSqlParser.Rename_column_clauseContext context) {
      this.editor.exitRename_column_clause(context);
   }

   public void enterDrop_column_clause(PlSqlParser.Drop_column_clauseContext context) {
      this.editor.enterDrop_column_clause(context);
   }

   public void exitDrop_column_clause(PlSqlParser.Drop_column_clauseContext context) {
      this.editor.exitDrop_column_clause(context);
   }

   public void enterConstraint_clauses(PlSqlParser.Constraint_clausesContext context) {
      this.editor.enterConstraint_clauses(context);
   }

   public void exitConstraint_clauses(PlSqlParser.Constraint_clausesContext context) {
      this.editor.exitConstraint_clauses(context);
   }

   public void enterDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext context) {
      this.editor.enterDrop_primary_key_or_unique_or_generic_clause(context);
   }

   public void exitDrop_primary_key_or_unique_or_generic_clause(PlSqlParser.Drop_primary_key_or_unique_or_generic_clauseContext context) {
      this.editor.exitDrop_primary_key_or_unique_or_generic_clause(context);
   }

   public void enterColumn_definition(PlSqlParser.Column_definitionContext context) {
      this.editor.enterColumn_definition(context);
   }

   public void exitColumn_definition(PlSqlParser.Column_definitionContext context) {
      this.editor.exitColumn_definition(context);
   }

   public void enterVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext context) {
      this.editor.enterVirtual_column_definition(context);
   }

   public void exitVirtual_column_definition(PlSqlParser.Virtual_column_definitionContext context) {
      this.editor.exitVirtual_column_definition(context);
   }

   public void enterInline_constraint(PlSqlParser.Inline_constraintContext context) {
      this.editor.enterInline_constraint(context);
   }

   public void exitInline_constraint(PlSqlParser.Inline_constraintContext context) {
      this.editor.exitInline_constraint(context);
   }

   public void enterOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext context) {
      this.editor.enterOut_of_line_constraint(context);
   }

   public void exitOut_of_line_constraint(PlSqlParser.Out_of_line_constraintContext context) {
      this.editor.exitOut_of_line_constraint(context);
   }

   public void visitErrorNode(ErrorNode node) {
      this.editor.visitErrorNode(node);
   }
}
