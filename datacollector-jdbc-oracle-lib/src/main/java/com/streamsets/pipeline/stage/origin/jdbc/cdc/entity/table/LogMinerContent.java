package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Transaction;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.OracleCDCOriginLandmark;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.ahocorasick.MultipleReplacer;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerContent implements Serializable {
   private boolean fuzzy = false;
   private BigDecimal change;
   private LocalDateTime timestamp;
   private BigDecimal transactionUsn;
   private BigDecimal transactionSlt;
   private BigDecimal transactionSqn;
   private String transaction;
   private String operation;
   private Short operationCode;
   private Short rollback;
   private String segmentOwner;
   private String tableName;
   private String rowId;
   private String userName;
   private BigDecimal thread;
   private BigDecimal sequence;
   private BigDecimal dataObject;
   private String redoStatement;
   private String undoStatement;
   private String recordSetId;
   private BigDecimal sqlSequenceNumber;
   private Short continuationSqlFlag;
   private String info;
   private Short status;
   private BigDecimal redoValue;
   private BigDecimal undoValue;
   private String object;
   private BigDecimal containerUid;

   public static LogMinerContent dummy(BigDecimal change) {
      LogMinerContent logMinerContent = new LogMinerContent();
      logMinerContent.setChange(change);
      return logMinerContent;
   }

   public void translate(OracleCDCOriginRealm realm) {
      if (this.getDataObject() != null && !this.getDataObject().equals(OracleConstants.NO_DATA_OBJECT)) {
         BigDecimal tableObject = (BigDecimal)realm.getDatabaseCatalog().getDictionary().getMapping().get(this.getDataObject());
         if (tableObject != null) {
            LogVault.trace(LogVault.$rows, "Replacing partition/subpartition data_object < {} > with corresponding table object id < {} > for row < {} >", this.getDataObject().toPlainString(), tableObject.toPlainString(), this);
            this.dataObject = tableObject;
         }
      }

   }

   public TableObject resolve(OracleCDCOriginRealm realm) {
      TableObject table = realm.getDatabaseCatalog().getDictionary().retrieveClosestTable(this.getDataObject().longValue(), this.getChange().longValue());
      return table;
   }

   public TableObject fusion(OracleCDCOriginRealm realm) {
      this.translate(realm);
      TableObject table = this.resolve(realm);
      if (table == null) {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1034, new Object[]{this});
      } else {
         if (LogVault.isTraceEnabled(LogVault.$rows)) {
            LogVault.trace((LogVault)LogVault.$rows, (String)"Obtained table version < {} > for row < {} >", (Object)table, (Object)this);
         }

         this.setRedoStatement(MultipleReplacer.replace(this.getRedoStatement(), table.getRawColumns(), table.getNamedColumns()));
         this.setUndoStatement(MultipleReplacer.replace(this.getUndoStatement(), table.getRawColumns(), table.getNamedColumns()));
         if (LogVault.isTraceEnabled(LogVault.$rows)) {
            LogVault.trace((LogVault)LogVault.$rows, (String)"Row fused with table dictionary specification < {} > - < {} >", (Object)table, (Object)this);
         }

         return table;
      }
   }

   public OracleCDCOriginOffset toOffset(OracleCDCOriginRealm realm, Transaction oldest) {
      OracleCDCOriginOffset offset = new OracleCDCOriginOffset();
      offset.setPendingLandmark(new OracleCDCOriginLandmark());
      if (oldest != null) {
         offset.setPendingLandmark(new OracleCDCOriginLandmark());
         offset.getPendingLandmark().setTimestamp(oldest.getOffset().getCurrentLandmark().getTimestamp());
         offset.getPendingLandmark().setChange(oldest.getOffset().getCurrentLandmark().getChange());
         offset.getPendingLandmark().setRecordSetId(oldest.getOffset().getCurrentLandmark().getRecordSetId());
         offset.getPendingLandmark().setSqlSequenceNumber(oldest.getOffset().getCurrentLandmark().getSqlSequenceNumber());
         offset.getPendingLandmark().setRowId(oldest.getOffset().getCurrentLandmark().getRowId());
         offset.getPendingLandmark().setTransaction(oldest.getOffset().getCurrentLandmark().getTransaction());
         offset.getPendingLandmark().setDictionary(oldest.getOffset().getCurrentLandmark().getDictionary());
      }

      offset.setCurrentLandmark(new OracleCDCOriginLandmark());
      offset.getCurrentLandmark().setTimestamp(this.getTimestamp());
      offset.getCurrentLandmark().setChange(this.getChange());
      offset.getCurrentLandmark().setRecordSetId(this.getRecordSetId());
      offset.getCurrentLandmark().setSqlSequenceNumber(this.getSqlSequenceNumber());
      offset.getCurrentLandmark().setRowId(this.getRowId());
      offset.getCurrentLandmark().setTransaction(this.getTransaction());
      offset.getCurrentLandmark().setDictionary(realm.getDatabaseCatalog().getSnapshot());
      return offset;
   }

   public LogMinerContentIdentifier toLogMinerContentIdentifier() {
      return new LogMinerContentIdentifier(this.change, this.timestamp, this.transaction, this.rowId, this.sequence, this.recordSetId);
   }

   public boolean isMagic() {
      return this.transactionSqn != null && this.transactionSqn.equals(OracleConstants.MAGIC_XIDSQN_NUMBER) || this.transaction != null && this.transaction.endsWith("FFFFFFFF");
   }

   public boolean isFuzzy() {
      return this.fuzzy;
   }

   public void setFuzzy(boolean fuzzy) {
      this.fuzzy = fuzzy;
   }

   public BigDecimal getChange() {
      return this.change;
   }

   public void setChange(BigDecimal change) {
      this.change = change;
   }

   public LocalDateTime getTimestamp() {
      return this.timestamp;
   }

   public void setTimestamp(LocalDateTime timestamp) {
      this.timestamp = timestamp;
   }

   public String getTransaction() {
      return this.transaction;
   }

   public void setTransaction(String transaction) {
      this.transaction = transaction;
   }

   public BigDecimal getTransactionUsn() {
      return this.transactionUsn;
   }

   public void setTransactionUsn(BigDecimal transactionUsn) {
      this.transactionUsn = transactionUsn;
   }

   public BigDecimal getTransactionSlt() {
      return this.transactionSlt;
   }

   public void setTransactionSlt(BigDecimal transactionSlt) {
      this.transactionSlt = transactionSlt;
   }

   public BigDecimal getTransactionSqn() {
      return this.transactionSqn;
   }

   public void setTransactionSqn(BigDecimal transactionSqn) {
      this.transactionSqn = transactionSqn;
   }

   public String getOperation() {
      return this.operation;
   }

   public void setOperation(String operation) {
      this.operation = operation;
   }

   public Short getOperationCode() {
      return this.operationCode;
   }

   public void setOperationCode(Short operationCode) {
      this.operationCode = operationCode;
   }

   public Short getRollback() {
      return this.rollback;
   }

   public void setRollback(Short rollback) {
      this.rollback = rollback;
   }

   public String getSegmentOwner() {
      return this.segmentOwner;
   }

   public void setSegmentOwner(String segmentOwner) {
      this.segmentOwner = segmentOwner;
   }

   public String getTableName() {
      return this.tableName;
   }

   public void setTableName(String tableName) {
      this.tableName = tableName;
   }

   public String getRowId() {
      return this.rowId;
   }

   public void setRowId(String rowId) {
      this.rowId = rowId;
   }

   public String getUserName() {
      return this.userName;
   }

   public void setUserName(String userName) {
      this.userName = userName;
   }

   public BigDecimal getThread() {
      return this.thread;
   }

   public void setThread(BigDecimal thread) {
      this.thread = thread;
   }

   public BigDecimal getSequence() {
      return this.sequence;
   }

   public BigDecimal getDataObject() {
      return this.dataObject;
   }

   public void setDataObject(BigDecimal dataObject) {
      this.dataObject = dataObject;
   }

   public void setSequence(BigDecimal sequence) {
      this.sequence = sequence;
   }

   public String getRedoStatement() {
      return this.redoStatement;
   }

   public void setRedoStatement(String redoStatement) {
      this.redoStatement = redoStatement;
   }

   public String getUndoStatement() {
      return this.undoStatement;
   }

   public void setUndoStatement(String undoStatement) {
      this.undoStatement = undoStatement;
   }

   public String getRecordSetId() {
      return this.recordSetId;
   }

   public void setRecordSetId(String recordSetId) {
      this.recordSetId = recordSetId;
   }

   public BigDecimal getSqlSequenceNumber() {
      return this.sqlSequenceNumber;
   }

   public void setSqlSequenceNumber(BigDecimal sqlSequenceNumber) {
      this.sqlSequenceNumber = sqlSequenceNumber;
   }

   public Short getContinuationSqlFlag() {
      return this.continuationSqlFlag;
   }

   public void setContinuationSqlFlag(Short continuationSqlFlag) {
      this.continuationSqlFlag = continuationSqlFlag;
   }

   public String getInfo() {
      return this.info;
   }

   public void setInfo(String info) {
      this.info = info;
   }

   public Short getStatus() {
      return this.status;
   }

   public void setStatus(Short status) {
      this.status = status;
   }

   public BigDecimal getRedoValue() {
      return this.redoValue;
   }

   public void setRedoValue(BigDecimal redoValue) {
      this.redoValue = redoValue;
   }

   public BigDecimal getUndoValue() {
      return this.undoValue;
   }

   public void setUndoValue(BigDecimal undoValue) {
      this.undoValue = undoValue;
   }

   public String getObject() {
      return this.object;
   }

   public void setObject(String object) {
      this.object = object;
   }

   public BigDecimal getContainerUid() {
      return this.containerUid;
   }

   public void setContainerUid(BigDecimal containerUid) {
      this.containerUid = containerUid;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("fuzzy", this.fuzzy).append("change", this.change).append("timestamp", this.timestamp).append("transactionUsn", this.transactionUsn).append("transactionSlt", this.transactionSlt).append("transactionSqn", this.transactionSqn).append("transaction", this.transaction).append("operation", this.operation).append("operationCode", this.operationCode).append("rollback", this.rollback).append("segmentOwner", this.segmentOwner).append("tableName", this.tableName).append("rowId", this.rowId).append("userName", this.userName).append("thread", this.thread).append("sequence", this.sequence).append("dataObject", this.dataObject).append("redoStatement", this.redoStatement).append("undoStatement", this.undoStatement).append("recordSetId", this.recordSetId).append("sqlSequenceNumber", this.sqlSequenceNumber).append("continuationSqlFlag", this.continuationSqlFlag).append("info", this.info).append("status", this.status).append("redoValue", this.redoValue).append("undoValue", this.undoValue).append("object", this.object).append("containerUid", this.containerUid).toString();
   }
}
