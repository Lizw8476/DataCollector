package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.parser.udp.AbstractParser;
import com.streamsets.pipeline.lib.udp.PacketQueueUDPHandler;
import com.streamsets.pipeline.lib.udp.UDPConsumingServer;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import io.netty.buffer.ByteBuf;
import io.netty.channel.socket.DatagramPacket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultithreadedUDPSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(MultithreadedUDPSource.class);
   private static final boolean IS_TRACE_ENABLED;
   private static final boolean IS_DEBUG_ENABLED;
   public static final String PACKET_QUEUE_GAUGE_NAME = "Packet Queue";
   private final SafeScheduledExecutorService executorService;
   private long recordCount;
   private UDPConsumingServer udpServer;
   private AbstractParser parser;
   private PacketQueueUDPHandler handler;
   private final UDPSourceConfigBean configs;
   private final int packetQueueSize;
   private final int numWorkerThreads;

   public MultithreadedUDPSource(UDPSourceConfigBean configs, int packetQueueSize, int numWorkerThreads) {
      this.configs = configs;
      this.packetQueueSize = packetQueueSize;
      this.numWorkerThreads = numWorkerThreads;
      this.executorService = new SafeScheduledExecutorService(this.numWorkerThreads, "UDP_Source_Worker_");
   }

   protected List init() {
      List issues = new ArrayList();
      boolean valid = this.configs.init(this.getContext(), issues);
      this.recordCount = 0L;
      if (valid && issues.isEmpty()) {
         this.parser = this.configs.getParser();
         List addresses = this.configs.getAddresses();
         if (!addresses.isEmpty()) {
            Map gaugeMap = (Map)((PushSource.Context)this.getContext()).createGauge("Packet Queue").getValue();
            this.handler = new PacketQueueUDPHandler(gaugeMap, this.packetQueueSize);
            this.udpServer = new UDPConsumingServer(this.configs.enableEpoll, this.configs.numThreads, addresses, this.handler);

            try {
               this.udpServer.listen();
               this.udpServer.start();
            } catch (Exception var6) {
               this.udpServer.destroy();
               this.udpServer = null;
               if (var6 instanceof SocketException && this.configs.isPrivilegedPortUsage()) {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.UDP.name(), "ports", Errors.UDP_07, new Object[]{this.configs.ports, var6}));
               } else {
                  LOG.debug("Caught exception while starting up UDP server: ", var6);
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.UDP.name(), null, Errors.UDP_00, new Object[]{addresses.toString(), var6.toString(), var6}));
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

   private String getOffset() {
      return Long.toString(this.recordCount);
   }

   public int getNumberOfThreads() {
      return this.numWorkerThreads;
   }

   public void produce(Map offsets, int maxBatchSize) throws StageException {
      Utils.checkNotNull(this.udpServer, "UDP server is null");
      int finalMaxBatchSize = Math.min(this.configs.batchSize, maxBatchSize);

      try {
         ExecutorCompletionService completionService = new ExecutorCompletionService(this.executorService);
         List allFutures = new LinkedList();
         IntStream.range(0, this.numWorkerThreads).forEach((threadNumber) -> {
            Runnable runnable = new Runnable() {
               public void run() {
                  BatchContext batchContext = null;
                  long remainingTime = (long)MultithreadedUDPSource.this.configs.maxWaitTime;

                  while(!((PushSource.Context)MultithreadedUDPSource.this.getContext()).isStopped()) {
                     if (batchContext == null) {
                        batchContext = ((PushSource.Context)MultithreadedUDPSource.this.getContext()).startBatch();
                     }

                     long startingRecordCount = MultithreadedUDPSource.this.recordCount;

                     try {
                        long start = System.currentTimeMillis();
                        DatagramPacket packet = (DatagramPacket)MultithreadedUDPSource.this.handler.getPacketQueue().poll(remainingTime, TimeUnit.MILLISECONDS);
                        List records = null;
                        if (packet != null) {
                           if (MultithreadedUDPSource.LOG.isTraceEnabled()) {
                              MultithreadedUDPSource.LOG.trace("Took packet; new size: {}", MultithreadedUDPSource.this.handler.getPacketQueue().size());
                           }

                           try {
                              records = MultithreadedUDPSource.this.parser.parse((ByteBuf)packet.content(), (InetSocketAddress)packet.recipient(), (InetSocketAddress)packet.sender());
                           } catch (OnRecordErrorException var18) {
                              ((PushSource.Context)MultithreadedUDPSource.this.getContext()).reportError(var18.getErrorCode(), var18.getParams());
                           } catch (Exception var19) {
                              ((PushSource.Context)MultithreadedUDPSource.this.getContext()).reportError(var19);
                              continue;
                           } finally {
                              packet.release();
                           }
                        }

                        long elapsedTime = System.currentTimeMillis() - start;
                        if (elapsedTime > 0L) {
                           remainingTime -= elapsedTime;
                        }

                        if (records != null) {
                           if (MultithreadedUDPSource.IS_TRACE_ENABLED) {
                              MultithreadedUDPSource.LOG.trace("Found {} records", records.size());
                           }

                           Iterator var12 = records.iterator();

                           while(var12.hasNext()) {
                              Record record = (Record)var12.next();
                              if (MultithreadedUDPSource.IS_TRACE_ENABLED) {
                                 MultithreadedUDPSource.LOG.trace("Processed {} records", MultithreadedUDPSource.this.recordCount - startingRecordCount);
                              }

                              batchContext.getBatchMaker().addRecord(record, new String[0]);
                              if (++MultithreadedUDPSource.this.recordCount % (long)finalMaxBatchSize == 0L) {
                                 ((PushSource.Context)MultithreadedUDPSource.this.getContext()).processBatch(batchContext);
                                 batchContext = ((PushSource.Context)MultithreadedUDPSource.this.getContext()).startBatch();
                              }
                           }
                        }

                        if (remainingTime <= 0L) {
                           remainingTime = (long)MultithreadedUDPSource.this.configs.maxWaitTime;
                           ((PushSource.Context)MultithreadedUDPSource.this.getContext()).processBatch(batchContext);
                           batchContext = ((PushSource.Context)MultithreadedUDPSource.this.getContext()).startBatch();
                        }
                     } catch (InterruptedException var21) {
                        Thread.currentThread().interrupt();
                     }
                  }

               }
            };
            allFutures.add(completionService.submit(runnable, null));
         });

         while(!((PushSource.Context)this.getContext()).isStopped()) {
            ThreadUtil.sleep(101L);
         }

         Iterator var6 = allFutures.iterator();

         while(var6.hasNext()) {
            Future future = (Future)var6.next();

            try {
               future.get();
            } catch (ExecutionException var13) {
               LOG.error("ExecutionException when attempting to wait for all UDP runnables to complete, after context was stopped: {}", var13.getMessage(), var13);
            } catch (InterruptedException var14) {
               LOG.error("InterruptedException when attempting to wait for all UDP runnables to complete, after context was stopped: {}", var14.getMessage(), var14);
               Thread.currentThread().interrupt();
            }
         }

      } finally {
         if (!this.executorService.isShutdown()) {
            this.executorService.shutdown();
         }

      }
   }

   static {
      IS_TRACE_ENABLED = LOG.isTraceEnabled();
      IS_DEBUG_ENABLED = LOG.isDebugEnabled();
   }
}
