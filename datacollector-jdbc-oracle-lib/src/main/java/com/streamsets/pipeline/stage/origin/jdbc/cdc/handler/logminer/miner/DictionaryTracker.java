package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.miner;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDictionaryOperationType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarCharacters;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarEditor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarErrorListener;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarEventListener;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarInfo;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlGrammarReport;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlLexer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr.PlSqlParser;
import java.util.Optional;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

public class DictionaryTracker {
   private final OracleCDCOriginRealm realm;

   public DictionaryTracker(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public PlSqlGrammarReport parseDictionaryChange(TableObject tableObject, LogMinerContent row, Optional operation) {
      PlSqlGrammarReport report = null;

      try {
         if (LogVault.isDebugEnabled(LogVault.$ddlparser)) {
            LogVault.debug((LogVault)LogVault.$ddlparser, (String)"Parsing DDL statement with settings: {} - {}", (Object)operation.toString(), (Object)row);
         }

         String plsqlGrammarStatement = PlSqlGrammarCharacters.toOracle(row.getRedoStatement());
         CharStream plsqlGrammarCharacters = new PlSqlGrammarCharacters(CharStreams.fromString(plsqlGrammarStatement));
         PlSqlLexer plsqlGrammarLexer = new PlSqlLexer(plsqlGrammarCharacters);
         CommonTokenStream plsqlGrammarTokens = new CommonTokenStream(plsqlGrammarLexer);
         PlSqlParser plsqlGrammarParser = new PlSqlParser(plsqlGrammarTokens);
         plsqlGrammarParser.removeErrorListeners();
         PlSqlGrammarErrorListener plsqlGrammarErrorListener = new PlSqlGrammarErrorListener();
         plsqlGrammarParser.addErrorListener(plsqlGrammarErrorListener);
         ParseTree plsqlGrammarTree = null;
         if (operation.isPresent()) {
            switch ((OracleDictionaryOperationType)operation.get()) {
               case CREATE_TABLE:
                  plsqlGrammarTree = plsqlGrammarParser.create_table();
                  break;
               case ALTER_TABLE:
                  plsqlGrammarTree = plsqlGrammarParser.alter_table();
                  break;
               case DROP_TABLE:
                  plsqlGrammarTree = plsqlGrammarParser.drop_table();
                  break;
               case TRUNCATE_TABLE:
                  plsqlGrammarTree = plsqlGrammarParser.truncate_table();
            }
         } else {
            plsqlGrammarTree = plsqlGrammarParser.sql_script();
         }

         PlSqlGrammarEditor plSqlGrammarEditor = new PlSqlGrammarEditor(this.realm, tableObject, row, plsqlGrammarStatement);
         PlSqlGrammarEventListener plsqlEventListener = new PlSqlGrammarEventListener(plSqlGrammarEditor);
         ParseTreeWalker plsqlGrammarWalker = new ParseTreeWalker();
         plsqlGrammarWalker.walk(plsqlEventListener, (ParseTree)plsqlGrammarTree);
         report = plSqlGrammarEditor.getReport();
      } catch (PlSqlGrammarInfo var15) {
         LogVault.info(var15.getErrorCode().getMessage(), var15.getParameters());
      }

      LogVault.trace("Generated parse result: < {} > - < {} >", report == null ? "<none>" : report.sourceTable, report == null ? "<none>" : report.targetTable);
      return report;
   }
}
