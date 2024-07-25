package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.github.shyiko.mysql.binlog.GtidSet;
import com.github.shyiko.mysql.binlog.event.EventType;
import com.github.shyiko.mysql.binlog.event.TableMapEventData;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.jdbc.connection.MySQLConnection;
import com.streamsets.pipeline.stage.origin.mysql.filters.Filter;
import com.streamsets.pipeline.stage.origin.mysql.metrics.MySQLBinLogSourceMetrics;
import com.streamsets.pipeline.stage.origin.mysql.metrics.MySQLBinLogSourceState;
import com.streamsets.pipeline.stage.origin.mysql.offset.MySQLBinLogConnectionType;
import com.streamsets.pipeline.stage.origin.mysql.offset.MySQLBinLogOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class MysqlSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(MysqlSource.class);
   public static final int WAIT_INTERVAL_TO_RECONNECT_MS = 1000;
   public static final int WAIT_TIME_TO_RECONNECT_MS = 5000;
   private DataSourceInitializer dataSourceInitializer;
   private BinaryLogConsumer consumer;
   private final BinaryLogClient.LifecycleListener listener = new LifecycleListenerExtended();
   private BinaryLogClientExtended client;
   private EventBuffer eventBuffer;
   private boolean checkBatchSize = true;
   private MySQLSourceFailureHandler failureHandler;
   private final RecordConverter recordConverter = new RecordConverter(new RecordFactory() {
      public Record create(String recordSourceId) {
         return ((Source.Context)MysqlSource.this.getContext()).createRecord(recordSourceId);
      }
   });
   private MySQLBinLogSourceState state;
   private MySQLBinLogSourceMetrics metrics;

   public abstract MySQLBinLogConfig getConfig();

   public abstract MySQLConnection getConnection();

   protected List init() {
      this.setState(new MySQLBinLogSourceState());
      this.setMetrics(new MySQLBinLogSourceMetrics(this.getContext(), this.getState()));
      this.setFailureHandler(new MySQLSourceFailureHandler(this.getState()));
      List issues = super.init();
      this.dataSourceInitializer = new DataSourceInitializer("connection.", this.getConnection(), "config.", this.getConfig(), new ConfigIssueFactory((Source.Context)this.getContext()));
      issues.addAll(this.getDataSourceInitializer().getIssues());
      return issues;
   }

   public void destroy() {
      if (this.client != null) {
         try {
            if (this.eventBuffer != null) {
               this.eventBuffer.close();
            }

            this.disconnectClient();
         } catch (IOException var2) {
            LOG.warn("Error disconnecting from MySql", var2);
         }
      }

      if (this.getDataSourceInitializer() != null) {
         this.getDataSourceInitializer().destroy();
      }

      super.destroy();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      LOG.debug(String.format("Entering default produce with last source offset %s", lastSourceOffset));
      if (lastSourceOffset == null) {
         lastSourceOffset = "";
      }

      MySQLBinLogOffset binLogOffset = this.unwrapOffset(lastSourceOffset);
      LOG.debug(String.format("Invoking internal produce with last source offset %s", binLogOffset.toString()));
      if (this.needsMetaData(binLogOffset)) {
         this.produceMetaData(binLogOffset, maxBatchSize, batchMaker);
         if (this.client == null || this.client.needsMetaData() && !this.client.hasMetaData()) {
            return lastSourceOffset;
         }
      }

      binLogOffset = this.produceData(binLogOffset, maxBatchSize, batchMaker);
      return this.wrapOffset(binLogOffset);
   }

   @VisibleForTesting
   public MySQLBinLogOffset unwrapOffset(String lastSourceOffset) {
      if (lastSourceOffset == null) {
         lastSourceOffset = "";
      }

      if (!lastSourceOffset.contains("_@@@_")) {
         lastSourceOffset = MySQLBinLogOffset.encode(lastSourceOffset);
         LOG.debug(String.format("Using an encoded last source offset for backwards compatibility %s", lastSourceOffset));
      }

      MySQLBinLogOffset binLogOffset = new MySQLBinLogOffset(this.getDataSourceInitializer().getOffsetFactory());
      binLogOffset.loadFromOffsetString(lastSourceOffset);
      return binLogOffset;
   }

   @VisibleForTesting
   public String wrapOffset(MySQLBinLogOffset lastSourceOffset) {
      return lastSourceOffset.serialize();
   }

   public boolean needsMetaData(MySQLBinLogOffset binLogOffset) {
      if (binLogOffset == null) {
         return false;
      } else if (this.client == null) {
         return true;
      } else if (this.client.needsMetaData()) {
         return !this.client.hasMetaData();
      } else {
         return false;
      }
   }

   private MySQLBinLogOffset produceMetaData(MySQLBinLogOffset lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      if (this.client != null) {
         this.client.setInitialOffset(lastSourceOffset);

         try {
            this.eventBuffer.close();
            this.disconnectClient();
            this.eventBuffer.clear();
            this.sleepCurrentThread(5000);
            this.eventBuffer.open();
         } catch (IOException var13) {
            throw new StageException(Errors.MYSQL_013, new Object[]{var13});
         }
      }

      if (this.client == null || !this.client.isConnected()) {
         label120: {
            if (this.client == null) {
               MysqlSchemaRepository schemaRepository = new MysqlSchemaRepository(this.getDataSourceInitializer().getDataSource());
               this.eventBuffer = new EventBuffer(this.getConfig().maxBatchSize);
               this.client = this.getDataSourceInitializer().createBinaryLogClient();
               this.client.setInitialOffset(lastSourceOffset);
               this.consumer = new BinaryLogConsumer(schemaRepository, this.eventBuffer, this.client);
            }

            if (this.client != null && this.client.needsMetaData()) {
               Exception exception = this.connectClientForMetaData(this.client, lastSourceOffset);
               if (this.client != null && this.client.isConnected()) {
                  this.handleErrorEventsList();
                  if (this.resetConnection()) {
                     return lastSourceOffset;
                  }

                  LOG.info("Connected client with configuration (md): {}", this.getConfig());
                  break label120;
               }

               this.onConnectionFailure(this.client, exception);
               this.handleErrorEventsList();
               LOG.info("Waiting {} milliseconds before trying to reconnect (md)...", 5000);
               this.sleepCurrentThread(5000);
               return lastSourceOffset;
            }

            return lastSourceOffset;
         }
      }

      if (this.client != null && LOG.isTraceEnabled()) {
         LOG.trace("Client position at the beginning of a batch (md) {}:{}", this.client.getBinlogFilename(), this.client.getBinlogPosition());
         LOG.trace("Stored offset at the beginning of a batch (md): {}", lastSourceOffset);
      }

      this.handleErrorEventsList();
      if (this.resetConnection()) {
         return lastSourceOffset;
      } else {
         long startTime = System.currentTimeMillis();
         if (this.client != null) {
            this.client.setInitialOffset(lastSourceOffset);
            LOG.debug(String.format("[Buffer Tracing] Connected from a connection established by %s", this.client == null ? "<?>" : this.client.getConnectionType().name()));
         }

         label99:
         while(startTime + (long)this.getConfig().maxWaitTime > System.currentTimeMillis()) {
            this.handleErrorEventsListMetrics();
            this.handleErrorEventsList();
            if (this.resetConnection()) {
               return lastSourceOffset;
            }

            long timeLeft = (long)this.getConfig().maxWaitTime - (System.currentTimeMillis() - startTime);
            if (timeLeft < 0L) {
               break;
            }

            EnrichedEvent event = this.eventBuffer.poll(timeLeft, TimeUnit.MILLISECONDS);
            this.handleErrorEventsList();
            if (this.resetConnection()) {
               return lastSourceOffset;
            }

            if (event != null) {
               EventType eventType = event.getEvent().getHeader().getEventType();
               switch (eventType) {
                  case TABLE_MAP:
                     TableMapEventData eventData = (TableMapEventData)event.getEvent().getData();
                     LOG.trace("Re-cached table mapping event for table: {}", eventData.getTable());
                     this.client.setHasMetaData(true);
                  default:
                     try {
                        this.eventBuffer.close();
                        this.disconnectClient();
                        this.eventBuffer.clear();
                        this.sleepCurrentThread(5000);
                        this.eventBuffer.open();
                        break label99;
                     } catch (IOException var12) {
                        throw new StageException(Errors.MYSQL_013, new Object[]{var12});
                     }
               }
            }

            this.handleErrorEventsListMetrics();
         }

         if (this.client != null) {
            LOG.trace("Client position at the end of a batch (md) {}:{}", this.client.getBinlogFilename(), this.client.getBinlogPosition());
            LOG.trace("Stored offset at the end of a batch (md): {}", lastSourceOffset);
         }

         this.handleErrorEventsListMetrics();
         if (this.client != null) {
            try {
               if (this.eventBuffer != null) {
                  this.eventBuffer.close();
               }

               this.disconnectClient();
               if (this.eventBuffer != null) {
                  this.eventBuffer.open();
               }
            } catch (IOException var11) {
               throw new StageException(Errors.MYSQL_013, new Object[]{var11});
            }
         }

         this.handleErrorEventsListMetrics();
         return this.resetConnection() ? lastSourceOffset : lastSourceOffset;
      }
   }

   private MySQLBinLogOffset produceData(MySQLBinLogOffset lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      if (this.client != null && !this.client.isConnected()) {
         try {
            if (this.eventBuffer != null) {
               this.eventBuffer.close();
            }

            this.disconnectClient();
            if (this.eventBuffer != null) {
               this.eventBuffer.open();
            }
         } catch (IOException var16) {
            throw new StageException(Errors.MYSQL_023, new Object[]{var16});
         }
      }

      if (this.client == null || !this.client.isConnected()) {
         if (this.client == null) {
            MysqlSchemaRepository schemaRepository = new MysqlSchemaRepository(this.getDataSourceInitializer().getDataSource());
            this.eventBuffer = new EventBuffer(this.getConfig().maxBatchSize);
            this.client = this.getDataSourceInitializer().createBinaryLogClient();
            this.consumer = new BinaryLogConsumer(schemaRepository, this.eventBuffer, this.client);
         }

         Exception exception = this.connectClientForData(this.client, lastSourceOffset);
         if (this.client == null || !this.client.isConnected()) {
            this.onConnectionFailure(this.client, exception);
            this.handleErrorEventsList();
            LOG.info("Waiting {} milliseconds before trying to reconnect...", 5000);
            this.sleepCurrentThread(5000);
            return lastSourceOffset;
         }

         this.handleErrorEventsList();
         if (this.resetConnection()) {
            return lastSourceOffset;
         }

         LOG.info("Connected client with configuration: {}", this.getConfig());
      }

      if (this.client != null && !this.client.isConnected()) {
         try {
            if (this.eventBuffer != null) {
               this.eventBuffer.close();
            }

            this.disconnectClient();
            if (this.eventBuffer != null) {
               this.eventBuffer.open();
            }

            this.client = null;
         } catch (IOException var15) {
            throw new StageException(Errors.MYSQL_013, new Object[]{var15});
         }
      }

      if (this.client != null) {
         LOG.trace("Client position at the beginning of a batch {}:{}", this.client.getBinlogFilename(), this.client.getBinlogPosition());
         LOG.trace("Stored offset at the beginning of a batch: {}", lastSourceOffset);
      }

      int recordCounter = 0;
      int batchSize = this.getConfig().maxBatchSize > maxBatchSize ? maxBatchSize : this.getConfig().maxBatchSize;
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.getConfig().maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.MYSQL_010, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      this.handleErrorEventsList();
      if (this.resetConnection()) {
         return lastSourceOffset;
      } else {
         long startTime = System.currentTimeMillis();
         if (LOG.isTraceEnabled()) {
            StringBuilder traceBuilder = new StringBuilder();
            traceBuilder.append("Starting loop condition: ").append(recordCounter + " <? ").append(batchSize).append(" :: ").append(startTime).append(" + ").append(this.getConfig().maxWaitTime).append(" ** ").append(startTime + (long)this.getConfig().maxWaitTime).append(" >? ").append(System.currentTimeMillis()).append(" == ").append(recordCounter < batchSize && startTime + (long)this.getConfig().maxWaitTime > System.currentTimeMillis());
            LOG.trace(traceBuilder.toString());
         }

         if (this.client != null) {
            this.client.setInitialOffset(lastSourceOffset);
            LOG.debug(String.format("[Buffer Tracing] Connected to a connection established by %s", this.client == null ? "<?>" : this.client.getConnectionType().name()));
         }

         while(recordCounter < batchSize && startTime + (long)this.getConfig().maxWaitTime > System.currentTimeMillis()) {
            this.handleErrorEventsListMetrics();
            this.handleErrorEventsList();
            if (this.resetConnection()) {
               return lastSourceOffset;
            }

            long timeLeft = (long)this.getConfig().maxWaitTime - (System.currentTimeMillis() - startTime);
            if (timeLeft < 0L) {
               break;
            }

            EnrichedEvent event = this.eventBuffer.poll(timeLeft, TimeUnit.MILLISECONDS);
            this.handleErrorEventsList();
            if (this.resetConnection()) {
               return lastSourceOffset;
            }

            if (event != null) {
               EventType eventType = event.getEvent().getHeader().getEventType();
               switch (eventType) {
                  case TABLE_MAP:
                     lastSourceOffset.setMetadataOffset(event.getOffset());
                     TableMapEventData eventData = (TableMapEventData)event.getEvent().getData();
                     LOG.trace("Processed table mapping event for table: {}", eventData.getTable());
                     break;
                  default:
                     LOG.info("Advancing client to offset (using data offset) {}", event.getOffset().format());
                     if (this.getDataSourceInitializer().getEventFilter().apply(event) == Filter.Result.PASS) {
                        List records = this.recordConverter.toRecords(event);
                        LOG.debug(String.format("[Buffer Tracing] Processing event of type %s and size %d with current records %d", eventType.name(), records.size(), recordCounter));
                        if (((Source.Context)this.getContext()).isPreview() && recordCounter + records.size() > batchSize) {
                           records = records.subList(0, batchSize - recordCounter);
                        }

                        Iterator var13 = records.iterator();

                        while(var13.hasNext()) {
                           Record record = (Record)var13.next();
                           batchMaker.addRecord(record, new String[0]);
                        }

                        lastSourceOffset.setDataOffset(event.getOffset());
                        recordCounter += records.size();
                        LOG.debug(String.format("[Buffer Tracing] Finished processing event of type %s with current records %d", eventType.name(), recordCounter));
                     } else {
                        lastSourceOffset.setDataOffset(event.getOffset());
                        LOG.trace("Event for {}.{} filtered out", event.getTable().getDatabase(), event.getTable().getName());
                     }
               }
            }

            this.handleErrorEventsListMetrics();
            if (LOG.isTraceEnabled()) {
               StringBuilder traceBuilder = new StringBuilder();
               traceBuilder.append("Next loop condition: ").append(recordCounter + " <? ").append(batchSize).append(" :: ").append(startTime).append(" + ").append(this.getConfig().maxWaitTime).append(" ** ").append(startTime + (long)this.getConfig().maxWaitTime).append(" >? ").append(System.currentTimeMillis()).append(" == ").append(recordCounter < batchSize && startTime + (long)this.getConfig().maxWaitTime > System.currentTimeMillis());
               LOG.trace(traceBuilder.toString());
            }
         }

         LOG.trace("Client position at the end of a batch {}:{}", this.client.getBinlogFilename(), this.client.getBinlogPosition());
         LOG.trace("Stored offset at the end of a batch: {}", lastSourceOffset);
         this.handleErrorEventsListMetrics();
         return lastSourceOffset;
      }
   }

   private Exception connectClientForMetaData(BinaryLogClient client, MySQLBinLogOffset lastSourceOffset) throws StageException {
      if (lastSourceOffset.isEmpty()) {
         return null;
      } else if (lastSourceOffset.getMetadataOffset() == null) {
         return null;
      } else {
         try {
            SourceOffset offset = null;
            offset = this.getDataSourceInitializer().getOffsetFactory().create(lastSourceOffset.getMetadataOffset().format());
            LOG.info("Moving client to offset (using metadata offset) {}", offset);
            offset.positionClient(client);
            this.consumer.setOffset(offset);
            client.setKeepAlive(this.getConfig().enableKeepAlive);
            if (this.getConfig().enableKeepAlive) {
               client.setKeepAliveInterval(this.getConfig().keepAliveInterval);
            }

            this.registerClientLifecycleListener();
            this.registerEventListener();
            client.connect(this.getConfig().connectTimeout);
            ((BinaryLogClientExtended)client).setConnectionType(MySQLBinLogConnectionType.FOR_METADATA);
            return null;
         } catch (TimeoutException | IOException var4) {
            if (!this.failureHandler.connectedOnce) {
               LOG.error(Errors.MYSQL_003.getMessage(), var4.toString(), var4);
               throw new StageException(Errors.MYSQL_003, new Object[]{var4.toString(), var4});
            } else {
               return var4;
            }
         }
      }
   }

   private Exception connectClientForData(BinaryLogClient client, MySQLBinLogOffset lastSourceOffset) throws StageException {
      try {
         SourceOffset offset;
         if (!lastSourceOffset.isEmpty() && lastSourceOffset.getDataOffset() != null) {
            offset = null;
            offset = this.getDataSourceInitializer().getOffsetFactory().create(lastSourceOffset.getDataOffset().format());
            LOG.info("Moving client to offset (using data offset) {}", offset);
            offset.positionClient(client);
            this.consumer.setOffset(offset);
         } else if (!StringUtils.isEmpty(this.getConfig().initialOffset)) {
            offset = this.getDataSourceInitializer().getOffsetFactory().create(this.getConfig().initialOffset);
            LOG.info("Moving client to offset (using data offset) {}", offset);
            offset.positionClient(client);
            this.consumer.setOffset(offset);
         } else if (this.getConfig().startFromBeginning) {
            if (this.isGtidEnabled()) {
               GtidSet purged = new GtidSet(Util.getServerGtidPurged(this.getDataSourceInitializer().getDataSource()));
               Iterator var4 = purged.getUUIDSets().iterator();

               while(var4.hasNext()) {
                  GtidSet.UUIDSet uuidSet = (GtidSet.UUIDSet)var4.next();
                  GtidSet.Interval last = null;

                  GtidSet.Interval interval;
                  for(Iterator var7 = uuidSet.getIntervals().iterator(); var7.hasNext(); last = interval) {
                     interval = (GtidSet.Interval)var7.next();
                  }

                  purged.add(String.format("%s:%s", uuidSet.getUUID(), last.getEnd()));
               }

               LOG.info("Skipping purged gtidset {}", purged);
               client.setGtidSet(purged.toString());
            } else {
               client.setBinlogFilename("");
            }
         } else if (this.isGtidEnabled()) {
            String executed = Util.getServerGtidExecuted(this.getDataSourceInitializer().getDataSource());
            String serverUUID = Util.getGlobalVariable(this.getDataSourceInitializer().getDataSource(), "server_uuid");
            GtidSet ex = new GtidSet(executed);
            Iterator var15 = ex.getUUIDSets().iterator();

            while(var15.hasNext()) {
               GtidSet.UUIDSet uuidSet = (GtidSet.UUIDSet)var15.next();
               if (uuidSet.getUUID().equals(serverUUID)) {
                  List intervals = new ArrayList(uuidSet.getIntervals());
                  GtidSet.Interval last = (GtidSet.Interval)intervals.get(intervals.size() - 1);
                  ex.add(String.format("%s:%d", serverUUID, last.getEnd()));
                  break;
               }
            }

            client.setGtidSet(ex.toString());
         }

         client.setKeepAlive(this.getConfig().enableKeepAlive);
         if (this.getConfig().enableKeepAlive) {
            client.setKeepAliveInterval(this.getConfig().keepAliveInterval);
         }

         this.registerClientLifecycleListener();
         this.registerEventListener();
         client.connect(this.getConfig().connectTimeout);
         ((BinaryLogClientExtended)client).setConnectionType(MySQLBinLogConnectionType.FOR_DATA);
         return null;
      } catch (TimeoutException | SQLException | IOException var10) {
         if (!this.failureHandler.connectedOnce) {
            LOG.error(Errors.MYSQL_003.getMessage(), var10.toString(), var10);
            throw new StageException(Errors.MYSQL_003, new Object[]{var10.toString(), var10});
         } else {
            return var10;
         }
      }
   }

   private void disconnectClient() throws IOException {
      if (this.eventBuffer != null) {
         this.eventBuffer.close();
      }

      this.client.disconnect();

      while(this.client != null && this.client.isConnected()) {
         this.sleepCurrentThread(1000);
      }

      if (this.eventBuffer != null) {
         this.eventBuffer.open();
      }

   }

   private boolean resetConnection() {
      if (this.failureHandler.forceDisconnect) {
         this.failureHandler.forceDisconnect = false;
         if (this.client != null) {
            try {
               this.eventBuffer.close();
               this.disconnectClient();
               this.eventBuffer.clear();
               this.client = null;
               LOG.info("Waiting {} milliseconds after a connection reset...", 5000);
               this.sleepCurrentThread(5000);
               return true;
            } catch (IOException var2) {
               throw new StageException(Errors.MYSQL_014, new Object[]{var2});
            }
         }
      }

      return false;
   }

   public void onConnectionFailure(BinaryLogClient client, Exception exception) {
      this.checkUnrecoverable(null);
      this.failureHandler.onConnectionFailure(client, exception);
      this.getMetrics().populateGauges(this.getContext(), this.getState());
   }

   private void registerClientLifecycleListener() {
      boolean alreadyRegistered = false;
      Iterator var2 = this.client.getLifecycleListeners().iterator();

      while(var2.hasNext()) {
         BinaryLogClient.LifecycleListener lifecycleListener = (BinaryLogClient.LifecycleListener)var2.next();
         if (lifecycleListener == this.listener) {
            alreadyRegistered = true;
            break;
         }
      }

      if (alreadyRegistered) {
         LOG.debug("LifeCycleListener already registered. Skipping registration.");
      } else {
         LOG.debug("LifeCycleListener not yet registered. Registering.");
         this.client.registerLifecycleListener(this.listener);
      }

   }

   private void registerEventListener() {
      boolean alreadyRegistered = false;
      Iterator var2 = this.client.getEventListeners().iterator();

      while(var2.hasNext()) {
         BinaryLogClient.EventListener eventListener = (BinaryLogClient.EventListener)var2.next();
         if (eventListener == this.consumer) {
            alreadyRegistered = true;
            break;
         }
      }

      if (alreadyRegistered) {
         LOG.debug("EventListener already registered. Skipping registration.");
      } else {
         LOG.debug("EventListener not yet registered. Registering.");
         this.client.registerEventListener(this.consumer);
      }

   }

   private void handleErrorEventsList() {
      this.failureHandler.trimErrorEventList();
      this.failureHandler.handleErrorEventsList();
      this.getMetrics().populateGauges(this.getContext(), this.getState());
   }

   private void handleErrorEventsListMetrics() {
      this.failureHandler.trimErrorEventList();
      this.getMetrics().populateGauges(this.getContext(), this.getState());
   }

   private void checkUnrecoverable(Exception exception) {
      if (this.failureHandler.isUnrecoverableException(exception)) {
         LOG.error("BinaryLogClient unrecoverable server error: {}", exception.getMessage(), exception);
         LOG.error("Client position while handling error: {}:{}", this.client.getBinlogFilename(), this.client.getBinlogPosition());
         this.dumpServerReplicationStatus();
      }

   }

   private void dumpServerReplicationStatus() {
      this.dumpQueryToLogs("show master status");
      this.dumpQueryToLogs("show slave status");
      this.dumpQueryToLogs("show binary logs");
   }

   private void dumpQueryToLogs(String query) {
      try {
         Connection connection = this.getDataSourceInitializer().getDataSource().getConnection();

         try {
            Statement statement = connection.createStatement();

            try {
               ResultSet rs = statement.executeQuery(query);

               try {
                  StringBuilder builder = new StringBuilder();
                  ResultSetMetaData metadata = rs.getMetaData();
                  LOG.error("Output of query: {}", query);
                  builder.append("\t\tColumns");
                  int rows = 1;

                  while(true) {
                     if (rows > metadata.getColumnCount()) {
                        LOG.error(builder.toString());
                        rows = 0;

                        while(rs.next()) {
                           ++rows;
                           builder = new StringBuilder();
                           builder.append("\t\tRow ").append(rows);

                           for(int i = 1; i <= metadata.getColumnCount(); ++i) {
                              builder.append(rs.getObject(i).toString());
                              builder.append(';');
                           }

                           LOG.error(builder.toString());
                        }

                        LOG.error("\t\tTotal number of rows: {}", rows);
                        break;
                     }

                     builder.append(metadata.getColumnName(rows));
                     builder.append(';');
                     ++rows;
                  }
               } catch (Throwable var12) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var11) {
                        var12.addSuppressed(var11);
                     }
                  }

                  throw var12;
               }

               if (rs != null) {
                  rs.close();
               }
            } catch (Throwable var13) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var10) {
                     var13.addSuppressed(var10);
                  }
               }

               throw var13;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var14) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var9) {
                  var14.addSuppressed(var9);
               }
            }

            throw var14;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (Throwable var15) {
         LOG.error("Got error while executing: {}", query, var15);
      }

   }

   private boolean isGtidEnabled() throws SQLException {
      try {
         return "ON".equals(Util.getGlobalVariable(this.getDataSourceInitializer().getDataSource(), "gtid_mode"));
      } catch (SQLException var2) {
         if (!this.failureHandler.connectedOnce) {
            throw Throwables.propagate(var2);
         } else {
            throw var2;
         }
      }
   }

   private void sleepCurrentThread(int milliseconds) {
      try {
         Thread.sleep((long)milliseconds);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }

   }

   private MySQLSourceFailureHandler getFailureHandler() {
      return this.failureHandler;
   }

   private void setFailureHandler(MySQLSourceFailureHandler failureHandler) {
      this.failureHandler = failureHandler;
   }

   private MySQLBinLogSourceState getState() {
      return this.state;
   }

   private void setState(MySQLBinLogSourceState state) {
      this.state = state;
   }

   private MySQLBinLogSourceMetrics getMetrics() {
      return this.metrics;
   }

   private void setMetrics(MySQLBinLogSourceMetrics metrics) {
      this.metrics = metrics;
   }

   @VisibleForTesting
   public DataSourceInitializer getDataSourceInitializer() {
      return this.dataSourceInitializer;
   }

   private class LifecycleListenerExtended implements BinaryLogClient.LifecycleListener {
      private LifecycleListenerExtended() {
      }

      public void onConnect(BinaryLogClient client) {
         MysqlSource.this.checkUnrecoverable(null);
         MysqlSource.this.failureHandler.onConnect(client);
         MysqlSource.this.getMetrics().populateGauges(MysqlSource.this.getContext(), MysqlSource.this.getState());
      }

      public void onCommunicationFailure(BinaryLogClient client, Exception exception) {
         MysqlSource.this.checkUnrecoverable(exception);
         MysqlSource.this.failureHandler.onCommunicationFailure(client, exception);
         MysqlSource.this.getMetrics().populateGauges(MysqlSource.this.getContext(), MysqlSource.this.getState());
      }

      public void onEventDeserializationFailure(BinaryLogClient client, Exception exception) {
         MysqlSource.this.checkUnrecoverable(exception);
         MysqlSource.this.failureHandler.onEventDeserializationFailure(client, exception);
         MysqlSource.this.getMetrics().populateGauges(MysqlSource.this.getContext(), MysqlSource.this.getState());
      }

      public void onDisconnect(BinaryLogClient client) {
         MysqlSource.LOG.debug(String.format("[Buffer Tracing] Disconnected from a connection established by %s", client == null ? "<?>" : ((BinaryLogClientExtended)client).getConnectionType().name()));
         MysqlSource.LOG.debug("[Buffer Tracing] Closing event buffer as client was disconnected...");
         MysqlSource.this.eventBuffer.close();
         MysqlSource.LOG.debug("[Buffer Tracing] Event buffer closed!");
         MysqlSource.LOG.debug(String.format("[Buffer Tracing] Clearing event buffer containing %d records not yet processed...", MysqlSource.this.eventBuffer.size()));
         MysqlSource.this.eventBuffer.clear();
         MysqlSource.LOG.debug("[Buffer Tracing] Event buffer cleared of records not yet processed!");
         MysqlSource.LOG.debug(String.format("[Buffer Tracing] Waiting %d milliseconds before reopening the event buffer...", 5000));
         MysqlSource.this.sleepCurrentThread(5000);
         MysqlSource.LOG.debug(String.format("[Buffer Tracing] Waiting %d milliseconds finished!", 5000));
         MysqlSource.LOG.debug("[Buffer Tracing] Reopening event buffer as client was disconnected...");
         MysqlSource.this.eventBuffer.open();
         MysqlSource.LOG.debug("[Buffer Tracing] Event buffer reopened!");
         MysqlSource.this.checkUnrecoverable(null);
         MysqlSource.this.failureHandler.onDisconnect(client);
         MysqlSource.this.getMetrics().populateGauges(MysqlSource.this.getContext(), MysqlSource.this.getState());
      }

      // $FF: synthetic method
      LifecycleListenerExtended(Object x1) {
         this();
      }
   }
}
