package com.streamsets.pipeline.lib.jdbc.parser.sql;

import java.util.BitSet;
import java.util.Iterator;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.atn.ATNConfig;
import org.antlr.v4.runtime.atn.ATNConfigSet;
import org.antlr.v4.runtime.dfa.DFA;

public class SqlParserErrorListener extends BaseErrorListener {
   protected final boolean exactOnly;

   public SqlParserErrorListener() {
      this(true);
   }

   public SqlParserErrorListener(boolean exactOnly) {
      this.exactOnly = exactOnly;
   }

   public void syntaxError(Recognizer recognizer, Object offendingSymbol, int line, int charPositionInLine, String msg, RecognitionException e) {
      String message = "line " + line + ":" + charPositionInLine + " " + msg;
      throw new SQLParseException("syntax error", message);
   }

   public void reportAmbiguity(Parser recognizer, DFA dfa, int startIndex, int stopIndex, boolean exact, BitSet ambigAlts, ATNConfigSet configs) {
   }

   public void reportAttemptingFullContext(Parser recognizer, DFA dfa, int startIndex, int stopIndex, BitSet conflictingAlts, ATNConfigSet configs) {
   }

   public void reportContextSensitivity(Parser recognizer, DFA dfa, int startIndex, int stopIndex, int prediction, ATNConfigSet configs) {
   }

   protected String getDecisionDescription(Parser recognizer, DFA dfa) {
      int decision = dfa.decision;
      int ruleIndex = dfa.atnStartState.ruleIndex;
      String[] ruleNames = recognizer.getRuleNames();
      if (ruleIndex >= 0 && ruleIndex < ruleNames.length) {
         String ruleName = ruleNames[ruleIndex];
         return ruleName != null && !ruleName.isEmpty() ? String.format("%d (%s)", decision, ruleName) : String.valueOf(decision);
      } else {
         return String.valueOf(decision);
      }
   }

   protected BitSet getConflictingAlts(BitSet reportedAlts, ATNConfigSet configs) {
      if (reportedAlts != null) {
         return reportedAlts;
      } else {
         BitSet result = new BitSet();
         Iterator var4 = configs.iterator();

         while(var4.hasNext()) {
            ATNConfig config = (ATNConfig)var4.next();
            result.set(config.alt);
         }

         return result;
      }
   }
}
