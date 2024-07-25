package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.RuleContext;
import plsql.plsqlParser;

public class LobOperationHandler {
   private String dataParameter;
   private String lengthParameter;
   private String lengthValue;
   private String lobLocation;
   private int lobLength;
   private int lobOffset;
   private static final int LOB_WRITE_PARAM_COUNT = 4;
   private static final int DATA_INDEX = 3;
   private static final int LOB_TRIM_PARAM_COUNT = 2;
   private static final int LOB_ERASE_NO_OFFSET_PARAM_COUNT = 2;
   private static final int LOB_ERASE_WITH_OFFSET_PARAM_COUNT = 3;
   private static final int LOB_ERASE_DEFAULT_OFFSET = 1;
   private static final int LOB_LOCATION_INDEX = 0;
   private static final int LOB_LENGTH_INDEX = 1;
   private static final int LOB_OFFSET_INDEX = 2;
   private String columnName;
   private String columnValueAsString;
   private BlockType blockType;
   private final ParserRuleContext context;
   private String clobVariableName;
   private String blobVariableName;
   private LobType lobType;
   private plsqlParser.Function_callContext functionCallContext;
   private plsqlParser.Assignment_statementContext assignmentStatementContext;
   private plsqlParser.Sql_statementContext sqlStatementContext;

   public LobOperationHandler(ParserRuleContext context) {
      this.blockType = BlockType.GENERIC_BLOCK;
      this.context = context;
   }

   public void parse() throws LobParsingException {
      this.extractStatements();
      this.parseFunctionCall();
      this.parseVariables();
      this.setLobType();
      switch (this.blockType) {
         case LOB_WRITE_BLOCK:
            if (this.inputIsBuffered()) {
               this.parseSelectIntoStatement();
               this.parseWriteAssignment();
            } else {
               this.columnValueAsString = this.dataParameter;
            }
            break;
         case LOB_TRIM_BLOCK:
         case LOB_ERASE_BLOCK:
            this.parseSelectIntoStatement();
            break;
         case GENERIC_BLOCK:
         default:
            throw new LobParsingException(Utils.format("Could not identify block type of block: '{}'", new Object[]{this.context.getText()}));
      }

   }

   private boolean inputIsBuffered() {
      return !ParsingConstants.HEX_TO_RAW_PATTERN.matcher(this.dataParameter).matches() && !ParsingConstants.STRING_PATTERN.matcher(this.dataParameter).matches();
   }

   public static BlockType getBlockType(plsqlParser.BlockContext ctx) throws NullPointerException, UnparseableSQLException {
      BlockType result = BlockType.GENERIC_BLOCK;
      LobOperationHandler lobOperation = new LobOperationHandler(ctx);
      lobOperation.extractStatements();
      lobOperation.parseFunctionCall();
      switch (lobOperation.blockType) {
         case LOB_WRITE_BLOCK:
            lobOperation.parseVariables();
            lobOperation.setLobType();
            if (lobOperation.inputIsBuffered()) {
               if (lobOperation.assignmentStatementContext != null && lobOperation.functionCallContext != null && lobOperation.sqlStatementContext != null && (lobOperation.isBlob() || lobOperation.isClob())) {
                  result = BlockType.LOB_WRITE_BLOCK;
               }
            } else if (lobOperation.functionCallContext != null && (lobOperation.isBlob() || lobOperation.isClob())) {
               result = BlockType.LOB_WRITE_BLOCK;
            }
            break;
         case LOB_TRIM_BLOCK:
            result = BlockType.LOB_TRIM_BLOCK;
            break;
         case LOB_ERASE_BLOCK:
            result = BlockType.LOB_ERASE_BLOCK;
         case GENERIC_BLOCK:
      }

      return result;
   }

