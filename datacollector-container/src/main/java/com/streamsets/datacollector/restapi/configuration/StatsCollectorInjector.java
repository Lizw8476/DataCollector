package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.usagestats.StatsCollector;
import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import org.glassfish.hk2.api.Factory;

public class StatsCollectorInjector implements Factory<StatsCollector> {
   public static final String STATS_COLLECTOR = "stats-collector";
   private StatsCollector statsCollector;

   @Inject
   public StatsCollectorInjector(HttpServletRequest request) {
      this.statsCollector = (StatsCollector)request.getServletContext().getAttribute("stats-collector");
   }

   public StatsCollector provide() {
      return this.statsCollector;
   }

   public void dispose(StatsCollector buildInfo) {
   }
}
