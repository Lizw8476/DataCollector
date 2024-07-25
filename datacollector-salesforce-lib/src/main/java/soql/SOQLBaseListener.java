package soql;

import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ErrorNode;
import org.antlr.v4.runtime.tree.TerminalNode;

public class SOQLBaseListener implements SOQLListener {
   public void enterKeyword(SOQLParser.KeywordContext ctx) {
   }

   public void exitKeyword(SOQLParser.KeywordContext ctx) {
   }

   public void enterId_or_keyword(SOQLParser.Id_or_keywordContext ctx) {
   }

   public void exitId_or_keyword(SOQLParser.Id_or_keywordContext ctx) {
   }

   public void enterStatement(SOQLParser.StatementContext ctx) {
   }

   public void exitStatement(SOQLParser.StatementContext ctx) {
   }

   public void enterFieldList(SOQLParser.FieldListContext ctx) {
   }

   public void exitFieldList(SOQLParser.FieldListContext ctx) {
   }

   public void enterFieldElement(SOQLParser.FieldElementContext ctx) {
   }

   public void exitFieldElement(SOQLParser.FieldElementContext ctx) {
   }

   public void enterSubquery(SOQLParser.SubqueryContext ctx) {
   }

   public void exitSubquery(SOQLParser.SubqueryContext ctx) {
   }

   public void enterFieldName(SOQLParser.FieldNameContext ctx) {
   }

   public void exitFieldName(SOQLParser.FieldNameContext ctx) {
   }

   public void enterField(SOQLParser.FieldContext ctx) {
   }

   public void exitField(SOQLParser.FieldContext ctx) {
   }

   public void enterFunctionCall(SOQLParser.FunctionCallContext ctx) {
   }

   public void exitFunctionCall(SOQLParser.FunctionCallContext ctx) {
   }

   public void enterAlias(SOQLParser.AliasContext ctx) {
   }

   public void exitAlias(SOQLParser.AliasContext ctx) {
   }

   public void enterFunctionName(SOQLParser.FunctionNameContext ctx) {
   }

   public void exitFunctionName(SOQLParser.FunctionNameContext ctx) {
   }

   public void enterFunction(SOQLParser.FunctionContext ctx) {
   }

   public void exitFunction(SOQLParser.FunctionContext ctx) {
   }

   public void enterTypeOfClause(SOQLParser.TypeOfClauseContext ctx) {
   }

   public void exitTypeOfClause(SOQLParser.TypeOfClauseContext ctx) {
   }

   public void enterTypeOfField(SOQLParser.TypeOfFieldContext ctx) {
   }

   public void exitTypeOfField(SOQLParser.TypeOfFieldContext ctx) {
   }

   public void enterWhenThenClause(SOQLParser.WhenThenClauseContext ctx) {
   }

   public void exitWhenThenClause(SOQLParser.WhenThenClauseContext ctx) {
   }

   public void enterWhenFieldList(SOQLParser.WhenFieldListContext ctx) {
   }

   public void exitWhenFieldList(SOQLParser.WhenFieldListContext ctx) {
   }

   public void enterWhenObjectType(SOQLParser.WhenObjectTypeContext ctx) {
   }

   public void exitWhenObjectType(SOQLParser.WhenObjectTypeContext ctx) {
   }

   public void enterElseClause(SOQLParser.ElseClauseContext ctx) {
   }

   public void exitElseClause(SOQLParser.ElseClauseContext ctx) {
   }

   public void enterObjectList(SOQLParser.ObjectListContext ctx) {
   }

   public void exitObjectList(SOQLParser.ObjectListContext ctx) {
   }

   public void enterObjectType(SOQLParser.ObjectTypeContext ctx) {
   }

   public void exitObjectType(SOQLParser.ObjectTypeContext ctx) {
   }

   public void enterFilterScope(SOQLParser.FilterScopeContext ctx) {
   }

   public void exitFilterScope(SOQLParser.FilterScopeContext ctx) {
   }

   public void enterConditionExpressions(SOQLParser.ConditionExpressionsContext ctx) {
   }

   public void exitConditionExpressions(SOQLParser.ConditionExpressionsContext ctx) {
   }

   public void enterConditionExpression(SOQLParser.ConditionExpressionContext ctx) {
   }

   public void exitConditionExpression(SOQLParser.ConditionExpressionContext ctx) {
   }

   public void enterFieldExpression(SOQLParser.FieldExpressionContext ctx) {
   }

