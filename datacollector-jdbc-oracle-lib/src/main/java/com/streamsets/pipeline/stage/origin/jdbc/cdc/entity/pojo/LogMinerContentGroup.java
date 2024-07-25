package com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableObject;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.Rollback;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class LogMinerContentGroup {
   private final BigDecimal startChange;
   private final BigDecimal stopChange;
   private final LocalDateTime ingested = LocalDateTime.now();
   private final List rows = new ArrayList();
   private LogMinerContent row;
   private TableObject table;

   public LogMinerContentGroup(BigDecimal startChange, BigDecimal stopChange) {
      this.startChange = startChange;
      this.stopChange = stopChange;
   }

   public void addRow(LogMinerContent row) {
      this.rows.add(row);
   }

   public void toRow(OracleCDCOriginRealm realm) {
      this.row = this.rows.size() == 1 ? (LogMinerContent)this.rows.get(0) : this.merge();
      switch (this.row.getOperationCode()) {
         case 1:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverInsertOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverInsertRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverInsertOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverInsertRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 2:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverDeleteOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverDeleteRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverDeleteOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverDeleteRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 3:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverUpdateOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverUpdateRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverUpdateOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverUpdateRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 4:
         case 8:
         case 9:
         case 12:
         case 13:
         case 14:
         case 15:
         case 16:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 23:
         case 24:
         case 25:
         case 26:
         case 27:
         case 28:
         case 30:
         case 31:
         case 32:
         case 33:
         case 35:
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1032, new Object[]{this.row});
         case 5:
            realm.getMeasures().getDelverDictionaryOperations().incrementAndGet();
            realm.getMeasures().getDelverDictionaryOperationGroups().addAndGet((long)this.rows.size());
            this.table = this.resolve(realm, this.row);
            break;
         case 6:
            realm.getMeasures().getDelverTransactionOperations().incrementAndGet();
            realm.getMeasures().getDelverStartOperations().incrementAndGet();
            realm.getMeasures().getDelverTransactionOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverStartOperationGroups().addAndGet((long)this.rows.size());
            break;
         case 7:
            realm.getMeasures().getDelverTransactionOperations().incrementAndGet();
            realm.getMeasures().getDelverCommitOperations().incrementAndGet();
            realm.getMeasures().getDelverTransactionOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverCommitOperationGroups().addAndGet((long)this.rows.size());
            break;
         case 10:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverLobWriteOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobWriteRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverLobWriteOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobWriteRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 11:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverLobTrimOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobTrimRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverLobTrimOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobTrimRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 29:
            realm.getMeasures().getDelverDataOperations().incrementAndGet();
            realm.getMeasures().getDelverLobEraseOperations().incrementAndGet();
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobEraseRollbackOperations().incrementAndGet();
            }

            realm.getMeasures().getDelverDataOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverLobEraseOperationGroups().addAndGet((long)this.rows.size());
            if (this.row.getRollback() == Rollback.YES.value) {
               realm.getMeasures().getDelverLobEraseRollbackOperationGroups().addAndGet((long)this.rows.size());
            }

            this.table = this.fusion(realm, this.row);
            break;
         case 34:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1033, new Object[]{this.row});
         case 36:
            realm.getMeasures().getDelverTransactionOperations().incrementAndGet();
            realm.getMeasures().getDelverRollbackOperations().incrementAndGet();
            realm.getMeasures().getDelverTransactionOperationGroups().addAndGet((long)this.rows.size());
            realm.getMeasures().getDelverRollbackOperationGroups().addAndGet((long)this.rows.size());
      }

   }

   private LogMinerContent merge() {
      StringBuilder undo = new StringBuilder(this.rows.size());
      StringBuilder redo = new StringBuilder(this.rows.size());
      Iterator var3 = this.rows.iterator();

      while(var3.hasNext()) {
         LogMinerContent row = (LogMinerContent)var3.next();
         if (StringUtils.isNotEmpty(row.getRedoStatement())) {
            redo.append(row.getRedoStatement());
         }

         if (StringUtils.isNotEmpty(row.getUndoStatement())) {
            undo.append(row.getUndoValue());
         }
      }

      LogMinerContent row = (LogMinerContent)this.rows.get(0);
      row.setRedoStatement(redo.toString());
      row.setUndoStatement(undo.toString());
      return row;
   }

   private TableObject resolve(OracleCDCOriginRealm realm, LogMinerContent row) {
      return row.resolve(realm);
   }

   private TableObject fusion(OracleCDCOriginRealm realm, LogMinerContent row) {
      return row.fusion(realm);
   }

   public BigDecimal getStartChange() {
      return this.startChange;
   }

   public BigDecimal getStopChange() {
      return this.stopChange;
   }

   public LocalDateTime getIngested() {
      return this.ingested;
   }

   public List getRows() {
      return this.rows;
   }

   public LogMinerContent getRow() {
      return this.row;
   }

   public TableObject getTable() {
      return this.table;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("startChange", this.startChange.toPlainString()).append("stopChange", this.stopChange.toPlainString()).append("ingested", this.ingested).append("rows", StringUtils.join(this.rows, "\n")).append("row", this.row).append("table", this.table).toString();
   }
}
