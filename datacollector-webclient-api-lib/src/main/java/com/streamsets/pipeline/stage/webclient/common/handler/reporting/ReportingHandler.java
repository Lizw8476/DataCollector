package com.streamsets.pipeline.stage.webclient.common.handler.reporting;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import java.util.Timer;
import java.util.TimerTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReportingHandler extends TimerTask {
   private static final Logger logger = LoggerFactory.getLogger(ReportingHandler.class);
   private WebClientRealm realm;
   private final Timer timer;

   public ReportingHandler(WebClientRealm realm) {
      this.realm = realm;
      this.timer = new Timer(true);
      this.setup();
   }

   private void setup() {
      this.timer.scheduleAtFixedRate(this, 0L, 5000L);
   }

   public void teardown() {
      try {
         this.timer.cancel();
      } catch (Exception var2) {
         logger.error("Error shutting down reporting handler. You can safely ignore this error.", var2);
      }

   }

   public void run() {
      if (!this.realm.isActive()) {
         this.teardown();
      }

   }
}
