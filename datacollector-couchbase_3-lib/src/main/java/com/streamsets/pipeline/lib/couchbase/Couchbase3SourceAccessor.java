package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseLocationSelect;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceAccessor;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseSourceConfigBean;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Couchbase3SourceAccessor extends Couchbase3Accessor implements CouchbaseSourceAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(Couchbase3SourceAccessor.class);

   public Couchbase3SourceAccessor(CouchbaseSourceConfigBean config, PushSource.Context context) {
      super(config.connection, context);
   }

   public List query(String query, Class target) {
      try {
         LOG.debug("Executing Couchbase SQL query: {}", query);
         return Collections.unmodifiableList(this.connector.query(query).rowsAs(target));
      } catch (Exception var4) {
         throw new StageException(Errors.COUCHBASE_47, new Object[]{query, var4.getMessage(), var4});
      }
   }

   public List selectRowsQuery(CouchbaseLocationSelect location, int limit, long offset, Class target) {
      String query = String.format("SELECT document AS DOCUMENT, meta() AS METADATA FROM `%s`.`%s`.`%s` AS document %s%s LIMIT %s OFFSET %s", location.getBucket(), location.getScope(), location.getCollection(), location.getWhereClause(), location.getOrderByClause(), limit, offset).trim();
      CouchbaseLineagePublisher.publishEntityRead(this.context, query, location);
      return this.query(query, target);
   }

   public long countRowsQuery(CouchbaseLocationSelect location) {
      String query = String.format("SELECT COUNT(*) AS COUNT FROM `%s`.`%s`.`%s` %s", location.getBucket(), location.getScope(), location.getCollection(), location.getWhereClause()).trim();
      return Long.parseLong(((Map)this.query(query, Map.class).get(0)).get("COUNT").toString());
   }
}
