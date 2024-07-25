package com.streamsets.pipeline.stage.origin.mysql.metrics;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

public class MySQLBinLogSourceState {
   public static final DecimalFormat numericMetricsFormat;
   public static final DateTimeFormatter timeMetricsFormat;
   public static final BigDecimal TO_MB;
   private ZoneId serverZoneId;
   private String serverTimeZone;
   private LocalDateTime lastSnapshot = null;
   private final AtomicLong connectTotalCount = new AtomicLong(0L);
   private final AtomicLong connectionFailureTotalCount = new AtomicLong(0L);
   private final AtomicLong disconnectTotalCount = new AtomicLong(0L);
   private final AtomicLong communicationFailureTotalCount = new AtomicLong(0L);
   private final AtomicLong eventDeserializationFailureTotalCount = new AtomicLong(0L);
   private final AtomicLong connectPartialCount = new AtomicLong(0L);
   private final AtomicLong connectionFailurePartialCount = new AtomicLong(0L);
   private final AtomicLong disconnectPartialCount = new AtomicLong(0L);
   private final AtomicLong communicationFailurePartialCount = new AtomicLong(0L);
   private final AtomicLong eventDeserializationFailurePartialCount = new AtomicLong(0L);

   public MySQLBinLogSourceState() {
      this.initialize();
   }

   public void initialize() {
      this.setServerZoneId(ZoneId.systemDefault());
   }

   public void onConnectTotal() {
      this.getConnectTotalCount().incrementAndGet();
   }

   public void onConnectionFailureTotal() {
      this.getConnectionFailureTotalCount().incrementAndGet();
   }

   public void onDisconnectTotal() {
      this.getDisconnectTotalCount().incrementAndGet();
   }

   public void onCommunicationFailureTotal() {
      this.getCommunicationFailureTotalCount().incrementAndGet();
   }

   public void onEventDeserializationFailureTotal() {
      this.getEventDeserializationFailureTotalCount().incrementAndGet();
   }

   public void onConnectPartial(long count) {
      this.getConnectPartialCount().set(count);
   }

   public void onConnectionFailurePartial(long count) {
      this.getConnectionFailurePartialCount().set(count);
   }

   public void onDisconnectPartial(long count) {
      this.getDisconnectPartialCount().set(count);
   }

   public void onCommunicationFailurePartial(long count) {
      this.getCommunicationFailurePartialCount().set(count);
   }

   public void onEventDeserializationFailurePartial(long count) {
      this.getEventDeserializationFailurePartialCount().set(count);
   }

   public void resetPartial() {
      this.onConnectPartial(0L);
      this.onConnectionFailurePartial(0L);
      this.onDisconnectPartial(0L);
      this.onCommunicationFailurePartial(0L);
      this.onEventDeserializationFailurePartial(0L);
   }

   public LocalDateTime getLastSnapshot() {
      return this.lastSnapshot;
   }

   public void setLastSnapshot(LocalDateTime lastSnapshot) {
      this.lastSnapshot = lastSnapshot;
   }

   public ZoneId getServerZoneId() {
      return this.serverZoneId;
   }

   public void setServerZoneId(ZoneId serverZoneId) {
      this.serverZoneId = serverZoneId;
   }

   public String getServerTimeZone() {
      return this.serverTimeZone;
   }

   public void setServerTimeZone(String serverTimeZone) {
      this.serverTimeZone = serverTimeZone;
   }

   public AtomicLong getConnectTotalCount() {
      return this.connectTotalCount;
   }

   public AtomicLong getConnectionFailureTotalCount() {
      return this.connectionFailureTotalCount;
   }

   public AtomicLong getDisconnectTotalCount() {
      return this.disconnectTotalCount;
   }

   public AtomicLong getCommunicationFailureTotalCount() {
      return this.communicationFailureTotalCount;
   }

   public AtomicLong getEventDeserializationFailureTotalCount() {
      return this.eventDeserializationFailureTotalCount;
   }

   public AtomicLong getConnectPartialCount() {
      return this.connectPartialCount;
   }

   public AtomicLong getConnectionFailurePartialCount() {
      return this.connectionFailurePartialCount;
   }

   public AtomicLong getDisconnectPartialCount() {
      return this.disconnectPartialCount;
   }

   public AtomicLong getCommunicationFailurePartialCount() {
      return this.communicationFailurePartialCount;
   }

   public AtomicLong getEventDeserializationFailurePartialCount() {
      return this.eventDeserializationFailurePartialCount;
   }

   static {
      numericMetricsFormat = new DecimalFormat("#,###", new DecimalFormatSymbols(Locale.ENGLISH));
      timeMetricsFormat = DateTimeFormatter.ofPattern("yyyy-M-dd HH:mm:ss,SSS", Locale.ENGLISH);
      TO_MB = BigDecimal.valueOf(1048576L);
   }
}
