package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.OperationStamp;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.TransactionIdKey;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import plsql.plsqlParser;

public class BufferedTransactionsManager {
   private static final Logger LOG = LoggerFactory.getLogger(BufferedTransactionsManager.class);
   private BufferingValues bufferLocation;
   private File txnBufferLocation;
   private final Map<TransactionIdKey, TransactionInfo> bufferedRecords = new HashMap();
   private final AtomicLong cardinal = new AtomicLong(0L);
   private OperationStamp oldestExpired;

   public void setBufferLocation(BufferingValues bufferLocation) {
      this.bufferLocation = bufferLocation;
   }

   public void setTxnBufferLocation(File txnBufferLocation) {
      this.txnBufferLocation = txnBufferLocation;
   }

   public long getCardinal() {
      return this.cardinal.get();
   }

   public OperationStamp getOldestExpired() {
      return this.oldestExpired;
   }

   public int size() {
      return this.bufferedRecords.size();
   }

   public boolean containsKey(TransactionIdKey key) {
      return this.bufferedRecords.containsKey(key);
   }

   public TransactionInfo computeIfAbsent(TransactionIdKey key, LogMinerRecord logMnrRecord) {
      TransactionInfo transaction = (TransactionInfo)this.bufferedRecords.computeIfAbsent(key, (x) -> {
         x.setTxnStartScn(logMnrRecord.getScn());
         x.setTxnStartTime(logMnrRecord.getLocalDateTime());
         return this.createTransactionBuffer(key.getTxnId());
      });
      return transaction;
   }

   public TransactionInfo get(TransactionIdKey key) {
      return (TransactionInfo)this.bufferedRecords.get(key);
   }

   public TransactionInfo getOrDefault(TransactionIdKey key, HashQueue value) {
      return (TransactionInfo)this.bufferedRecords.getOrDefault(key, new TransactionInfo(this, value));
   }

   public TransactionInfo remove(TransactionIdKey key) {
      TransactionInfo removed = (TransactionInfo)this.bufferedRecords.remove(key);
      if (removed != null) {
         this.updateCardinal(-removed.size());
      }

      return removed;
   }

   public void closeAll() {
      this.bufferedRecords.forEach((x, y) -> {
         y.close();
      });
   }

   private TransactionInfo createTransactionBuffer(String txnId) {
      try {
         return new TransactionInfo(this, (HashQueue)(this.bufferLocation == BufferingValues.IN_MEMORY ? new InMemoryHashQueue() : new FileBackedHashQueue(new File(this.txnBufferLocation, txnId))));
      } catch (IOException var3) {
         LOG.error("Error while creating transaction buffer", var3);
         throw new RuntimeException(var3);
      }
   }

   public List expired(LocalDateTime startTime, OperationStamp recoveryOffset, OperationStamp initialOffset, long txnWindow, long logminerWindow) {
      List expired = new ArrayList();
      Iterator iterator = this.bufferedRecords.entrySet().iterator();

      while(iterator.hasNext()) {
         Map.Entry entry = (Map.Entry)iterator.next();
         if (this.expired(entry, startTime, recoveryOffset, initialOffset, txnWindow, logminerWindow)) {
            expired.add((TransactionIdKey)entry.getKey());
         }
      }

      return expired;
   }

   public OperationStamp computeOldestPending() {
      OperationStamp offsetOperation = new OperationStamp();
      Iterator iterator = this.bufferedRecords.keySet().iterator();

      while(true) {
         TransactionIdKey transactionIdKey;
         do {
            if (!iterator.hasNext()) {
               return offsetOperation;
            }

            transactionIdKey = (TransactionIdKey)iterator.next();
         } while(offsetOperation.isInitialized() && (!offsetOperation.isInitialized() || !transactionIdKey.getTxnStartTime().isBefore(offsetOperation.getTimestamp()) && (!transactionIdKey.getTxnStartTime().isEqual(offsetOperation.getTimestamp()) || transactionIdKey.getTxnStartScn().compareTo(offsetOperation.getScn()) != -1)));

         offsetOperation.setInitialized(true).setTransaction(transactionIdKey.getTxnId()).setScn(transactionIdKey.getTxnStartScn()).setTimestamp(transactionIdKey.getTxnStartTime());
      }
   }

