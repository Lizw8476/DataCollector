package com.streamsets.pipeline.stage.destination.pulsar;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import java.util.List;

public class PulsarTarget extends BaseTarget {
   private final PulsarTargetConfig pulsarConfig;
   private final PulsarMessageProducerFactory pulsarMessageProducerFactory;
   private PulsarMessageProducer pulsarMessageProducer;

   public PulsarTarget(PulsarTargetConfig pulsarTargetConfig, PulsarMessageProducerFactory pulsarMessageProducerFactory) {
      this.pulsarConfig = (PulsarTargetConfig)Preconditions.checkNotNull(pulsarTargetConfig, "PulsarTargetConfig cannot be null");
      this.pulsarMessageProducerFactory = (PulsarMessageProducerFactory)Preconditions.checkNotNull(pulsarMessageProducerFactory, "PulsarMessageProducerFactory cannot be null");
   }

   protected List init() {
      List issues = super.init();
      this.pulsarMessageProducer = this.pulsarMessageProducerFactory.create(this.pulsarConfig, this.getContext());
      issues.addAll(this.pulsarMessageProducer.init((Target.Context)this.getContext()));
      return issues;
   }

   public void write(Batch batch) {
      this.pulsarMessageProducer.put(batch);
   }

   public void destroy() {
      if (this.pulsarMessageProducer != null) {
         this.pulsarMessageProducer.close();
      }

      super.destroy();
   }
}
