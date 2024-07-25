package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.BatchStatement;
import com.datastax.driver.core.BoundStatement;
import com.datastax.driver.core.Cluster;
import com.datastax.driver.core.ColumnMetadata;
import com.datastax.driver.core.HostDistance;
import com.datastax.driver.core.KeyspaceMetadata;
import com.datastax.driver.core.PreparedStatement;
import com.datastax.driver.core.ResultSetFuture;
import com.datastax.driver.core.Session;
import com.datastax.driver.core.TableMetadata;
import com.datastax.driver.core.exceptions.AuthenticationException;
import com.datastax.driver.core.exceptions.CodecNotFoundException;
import com.datastax.driver.core.exceptions.InvalidTypeException;
import com.datastax.driver.core.exceptions.NoHostAvailableException;
import com.google.common.base.Joiner;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CassandraTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(CassandraTarget.class);
   private static final String CONTACT_NODES_LABEL = "contactPoints";
   private final CassandraTargetConfig conf;
   private Cluster cluster;
   private Session session;
   private SortedMap columnMappings;
   private LoadingCache statementCache;
   private ErrorRecordHandler errorRecordHandler;

   public CassandraTarget(CassandraTargetConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      CassandraConnectionVerifier.verifyAuthProvider(issues, this.conf.connection, this.getContext());
      CassandraConnectionVerifier.verifyContactPoints(issues, this.conf.connection, this.getContext());
      this.initTlsIfEnabled(issues);
      this.verifyConfiguration(issues);
      if (issues.isEmpty()) {
         this.initConnection(issues);
      }

      return issues;
   }

   private void initTlsIfEnabled(List issues) {
      if (this.conf.connection.tlsConfig.isEnabled()) {
         this.conf.connection.tlsConfig.init(this.getContext(), Groups.TLS.name(), "conf.connection.tlsConfig.", issues);
      }

   }

   private void verifyConfiguration(List issues) {
      if (issues.isEmpty()) {
         this.verifyTableName(issues);
      }

      if (issues.isEmpty()) {
         this.verifyColumnMapping(issues);
      }

   }

   private void verifyTableName(List issues) {
      if (!this.conf.qualifiedTableName.contains(".")) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.CASSANDRA.name(), "qualifiedTableName", Errors.CASSANDRA_02, new Object[0]));
      }

   }

   private void verifyColumnMapping(List issues) {
      if (this.checkCassandraReachable(issues)) {
         try {
            List invalidColumns = this.checkColumnMappings(issues);
            if (!invalidColumns.isEmpty()) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.CASSANDRA.name(), "columnNames", Errors.CASSANDRA_08, new Object[]{Joiner.on(", ").join(invalidColumns)}));
            }
         } catch (StageException var3) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.CASSANDRA.name(), "columnNames", Errors.CASSANDRA_03, new Object[]{var3.toString()}));
         }
      }

   }

   private void initConnection(List issues) {
      try {
         this.cluster = CassandraCluster.getCluster(this.conf);
         this.session = this.cluster.connect();
         this.statementCache = CacheBuilder.newBuilder().build(new CacheLoader() {
            public PreparedStatement load(@NotNull SortedSet columns) {
               SortedSet statementColumns = new TreeSet();
               Iterator var3 = CassandraTarget.this.columnMappings.keySet().iterator();

               while(var3.hasNext()) {
                  String fieldPath = (String)var3.next();
                  String fieldName = fieldPath.replaceAll("/", "");
                  if (columns.contains(fieldName)) {
                     statementColumns.add(fieldName);
                  }
               }

               String query = String.format("INSERT INTO %s (%s) VALUES (%s);", CassandraTarget.this.conf.qualifiedTableName, Joiner.on(", ").join(statementColumns), Joiner.on(", ").join(Collections.nCopies(statementColumns.size(), "?")));
               CassandraTarget.LOG.trace("Prepared Query: {}", query);
               return CassandraTarget.this.session.prepare(query);
            }
         });
      } catch (AuthenticationException | IllegalStateException | StageException | NoHostAvailableException var3) {
         LOG.error(Errors.CASSANDRA_03.getMessage(), var3.toString(), var3);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(null, null, Errors.CASSANDRA_03, new Object[]{var3.toString()}));
      }

   }

   public void destroy() {
      IOUtils.closeQuietly(this.session);
      IOUtils.closeQuietly(this.cluster);
      super.destroy();
   }

   private List checkColumnMappings(List issues) throws StageException {
      List invalidColumnMappings = new ArrayList();
      this.columnMappings = new TreeMap();
      Iterator var3 = this.conf.columnNames.iterator();

      while(var3.hasNext()) {
         CassandraFieldMappingConfig column = (CassandraFieldMappingConfig)var3.next();
         this.columnMappings.put(column.columnName, column.field);
      }

      String[] tableNameParts = this.conf.qualifiedTableName.split("\\.");
      String keyspace = tableNameParts[0];
      String table = tableNameParts[1];
      Cluster validationCluster = CassandraCluster.getCluster(this.conf);

      try {
         KeyspaceMetadata keyspaceMetadata = validationCluster.getMetadata().getKeyspace(keyspace);
         TableMetadata tableMetadata = keyspaceMetadata == null ? null : keyspaceMetadata.getTable(table);
         if (keyspaceMetadata != null && tableMetadata != null) {
            Set columns = (Set)tableMetadata.getColumns().stream().map(ColumnMetadata::getName).collect(Collectors.toSet());
            invalidColumnMappings.addAll((Collection)this.columnMappings.keySet().stream().filter((columnName) -> {
               return !columns.contains(columnName);
            }).collect(Collectors.toList()));
         } else {
            Target.Context context = (Target.Context)this.getContext();
            issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "qualifiedTableName", Errors.CASSANDRA_12, new Object[]{this.conf.qualifiedTableName}));
         }
      } catch (Throwable var11) {
         if (validationCluster != null) {
            try {
               validationCluster.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (validationCluster != null) {
         validationCluster.close();
      }

      return invalidColumnMappings;
   }

   private boolean checkCassandraReachable(List issues) {
      boolean isReachable = true;

      try {
         Cluster validationCluster = CassandraCluster.getCluster(this.conf);

         try {
            Session validationSession = validationCluster.connect();
            validationSession.close();
         } catch (Throwable var7) {
            if (validationCluster != null) {
               try {
                  validationCluster.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (validationCluster != null) {
            validationCluster.close();
         }
      } catch (AuthenticationException | IllegalStateException | StageException | NoHostAvailableException var8) {
         isReachable = false;
         Target.Context context = (Target.Context)this.getContext();
         LOG.error(Errors.CASSANDRA_05.getMessage(), var8.toString(), var8);
         issues.add(context.createConfigIssue(Groups.CASSANDRA.name(), "contactPoints", Errors.CASSANDRA_05, new Object[]{var8.toString()}));
      }

      return isReachable;
   }

   public void write(Batch batch) throws StageException {
      if (this.conf.enableBatches) {
         this.writeBatchInsert(batch);
      } else {
         this.writeUnbatchedInsert(batch);
      }

   }

   public void writeUnbatchedInsert(Batch batch) throws StageException {
      Iterator records = batch.getRecords();
      Map statementsToExecute = new HashMap();
      Map tasks = new HashMap();

      BoundStatement statement;
      while(records.hasNext()) {
         Record record = (Record)records.next();
         statement = this.recordToBoundStatement(record);
         if (statement != null) {
            statementsToExecute.put(statement, record);
         }
      }

      Iterator var7 = statementsToExecute.keySet().iterator();

      while(var7.hasNext()) {
         statement = (BoundStatement)var7.next();
         tasks.put(this.session.executeAsync(statement), (Record)statementsToExecute.get(statement));
         if (tasks.size() == this.getMaxConnections()) {
            this.getTaskResult(tasks);
         }
      }

      if (tasks.size() > 0) {
         this.getTaskResult(tasks);
      }

   }

   private void getTaskResult(Map tasks) {
      Iterator var2 = tasks.keySet().iterator();

      while(var2.hasNext()) {
         ResultSetFuture task = (ResultSetFuture)var2.next();

         try {
            task.getUninterruptibly((long)this.conf.writeTimeout, TimeUnit.MILLISECONDS);
         } catch (TimeoutException var6) {
            LOG.debug(Errors.CASSANDRA_11.getMessage(), this.conf.writeTimeout, var6);
            Record errorRecord = (Record)tasks.get(task);
            this.errorRecordHandler.onError(new OnRecordErrorException(errorRecord, Errors.CASSANDRA_11, new Object[]{this.conf.writeTimeout, var6.toString(), var6}));
         }
      }

      tasks.clear();
   }

   public void writeBatchInsert(Batch batch) throws StageException {
      BatchStatement batchedStatement = new BatchStatement(this.conf.batchType);
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         BoundStatement boundStmt = this.recordToBoundStatement(record);
         if (boundStmt != null) {
            if (batchedStatement.size() == this.conf.maxBatchSize) {
               this.session.execute(batchedStatement);
               batchedStatement = new BatchStatement();
            }

            batchedStatement.add(boundStmt);
         }
      }

      if (batchedStatement.size() > 0) {
         this.session.execute(batchedStatement);
      }

   }

   private BoundStatement recordToBoundStatement(Record record) throws StageException {
      ImmutableList.Builder values = new ImmutableList.Builder();
      SortedSet columnsPresent = Sets.newTreeSet(this.columnMappings.keySet());
      Iterator var4 = this.columnMappings.entrySet().iterator();

      while(true) {
         while(true) {
            while(var4.hasNext()) {
               Map.Entry mapping = (Map.Entry)var4.next();
               String columnName = (String)mapping.getKey();
               String fieldPath = (String)mapping.getValue();
               if (record.has(fieldPath) && record.get(fieldPath).getValue() != null) {
                  Object value = record.get(fieldPath).getValue();
                  Iterator var10;
                  if (value instanceof List) {
                     List unpackedList = new ArrayList();
                     var10 = ((List)value).iterator();

                     while(var10.hasNext()) {
                        Field item = (Field)var10.next();
                        unpackedList.add(item.getValue());
                     }

                     values.add(unpackedList);
                  } else if (!(value instanceof Map)) {
                     values.add(value);
                  } else {
                     Map unpackedMap = new HashMap();
                     var10 = ((Map)value).entrySet().iterator();

                     while(var10.hasNext()) {
                        Map.Entry entry = (Map.Entry)var10.next();
                        unpackedMap.put(entry.getKey(), ((Field)entry.getValue()).getValue());
                     }

                     values.add(unpackedMap);
                  }
               } else {
                  columnsPresent.remove(columnName);
               }
            }

            PreparedStatement stmt = (PreparedStatement)this.statementCache.getUnchecked(columnsPresent);
            Object[] valuesArray = values.build().toArray();
            BoundStatement boundStmt = null;

            try {
               boundStmt = stmt.bind(valuesArray);
            } catch (InvalidTypeException | NullPointerException | CodecNotFoundException var12) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.CASSANDRA_06, new Object[]{record.getHeader().getSourceId(), var12.toString(), var12}));
            }

            return boundStmt;
         }
      }
   }

   private int getMaxConnections() {
      return this.cluster.getConfiguration().getPoolingOptions().getMaxRequestsPerConnection(HostDistance.REMOTE);
   }
}
