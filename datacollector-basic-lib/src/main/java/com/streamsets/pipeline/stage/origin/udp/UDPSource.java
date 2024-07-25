package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.udp.UDPConsumingServer;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UDPSource extends BaseSource {
   private static final Logger LOG = LoggerFactory.getLogger(UDPSource.class);
   private static final boolean IS_TRACE_ENABLED;
   private static final boolean IS_DEBUG_ENABLED;
   private final Queue overrunQueue;
   private final UDPSourceConfigBean conf;
   private long recordCount;
   private UDPConsumingServer udpServer;
   private ErrorRecordHandler errorRecordHandler;
   private BlockingQueue incomingQueue;
   private boolean checkBatchSize = true;

   public UDPSource(UDPSourceConfigBean conf) {
      this.conf = conf;
      this.overrunQueue = new LinkedList();
   }

   protected List init() {
      List issues = new ArrayList();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
      this.recordCount = 0L;
      this.incomingQueue = new ArrayBlockingQueue(this.conf.batchSize * 10);
      boolean valid = this.conf.init(this.getContext(), issues);
      if (valid && issues.isEmpty()) {
         List addresses = this.conf.getAddresses();
         if (!addresses.isEmpty()) {
            QueuingUDPConsumer udpConsumer = new QueuingUDPConsumer(this.conf.getParser(), this.incomingQueue);
            this.udpServer = new UDPConsumingServer(this.conf.enableEpoll, this.conf.numThreads, addresses, udpConsumer);

            try {
               this.udpServer.listen();
               this.udpServer.start();
            } catch (Exception var6) {
               this.udpServer.destroy();
               this.udpServer = null;
               if (var6 instanceof SocketException && this.conf.isPrivilegedPortUsage()) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.UDP.name(), "ports", Errors.UDP_07, new Object[]{this.conf.ports, var6}));
               } else {
                  LOG.debug("Caught exception while starting up UDP server: ", var6);
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.UDP.name(), null, Errors.UDP_00, new Object[]{addresses.toString(), var6.toString(), var6}));
               }
            }
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.udpServer != null) {
         this.udpServer.destroy();
         this.udpServer = null;
      }

      super.destroy();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      Utils.checkNotNull(this.udpServer, "UDP server is null");
      Utils.checkNotNull(this.incomingQueue, "Incoming queue is null");
      maxBatchSize = Math.min(this.conf.batchSize, maxBatchSize);
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.batchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(Errors.UDP_09, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      long startingRecordCount = this.recordCount;
      long remainingTime = (long)this.conf.maxWaitTime;

      for(int i = 0; i < maxBatchSize; ++i) {
         if (this.overrunQueue.isEmpty()) {
            try {
               long start = System.currentTimeMillis();
               ParseResult result = (ParseResult)this.incomingQueue.poll(remainingTime, TimeUnit.MILLISECONDS);
               long elapsedTime = System.currentTimeMillis() - start;
               if (elapsedTime > 0L) {
                  remainingTime -= elapsedTime;
               }

               if (result != null) {
                  try {
                     List records = result.getRecords();
                     if (IS_TRACE_ENABLED) {
                        LOG.trace("Found {} records", records.size());
                     }

                     this.overrunQueue.addAll(records);
                  } catch (OnRecordErrorException var15) {
                     this.errorRecordHandler.onError(var15.getErrorCode(), var15.getParams());
                  }
               }
            } catch (InterruptedException var16) {
               Thread.currentThread().interrupt();
            }
         }

         Record record = (Record)this.overrunQueue.poll();
         if (record != null) {
            ++this.recordCount;
            batchMaker.addRecord(record, new String[0]);
         }

         if (remainingTime <= 0L) {
            break;
         }
      }

      if (IS_DEBUG_ENABLED) {
         LOG.debug("Processed {} records", this.recordCount - startingRecordCount);
      }

      return this.getOffset();
   }

   private String getOffset() {
      return Long.toString(this.recordCount);
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
      IS_DEBUG_ENABLED = LOG.isDebugEnabled();
   }
}