   private void parseVariables() throws LobParsingException {
      List<ParserRuleContext> variableContexts = this.context.getRuleContexts(plsqlParser.Declare_specContext.class);
      Iterator var2 = variableContexts.iterator();

      while(var2.hasNext()) {
         plsqlParser.Declare_specContext specContext = (plsqlParser.Declare_specContext)var2.next();
         plsqlParser.Variable_declarationContext variableDeclaration = (plsqlParser.Variable_declarationContext)specContext.getRuleContext(plsqlParser.Variable_declarationContext.class, 0);
         String variableName = ((plsqlParser.Variable_nameContext)variableDeclaration.getRuleContext(plsqlParser.Variable_nameContext.class, 0)).getText();
         String variableType = ((plsqlParser.Type_specContext)variableDeclaration.getRuleContext(plsqlParser.Type_specContext.class, 0)).getText();
         if (variableType.equals(LobType.BLOB.getName())) {
            this.blobVariableName = variableName;
         } else if (variableType.equals(LobType.CLOB.getName())) {
            this.clobVariableName = variableName;
         }
      }

      if (this.blobVariableName == null && this.clobVariableName == null) {
         List declarationStrings = (List)variableContexts.stream().map(RuleContext::getText).collect(Collectors.toList());
         throw new LobParsingException(Utils.format("No BLOB or CLOB variables found while parsing declared variables: '{}'", new Object[]{String.join(";", declarationStrings)}), this.context);
      }
   }

   private void setLobType() throws LobParsingException {
      if (this.lobLocation.equals(this.blobVariableName)) {
         this.lobType = LobType.BLOB;
      } else {
         if (!this.lobLocation.equals(this.clobVariableName)) {
            throw new LobParsingException("Tried to set LOB type before parsing function parameters", this.context);
         }

         this.lobType = LobType.CLOB;
      }

   }

   private void extractStatements() throws LobParsingException {
      if (this.context == null) {
         throw new LobParsingException("Tried to extract statements from a null context", this.context);
      } else {
         List statements = ((plsqlParser.Seq_of_statementsContext)((plsqlParser.BodyContext)this.context.getRuleContext(plsqlParser.BodyContext.class, 0)).getRuleContext(plsqlParser.Seq_of_statementsContext.class, 0)).getRuleContexts(plsqlParser.StatementContext.class);
         Iterator var2 = statements.iterator();

         while(var2.hasNext()) {
            ParserRuleContext statementContext = (ParserRuleContext)var2.next();
            ParserRuleContext childContext = (ParserRuleContext)statementContext.getChild(0);
            if (childContext instanceof plsqlParser.Function_callContext) {
               if (this.functionCallContext != null) {
                  throw new LobParsingException(Utils.format("Found multiple function calls while parsing LOB operation block: '{}' and '{}'", new Object[]{this.functionCallContext.getText(), childContext.getText()}), this.context);
               }

               this.functionCallContext = (plsqlParser.Function_callContext)childContext;
            } else if (childContext instanceof plsqlParser.Assignment_statementContext) {
               if (this.assignmentStatementContext != null) {
                  throw new LobParsingException(Utils.format("Found multiple assignments while parsing LOB operation  block: '{}' and '{}'", new Object[]{this.assignmentStatementContext.getText(), childContext.getText()}), this.context);
               }

               this.assignmentStatementContext = (plsqlParser.Assignment_statementContext)childContext;
            } else {
               if (!(childContext instanceof plsqlParser.Sql_statementContext)) {
                  throw new LobParsingException(Utils.format("Unexpected context of type {} while parsing block statements {}", new Object[]{childContext.getClass().getName(), childContext.getText()}), this.context);
               }

               if (this.sqlStatementContext != null) {
                  throw new LobParsingException(Utils.format("Found multiple assignments while parsing LOB operation  block: {} and {}", new Object[]{this.sqlStatementContext.getText(), childContext.getText()}));
               }

               this.sqlStatementContext = (plsqlParser.Sql_statementContext)childContext;
            }
         }

      }
   }

