package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.statement.Call;

public class CallLogMinerEnd extends StatementExecutor {
   public CallLogMinerEnd(OracleCDCOriginRealm realm, SessionScope scope) {
      super(realm, scope, UNLIMITED);
   }

   public void call() throws Exception {
      this.call(this.getRepository().getInterpreter());
   }

   public void call(Jdbi interpreter) throws Exception {
      interpreter.withHandle((handle) -> {
         ((Call)((Call)handle.createCall(OracleCDCOriginStatement.CallEndLogMiner.statement()).setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).invoke();
         return new StatementResult();
      });
   }
}