   private boolean expired(Map.Entry entry, LocalDateTime startTime, OperationStamp recoveryOffset, OperationStamp initialOffset, long txnWindow, long logminerWindow) {
      boolean expired = false;
      LocalDateTime baseLocalDateTime;
      if (((TransactionInfo)entry.getValue()).getTxnLastTime() != null) {
         baseLocalDateTime = ((TransactionInfo)entry.getValue()).getTxnLastTime();
      } else if (((TransactionIdKey)entry.getKey()).getTxnStartTime() != null) {
         baseLocalDateTime = ((TransactionIdKey)entry.getKey()).getTxnStartTime();
      } else {
         baseLocalDateTime = LocalDateTime.now();
      }

      if (startTime != null && (((TransactionInfo)entry.getValue()).isEmpty() || ((TransactionInfo)entry.getValue()).peek().getSeq() == 1)) {
         if (recoveryOffset != null && recoveryOffset.isInitialized()) {
            if (baseLocalDateTime.isAfter(initialOffset.getTimestamp().plusSeconds(logminerWindow + txnWindow))) {
               expired = baseLocalDateTime.isBefore(startTime.minusSeconds(logminerWindow + txnWindow));
            } else {
               expired = baseLocalDateTime.isBefore(startTime.minusSeconds(2L * logminerWindow + txnWindow));
            }
         } else {
            expired = baseLocalDateTime.isBefore(startTime.minusSeconds(logminerWindow + txnWindow));
         }
      }

      return expired;
   }

   private void updateCardinal(int delta) {
      this.cardinal.set(this.cardinal.addAndGet((long)delta));
      if (this.cardinal.get() < 0L) {
         this.cardinal.set(0L);
      }

   }

   protected static class TransactionInfo {
      private final BufferedTransactionsManager bufferedTransactionsManager;
      private final HashQueue<RecordSequence> bufferedStatements;
      private final Multimap groupedBufferedStatements;
      private BigDecimal txnLastScn;
      private LocalDateTime txnLastTime;
      private final AtomicLong cardinal = new AtomicLong(0L);
      private final AtomicReference memory = new AtomicReference(new BigDecimal(0L));

      protected TransactionInfo(BufferedTransactionsManager bufferedTransactionsManager, HashQueue<RecordSequence> bufferedStatements) {
         this.bufferedTransactionsManager = bufferedTransactionsManager;
         this.bufferedStatements = bufferedStatements;
         this.groupedBufferedStatements = LinkedListMultimap.create();
         if (bufferedStatements != null) {
            bufferedStatements.forEach((statement) -> {
               this.groupedBufferedStatements.put(statement.getRowId(), statement);
            });
         }

      }

      public RecordSequence findOperationToRollback(String transaction, String rowId) {
         RecordSequence recordSequence = null;
         Collection result = this.groupedBufferedStatements.get(rowId);
         if (!result.isEmpty()) {
            Optional optional = result.stream().skip((long)(result.size() - 1)).findFirst();
            recordSequence = optional.isPresent() ? (RecordSequence)optional.get() : null;
         }

         return recordSequence;
      }

      public void removeOperationToRollback(RecordSequence recordSequence) {
         this.groupedBufferedStatements.get(recordSequence.getRowId()).remove(recordSequence);
      }

      public BigDecimal getTxnLastScn() {
         return this.txnLastScn;
      }

      public void setTxnLastScn(BigDecimal txnLastScn) {
         this.txnLastScn = txnLastScn;
      }

      public LocalDateTime getTxnLastTime() {
         return this.txnLastTime;
      }

