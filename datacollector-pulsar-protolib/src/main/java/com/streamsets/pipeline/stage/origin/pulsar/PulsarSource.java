package com.streamsets.pipeline.stage.origin.pulsar;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.pulsar.PulsarMessageConverter;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import java.util.List;

public class PulsarSource extends BaseSource implements OffsetCommitter {
   private final BasicConfig basicConfig;
   private final PulsarSourceConfig pulsarConfig;
   private final PulsarMessageConsumerFactory pulsarMessageConsumerFactory;
   private final PulsarMessageConverter pulsarMessageConverter;
   private PulsarMessageConsumer pulsarMessageConsumer;
   private boolean checkBatchSize = true;

   public PulsarSource(BasicConfig basicConfig, PulsarSourceConfig pulsarSourceConfig, PulsarMessageConsumerFactory pulsarMessageConsumerFactory, PulsarMessageConverter pulsarMessageConverter) {
      this.basicConfig = (BasicConfig)Preconditions.checkNotNull(basicConfig, "BasicConfig cannot be null");
      this.pulsarConfig = (PulsarSourceConfig)Preconditions.checkNotNull(pulsarSourceConfig, "pulsarSourceConfig cannot be null");
      this.pulsarMessageConsumerFactory = (PulsarMessageConsumerFactory)Preconditions.checkNotNull(pulsarMessageConsumerFactory, "PulsarMessageConsumerFactory cannot be null");
      this.pulsarMessageConverter = (PulsarMessageConverter)Preconditions.checkNotNull(pulsarMessageConverter, "PulsarMessageConverter cannot be null");
   }

   public void setPulsarMessageConsumer(PulsarMessageConsumer pulsarMessageConsumer) {
      this.pulsarMessageConsumer = pulsarMessageConsumer;
   }

   protected List init() {
      List issues = super.init();
      issues.addAll(this.pulsarMessageConverter.init((Source.Context)this.getContext()));
      this.pulsarMessageConsumer = this.pulsarMessageConsumerFactory.create(this.basicConfig, this.pulsarConfig, this.pulsarMessageConverter);
      issues.addAll(this.pulsarMessageConsumer.init((Source.Context)this.getContext()));
      return issues;
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) {
      int batchSize = Math.min(this.basicConfig.maxBatchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.basicConfig.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(PulsarErrors.PULSAR_18, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      this.pulsarMessageConsumer.take(batchMaker, (Source.Context)this.getContext(), batchSize);
      return "";
   }

   public void commit(String offset) {
      this.pulsarMessageConsumer.ack();
   }

   public void destroy() {
      if (this.pulsarMessageConsumer != null) {
         this.pulsarMessageConsumer.close();
      }

      super.destroy();
   }
}
