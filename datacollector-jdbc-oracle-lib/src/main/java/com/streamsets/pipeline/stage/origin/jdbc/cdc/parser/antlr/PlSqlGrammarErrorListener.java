package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.BitSet;
import java.util.Iterator;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.atn.ATNConfig;
import org.antlr.v4.runtime.atn.ATNConfigSet;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.misc.Interval;

public class PlSqlGrammarErrorListener extends BaseErrorListener {
   protected final boolean exactOnly;

   public PlSqlGrammarErrorListener() {
      this(true);
   }

   public PlSqlGrammarErrorListener(boolean exactOnly) {
      this.exactOnly = exactOnly;
   }

   public void syntaxError(Recognizer recognizer, Object offendingSymbol, int line, int charPositionInLine, String msg, RecognitionException e) {
      String format = "SQL Parser Syntax Error: Line='%d' - Position='%d' - Message='%s'";
      String message = String.format(format, line, charPositionInLine, msg);
      throw new StageException(OracleCDCOriginError.ORACLE_CDC_1129, new Object[]{message});
   }

   public void reportAmbiguity(Parser recognizer, DFA dfa, int startIndex, int stopIndex, boolean exact, BitSet ambigAlts, ATNConfigSet configs) {
      String format = "SQL Parser Ambiguity: Decision='%s' - Ambiguity='%s' - Input='%s'";
      String decision = this.getDecisionDescription(recognizer, dfa);
      BitSet ambiguity = this.getConflictingAlts(ambigAlts, configs);
      String input = recognizer.getTokenStream().getText(Interval.of(startIndex, stopIndex));
      String message = String.format(format, decision, ambiguity, input);
      LogVault.warn(message);
   }

   public void reportAttemptingFullContext(Parser recognizer, DFA dfa, int startIndex, int stopIndex, BitSet conflictingAlts, ATNConfigSet configs) {
      String format = "SQL Ambiguity Full Context: Decision='%s' - Input='%s'";
      String decision = this.getDecisionDescription(recognizer, dfa);
      String input = recognizer.getTokenStream().getText(Interval.of(startIndex, stopIndex));
      String message = String.format(format, decision, input);
      LogVault.warn(message);
   }

   public void reportContextSensitivity(Parser recognizer, DFA dfa, int startIndex, int stopIndex, int prediction, ATNConfigSet configs) {
      String format = "SQL Context Sensitivity: Decision='%s' - Input='%s'";
      String decision = this.getDecisionDescription(recognizer, dfa);
      String input = recognizer.getTokenStream().getText(Interval.of(startIndex, stopIndex));
      String message = String.format(format, decision, input);
      LogVault.warn(message);
   }

   protected String getDecisionDescription(Parser recognizer, DFA dfa) {
      int decision = dfa.decision;
      int ruleIndex = dfa.atnStartState.ruleIndex;
      String[] ruleNames = recognizer.getRuleNames();
      String description;
      if (ruleIndex >= 0 && ruleIndex < ruleNames.length) {
         String ruleName = ruleNames[ruleIndex];
         if (ruleName != null && !ruleName.isEmpty()) {
            description = String.format("%d (%s)", decision, ruleName);
         } else {
            description = String.valueOf(decision);
         }
      } else {
         description = String.valueOf(decision);
      }

      return description;
   }

   protected BitSet getConflictingAlts(BitSet reportedAlts, ATNConfigSet configs) {
      BitSet conflicting;
      if (reportedAlts != null) {
         conflicting = reportedAlts;
      } else {
         conflicting = new BitSet();
         Iterator var4 = configs.iterator();

         while(var4.hasNext()) {
            ATNConfig config = (ATNConfig)var4.next();
            conflicting.set(config.alt);
         }
      }

      return conflicting;
   }
}
