package com.streamsets.pipeline.stage.bigquery.origin;

import com.google.auth.Credentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.FieldValueList;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.Schema;
import com.google.cloud.bigquery.TableResult;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.stage.bigquery.lib.BigQueryDelegate;
import com.streamsets.pipeline.stage.bigquery.lib.BigQueryUtils;
import com.streamsets.pipeline.stage.bigquery.lib.Errors;
import com.streamsets.pipeline.stage.bigquery.lib.Groups;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQuerySource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(BigQuerySource.class);
   private final BigQuerySourceConfig conf;
   private BigQueryDelegate delegate;
   private TableResult result;
   private Schema schema;
   private int totalCount;
   private boolean checkBatchSize = true;

   public BigQuerySource(BigQuerySourceConfig conf) {
      this.conf = conf;
   }

   public void destroy() {
      this.result = null;
   }

   protected List init() {
      List issues = super.init();
      this.conf.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
         if (issues.isEmpty()) {
            try {
               Optional.ofNullable(provider.getCredentials()).ifPresent((c) -> {
                  this.delegate = new BigQueryDelegate(this.getBigQuery(c), this.conf.useLegacySql);
               });
            } catch (IOException var4) {
               LOG.error(Errors.BIGQUERY_05.getMessage(), var4);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.BIGQUERY_05, new Object[0]));
            }
         }

      });
      if (issues.isEmpty()) {
         Map props = new HashMap();
         BigQueryUtils.publishLineageEvent(LineageEventType.ENTITY_READ, this.getContext(), props, this.conf.credentials.getProjectId());
      }

      return issues;
   }

   @VisibleForTesting
   BigQuery getBigQuery(Credentials credentials) {
      return BigQueryDelegate.getBigquery(credentials, this.conf.credentials.getProjectId());
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      String sourceOffset = lastSourceOffset;
      long pageSize = (long)Math.min(this.conf.maxBatchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.BIGQUERY_19, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      if (this.result == null) {
         QueryJobConfiguration queryRequest = QueryJobConfiguration.newBuilder(this.conf.query).setUseQueryCache(this.conf.useQueryCache).setUseLegacySql(this.conf.useLegacySql).build();
         this.result = this.runQuery(queryRequest, pageSize);
         this.schema = this.result.getSchema();
         this.totalCount = 0;
         LOG.debug("Will process a total of {} rows.", this.result.getTotalRows());
      }

      int count = 0;

      for(Iterator var8 = this.result.getValues().iterator(); var8.hasNext(); ++this.totalCount) {
         FieldValueList row = (FieldValueList)var8.next();
         sourceOffset = Utils.format("projectId:{}::rowNum:{}", new Object[]{this.conf.credentials.getProjectId(), count});
         Record r = ((Source.Context)this.getContext()).createRecord(sourceOffset);
         LinkedHashMap root = this.delegate.fieldsToMap(this.schema.getFields(), row);
         r.set(Field.createListMap(root));
         batchMaker.addRecord(r, new String[0]);
         ++count;
      }

      this.result = this.result.getNextPage();
      if (this.result == null) {
         BigQuerySuccessEvent.EVENT_CREATOR.create((Source.Context)this.getContext()).with("query", this.conf.query).with("timestamp", System.currentTimeMillis()).with("rows", (long)this.totalCount).with("offset", sourceOffset).createAndSend();
         return null;
      } else {
         return sourceOffset;
      }
   }

   @VisibleForTesting
   TableResult runQuery(QueryJobConfiguration queryRequest, long pageSize) throws StageException {
      return this.delegate.runQuery(queryRequest, this.conf.timeout * 1000L, pageSize);
   }
}
