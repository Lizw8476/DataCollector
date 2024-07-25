package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class Couchbase3Accessor implements CouchbaseAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase3Accessor.class);
   private final CouchbaseConnection connection;
   protected final Stage.Context context;
   protected Couchbase3Connector connector;

   Couchbase3Accessor(CouchbaseConnection connection, Stage.Context context) {
      this.connection = connection;
      this.context = context;
   }

   public List init() {
      List issues = new ArrayList();
      this.connector = Couchbase3Connector.getInstance(this.connection, issues, this.context);
      return issues;
   }

   public List initLocation(CouchbaseLocation location, String group, String config) {
      List issues = new ArrayList();
      LOG.debug("Trying to open Bucket '{}'; Scope '{}'; Collection '{}';", new Object[]{location.getBucket(), location.getScope(), location.getCollection()});

      try {
         this.connector.getLocation(location);
      } catch (StageException var6) {
         LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_02, var6, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var6.getMessage()}));
         issues.add(this.context.createConfigIssue(group, config, ValidationErrors.COUCHBASE_VALIDATION_02, new Object[]{location.getBucket(), location.getScope(), location.getCollection(), var6.getMessage(), var6}));
      }

      return issues;
   }

   public void close() {
      if (this.connector != null) {
         this.connector.close();
      }

   }
}
