package com.streamsets.pipeline.stage.origin.jdbc.cdc.database;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.concurrent.atomic.AtomicLong;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.statement.Query;
import org.jdbi.v3.core.statement.StatementBuilder;

public class StatementResult implements AutoCloseable {
   private Handle handle;
   private Query query;
   private final AtomicLong records = new AtomicLong(0L);

   public Handle getHandle() {
      return this.handle;
   }

   public void setHandle(Handle handle) {
      this.handle = handle;
   }

   public Query getQuery() {
      return this.query;
   }

   public void setQuery(Query query) {
      this.query = query;
   }

   public AtomicLong getRecords() {
      return this.records;
   }

   public void close() {
      try {
         if (this.query != null) {
            this.query.close();
         } else {
            LogVault.trace("StatementResult query is null. No need to close it...");
         }
      } catch (Exception var3) {
         LogVault.trace((String)"Couldn't close StatementResult query {}. You can ignore this message. StatementResult and Query will self-close automatically.", (Object)(this.handle == null ? "<null>" : this.handle.toString()));
      }

      try {
         if (this.handle != null) {
            this.handle.close();
         } else {
            LogVault.trace("StatementResult handle is null. No need to close it...");
         }
      } catch (Exception var2) {
         LogVault.trace((String)"Couldn't close StatementResult handle {}. You can ignore this message. StatementResult and Handle will self-close automatically.", (Object)(this.handle == null ? "<null>" : this.handle.toString()));
      }

      this.query = null;
      if (this.handle != null) {
         this.handle.setStatementBuilder(null);
      }

      this.handle = null;
   }
}