      public void setTxnLastTime(LocalDateTime txnLastTime) {
         this.txnLastTime = txnLastTime;
      }

      public int size() {
         return this.bufferedStatements.size();
      }

      public boolean isEmpty() {
         return this.bufferedStatements.isEmpty();
      }

      protected boolean add(RecordSequence recordSequence) {
         boolean added = this.bufferedStatements.add(recordSequence);
         if (added) {
            this.groupedBufferedStatements.put(recordSequence.getRowId(), recordSequence);
            this.updateCardinal(1);
            this.bufferedTransactionsManager.updateCardinal(1);
         }

         return added;
      }

      protected boolean update(RecordSequence recordSequence) {
         return this.bufferedStatements.add(recordSequence);
      }

      protected boolean contains(RecordSequence recordSequence) {
         return this.bufferedStatements.contains(recordSequence);
      }

      protected RecordSequence peek() {
         return (RecordSequence)this.bufferedStatements.peek();
      }

      public RecordSequence tail() {
         return (RecordSequence)this.bufferedStatements.tail();
      }

      public RecordSequence remove() {
         RecordSequence removed = (RecordSequence)this.bufferedStatements.remove();
         if (removed != null) {
            this.groupedBufferedStatements.get(removed.getRowId()).remove(removed);
            this.updateCardinal(-1);
            this.bufferedTransactionsManager.updateCardinal(-1);
         }

         return removed;
      }

      public Iterator iterator() {
         return new ObservedIterator();
      }

      public void removeProcessedRecords(int sequenceNumber) {
         Iterator recordSequenceIterator = this.iterator();

         while(recordSequenceIterator.hasNext() && ((RecordSequence)recordSequenceIterator.next()).getSeq() <= sequenceNumber) {
            recordSequenceIterator.remove();
         }

      }

      public void completeInserts() {
         this.bufferedStatements.completeInserts();
      }

      public void clear() {
         int size = this.bufferedStatements.size();
         this.bufferedStatements.clear();
         this.groupedBufferedStatements.clear();
         this.updateMemory(((BigDecimal)this.memory.get()).negate());
         this.updateCardinal(-size);
         this.bufferedTransactionsManager.updateCardinal(-size);
      }

      public void close() {
         int size = this.bufferedStatements.size();
         this.bufferedStatements.close();
         this.groupedBufferedStatements.clear();
         this.updateMemory(((BigDecimal)this.memory.get()).negate());
         this.updateCardinal(-size);
         this.bufferedTransactionsManager.updateCardinal(-size);
      }

      private void updateMemory(BigDecimal delta) {
         this.memory.set(((BigDecimal)this.memory.get()).add(delta));
         if (((BigDecimal)this.memory.get()).compareTo(BigDecimal.ZERO) < 0) {
            this.memory.set(BigDecimal.ZERO);
         }

      }

      private void updateCardinal(int delta) {
         this.cardinal.set(this.cardinal.addAndGet((long)delta));
         if (this.cardinal.get() < 0L) {
            this.cardinal.set(0L);
         }

      }

      private class ObservedIterator implements Iterator {
         private Iterator underlyingIterator;
         private RecordSequence current;

         private ObservedIterator() {
            this.underlyingIterator = TransactionInfo.this.bufferedStatements.iterator();
            this.current = null;
         }

         public boolean hasNext() {
            return this.underlyingIterator.hasNext();
         }

         public RecordSequence next() {
            this.current = (RecordSequence)this.underlyingIterator.next();
            return this.current;
         }

         public void remove() {
            this.underlyingIterator.remove();
            if (this.current != null) {
               TransactionInfo.this.groupedBufferedStatements.get(this.current.getRowId()).remove(this.current);
               TransactionInfo.this.updateCardinal(-1);
               TransactionInfo.this.bufferedTransactionsManager.updateCardinal(-1);
               this.current = null;
            }

         }

         // $FF: synthetic method
         ObservedIterator(Object x1) {
            this();
         }
      }
   }
}
