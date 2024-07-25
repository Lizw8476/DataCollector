package com.streamsets.pipeline.stage.origin.jdbc.cdc.database;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.result.ResultIterable;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementBuilder;

public class StatementFetchResult implements AutoCloseable {
   private Handle handle;
   private Query query;
   private ResultIterable result;

   public StatementFetchResult(Handle handle, Query query, ResultIterable result) {
      this.handle = handle;
      this.query = query;
      this.result = result;
   }

   public Handle getHandle() {
      return this.handle;
   }

   public Query getQuery() {
      return this.query;
   }

   public ResultIterable getResult() {
      return this.result;
   }

   public void close() {
      try {
         if (this.query != null) {
            this.query.close();
         } else {
            LogVault.trace("StatementFetchResult query is null. No need to close it...");
         }
      } catch (Exception var3) {
         LogVault.trace((String)"Couldn't close StatementFetchResult query {}. You can ignore this message. StatementFetchResult and Query will self-close automatically.", (Object)(this.handle == null ? "<null>" : this.handle.toString()));
      }

      try {
         if (this.handle != null) {
            this.handle.close();
         } else {
            LogVault.trace("StatementFetchResult handle is null. No need to close it...");
         }
      } catch (Exception var2) {
         LogVault.trace((String)"Couldn't close StatementFetchResult handle {}. You can ignore this message. StatementFetchResult and Handle will self-close automatically.", (Object)(this.handle == null ? "<null>" : this.handle.toString()));
      }

      this.result = null;
      this.query = null;
      if (this.handle != null) {
         this.handle.setStatementBuilder(null);
      }

      this.handle = null;
   }
}
