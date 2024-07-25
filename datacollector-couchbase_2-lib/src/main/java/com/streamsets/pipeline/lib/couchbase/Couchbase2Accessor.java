package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.couchbase.CouchbaseConnection;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class Couchbase2Accessor implements CouchbaseAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase2Accessor.class);
   private final CouchbaseConnection connection;
   protected final Stage.Context context;
   protected Couchbase2Connector connector;

   Couchbase2Accessor(CouchbaseConnection connection, Stage.Context context) {
      this.connection = connection;
      this.context = context;
   }

   public List init() {
      List issues = new ArrayList();
      this.connector = Couchbase2Connector.getInstance(this.connection, issues, this.context);
      return issues;
   }

   public List initLocation(CouchbaseLocation location, String group, String configName) {
      List issues = new ArrayList();
      LOG.debug("Trying to open Bucket '{}'", location.getBucket());
      if (!location.getScope().isEmpty() && !location.getScope().equals("_default")) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_19, new Object[]{"Scope"}));
         issues.add(this.context.createConfigIssue(group, "config.location.scope", ValidationErrors.COUCHBASE_VALIDATION_19, new Object[]{"Scope"}));
      } else if (!location.getCollection().isEmpty() && !location.getCollection().equals("_default")) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_19, new Object[]{"Collection"}));
         issues.add(this.context.createConfigIssue(group, "config.location.collection", ValidationErrors.COUCHBASE_VALIDATION_19, new Object[]{location.getCollection()}));
      } else {
         try {
            this.connector.openBucket(location.getBucket(), this.connection.credentials.bucketPassword.get());
         } catch (StageException var6) {
            LOG.error(ErrorLogFormatter.formatException(ValidationErrors.COUCHBASE_VALIDATION_00, var6, new Object[]{"Bucket", location.getBucket(), var6.getMessage()}));
            issues.add(this.context.createConfigIssue(group, configName, ValidationErrors.COUCHBASE_VALIDATION_00, new Object[]{"Bucket", location.getBucket(), var6.getMessage(), var6}));
         }
      }

      return issues;
   }

   public void close() {
      if (this.connector != null) {
         this.connector.close();
      }

   }
}
