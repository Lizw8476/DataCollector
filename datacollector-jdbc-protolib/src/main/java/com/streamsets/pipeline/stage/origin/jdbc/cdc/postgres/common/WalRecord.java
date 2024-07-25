package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.PostgresqlErrors;
import com.streamsets.pipeline.lib.util.JsonUtil;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.DecoderValues;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WalRecord {
   private static final Logger LOG = LoggerFactory.getLogger(WalRecord.class);
   private final ByteBuffer buffer;
   private final LogSequenceNumberWrapper lsn;
   private final DecoderValues decoder;
   private final RecordContentsValues recordContents;
   private final Wal2JsonFormatValues wal2jsonFormat;
   private Field field;
   private WalRecordType type;
   private boolean fieldMapped;

   public WalRecord(ByteBuffer buffer, LogSequenceNumberWrapper lsn, DecoderValues decoder, RecordContentsValues recordContents, Wal2JsonFormatValues wal2jsonFormat) {
      this.buffer = buffer;
      this.lsn = lsn;
      this.recordContents = recordContents;
      this.wal2jsonFormat = wal2jsonFormat;
      this.decoder = decoder;
      this.field = null;
      this.fieldMapped = false;
   }

   public WalRecord(WalRecord record, Field changes) {
      this.buffer = record.getBuffer();
      this.lsn = record.getLsn();
      this.decoder = record.getDecoder();
      this.recordContents = record.getRecordContents();
      this.wal2jsonFormat = record.getWal2jsonFormat();
      this.field = record.getField();
      this.fieldMapped = true;
      this.setChanges(changes);
   }

   public ByteBuffer getBuffer() {
      return this.buffer;
   }

   public LogSequenceNumberWrapper getLsn() {
      return this.lsn;
   }

   public DecoderValues getDecoder() {
      return this.decoder;
   }

   public RecordContentsValues getRecordContents() {
      return this.recordContents;
   }

   public Wal2JsonFormatValues getWal2jsonFormat() {
      return this.wal2jsonFormat;
   }

   public String getLsnAsString() {
      return this.lsn.getAsString();
   }

   private void setChanges(Field entry) {
      Map valueAsMap = this.getField().getValueAsMap();
      if (valueAsMap != null) {
         valueAsMap.replace("change", entry);
      }

   }

   public Field getField() {
      switch (this.wal2jsonFormat) {
         case TRANSACTION:
         case OPERATION:
            this.getFieldFromDocument();
            break;
         case CHUNKED_TRANSACTION:
            this.getFieldFromFragment();
      }

      return this.field;
   }

   private Field getFieldFromDocument() {
      if (!this.fieldMapped) {
         if (this.decoder == null) {
            throw new StageException(PostgresqlErrors.POSTGRES_02, new Object[0]);
         }

         if (!this.decoder.equals(DecoderValues.WAL2JSON)) {
            throw new StageException(PostgresqlErrors.POSTGRES_01, new Object[]{this.decoder});
         }

         try {
            ObjectMapper mapper = new ObjectMapper();
            ObjectReader reader = mapper.reader();
            JsonNode json = reader.readTree(this.bufferToString());
            this.field = JsonUtil.jsonToField(mapper.convertValue(json, Map.class));
            this.fieldMapped = true;
         } catch (IOException var5) {
            Throwable cause = var5.getCause();
            String info = cause != null ? var5.getMessage() + " - " + cause.getMessage() : var5.getMessage();
            LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_00, var5, new Object[]{info}));
            throw new StageException(PostgresqlErrors.POSTGRES_00, new Object[]{info});
         }
      }

      return this.field;
   }

   private Field getFieldFromFragment() {
      if (!this.fieldMapped) {
         if (this.decoder == null) {
            throw new StageException(PostgresqlErrors.POSTGRES_02, new Object[0]);
         }

         if (!this.decoder.equals(DecoderValues.WAL2JSON)) {
            throw new StageException(PostgresqlErrors.POSTGRES_01, new Object[]{this.decoder});
         }

         String chunk;
         try {
            ObjectMapper mapper = new ObjectMapper();
            ObjectReader reader = mapper.reader();
            chunk = this.bufferToString();
            JsonNode json;
            if (chunk.startsWith("{\"xid\":")) {
               this.setType(WalRecordType.TRANSACTION_BEGIN);
               json = reader.readTree(chunk + "]}");
            } else if (chunk.startsWith("{\"kind\"")) {
               this.setType(WalRecordType.OPERATION);
               json = reader.readTree(chunk);
            } else if (chunk.startsWith(",{\"kind\"")) {
               this.setType(WalRecordType.OPERATION);
               json = reader.readTree(chunk.substring(1));
            } else if (chunk.startsWith("]}")) {
               this.setType(WalRecordType.TRANSACTION_END);
               json = null;
            } else {
               json = null;
            }

            if (json != null) {
               this.field = JsonUtil.jsonToField(mapper.convertValue(json, Map.class));
               this.fieldMapped = true;
            }
         } catch (IOException var5) {
            Throwable cause = var5.getCause();
            chunk = cause != null ? var5.getMessage() + " - " + cause.getMessage() : var5.getMessage();
            LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_00, var5, new Object[]{chunk}));
            throw new StageException(PostgresqlErrors.POSTGRES_00, new Object[]{chunk});
         }
      }

      return this.field;
   }

   private Field getFieldFromOperation() {
      return this.field;
   }

   public WalRecordType getType() {
      return this.type;
   }

   private void setType(WalRecordType type) {
      this.type = type;
   }

   private Field getEntryFromField(String key) {
      Map valueAsMap = this.getField() == null ? new HashMap() : this.getField().getValueAsMap();
      return (Field)((Map)valueAsMap).get(key);
   }

   public String getXid() {
      Field entry = this.getEntryFromField("xid");
      if (entry == null) {
         throw new StageException(PostgresqlErrors.POSTGRES_03, new Object[]{this.field, "xid"});
      } else {
         return entry.getValueAsString();
      }
   }

   public String getNextLSN() {
      Field entry = this.getEntryFromField("nextlsn");
      if (entry == null) {
         throw new StageException(PostgresqlErrors.POSTGRES_03, new Object[]{this.field, "nextlsn"});
      } else {
         return entry.getValueAsString();
      }
   }

   public String getTimestamp() {
      Field entry = this.getEntryFromField("timestamp");
      if (entry == null) {
         throw new StageException(PostgresqlErrors.POSTGRES_03, new Object[]{this.field, "timestamp"});
      } else {
         return entry.getValueAsString();
      }
   }

   public List getChanges() {
      Field entry = this.getEntryFromField("change");
      if (entry == null) {
         throw new StageException(PostgresqlErrors.POSTGRES_03, new Object[]{this.field, "change"});
      } else {
         return entry.getValueAsList();
      }
   }

   private String bufferToString() {
      int offset = this.buffer.arrayOffset();
      byte[] source = this.buffer.array();
      int length = source.length - offset;
      return new String(source, offset, length);
   }

   public List toRecordList(RecordsBuilder builder) {
      return builder.createRecords(this);
   }

   public String toString() {
      return "buffer -> " + this.bufferToString() + " :: " + "lsn -> " + this.lsn.getAsString();
   }

   public static String getTypeFromChangeMap(Map change) {
      return ((Field)change.get("kind")).getValueAsString();
   }

   public static String getSchemaFromChangeMap(Map change) {
      return ((Field)change.get("schema")).getValueAsString();
   }

   public static String getTableFromChangeMap(Map change) {
      return ((Field)change.get("table")).getValueAsString();
   }
}
