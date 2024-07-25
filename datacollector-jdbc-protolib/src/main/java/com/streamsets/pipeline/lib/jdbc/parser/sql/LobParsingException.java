package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.impl.Utils;
import org.antlr.v4.runtime.ParserRuleContext;

public class LobParsingException extends UnparseableSQLException {
   public LobParsingException(String message) {
      super(message);
   }

   public LobParsingException(String message, ParserRuleContext context) {
      super(context == null ? message : message + Utils.format(" (Context: '''{}''')", new Object[]{context.getText()}));
   }
}