   private void parseFunctionCall() throws LobParsingException {
      if (this.functionCallContext == null) {
         throw new LobParsingException("The function context cannot be parsed before extractStatements() is called");
      } else {
         plsqlParser.Routine_nameContext routineNameContext = (plsqlParser.Routine_nameContext)this.functionCallContext.getRuleContext(plsqlParser.Routine_nameContext.class, 0);
         String routineName = routineNameContext.getText();
         if (ParsingConstants.WRITE_FUNCTION_NAME_PATTERN.matcher(routineName).matches()) {
            this.blockType = BlockType.LOB_WRITE_BLOCK;
            this.parseWriteFunction();
         } else if (ParsingConstants.TRIM_FUNCTION_NAME_PATTERN.matcher(routineName).matches()) {
            this.blockType = BlockType.LOB_TRIM_BLOCK;
            this.parseTrimFunction();
         } else {
            if (!ParsingConstants.ERASE_FUNCTION_NAME_PATTERN.matcher(routineName).matches()) {
               throw new LobParsingException(Utils.format("Unexpected routine invocation '{}' while parsing LOB block: '{}'", new Object[]{routineName, this.functionCallContext.getText()}), this.context);
            }

            this.blockType = BlockType.LOB_ERASE_BLOCK;
            this.parseEraseFunction();
         }

      }
   }

   private void parseWriteFunction() throws LobParsingException {
      if (this.functionCallContext == null) {
         throw new LobParsingException("The write function cannot be parsed before extractStatements() is called", this.context);
      } else {
         List argumentContexts = ((plsqlParser.Function_argumentContext)this.functionCallContext.getRuleContext(plsqlParser.Function_argumentContext.class, 0)).getRuleContexts(plsqlParser.ArgumentContext.class);
         if (argumentContexts.size() != 4) {
            throw new LobParsingException(Utils.format("Expected {} arguments while parsing write call but got {}", new Object[]{4, argumentContexts.size()}), this.context);
         } else {
            this.lobLocation = ((plsqlParser.ArgumentContext)argumentContexts.get(0)).getText();
            this.lobLength = Integer.parseInt(((plsqlParser.ArgumentContext)argumentContexts.get(1)).getText());
            this.lobOffset = Integer.parseInt(((plsqlParser.ArgumentContext)argumentContexts.get(2)).getText());
            this.dataParameter = ((plsqlParser.ArgumentContext)argumentContexts.get(3)).getText();
         }
      }
   }

   private void parseTrimFunction() throws LobParsingException {
      if (this.functionCallContext == null) {
         throw new LobParsingException("The trim function cannot be parsed before extractStatements() is called", this.context);
      } else {
         List argumentContexts = ((plsqlParser.Function_argumentContext)this.functionCallContext.getRuleContext(plsqlParser.Function_argumentContext.class, 0)).getRuleContexts(plsqlParser.ArgumentContext.class);
         if (argumentContexts.size() != 2) {
            throw new LobParsingException(Utils.format("Expected {} arguments while parsing trim call but got {}", new Object[]{2, argumentContexts.size()}), this.context);
         } else {
            this.lobLocation = ((plsqlParser.ArgumentContext)argumentContexts.get(0)).getText();
            this.lobLength = Integer.parseInt(((plsqlParser.ArgumentContext)argumentContexts.get(1)).getText());
         }
      }
   }

   private void parseEraseFunction() throws LobParsingException {
      if (this.functionCallContext == null) {
         throw new LobParsingException("The erase function cannot be parsed before extractStatements() is called", this.context);
      } else {
         List argumentContexts = ((plsqlParser.Function_argumentContext)this.functionCallContext.getRuleContext(plsqlParser.Function_argumentContext.class, 0)).getRuleContexts(plsqlParser.ArgumentContext.class);
         if (argumentContexts.size() >= 2 && argumentContexts.size() <= 3) {
            this.lobLocation = ((plsqlParser.ArgumentContext)argumentContexts.get(0)).getText();
            this.lobOffset = argumentContexts.size() == 3 ? Integer.parseInt(((plsqlParser.ArgumentContext)argumentContexts.get(2)).getText()) : 1;
            String lobLengthVariable = ((plsqlParser.ArgumentContext)argumentContexts.get(1)).getText();
            if (ParsingConstants.INTEGER_PATTERN.matcher(lobLengthVariable).matches()) {
               this.lobLength = Integer.parseInt(lobLengthVariable);
            } else {
               this.lengthParameter = lobLengthVariable;
               this.parseEraseAssignment();
               this.lobLength = Integer.parseInt(this.lengthValue);
            }

         } else {
            throw new LobParsingException(Utils.format("Expected {} or {} arguments while parsing write call but got {}", new Object[]{2, 3, argumentContexts.size()}), this.context);
         }
      }
   }

