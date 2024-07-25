package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import java.util.List;

public class DelegatingKafkaSource extends BaseSource implements OffsetCommitter {
   private final KafkaSourceFactory standaloneKafkaSourceFactory;
   private final KafkaSourceFactory clusterKafkaSourceFactory;
   private BaseKafkaSource delegate;

   public DelegatingKafkaSource(KafkaSourceFactory standaloneKafkaSourceFactory, KafkaSourceFactory clusterKafkaSourceFactory) {
      this.standaloneKafkaSourceFactory = standaloneKafkaSourceFactory;
      this.clusterKafkaSourceFactory = clusterKafkaSourceFactory;
   }

   protected List init() {
      if (!((Source.Context)this.getContext()).isPreview() && (((Source.Context)this.getContext()).getExecutionMode() == ExecutionMode.CLUSTER_BATCH || ((Source.Context)this.getContext()).getExecutionMode() == ExecutionMode.CLUSTER_YARN_STREAMING)) {
         this.delegate = this.clusterKafkaSourceFactory.create();
      } else {
         this.delegate = this.standaloneKafkaSourceFactory.create();
      }

      return this.delegate.init(this.getInfo(), (Source.Context)this.getContext());
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      return this.delegate.produce(lastSourceOffset, maxBatchSize, batchMaker);
   }

   public void commit(String offset) throws StageException {
      this.delegate.commit(offset);
   }

   public void destroy() {
      this.delegate.destroy();
   }

   public BaseKafkaSource getSource() {
      return this.delegate;
   }
}
