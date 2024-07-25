package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.transaction;

import com.googlecode.cqengine.ConcurrentIndexedCollection;
import com.googlecode.cqengine.IndexedCollection;
import com.googlecode.cqengine.index.navigable.NavigableIndex;
import com.googlecode.cqengine.query.Query;
import com.googlecode.cqengine.query.QueryFactory;
import com.googlecode.cqengine.resultset.ResultSet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.LogMinerRecord;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Operation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Transaction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class TransactionMediator {
   private final OracleCDCOriginRealm realm;
   private final Map transactionsLog;
   private final Map transactionsBlog;
   private final List transactionsSaga;
   private final IndexedCollection transactionsClock;
   private Transaction oldestTransaction;

   public TransactionMediator(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.transactionsLog = new LinkedHashMap();
      this.transactionsBlog = new LinkedHashMap();
      this.transactionsSaga = new LinkedList();
      this.transactionsClock = new ConcurrentIndexedCollection();
   }

   public void addTransaction(Transaction transaction, LogMinerRecord record) {
      if (!this.transactionsLog.containsKey(transaction.getIdentifier()) && !this.transactionsLog.containsKey(transaction.getEdgeIdentifier())) {
         this.transactionsLog.put(transaction.getIdentifier(), transaction);
         if (this.transactionsBlog.containsKey(transaction.getEdgeIdentifier())) {
            LogVault.warn(OracleCDCOriginError.ORACLE_CDC_1182.getMessage(), transaction, record, this.transactionsBlog.get(transaction.getIdentifier()));
         }

         this.transactionsBlog.put(transaction.getEdgeIdentifier(), transaction.getIdentifier());
         this.transactionsSaga.add(transaction);
         this.transactionsClock.add(transaction);
         this.updateOldestTransactionOnAdd(transaction);
         transaction.setOffset(record.getRow().toOffset(this.realm, this.getOldestTransaction(transaction)));
      } else if (this.transactionsLog.containsKey(transaction.getEdgeIdentifier())) {
         LogVault.trace((String)"Transaction Selector - Received magic transaction before original transaction: {} - {} ", (Object)record, (Object)transaction);
      }

   }

   public void removeTransaction(Transaction transaction) {
      this.transactionsLog.remove(transaction.getIdentifier());
      this.transactionsLog.remove(transaction.getEdgeIdentifier());
      this.transactionsBlog.remove(transaction.getEdgeIdentifier());
      this.transactionsSaga.remove(transaction);
      this.transactionsClock.remove(transaction);
      this.updateOldestTransactionOnRemove(transaction);
   }

   public void evictTransaction(Transaction transaction) {
      this.transactionsSaga.remove(transaction);
      this.updateOldestTransactionOnEvict(transaction);
   }

   public void destroyTransaction(Transaction transaction) {
      this.transactionsClock.remove(transaction);
      this.updateOldestTransactionOnDestroy(transaction);
   }

   public void updateTransaction(Transaction transaction) {
   }

   private void updateOldestTransactionOnAdd(Transaction transaction) {
      this.oldestTransaction = this.oldestTransaction != null ? this.oldestTransaction : transaction;
   }

   private void updateOldestTransactionOnRemove(Transaction transaction) {
      this.oldestTransaction = this.transactionsSaga.isEmpty() ? null : (Transaction)this.transactionsSaga.get(0);
   }

   private void updateOldestTransactionOnEvict(Transaction transaction) {
      this.updateOldestTransactionOnRemove(transaction);
   }

   private void updateOldestTransactionOnDestroy(Transaction transaction) {
      this.updateOldestTransactionOnRemove(transaction);
   }

   public void addClockIndexes() {
      this.transactionsClock.addIndex(NavigableIndex.onAttribute(Transaction.START_MILLISECONDS));
      this.transactionsClock.addIndex(NavigableIndex.onAttribute(Transaction.LAST_MILLISECONDS));
   }

   public void removeClockIndexes() {
      this.transactionsClock.removeIndex(NavigableIndex.onAttribute(Transaction.START_MILLISECONDS));
      this.transactionsClock.removeIndex(NavigableIndex.onAttribute(Transaction.LAST_MILLISECONDS));
   }

   public ResultSet expireByTransaction(long transactionSpan) {
      Query query = QueryFactory.lessThanOrEqualTo(Transaction.START_MILLISECONDS, transactionSpan);
      return this.transactionsClock.retrieve(query);
   }

   public ResultSet expireByOperation(long operationSpan) {
      Query query = QueryFactory.lessThanOrEqualTo(Transaction.LAST_MILLISECONDS, operationSpan);
      return this.transactionsClock.retrieve(query);
   }

   public Transaction findTransaction(String transaction) {
      return (Transaction)this.transactionsLog.get(transaction);
   }

   public Transaction lookupTransaction(LogMinerRecord record) {
      return this.findTransaction(record.getRow().getTransaction());
   }

   public Transaction discoverTransaction(LogMinerRecord record) {
      Transaction transaction = this.lookupTransaction(record);
      if (transaction == null) {
         String identifier;
         String edgeIdentifier;
         if (record.getRow().getTransactionSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) == 0) {
            edgeIdentifier = String.format("%s.%s.%s", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString(), record.getRow().getTransactionSqn().toPlainString());
            identifier = (String)this.transactionsBlog.get(edgeIdentifier);
            if (identifier != null) {
               transaction = this.findTransaction(identifier);
               if (transaction.getSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) != 0 && record.getRow().getTransactionSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) != 0 && transaction.getSqn().compareTo(record.getRow().getTransactionSqn()) != 0) {
                  transaction = null;
                  LogVault.debug((LogVault)LogVault.$transaction, (String)"Transaction Selector - Discarding original transaction as none of them is magic: {} - {} ", (Object)transaction, (Object)record);
               } else {
                  LogVault.info((String)"Transaction Selector - Switching from magic transaction to original transaction: {} - {} ", (Object)transaction, (Object)record);
               }
            } else {
               transaction = null;
               LogVault.trace((String)"Transaction Selector - Picking no original transaction from magic transaction: {} - {} ", (Object)transaction, (Object)record);
            }
         } else {
            edgeIdentifier = String.format("%s.%s.%s", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString(), OracleConstants.MAGIC_XIDSQN_NUMBER);
            identifier = (String)this.transactionsBlog.get(edgeIdentifier);
            if (identifier != null) {
               transaction = this.findTransaction(identifier);
               if (transaction.getSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) == 0) {
                  LogVault.info((LogVault)LogVault.$transaction, (String)"Transaction Selector - Relocating magic transaction with original transaction: {} - {} ", (Object)transaction, (Object)record);
                  this.relocateTransaction(transaction, record);
                  transaction = this.findTransaction(transaction.getIdentifier());
               } else if (transaction.getSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) != 0 && record.getRow().getTransactionSqn().compareTo(OracleConstants.MAGIC_XIDSQN_NUMBER) != 0 && transaction.getSqn().compareTo(record.getRow().getTransactionSqn()) != 0) {
                  transaction = null;
                  LogVault.debug((LogVault)LogVault.$transaction, (String)"Transaction Selector - Discarding magic transaction as none of them is magic: {} - {} ", (Object)transaction, (Object)record);
               } else {
                  LogVault.info((String)"Transaction Selector - Switching from original transaction to magic transaction: {} - {} ", (Object)transaction, (Object)record);
               }
            } else {
               transaction = null;
               LogVault.trace((String)"Transaction Selector - Picking no magic transaction from original transaction: {} - {} ", (Object)transaction, (Object)record);
            }
         }
      } else {
         LogVault.debug((String)"Transaction Selector - Picking existing original transaction: {} - {} ", (Object)transaction, (Object)record);
      }

      return transaction;
   }

   public void relocateTransaction(Transaction transaction, LogMinerRecord record) {
      LogVault.debug((LogVault)LogVault.$transaction, (String)"Transaction Selector - Relocating magic transaction as original transaction is now available: {} - {} ", (Object)transaction, (Object)record);
      this.transactionsLog.remove(transaction.getIdentifier());
      this.transactionsLog.remove(transaction.getEdgeIdentifier());
      this.transactionsBlog.remove(transaction.getEdgeIdentifier());
      Transaction originalTransaction = new Transaction(this.realm, record);
      transaction.relocate(originalTransaction);
      this.transactionsLog.put(originalTransaction.getIdentifier(), transaction);
      this.transactionsBlog.put(originalTransaction.getEdgeIdentifier(), originalTransaction.getIdentifier());
   }

   public Operation lookupOperation(Transaction transaction, LogMinerRecord record) {
      return transaction.lookupOperation(record);
   }

   public Transaction getOldestTransaction(Transaction transaction) {
      Transaction oldest = null;
      if (this.oldestTransaction == null || !this.oldestTransaction.getIdentifier().equals(transaction.getIdentifier())) {
         oldest = this.oldestTransaction;
      }

      return oldest;
   }

   public Transaction getOldestTransaction() {
      return this.oldestTransaction;
   }

   public void dumpTransactions(OracleCDCOriginError error, LogMinerRecord record) {
      LogVault.error((String)"Dumping transaction segment due to raised error {} on record < {}> ...", (Object)error, (Object)record);
      this.transactionsLog.forEach((identifier, transaction) -> {
         if (identifier.equals(record.getRow().getTransaction())) {
            LogVault.error((String)"Dumping global transaction < {} > ...", (Object)transaction);
            this.dumpTransaction(transaction);
            LogVault.error((String)"Dump of global transaction finished.", (Object)transaction);
         } else {
            String shortIdentifier = String.format("%s.%s", record.getRow().getTransactionUsn().toPlainString(), record.getRow().getTransactionSlt().toPlainString());
            if (shortIdentifier.equals(transaction.getShortIdentifier())) {
               LogVault.error((String)"Dumping partial transaction < {} > ...", (Object)transaction);
               this.dumpTransaction(transaction);
               LogVault.error((String)"Dump of partial transaction finished.", (Object)transaction);
            } else {
               transaction.stream().forEach((operation) -> {
                  if (record.getRow().getRowId() != null && operation.getRecord().getRow().getRowId() != null && record.getRow().getRowId().equals(operation.getRecord().getRow().getRowId())) {
                     LogVault.error((String)"Dumping local transaction < {} > ...", (Object)transaction);
                     this.dumpTransaction(transaction);
                     LogVault.error((String)"Dump of local transaction finished.", (Object)transaction);
                  }

               });
            }
         }

      });
      LogVault.error("Dump of transaction segment finished.");
   }

   public void dumpTransaction(Transaction transaction) {
      transaction.dump();
   }

   public int size() {
      return this.transactionsLog.size();
   }
}
