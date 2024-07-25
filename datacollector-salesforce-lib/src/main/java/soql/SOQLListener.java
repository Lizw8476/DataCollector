package soql;

import org.antlr.v4.runtime.tree.ParseTreeListener;

public interface SOQLListener extends ParseTreeListener {
   void enterKeyword(SOQLParser.KeywordContext var1);

   void exitKeyword(SOQLParser.KeywordContext var1);

   void enterId_or_keyword(SOQLParser.Id_or_keywordContext var1);

   void exitId_or_keyword(SOQLParser.Id_or_keywordContext var1);

   void enterStatement(SOQLParser.StatementContext var1);

   void exitStatement(SOQLParser.StatementContext var1);

   void enterFieldList(SOQLParser.FieldListContext var1);

   void exitFieldList(SOQLParser.FieldListContext var1);

   void enterFieldElement(SOQLParser.FieldElementContext var1);

   void exitFieldElement(SOQLParser.FieldElementContext var1);

   void enterSubquery(SOQLParser.SubqueryContext var1);

   void exitSubquery(SOQLParser.SubqueryContext var1);

   void enterFieldName(SOQLParser.FieldNameContext var1);

   void exitFieldName(SOQLParser.FieldNameContext var1);

   void enterField(SOQLParser.FieldContext var1);

   void exitField(SOQLParser.FieldContext var1);

   void enterFunctionCall(SOQLParser.FunctionCallContext var1);

   void exitFunctionCall(SOQLParser.FunctionCallContext var1);

   void enterAlias(SOQLParser.AliasContext var1);

   void exitAlias(SOQLParser.AliasContext var1);

   void enterFunctionName(SOQLParser.FunctionNameContext var1);

   void exitFunctionName(SOQLParser.FunctionNameContext var1);

   void enterFunction(SOQLParser.FunctionContext var1);

   void exitFunction(SOQLParser.FunctionContext var1);

   void enterTypeOfClause(SOQLParser.TypeOfClauseContext var1);

   void exitTypeOfClause(SOQLParser.TypeOfClauseContext var1);

   void enterTypeOfField(SOQLParser.TypeOfFieldContext var1);

   void exitTypeOfField(SOQLParser.TypeOfFieldContext var1);

   void enterWhenThenClause(SOQLParser.WhenThenClauseContext var1);

   void exitWhenThenClause(SOQLParser.WhenThenClauseContext var1);

   void enterWhenFieldList(SOQLParser.WhenFieldListContext var1);

   void exitWhenFieldList(SOQLParser.WhenFieldListContext var1);

   void enterWhenObjectType(SOQLParser.WhenObjectTypeContext var1);

   void exitWhenObjectType(SOQLParser.WhenObjectTypeContext var1);

   void enterElseClause(SOQLParser.ElseClauseContext var1);

   void exitElseClause(SOQLParser.ElseClauseContext var1);

   void enterObjectList(SOQLParser.ObjectListContext var1);

   void exitObjectList(SOQLParser.ObjectListContext var1);

   void enterObjectType(SOQLParser.ObjectTypeContext var1);

   void exitObjectType(SOQLParser.ObjectTypeContext var1);

   void enterFilterScope(SOQLParser.FilterScopeContext var1);

   void exitFilterScope(SOQLParser.FilterScopeContext var1);

   void enterConditionExpressions(SOQLParser.ConditionExpressionsContext var1);

   void exitConditionExpressions(SOQLParser.ConditionExpressionsContext var1);

   void enterConditionExpression(SOQLParser.ConditionExpressionContext var1);

   void exitConditionExpression(SOQLParser.ConditionExpressionContext var1);

   void enterFieldExpression(SOQLParser.FieldExpressionContext var1);

   void exitFieldExpression(SOQLParser.FieldExpressionContext var1);

   void enterLogicalOperator(SOQLParser.LogicalOperatorContext var1);

   void exitLogicalOperator(SOQLParser.LogicalOperatorContext var1);

   void enterComparisonOperator(SOQLParser.ComparisonOperatorContext var1);

   void exitComparisonOperator(SOQLParser.ComparisonOperatorContext var1);

   void enterValue(SOQLParser.ValueContext var1);

   void exitValue(SOQLParser.ValueContext var1);

   void enterSet(SOQLParser.SetContext var1);

   void exitSet(SOQLParser.SetContext var1);

   void enterFilteringExpression(SOQLParser.FilteringExpressionContext var1);

   void exitFilteringExpression(SOQLParser.FilteringExpressionContext var1);

   void enterDataCategorySelection(SOQLParser.DataCategorySelectionContext var1);

   void exitDataCategorySelection(SOQLParser.DataCategorySelectionContext var1);

   void enterDataCategoryGroupName(SOQLParser.DataCategoryGroupNameContext var1);

   void exitDataCategoryGroupName(SOQLParser.DataCategoryGroupNameContext var1);

   void enterFilteringSelector(SOQLParser.FilteringSelectorContext var1);

   void exitFilteringSelector(SOQLParser.FilteringSelectorContext var1);

   void enterDataCategoryName(SOQLParser.DataCategoryNameContext var1);

   void exitDataCategoryName(SOQLParser.DataCategoryNameContext var1);

   void enterDataCategoryList(SOQLParser.DataCategoryListContext var1);

   void exitDataCategoryList(SOQLParser.DataCategoryListContext var1);

   void enterFieldGroupByList(SOQLParser.FieldGroupByListContext var1);

   void exitFieldGroupByList(SOQLParser.FieldGroupByListContext var1);

   void enterFieldSubtotalGroupByList(SOQLParser.FieldSubtotalGroupByListContext var1);

   void exitFieldSubtotalGroupByList(SOQLParser.FieldSubtotalGroupByListContext var1);

   void enterHavingConditionExpression(SOQLParser.HavingConditionExpressionContext var1);

   void exitHavingConditionExpression(SOQLParser.HavingConditionExpressionContext var1);

   void enterFieldOrderByList(SOQLParser.FieldOrderByListContext var1);

   void exitFieldOrderByList(SOQLParser.FieldOrderByListContext var1);

   void enterFieldOrderByElement(SOQLParser.FieldOrderByElementContext var1);

   void exitFieldOrderByElement(SOQLParser.FieldOrderByElementContext var1);

   void enterNumberOfRowsToReturn(SOQLParser.NumberOfRowsToReturnContext var1);

   void exitNumberOfRowsToReturn(SOQLParser.NumberOfRowsToReturnContext var1);

   void enterNumberOfRowsToSkip(SOQLParser.NumberOfRowsToSkipContext var1);

   void exitNumberOfRowsToSkip(SOQLParser.NumberOfRowsToSkipContext var1);

   void enterForClause(SOQLParser.ForClauseContext var1);

   void exitForClause(SOQLParser.ForClauseContext var1);

   void enterForElement(SOQLParser.ForElementContext var1);

   void exitForElement(SOQLParser.ForElementContext var1);

   void enterUpdateClause(SOQLParser.UpdateClauseContext var1);

   void exitUpdateClause(SOQLParser.UpdateClauseContext var1);

   void enterUpdateElement(SOQLParser.UpdateElementContext var1);

   void exitUpdateElement(SOQLParser.UpdateElementContext var1);
}
