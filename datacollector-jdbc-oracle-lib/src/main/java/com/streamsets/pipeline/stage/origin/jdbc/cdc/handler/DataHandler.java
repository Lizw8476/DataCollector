package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.BatchContextWrapper;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.delver.DelverEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessage;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public abstract class DataHandler {
   private final OracleCDCOriginRealm realm;
   private final AtomicLong signal = new AtomicLong();
   private BatchContextWrapper batchContextWrapper;
   private OracleCDCOriginOffset batchOffset;
   private final AtomicLong batchSize = new AtomicLong();
   private final AtomicLong recordId = new AtomicLong();
   private final AtomicLong recordCount = new AtomicLong();
   private final AtomicReference recordDatabase = new AtomicReference();
   private final AtomicReference recordDatabaseInstant = new AtomicReference();
   private final AtomicReference recordServerInstant = new AtomicReference();
   private final AtomicReference transactionRecordDatabase = new AtomicReference();
   private final AtomicReference transactionRecordDatabaseInstant = new AtomicReference();
   private final AtomicReference transactionRecordServerInstant = new AtomicReference();
   private final AtomicReference currentDatabaseTimeZone = new AtomicReference(TimeZone.getDefault());
   private final AtomicReference currentDatabaseOracleCharacterSet = new AtomicReference();
   private final AtomicReference currentDatabaseOracleNationalCharacterSet = new AtomicReference();
   private final AtomicReference currentDatabaseJavaCharacterSet = new AtomicReference();
   private final AtomicReference currentDatabaseJavaNationalCharacterSet = new AtomicReference();

   public DataHandler(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.setup();
   }

   public abstract void setup();

   public abstract void prepare();

   public abstract List init();

   public abstract Map offsetParameters();

   public abstract void teardown();

   public abstract Future delve(DelverEventHandler var1);

   public abstract Future interpret();

   public abstract void read(ReaderEnvelope var1, long var2, boolean var4, ReaderEventHandler var5);

   public abstract void merge(MergerEnvelope var1, long var2, boolean var4, MergerEventHandler var5);

   public abstract void write(WriterEnvelope var1, long var2, boolean var4, WriterEventHandler var5);

   public abstract void send(SenderEnvelope var1, long var2, boolean var4, SenderEventHandler var5);

   public abstract void buildReaderMessage(ReaderEnvelope var1, long var2, ReaderMessage var4);

   public abstract void buildMergerMessage(MergerEnvelope var1, long var2, MergerMessage var4);

   public abstract void buildWriterMessage(WriterEnvelope var1, long var2, WriterMessage var4);

   public abstract void buildSenderMessage(SenderEnvelope var1, long var2, SenderMessage var4);

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public AtomicLong getSignal() {
      return this.signal;
   }

   public BatchContextWrapper getBatchContextWrapper() {
      return this.batchContextWrapper;
   }

   public void setBatchContextWrapper(BatchContextWrapper batchContextWrapper) {
      this.batchContextWrapper = batchContextWrapper;
   }

   public OracleCDCOriginOffset getBatchOffset() {
      return this.batchOffset;
   }

   public void setBatchOffset(OracleCDCOriginOffset batchOffset) {
      this.batchOffset = batchOffset;
   }

   public AtomicLong getBatchSize() {
      return this.batchSize;
   }

   public AtomicLong getRecordId() {
      return this.recordId;
   }

   public AtomicLong getRecordCount() {
      return this.recordCount;
   }

   public AtomicReference getRecordDatabase() {
      return this.recordDatabase;
   }

   public AtomicReference getRecordDatabaseInstant() {
      return this.recordDatabaseInstant;
   }

   public AtomicReference getRecordServerInstant() {
      return this.recordServerInstant;
   }

   public AtomicReference getTransactionRecordDatabase() {
      return this.transactionRecordDatabase;
   }

   public AtomicReference getTransactionRecordDatabaseInstant() {
      return this.transactionRecordDatabaseInstant;
   }

   public AtomicReference getTransactionRecordServerInstant() {
      return this.transactionRecordServerInstant;
   }

   public AtomicReference getCurrentDatabaseTimeZone() {
      return this.currentDatabaseTimeZone;
   }

   public AtomicReference getCurrentDatabaseOracleCharacterSet() {
      return this.currentDatabaseOracleCharacterSet;
   }

   public AtomicReference getCurrentDatabaseOracleNationalCharacterSet() {
      return this.currentDatabaseOracleNationalCharacterSet;
   }

   public AtomicReference getCurrentDatabaseJavaCharacterSet() {
      return this.currentDatabaseJavaCharacterSet;
   }

   public AtomicReference getCurrentDatabaseJavaNationalCharacterSet() {
      return this.currentDatabaseJavaNationalCharacterSet;
   }

   public TimeZone getDatabaseTimeZone() {
      return (TimeZone)this.currentDatabaseTimeZone.get();
   }

   public Charset getDatabaseJavaCharacterSet() {
      return (Charset)this.currentDatabaseJavaCharacterSet.get();
   }

   public Charset getDatabaseJavaNationalCharacterSet() {
      return (Charset)this.currentDatabaseJavaNationalCharacterSet.get();
   }
}