   public void exitFieldExpression(SOQLParser.FieldExpressionContext ctx) {
   }

   public void enterLogicalOperator(SOQLParser.LogicalOperatorContext ctx) {
   }

   public void exitLogicalOperator(SOQLParser.LogicalOperatorContext ctx) {
   }

   public void enterComparisonOperator(SOQLParser.ComparisonOperatorContext ctx) {
   }

   public void exitComparisonOperator(SOQLParser.ComparisonOperatorContext ctx) {
   }

   public void enterValue(SOQLParser.ValueContext ctx) {
   }

   public void exitValue(SOQLParser.ValueContext ctx) {
   }

   public void enterSet(SOQLParser.SetContext ctx) {
   }

   public void exitSet(SOQLParser.SetContext ctx) {
   }

   public void enterFilteringExpression(SOQLParser.FilteringExpressionContext ctx) {
   }

   public void exitFilteringExpression(SOQLParser.FilteringExpressionContext ctx) {
   }

   public void enterDataCategorySelection(SOQLParser.DataCategorySelectionContext ctx) {
   }

   public void exitDataCategorySelection(SOQLParser.DataCategorySelectionContext ctx) {
   }

   public void enterDataCategoryGroupName(SOQLParser.DataCategoryGroupNameContext ctx) {
   }

   public void exitDataCategoryGroupName(SOQLParser.DataCategoryGroupNameContext ctx) {
   }

   public void enterFilteringSelector(SOQLParser.FilteringSelectorContext ctx) {
   }

   public void exitFilteringSelector(SOQLParser.FilteringSelectorContext ctx) {
   }

   public void enterDataCategoryName(SOQLParser.DataCategoryNameContext ctx) {
   }

   public void exitDataCategoryName(SOQLParser.DataCategoryNameContext ctx) {
   }

   public void enterDataCategoryList(SOQLParser.DataCategoryListContext ctx) {
   }

   public void exitDataCategoryList(SOQLParser.DataCategoryListContext ctx) {
   }

   public void enterFieldGroupByList(SOQLParser.FieldGroupByListContext ctx) {
   }

   public void exitFieldGroupByList(SOQLParser.FieldGroupByListContext ctx) {
   }

   public void enterFieldSubtotalGroupByList(SOQLParser.FieldSubtotalGroupByListContext ctx) {
   }

   public void exitFieldSubtotalGroupByList(SOQLParser.FieldSubtotalGroupByListContext ctx) {
   }

   public void enterHavingConditionExpression(SOQLParser.HavingConditionExpressionContext ctx) {
   }

   public void exitHavingConditionExpression(SOQLParser.HavingConditionExpressionContext ctx) {
   }

   public void enterFieldOrderByList(SOQLParser.FieldOrderByListContext ctx) {
   }

   public void exitFieldOrderByList(SOQLParser.FieldOrderByListContext ctx) {
   }

   public void enterFieldOrderByElement(SOQLParser.FieldOrderByElementContext ctx) {
   }

   public void exitFieldOrderByElement(SOQLParser.FieldOrderByElementContext ctx) {
   }

   public void enterNumberOfRowsToReturn(SOQLParser.NumberOfRowsToReturnContext ctx) {
   }

   public void exitNumberOfRowsToReturn(SOQLParser.NumberOfRowsToReturnContext ctx) {
   }

   public void enterNumberOfRowsToSkip(SOQLParser.NumberOfRowsToSkipContext ctx) {
   }

   public void exitNumberOfRowsToSkip(SOQLParser.NumberOfRowsToSkipContext ctx) {
   }

   public void enterForClause(SOQLParser.ForClauseContext ctx) {
   }

   public void exitForClause(SOQLParser.ForClauseContext ctx) {
   }

   public void enterForElement(SOQLParser.ForElementContext ctx) {
   }

   public void exitForElement(SOQLParser.ForElementContext ctx) {
   }

   public void enterUpdateClause(SOQLParser.UpdateClauseContext ctx) {
   }

   public void exitUpdateClause(SOQLParser.UpdateClauseContext ctx) {
   }

   public void enterUpdateElement(SOQLParser.UpdateElementContext ctx) {
   }

   public void exitUpdateElement(SOQLParser.UpdateElementContext ctx) {
   }

   public void enterEveryRule(ParserRuleContext ctx) {
   }

   public void exitEveryRule(ParserRuleContext ctx) {
   }

   public void visitTerminal(TerminalNode node) {
   }

   public void visitErrorNode(ErrorNode node) {
   }
}
