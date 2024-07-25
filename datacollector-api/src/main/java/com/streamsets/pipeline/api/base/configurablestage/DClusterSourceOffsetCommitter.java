package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.ClusterSource;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class DClusterSourceOffsetCommitter extends DSourceOffsetCommitter implements ClusterSource {
   private static final Logger LOG = LoggerFactory.getLogger(DClusterSourceOffsetCommitter.class);
   private ClusterSource clusterSource;

   Stage createStage() {
      Stage result = super.createStage();
      LOG.info((String)"Created source of type: {}", (Object)this.source);
      if (this.source instanceof ClusterSource) {
         this.clusterSource = (ClusterSource)this.source;
      } else if (this.source == null) {
         throw new NullPointerException("Source cannot be null");
      }

      return result;
   }

   public String getName() {
      return this.initializeClusterSource() ? this.clusterSource.getName() : null;
   }

   public boolean isInBatchMode() {
      return this.initializeClusterSource() ? this.clusterSource.isInBatchMode() : false;
   }

   public Object put(List batch) throws InterruptedException {
      return this.initializeClusterSource() ? this.clusterSource.put(batch) : null;
   }

   public void completeBatch() throws InterruptedException {
      this.clusterSource.completeBatch();
   }

   private boolean initializeClusterSource() {
      long start = System.currentTimeMillis();

      try {
         while(this.clusterSource == null && System.currentTimeMillis() - start < 60000L) {
            Source source = this.getSource();
            if (source instanceof ClusterSource) {
               this.clusterSource = (ClusterSource)source;
               return true;
            }

            if (source != null) {
               LOG.info(Utils.format("The instance '{}' will not call this method as it does not implement '{}'", source.getClass().getName(), ClusterSource.class.getName()));
               return false;
            }

            Thread.sleep(1L);
         }
      } catch (InterruptedException var4) {
      }

      if (this.clusterSource == null) {
         throw new RuntimeException("Could not obtain cluster source");
      } else {
         return true;
      }
   }

   public long getRecordsProduced() {
      return this.initializeClusterSource() ? this.clusterSource.getRecordsProduced() : -1L;
   }

   public boolean inErrorState() {
      return this.initializeClusterSource() ? this.clusterSource.inErrorState() : false;
   }

   public Map getConfigsToShip() {
      return this.initializeClusterSource() ? this.clusterSource.getConfigsToShip() : null;
   }

   public void postDestroy() {
      if (this.initializeClusterSource()) {
         this.clusterSource.postDestroy();
      }

   }

   public int getParallelism() throws IOException, StageException {
      return this.initializeClusterSource() ? this.clusterSource.getParallelism() : -1;
   }
}
