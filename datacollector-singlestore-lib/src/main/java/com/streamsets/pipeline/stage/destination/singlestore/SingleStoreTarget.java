package com.streamsets.pipeline.stage.destination.singlestore;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.jdbc.ConnectionPropertyBean;
import com.streamsets.pipeline.lib.jdbc.JdbcHikariPoolConfigBean;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordReaderWriterFactory;
import com.streamsets.pipeline.lib.jdbc.JdbcRecordWriter;
import com.streamsets.pipeline.lib.jdbc.JdbcTargetConfigBean;
import com.streamsets.pipeline.lib.jdbc.RecordReaderWriterType;
import com.streamsets.pipeline.lib.jdbc.SchemaAndTable;
import com.streamsets.pipeline.lib.jdbc.SingleStoreRecordWriter;
import com.streamsets.pipeline.stage.config.SingleStoreConfigBean;
import com.streamsets.pipeline.stage.destination.jdbc.JdbcTarget;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SingleStoreTarget extends JdbcTarget {
   private static final Logger LOG = LoggerFactory.getLogger(SingleStoreTarget.class);

   public SingleStoreTarget(JdbcHikariPoolConfigBean hikariConfigBean, JdbcTargetConfigBean jdbcTargetConfigBean, SingleStoreConfigBean singleStoreConfigBean) {
      super(jdbcTargetConfigBean.schema, jdbcTargetConfigBean.tableNameTemplate, jdbcTargetConfigBean.columnNames, false, false, true, -1, jdbcTargetConfigBean.changeLogFormat, singleStoreConfigBean.useLoadDataLocal ? 9 : jdbcTargetConfigBean.defaultOperation.getCode(), jdbcTargetConfigBean.unsupportedAction, singleStoreConfigBean.duplicateKeyAction, hikariConfigBean, jdbcTargetConfigBean.customDataSqlStateCodes, RecordReaderWriterType.JDBC);
      if (singleStoreConfigBean.useLoadDataLocal) {
         ConnectionPropertyBean allowLocal = new ConnectionPropertyBean();
         allowLocal.key = "allowLocalInfile";
         allowLocal.value = new CredentialValue() {
            public String get() throws StageException {
               return "true";
            }
         };
         this.hikariConfigBean.driverProperties.add(allowLocal);
      }

      CacheBuilder cacheBuilder = CacheBuilder.newBuilder().maximumSize(500L).expireAfterAccess(1L, TimeUnit.HOURS).removalListener((removal) -> {
         ((JdbcRecordWriter)removal.getValue()).deinit();
      });
      if (LOG.isDebugEnabled()) {
         cacheBuilder.recordStats();
      }

      if (singleStoreConfigBean.useLoadDataLocal) {
         this.recordWriters = cacheBuilder.build(new SingleStoreRecordWriterLoader());
         this.cacheCleaner = new CacheCleaner(this.recordWriters, "SingleStoreTarget", 600000L);
      }

   }

   protected List init() {
      List issues = super.init();
      return issues;
   }

   public void destroy() {
      super.destroy();
   }

   public void write(Batch batch) throws StageException {
      super.write(batch);
   }

   class SingleStoreRecordWriterLoader extends CacheLoader<SchemaAndTable, JdbcRecordWriter> {
      public JdbcRecordWriter load(SchemaAndTable key) throws Exception {
         return new SingleStoreRecordWriter(SingleStoreTarget.this.hikariConfigBean.getConnectionString(), SingleStoreTarget.this.dataSource, key.getSchemaName(), key.getTableName(), SingleStoreTarget.this.customMappings, SingleStoreTarget.this.duplicateKeyAction, JdbcRecordReaderWriterFactory.createRecordReader(SingleStoreTarget.this.changeLogFormat), SingleStoreTarget.this.caseSensitive, SingleStoreTarget.this.customDataSqlStateCodes);
      }
   }
}
