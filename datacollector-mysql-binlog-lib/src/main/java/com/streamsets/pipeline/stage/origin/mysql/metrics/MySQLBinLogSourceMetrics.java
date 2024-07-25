package com.streamsets.pipeline.stage.origin.mysql.metrics;

import com.codahale.metrics.Gauge;
import com.streamsets.pipeline.api.Stage;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MySQLBinLogSourceMetrics {
   private static final Logger LOG = LoggerFactory.getLogger(MySQLBinLogSourceMetrics.class);
   public static final long snapshotInterval = 0L;
   private Gauge eventsTotalGauge;
   private Gauge eventsPartialGauge;

   public MySQLBinLogSourceMetrics(Stage.Context context, MySQLBinLogSourceState state) {
      this.initializeGauges(context, state);
   }

   private void initializeGauges(Stage.Context context, MySQLBinLogSourceState state) {
      this.eventsTotalGauge = context.createGauge(MySQLBinLogSourceMetricsTitle.EVENTS_TOTAL_TITLE.getName(), MySQLBinLogSourceMetricsComparator.EVENTS_TOTAL_TITLE.getComparator());
      this.eventsPartialGauge = context.createGauge(MySQLBinLogSourceMetricsTitle.EVENTS_PARTIAL_TITLE.getName(), MySQLBinLogSourceMetricsComparator.EVENTS_PARTIAL_TITLE.getComparator());
   }

   public boolean publishGauges(MySQLBinLogSourceState state) {
      boolean newSnapshot = state.getLastSnapshot() == null || LocalDateTime.now().atZone(ZoneId.systemDefault()).toEpochSecond() - state.getLastSnapshot().atZone(ZoneId.systemDefault()).toEpochSecond() > 0L;
      return newSnapshot;
   }

   public void populateGauges(Stage.Context context, MySQLBinLogSourceState state) {
      if (this.publishGauges(state)) {
         ((Map)this.eventsTotalGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.CONNECT_TOTAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getConnectTotalCount()));
         ((Map)this.eventsTotalGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.CONNECTION_FAILURE_TOTAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getConnectionFailureTotalCount()));
         ((Map)this.eventsTotalGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.DISCONNECT_TOTAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getDisconnectTotalCount()));
         ((Map)this.eventsTotalGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.COMMUNICATION_FAILURE_TOTAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getCommunicationFailureTotalCount()));
         ((Map)this.eventsTotalGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.EVENT_DESERIALIZATION_FAILURE_TOTAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getEventDeserializationFailureTotalCount()));
         ((Map)this.eventsPartialGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.CONNECT_PARTIAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getConnectPartialCount()));
         ((Map)this.eventsPartialGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.CONNECTION_FAILURE_PARTIAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getConnectionFailurePartialCount()));
         ((Map)this.eventsPartialGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.DISCONNECT_PARTIAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getDisconnectPartialCount()));
         ((Map)this.eventsPartialGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.COMMUNICATION_FAILURE_PARTIAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getCommunicationFailurePartialCount()));
         ((Map)this.eventsPartialGauge.getValue()).put(MySQLBinLogSourceMetricsCaption.EVENT_DESERIALIZATION_FAILURE_PARTIAL.getName(), MySQLBinLogSourceState.numericMetricsFormat.format(state.getEventDeserializationFailurePartialCount()));
         state.setLastSnapshot(LocalDateTime.now());
      }
   }

   public Gauge getEventsTotalGauge() {
      return this.eventsTotalGauge;
   }

   private void setEventsTotalGauge(Gauge eventsTotalGauge) {
      this.eventsTotalGauge = eventsTotalGauge;
   }

   public Gauge getEventsPartialGauge() {
      return this.eventsPartialGauge;
   }

   private void setEventsPartialGauge(Gauge eventsPartialGauge) {
      this.eventsPartialGauge = eventsPartialGauge;
   }
}
