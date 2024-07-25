package com.streamsets.pipeline.lib.jdbc.multithread.cache;

import com.google.common.cache.RemovalListener;
import com.google.common.cache.RemovalNotification;
import com.streamsets.pipeline.lib.jdbc.multithread.TableReadContext;
import com.streamsets.pipeline.lib.jdbc.multithread.TableRuntimeContext;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcTableReadContextInvalidationListener implements RemovalListener {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcTableReadContextInvalidationListener.class);

   public void onRemoval(RemovalNotification tableReadContextRemovalNotification) {
      Optional.ofNullable((TableRuntimeContext)tableReadContextRemovalNotification.getKey()).ifPresent((tableContext) -> {
         LOG.debug("Closing statement and result set for : {}", tableContext.getQualifiedName());
         Optional.ofNullable((TableReadContext)tableReadContextRemovalNotification.getValue()).ifPresent((readContext) -> {
            readContext.resetProcessingMetrics();
            readContext.destroy();
         });
      });
   }
}
