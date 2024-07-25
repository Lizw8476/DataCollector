package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker;

import com.lmax.disruptor.EventHandler;
import com.lmax.disruptor.EventTranslatorOneArg;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.TimeoutHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;

public abstract class OracleCDCEventHandler implements EventHandler, EventTranslatorOneArg, TimeoutHandler {
   private final OracleCDCOriginRealm realm;

   public OracleCDCEventHandler(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   public abstract OracleCDCOriginDisruptor getSourceDisruptor();

   public abstract OracleCDCOriginDisruptor getTargetDisruptor();

   public abstract RingBuffer getSourceQueue();

   public abstract RingBuffer getTargetQueue();

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }
}
