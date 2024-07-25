package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import org.jdbi.v3.core.statement.Call;

public class CallLogMinerNewLogFile extends StatementExecutor {
   private final String file;

   public CallLogMinerNewLogFile(OracleCDCOriginRealm realm, SessionScope scope, String file) {
      super(realm, scope, UNLIMITED);
      this.file = file;
   }

   public void call() throws Exception {
      this.getRepository().getInterpreter().withHandle((handle) -> {
         ((Call)((Call)((Call)handle.createCall(OracleCDCOriginStatement.CallLogMinerNewLogFile.statement()).setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).bind(OracleCDCOriginStatement.CallLogMinerNewLogFileParameters.file.name(), this.file)).invoke();
         return new StatementResult();
      });
   }
}
