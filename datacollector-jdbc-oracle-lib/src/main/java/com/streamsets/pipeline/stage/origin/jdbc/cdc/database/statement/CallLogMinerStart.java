package com.streamsets.pipeline.stage.origin.jdbc.cdc.database.statement;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.OracleCDCOriginStatement;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementExecutor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.StatementResult;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.LogMinerStartArguments;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.util.Optional;
import org.jdbi.v3.core.statement.Call;

public class CallLogMinerStart extends StatementExecutor {
   private final boolean useOnlineCatalog;
   private final Optional startChange;
   private final Optional stopChange;

   public CallLogMinerStart(OracleCDCOriginRealm realm, SessionScope scope, boolean useOnlineCatalog, Optional startChange, Optional stopChange) {
      super(realm, scope, UNLIMITED);
      this.useOnlineCatalog = useOnlineCatalog;
      this.startChange = startChange;
      this.stopChange = stopChange;
   }

   public void call() throws Exception {
      this.getRepository().getInterpreter().withHandle((handle) -> {
         ((Call)((Call)((Call)handle.createCall(OracleCDCOriginStatement.CallStartLogMiner.statement()).setQueryTimeout(this.getRealm().getConfiguration().tuning.queryTimeoutSeconds)).define(OracleCDCOriginStatement.StatementParameters.scope.name(), this.getScope().comment)).define(OracleCDCOriginStatement.CallStartLogMinerParameters.arguments.name(), LogMinerStartArguments.set(this.useOnlineCatalog, this.startChange, this.stopChange))).invoke();
         return new StatementResult();
      });
   }
}