   private void parseSelectIntoStatement() throws LobParsingException {
      plsqlParser.Query_blockContext queryBlockContext = (plsqlParser.Query_blockContext)((plsqlParser.Subquery_basic_elementsContext)((plsqlParser.SubqueryContext)((plsqlParser.Select_statementContext)((plsqlParser.Data_manipulation_language_statementsContext)this.sqlStatementContext.getRuleContext(plsqlParser.Data_manipulation_language_statementsContext.class, 0)).getRuleContext(plsqlParser.Select_statementContext.class, 0)).getRuleContext(plsqlParser.SubqueryContext.class, 0)).getRuleContext(plsqlParser.Subquery_basic_elementsContext.class, 0)).getRuleContext(plsqlParser.Query_blockContext.class, 0);
      this.columnName = ((plsqlParser.Selected_elementContext)queryBlockContext.getRuleContext(plsqlParser.Selected_elementContext.class, 0)).getText();
      this.columnName = ParseUtil.removeQuotesFromColumnName(this.columnName);
      String columnTargetVariable = ((plsqlParser.Variable_nameContext)((plsqlParser.Into_clauseContext)queryBlockContext.getRuleContext(plsqlParser.Into_clauseContext.class, 0)).getRuleContext(plsqlParser.Variable_nameContext.class, 0)).getText();
      if (!columnTargetVariable.equals(this.lobLocation)) {
         throw new LobParsingException(Utils.format("The LOB destination ({}) does not match the LOB column name ({})", new Object[]{columnTargetVariable, this.lobLocation}), this.context);
      }
   }

   private void parseWriteAssignment() throws LobParsingException {
      String bufferVariable = ((plsqlParser.General_elementContext)this.assignmentStatementContext.getRuleContext(plsqlParser.General_elementContext.class, 0)).getText();
      if (!bufferVariable.equals(this.dataParameter)) {
         throw new LobParsingException(Utils.format("The LOB buffer variable ({}) and the buffer passed onto the WRITE call ({}) to not match", new Object[]{bufferVariable, this.dataParameter}), this.context);
      } else {
         this.columnValueAsString = ((plsqlParser.ExpressionContext)this.assignmentStatementContext.getRuleContext(plsqlParser.ExpressionContext.class, 0)).getText();
      }
   }

   private void parseEraseAssignment() throws LobParsingException {
      String bufferVariable = ((plsqlParser.General_elementContext)this.assignmentStatementContext.getRuleContext(plsqlParser.General_elementContext.class, 0)).getText();
      if (!bufferVariable.equals(this.lengthParameter)) {
         throw new LobParsingException(Utils.format("The LOB erase variable ({}) and the buffer passed onto the ERASE call ({}) to not match", new Object[]{bufferVariable, this.lengthParameter}), this.context);
      } else {
         this.lengthValue = ((plsqlParser.ExpressionContext)this.assignmentStatementContext.getRuleContext(plsqlParser.ExpressionContext.class, 0)).getText();
      }
   }

   public String getColumnName() {
      return this.columnName;
   }

   public String getColumnValueAsString() {
      return this.columnValueAsString;
   }

   public int getLobOffset() {
      return this.lobOffset;
   }

   public int getLobLength() {
      return this.lobLength;
   }

   public boolean isBlob() {
      return this.lobType != null && this.lobType == LobType.BLOB;
   }

   public boolean isClob() {
      return this.lobType != null && this.lobType == LobType.CLOB;
   }

   public void addMetaColumns(Map columns) {
      MetaHeader.addToMap(columns, this.getColumnName(), this.lobType.getName(), Integer.toString(this.getLobLength()), Integer.toString(this.getLobOffset()));
   }
}
