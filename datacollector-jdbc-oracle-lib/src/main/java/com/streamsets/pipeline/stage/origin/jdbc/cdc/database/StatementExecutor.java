package com.streamsets.pipeline.stage.origin.jdbc.cdc.database;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.repository.DatabaseRepository;
import java.util.function.Consumer;

public abstract class StatementExecutor {
   public static long UNLIMITED = -1L;
   private final OracleCDCOriginRealm realm;
   private final SessionScope scope;
   private final long limit;

   public StatementExecutor(OracleCDCOriginRealm realm, SessionScope scope, long limit) {
      this.realm = realm;
      this.scope = scope;
      this.limit = limit == UNLIMITED ? 2147483647L : limit;
   }

   public StatementFetchResult fetch() throws Exception {
      throw new UnsupportedOperationException();
   }

   public StatementResult query(Consumer delegate) throws Exception {
      throw new UnsupportedOperationException();
   }

   public Object find() throws Exception {
      throw new UnsupportedOperationException();
   }

   public void call() throws Exception {
      throw new UnsupportedOperationException();
   }

   protected DatabaseRepository getRepository() {
      return this.getRealm().getDatabaseRepository(this.getScope());
   }

   protected int getFetchSize() {
      return this.getRealm().getConfiguration().tuning.fetchSize;
   }

   protected OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public SessionScope getScope() {
      return this.scope;
   }

   public long getLimit() {
      return this.limit;
   }
}
