package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.github.shyiko.mysql.binlog.event.DeleteRowsEventData;
import com.github.shyiko.mysql.binlog.event.Event;
import com.github.shyiko.mysql.binlog.event.EventHeaderV4;
import com.github.shyiko.mysql.binlog.event.EventType;
import com.github.shyiko.mysql.binlog.event.GtidEventData;
import com.github.shyiko.mysql.binlog.event.QueryEventData;
import com.github.shyiko.mysql.binlog.event.TableMapEventData;
import com.github.shyiko.mysql.binlog.event.UpdateRowsEventData;
import com.github.shyiko.mysql.binlog.event.WriteRowsEventData;
import com.google.common.base.Optional;
import com.streamsets.pipeline.stage.origin.mysql.offset.SourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.gtid.BinLogGtidSourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.offset.position.BinLogPositionSourceOffset;
import com.streamsets.pipeline.stage.origin.mysql.schema.DatabaseAndTable;
import com.streamsets.pipeline.stage.origin.mysql.schema.ExtendedDatabaseAndTable;
import com.streamsets.pipeline.stage.origin.mysql.schema.Table;
import com.streamsets.pipeline.stage.origin.mysql.schema.TableWithoutColumnsNames;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BinaryLogConsumer implements BinaryLogClient.EventListener {
   private static final Logger LOG = LoggerFactory.getLogger(BinaryLogConsumer.class);
   private final MysqlSchemaRepository schemaRepository;
   private final Map tableMapping = new HashMap();
   private final EventBuffer eventBuffer;
   private final BinaryLogClient client;
   private String currentGtidSet;
   private String currentTxGtid;
   private int currentTxEventSeqNo;
   private String currentBinLogFileName;
   private SourceOffset currentOffset;

   public BinaryLogConsumer(MysqlSchemaRepository schemaRepository, EventBuffer eventBuffer, BinaryLogClient client) {
      this.schemaRepository = schemaRepository;
      this.eventBuffer = eventBuffer;
      this.client = client;
   }

   public void setOffset(SourceOffset offset) {
      this.currentOffset = offset;
   }

   public void onEvent(Event event) {
      LOG.trace("Received event {}", event);
      EventType eventType = event.getHeader().getEventType();
      this.currentBinLogFileName = this.client.getBinlogFilename();
      switch (eventType) {
         case TABLE_MAP:
            this.handleTableMappingEvent(event);
            break;
         case PRE_GA_WRITE_ROWS:
         case WRITE_ROWS:
         case EXT_WRITE_ROWS:
            this.handleRowEvent(event, ((WriteRowsEventData)event.getData()).getTableId());
            break;
         case PRE_GA_UPDATE_ROWS:
         case UPDATE_ROWS:
         case EXT_UPDATE_ROWS:
            this.handleRowEvent(event, ((UpdateRowsEventData)event.getData()).getTableId());
            break;
         case PRE_GA_DELETE_ROWS:
         case DELETE_ROWS:
         case EXT_DELETE_ROWS:
            this.handleRowEvent(event, ((DeleteRowsEventData)event.getData()).getTableId());
            break;
         case QUERY:
            QueryEventData queryEventData = (QueryEventData)event.getData();
            String query = queryEventData.getSql();
            if (isCommit(query)) {
               this.finishTx();
            } else if (isSchemaChangeQuery(query)) {
               this.schemaRepository.evictAll();
            }
            break;
         case XID:
            this.finishTx();
            break;
         case GTID:
            GtidEventData eventData = (GtidEventData)event.getData();
            this.currentGtidSet = this.client.getGtidSet();
            this.currentTxGtid = eventData.getGtid();
            this.currentTxEventSeqNo = 0;
            LOG.trace("Started new transaction with gtid: {} & gtidset: {}", this.currentTxGtid, this.currentGtidSet);
      }

   }

   private void finishTx() {
      if (this.isGtidEnabled()) {
         String nextGtidSet = this.client.getGtidSet();
         if (this.currentOffset != null) {
            this.currentOffset = ((BinLogGtidSourceOffset)this.currentOffset).finishTransaction(this.currentTxGtid).withGtidSet(nextGtidSet);
         }

         LOG.trace("Finished tx {}. Current offset: {}", this.currentTxGtid, this.currentOffset);
      }

   }

   private void handleTableMappingEvent(Event event) {
      LOG.trace("New table mapping event, current offset: {}, event: {}", this.currentOffset, event);
      TableMapEventData eventData = (TableMapEventData)event.getData();
      DatabaseAndTable databaseAndTable = new DatabaseAndTable(eventData.getDatabase(), eventData.getTable(), eventData.getTableId());
      this.tableMapping.put(eventData.getTableId(), databaseAndTable);
      Optional tableOpt = this.schemaRepository.getTable(new ExtendedDatabaseAndTable(databaseAndTable, eventData));
      SourceOffset metadataCurrentOffset = null;
      if (this.currentOffset instanceof BinLogGtidSourceOffset) {
         metadataCurrentOffset = ((BinLogGtidSourceOffset)this.currentOffset).withIncompleteTransaction(this.currentTxGtid, (long)this.currentTxEventSeqNo).withGtidSet(this.currentGtidSet);
      } else {
         metadataCurrentOffset = this.createActualOffset(event);
      }

      EnrichedEvent enrichedEvent = new EnrichedEvent(event, null, (SourceOffset)metadataCurrentOffset);
      if (!this.eventBuffer.put(enrichedEvent)) {
         LOG.error("Error adding table mapping event to buffer. Closing event buffer and disconnecting client.");
         this.eventBuffer.close();

         try {
            this.client.disconnect();
         } catch (IOException var8) {
            LOG.error("Error disconnecting client: {}", var8.getMessage(), var8);
         }
      }

   }

   private void handleRowEvent(Event event, long tableId) {
      LOG.trace("New row event, current offset: {}, event: {}", this.currentOffset, event);
      ++this.currentTxEventSeqNo;
      if (this.currentOffset instanceof BinLogGtidSourceOffset) {
         if (((BinLogGtidSourceOffset)this.currentOffset).incompleteTransactionsContain(this.currentTxGtid, (long)this.currentTxEventSeqNo)) {
            LOG.info("Skipping row event gtid {}, seqNo {}", this.currentTxGtid, this.currentTxEventSeqNo);
            return;
         }

         this.currentOffset = ((BinLogGtidSourceOffset)this.currentOffset).withIncompleteTransaction(this.currentTxGtid, (long)this.currentTxEventSeqNo).withGtidSet(this.currentGtidSet);
      } else {
         this.currentOffset = this.createOffset(event);
      }

      DatabaseAndTable tableName = (DatabaseAndTable)this.tableMapping.get(tableId);
      Optional tableOpt = this.schemaRepository.getTable(new ExtendedDatabaseAndTable(tableName, null));
      Object table;
      if (tableOpt.isPresent()) {
         table = (Table)tableOpt.get();
      } else {
         LOG.error(Errors.MYSQL_002.getMessage(), tableName.getDatabase(), tableName.getTable());
         table = new TableWithoutColumnsNames(tableName.getDatabase(), tableName.getTable());
      }

      EnrichedEvent enrichedEvent = new EnrichedEvent(event, (Table)table, this.currentOffset);
      if (!this.eventBuffer.put(enrichedEvent)) {
         LOG.error("Error adding event to buffer. Closing event buffer and disconnecting client.");
         this.eventBuffer.close();

         try {
            this.client.disconnect();
         } catch (IOException var9) {
            LOG.error("Error disconnecting client: {}", var9.getMessage(), var9);
         }
      }

   }

   private boolean isGtidEnabled() {
      return this.currentTxGtid != null;
   }

   private SourceOffset createOffset(Event event) {
      return (SourceOffset)(this.isGtidEnabled() ? (new BinLogGtidSourceOffset(this.currentGtidSet)).withIncompleteTransaction(this.currentTxGtid, (long)this.currentTxEventSeqNo) : new BinLogPositionSourceOffset(this.currentBinLogFileName, ((EventHeaderV4)event.getHeader()).getNextPosition()));
   }

   private SourceOffset createActualOffset(Event event) {
      return (SourceOffset)(this.isGtidEnabled() ? (new BinLogGtidSourceOffset(this.currentGtidSet)).withIncompleteTransaction(this.currentTxGtid, (long)this.currentTxEventSeqNo) : new BinLogPositionSourceOffset(this.currentBinLogFileName, ((EventHeaderV4)event.getHeader()).getPosition()));
   }

   private static boolean isCommit(String sql) {
      return "COMMIT".equals(sql);
   }

   private static boolean isSchemaChangeQuery(String sql) {
      Matcher sqlMatcher = MySQLBinLogConstants.COMMENT_REGULAR_PATTERN.matcher(sql);
      String query = sqlMatcher.replaceAll("").toLowerCase().trim();
      query = query.replaceAll(" {2,}", " ");
      return query.startsWith("alter table") || query.startsWith("alter ignore table") || query.startsWith("drop table");
   }
}
