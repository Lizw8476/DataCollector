package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.LogMinerContent;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.work.LogMinerWork;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class LogMinerChangeSlot {
   private final AtomicInteger factor = new AtomicInteger(1);
   private final AtomicReference instant = new AtomicReference();
   private final AtomicReference change = new AtomicReference();
   private final HashSet changes = new HashSet();

   public void initialize(OracleCDCOriginRealm realm, LogMinerWork work, BigDecimal change) {
      if (!Objects.equals(this.change.get(), change) || this.instant.get() == null) {
         this.getInstant().set(LocalDateTime.now());
      }

      this.change.set(change);
      this.changes.clear();
      realm.getMeasures().getSessionStartChange().set((BigDecimal)work.getCurrentStartChange().get());
      realm.getMeasures().getSessionEndChange().set((BigDecimal)work.getCurrentStopChange().get());
      realm.getMeasures().getSessionAnchoredChange().set((BigDecimal)work.getLogMinerChangeSlot().getChange().get());
      realm.getMeasures().getSessionAnchoredInstant().set((LocalDateTime)work.getLogMinerChangeSlot().getInstant().get());
   }

   public void cache(LogMinerRowSignature logMinerRowSignature) {
      this.changes.add(logMinerRowSignature);
   }

   public void cache(LogMinerContent logMinerContent) {
      this.changes.add(new LogMinerRowSignature(logMinerContent));
   }

   public boolean contains(LogMinerRowSignature logMinerRowSignature) {
      return this.changes.contains(logMinerRowSignature);
   }

   public boolean contains(LogMinerContent logMinerContent) {
      return this.changes.contains(new LogMinerRowSignature(logMinerContent));
   }

   public AtomicInteger getFactor() {
      return this.factor;
   }

   public void resetFactor(OracleCDCOriginRealm realm) {
      this.factor.set(1);
      realm.getMeasures().getLogminerWindowFactor().set(this.factor.get());
   }

   public void incrementFactor(OracleCDCOriginRealm realm) {
      this.factor.getAndAdd(this.factor.get() > RuntimeConstants.MAXIMUM_FACTOR ? 0 : 1);
      realm.getMeasures().getLogminerWindowFactor().set(this.factor.get());
   }

   public BigDecimal scale(BigDecimal startChange, long windowChangeLength) {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Scaling change {} - {} - {}", startChange.toPlainString(), windowChangeLength, this.getFactor().get());
      }

      return this.getFactor().get() == 1 ? startChange.add(new BigDecimal(windowChangeLength)) : startChange.add((new BigDecimal(windowChangeLength)).multiply(new BigDecimal(Math.pow((double)this.getFactor().get(), 2.0))));
   }

   public LocalDateTime scale(LocalDateTime startInstant, long windowTimeLength) {
      if (LogVault.isTraceEnabled()) {
         LogVault.trace("Scaling instant {} - {} - {}", startInstant, windowTimeLength, this.getFactor().get());
      }

      return this.getFactor().get() == 1 ? startInstant.plus(windowTimeLength, ChronoUnit.MILLIS) : startInstant.plus(windowTimeLength * (long)Math.pow((double)this.getFactor().get(), 2.0), ChronoUnit.MILLIS);
   }

   public AtomicReference getChange() {
      return this.change;
   }

   public AtomicReference getInstant() {
      return this.instant;
   }
}
