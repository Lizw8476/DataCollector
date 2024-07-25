package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.couchbase.CouchbaseAccessor;
import com.streamsets.pipeline.lib.couchbase.CouchbaseLocation;
import com.streamsets.pipeline.lib.couchbase.ValidationErrors;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CouchbaseLocationSelect extends CouchbaseLocation {
   private static final Logger LOG = LoggerFactory.getLogger(CouchbaseLocationSelect.class);
   private final String whereClause;
   private final String orderByClause;

   public CouchbaseLocationSelect(String bucket, String scope, String collection, List where, String order) {
      super(bucket, scope, collection);
      String joinedWhere = (String)where.stream().filter(StringUtils::isNotBlank).collect(Collectors.joining(" AND "));
      this.whereClause = StringUtils.isBlank(joinedWhere) ? "" : String.format("WHERE %s ", joinedWhere);
      this.orderByClause = StringUtils.isBlank(order) ? "" : String.format("ORDER BY %s", order);
   }

   public CouchbaseLocationSelect(String bucket, String scope, String collection, String where, String order) {
      super(bucket, scope, collection);
      this.whereClause = where;
      this.orderByClause = order;
   }

   public List init(Stage.Context context, CouchbaseAccessor accessor, String group, String config) {
      List issues = new ArrayList();
      if (StringUtils.isBlank(this.getBucket())) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Bucket"}));
         issues.add(context.createConfigIssue(group, config, ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Bucket"}));
      }

      if (StringUtils.isBlank(this.getScope())) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Scope"}));
         issues.add(context.createConfigIssue(group, config, ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Scope"}));
      }

      if (StringUtils.isBlank(this.getCollection())) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Collection"}));
         issues.add(context.createConfigIssue(group, config, ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Collection"}));
      }

      if (StringUtils.isBlank(this.getOrderByClause())) {
         LOG.error(ErrorLogFormatter.formatError(ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Order By"}));
         issues.add(context.createConfigIssue(group, config, ValidationErrors.COUCHBASE_VALIDATION_13, new Object[]{"Order By"}));
      }

      if (issues.isEmpty()) {
         issues.addAll(accessor.initLocation(this, group, config));
      }

      return issues;
   }

   public String getWhereClause() {
      return this.whereClause;
   }

   public String getOrderByClause() {
      return this.orderByClause;
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (obj.getClass() != this.getClass()) {
         return false;
      } else {
         CouchbaseLocationSelect location = (CouchbaseLocationSelect)obj;
         return this.getBucket().equals(location.getBucket()) && this.getScope().equals(location.getScope()) && this.getCollection().equals(location.getCollection()) && this.getWhereClause().equals(location.getWhereClause()) && this.getOrderByClause().equals(location.getOrderByClause());
      }
   }

   public boolean equalsLocation(CouchbaseLocationSelect location) {
      return this.getBucket().equals(location.getBucket()) && this.getScope().equals(location.getScope()) && this.getCollection().equals(location.getCollection());
   }

   public boolean equalsConditions(CouchbaseLocationSelect location) {
      return this.getWhereClause().equals(location.getWhereClause()) && this.getOrderByClause().equals(location.getOrderByClause());
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("location", super.toString()).append("whereClause", this.whereClause).append("orderByClause", this.orderByClause).toString();
   }

   public int hashCode() {
      return this.toString().hashCode();
   }
}
