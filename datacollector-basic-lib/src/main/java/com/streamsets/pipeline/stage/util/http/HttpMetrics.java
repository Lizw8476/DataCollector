package com.streamsets.pipeline.stage.util.http;

import com.codahale.metrics.Timer;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.origin.http.PaginationMode;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class HttpMetrics {
   private Stage.Context context;
   private final PaginationMode pagination;
   private final HttpStageLabel stageLabel;
   private Timer recordProcessingTimer;
   private Timer requestTimer;
   private Timer successfulRequestTimer;
   private Timer paginationFirstTimer;
   private Timer paginationNextTimer;
   public Map gaugeMaps = new HashMap();

   public HttpMetrics(HttpStageLabel stageLabel, PaginationMode pagination) {
      this.pagination = pagination;
      this.stageLabel = stageLabel;
   }

   public void init(Stage.Context context) {
      this.context = context;
      this.recordProcessingTimer = this.createTimer(HttpMetricsLabels.RECORD_TIMER.getLabel(), HttpMetricsLabels.RECORD_TIMER.getName());
      this.requestTimer = this.createTimer(HttpMetricsLabels.REQUEST_TIMER.getLabel(), HttpMetricsLabels.REQUEST_TIMER.getName());
      this.successfulRequestTimer = this.createTimer(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER.getLabel(), HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER.getName());
      if (this.stageLabel != HttpStageLabel.DESTINATION && this.pagination != PaginationMode.NONE) {
         this.paginationFirstTimer = this.createTimer(HttpMetricsLabels.INITIAL_PAGE_RESOLUTION.getLabel(), HttpMetricsLabels.INITIAL_PAGE_RESOLUTION.getName());
         this.paginationNextTimer = this.createTimer(HttpMetricsLabels.SUBSEQUENT_PAGE_RESOLUTION.getLabel(), HttpMetricsLabels.SUBSEQUENT_PAGE_RESOLUTION.getName());
      }

   }

   protected Timer createTimer(String label, String timerName) {
      if (this.context.getRunnerId() == 0) {
         this.context.getStageRunnerSharedMap().put(label, this.context.createTimer(timerName));
      }

      return (Timer)this.context.getStageRunnerSharedMap().get(label);
   }

   public void updateGauge(HttpMetricsLabels gaugeMapName, String label) {
      Map gaugeMap = this.gaugeMaps.containsKey(gaugeMapName) ? (Map)this.gaugeMaps.get(gaugeMapName) : this.initGaugeMap(gaugeMapName);
      gaugeMap.putIfAbsent(label, 0);
      int counter = (Integer)gaugeMap.get(label);
      ++counter;
      gaugeMap.replace(label, counter);
   }

   protected Map initGaugeMap(HttpMetricsLabels gaugeMapName) {
      Map gaugeMap = (Map)this.context.createGauge(gaugeMapName.getName()).getValue();
      this.gaugeMaps.put(gaugeMapName, gaugeMap);
      return gaugeMap;
   }

   public void updateTimers(HttpMetricsLabels timer, long timeGap) {
      if (timer.equals(HttpMetricsLabels.RECORD_TIMER)) {
         updateTimer(this.recordProcessingTimer, timeGap);
      } else if (timer.equals(HttpMetricsLabels.REQUEST_TIMER)) {
         updateTimer(this.requestTimer, timeGap);
      } else if (timer.equals(HttpMetricsLabels.SUCCESSFUL_REQUEST_TIMER)) {
         updateTimer(this.successfulRequestTimer, timeGap);
      }

   }

   public void updateTimerPagination(boolean firstPagination, long timeGap) {
      if (firstPagination) {
         updateTimer(this.paginationFirstTimer, timeGap);
      } else {
         updateTimer(this.paginationNextTimer, timeGap);
      }

   }

   protected static void updateTimer(Timer timer, long timeUpdate) {
      timer.update(timeUpdate, TimeUnit.MILLISECONDS);
   }
}
