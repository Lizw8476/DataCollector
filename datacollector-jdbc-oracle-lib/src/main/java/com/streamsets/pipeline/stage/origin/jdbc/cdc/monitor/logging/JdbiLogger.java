package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.companion.Formatter;
import java.sql.SQLException;
import org.jdbi.v3.core.statement.ParsedSql;
import org.jdbi.v3.core.statement.SqlLogger;
import org.jdbi.v3.core.statement.StatementContext;

public class JdbiLogger implements SqlLogger {
   public void logBeforeExecution(StatementContext context) {
      if (LogVault.isTraceEnabled(LogVault.$statement)) {
         LogVault.trace((LogVault)LogVault.$statement, (String)"Executing statement: '{}' with parameters '{}'", (Object)this.getSql(context), (Object)context.getBinding());
      }

   }

   public void logAfterExecution(StatementContext context) {
      if (LogVault.isTraceEnabled(LogVault.$statement)) {
         LogVault.trace(LogVault.$statement, "Executed statement in {}: '{}' with parameters '{}'", Formatter.elapsed(context.getExecutionMoment(), context.getCompletionMoment()), this.getSql(context), context.getBinding());
      }

   }

   public void logException(StatementContext context, SQLException sqlException) {
      if (LogVault.isTraceEnabled(LogVault.$statement)) {
         LogVault.trace(LogVault.$statement, "Failed statement '{}' with parameters '{}'", this.getSql(context), context.getBinding(), sqlException);
      }

   }

   private String getSql(StatementContext context) {
      ParsedSql parsedSql = context.getParsedSql();
      return parsedSql != null ? parsedSql.getSql() : "<unknown>";
   }
}
