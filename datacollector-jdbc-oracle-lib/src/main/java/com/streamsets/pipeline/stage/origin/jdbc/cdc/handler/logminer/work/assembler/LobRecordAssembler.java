package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.assembler;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.AssemblerException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Complex;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.DecoderBag;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Rosetta;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessageLogMiner;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class LobRecordAssembler extends RecordAssembler {
   private ArrayList segments;
   private final OracleCDCOriginRealm realm;
   private final AtomicLong signal;

   public LobRecordAssembler(OracleCDCOriginRealm realm, AtomicLong signal) {
      this.realm = realm;
      this.signal = signal;
      this.segments = new ArrayList();
   }

   public boolean submit(Complex complex) {
      boolean accepted = false;
      if (this.segments.isEmpty()) {
         if (complex.getRosetta().getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.LOB_WRITE.code) {
            this.segments.add(complex);
            accepted = true;
         }
      } else if (lobWritesAreGrouped(complex.getRosetta(), this.tail().getRosetta())) {
         this.segments.add(complex);
         accepted = true;
      }

      return accepted;
   }

   public void flush() throws AssemblerException {
      if (!this.segments.isEmpty()) {
         try {
            Complex complex = this.assembleLobWrite();
            if (complex != null) {
               WriterMessageLogMiner message = new WriterMessageLogMiner();
               message.setSignal(this.getSignal().getAndIncrement());
               message.setData(complex.getRosetta());
               message.setType(complex.getMessage().getType());
               message.setNotice(complex.getMessage().getNotice());
               complex.getEventHandler().getTargetQueue().publishEvent(complex.getEventHandler(), message);
               this.getRealm().getMeasures().getMergerRecordsOutput().incrementAndGet();
            }
         } finally {
            this.clear();
         }
      }

   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public AtomicLong getSignal() {
      return this.signal;
   }

   public void clear() {
      this.segments = new ArrayList();
   }

   public Complex head() {
      return this.segments.size() <= 0 ? null : (Complex)this.segments.get(0);
   }

   public Complex tail() {
      return this.segments.size() <= 0 ? null : (Complex)this.segments.get(this.segments.size() - 1);
   }

   public Complex assembleLobWrite() throws AssemblerException {
      if (this.segments.isEmpty()) {
         return null;
      } else {
         BigDecimal object = this.head().getMessage().getData().getRecord().getRow().getDataObject();
         TableColumn column = this.head().getMessage().getData().getRecord().getTable().seekLobColumn(object);
         if (column == null) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1198, new Object[]{object, this.head().getMessage().getData().getRecord().getTable().getName()});
         } else {
            return this.toComplex(column);
         }
      }
   }

   private DecoderBag toBag(TableColumn column, LobBuffer buffer) {
      for(int i = 0; i < this.segments.size(); ++i) {
         Rosetta segment = ((Complex)this.segments.get(i)).getRosetta();
         DecoderBag bag = (DecoderBag)segment.getNewBagValuesReal().get(column.getName());

         try {
            buffer.add(bag, column);
         } catch (IOException var7) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1199, new Object[]{this.head().getMessage().getData().getRecord().getRow().getRowId(), column, this.head().getMessage().getData().getRecord().getTable().getName(), var7});
         }
      }

      return buffer.toBag(column);
   }

   private Complex toComplex(TableColumn column) {
      LobBuffer buffer = new LobBuffer(column.maxSize(this.getRealm()));
      DecoderBag bag = this.toBag(column, buffer);
      Complex head = this.head();
      Complex tail = this.tail();
      tail.getRosetta().getNewBagValuesReal().put(column.getName(), bag);
      tail.getRosetta().getLogMinerRecord().getRow().setUndoValue(head.getRosetta().getLogMinerRecord().getRow().getUndoValue());
      return tail;
   }

   public static boolean lobWritesAreGrouped(Rosetta a, Rosetta b) {
      return a != null && b != null && a.getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.LOB_WRITE.code && b.getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.LOB_WRITE.code && a.getLogMinerRecord().getRow().getDataObject().equals(b.getLogMinerRecord().getRow().getDataObject()) && a.getLogMinerRecord().getRow().getChange().equals(b.getLogMinerRecord().getRow().getChange()) && a.getLogMinerRecord().getRow().getTransaction().equals(b.getLogMinerRecord().getRow().getTransaction()) && a.getLogMinerRecord().getRow().getRowId().equals(b.getLogMinerRecord().getRow().getRowId()) && a.getLogMinerRecord().getQualifier().equals(b.getLogMinerRecord().getQualifier());
   }
}
