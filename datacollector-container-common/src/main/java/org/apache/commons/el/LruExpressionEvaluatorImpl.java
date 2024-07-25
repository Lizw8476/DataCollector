package org.apache.commons.el;

import java.util.Collections;
import org.apache.commons.collections4.map.LRUMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LruExpressionEvaluatorImpl extends ExpressionEvaluatorImpl {
   private static final Logger LOG = LoggerFactory.getLogger(LruExpressionEvaluatorImpl.class);
   private static final int MAX_LRU_SIZE = 5000;

   static {
      sCachedExpressionStrings = Collections.synchronizedMap(new LRUMap(5000));
      sCachedExpectedTypes = new LRUMap(5000);
      Thread thread = new Thread("EL-cache-trimmer") {
         public void run() {
            LruExpressionEvaluatorImpl.LOG.info(" Starting housekeeper thread for expected types cache (runs every 5mins)");

            while(true) {
               while(true) {
                  try {
                     LruExpressionEvaluatorImpl.LOG.debug("Clearing expected types cache");
                     sleep(300000L);
                     synchronized(ExpressionEvaluatorImpl.sCachedExpectedTypes) {
                        ExpressionEvaluatorImpl.sCachedExpectedTypes.clear();
                     }
                  } catch (InterruptedException var4) {
                  }
               }
            }
         }
      };
      thread.setDaemon(true);
      thread.start();
   }
}
