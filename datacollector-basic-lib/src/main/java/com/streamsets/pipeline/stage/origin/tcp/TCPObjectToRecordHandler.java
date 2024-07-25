package com.streamsets.pipeline.stage.origin.tcp;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.net.MessageToRecord;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.timeout.ReadTimeoutException;
import io.netty.util.concurrent.ScheduledFuture;
import java.io.IOException;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TCPObjectToRecordHandler extends ChannelInboundHandlerAdapter {
   private static final Logger LOG = LoggerFactory.getLogger(TCPObjectToRecordHandler.class);
   public static final String RST_PACKET_MESSAGE = "Connection reset by peer";
   public static final String LOG_DATE_FORMAT_STR = "yyyy-MM-dd'T'HH:mm:ss.SSSZ";
   private final PushSource.Context context;
   private final int maxBatchSize;
   private final long maxWaitTime;
   private final StopPipelineHandler stopPipelineHandler;
   private final ELEval recordProcessedAckEval;
   private final ELVars recordProcessedAckVars;
   private final String recordProcessedAckExpr;
   private final ELEval batchCompletedAckEval;
   private final ELVars batchCompletedAckVars;
   private final String batchCompletedAckExpr;
   private final String timeZoneId;
   private final Charset ackResponseCharset;
   private long totalRecordCount = 0L;
   private long lastChannelStart = 0L;
   private BatchContext batchContext = null;
   private ScheduledFuture maxWaitTimeFlush;
   private TimeoutBatchRunnable timeoutBatchRunnable;
   private ArrayBlockingQueue recordsQueue;
   private boolean firstBatch;

   public TCPObjectToRecordHandler(PushSource.Context context, int maxBatchSize, long maxWaitTime, StopPipelineHandler stopPipelineHandler, ELEval recordProcessedAckEval, ELVars recordProcessedAckVars, String recordProcessedAckExpr, ELEval batchCompletedAckEval, ELVars batchCompletedAckVars, String batchCompletedAckExpr, String timeZoneId, Charset ackResponseCharset) {
      Utils.checkNotNull(context, "context");
      Utils.checkNotNull(stopPipelineHandler, "stopPipelineHandler");
      this.context = context;
      this.maxBatchSize = maxBatchSize;
      this.maxWaitTime = maxWaitTime;
      this.stopPipelineHandler = stopPipelineHandler;
      this.recordProcessedAckEval = recordProcessedAckEval;
      this.recordProcessedAckVars = recordProcessedAckVars;
      this.recordProcessedAckExpr = recordProcessedAckExpr;
      this.batchCompletedAckEval = batchCompletedAckEval;
      this.batchCompletedAckVars = batchCompletedAckVars;
      this.batchCompletedAckExpr = batchCompletedAckExpr;
      this.timeZoneId = timeZoneId;
      this.ackResponseCharset = ackResponseCharset;
      this.recordsQueue = new ArrayBlockingQueue(3 * this.maxBatchSize);
      this.firstBatch = true;
   }

   public void channelActive(ChannelHandlerContext ctx) throws Exception {
      super.channelActive(ctx);
      this.firstBatch = true;
      this.lastChannelStart = this.getCurrentTime();
      this.recordsQueue.clear();
      this.totalRecordCount = 0L;
      this.batchContext = this.context.startBatch();
      long delay = this.maxWaitTime;
      this.timeoutBatchRunnable = this.scheduleTimeoutBatch(ctx, delay);
      if (LOG.isDebugEnabled()) {
         LOG.debug("Client at {} (established) connected to TCP server at {}", ctx.channel().remoteAddress().toString(), (new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).format(new Date(this.lastChannelStart)));
      }

   }

   private TimeoutBatchRunnable scheduleTimeoutBatch(ChannelHandlerContext ctx, long delay) {
      TimeoutBatchRunnable timeoutBatchRunnable = new TimeoutBatchRunnable(ctx);
      this.maxWaitTimeFlush = ctx.channel().eventLoop().schedule(timeoutBatchRunnable, Math.max(delay, 0L), TimeUnit.MILLISECONDS);
      return timeoutBatchRunnable;
   }

   private void cancelMaxWaitTimeTask() {
      if (this.maxWaitTimeFlush != null) {
         synchronized(this) {
            this.timeoutBatchRunnable.stopScheduling();
            this.timeoutBatchRunnable.skip();
         }
      }

   }

   public void channelInactive(ChannelHandlerContext ctx) throws Exception {
      if (LOG.isDebugEnabled()) {
         LOG.debug("Client at {} (established at {}) disconnected from TCP server after {} records were processed", new Object[]{ctx.channel().remoteAddress().toString(), (new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).format(new Date(this.lastChannelStart)), this.totalRecordCount});
      }

      this.cancelMaxWaitTimeTask();

      while(!this.recordsQueue.isEmpty() || this.firstBatch) {
         this.newBatch(ctx, true);
         this.firstBatch = false;
      }

      this.timeoutBatchRunnable = null;
      this.maxWaitTimeFlush = null;
      super.channelInactive(ctx);
   }

   public void channelRead(ChannelHandlerContext ctx, Object msg) {
      if (msg instanceof MessageToRecord) {
         Record record = this.context.createRecord(this.generateRecordId());
         ((MessageToRecord)msg).populateRecord(record);
         this.addRecord(ctx, record);
      } else {
         if (!(msg instanceof Record)) {
            ctx.writeAndFlush("Unexpected object received type\n");
            throw new IllegalStateException(String.format("Unexpected object type (%s) found in Netty channel pipeline", msg.getClass().getName()));
         }

         ++this.totalRecordCount;
         this.addRecord(ctx, (Record)msg);
      }

   }

   private void addRecord(ChannelHandlerContext ctx, Record record) {
      this.recordsQueue.add(record);
      this.evaluateElAndSendResponse(this.recordProcessedAckEval, this.recordProcessedAckVars, this.recordProcessedAckExpr, ctx, this.ackResponseCharset, true, "record processed", record);
      if (this.recordsQueue.size() >= this.maxBatchSize) {
         boolean shouldSendBatch = false;
         synchronized(this) {
            if (this.recordsQueue.size() >= this.maxBatchSize) {
               shouldSendBatch = true;
               this.timeoutBatchRunnable.skip();
               this.timeoutBatchRunnable.stopScheduling();
            }
         }

         if (shouldSendBatch) {
            this.newBatch(ctx, false);
            this.maxWaitTimeFlush.cancel(false);
            this.timeoutBatchRunnable = this.scheduleTimeoutBatch(ctx, this.maxWaitTime);
         }
      }

   }

   private void newBatch(ChannelHandlerContext ctx, boolean channelInactive) {
      List recordsToProcess = new ArrayList(this.maxBatchSize);
      Record lastRecord = null;
      int batchSize = this.recordsQueue.drainTo(recordsToProcess, this.maxBatchSize);
      if (!recordsToProcess.isEmpty()) {
         lastRecord = (Record)recordsToProcess.get(recordsToProcess.size() - 1);
      }

      Iterator var6 = recordsToProcess.iterator();

      while(var6.hasNext()) {
         Record record = (Record)var6.next();
         this.batchContext.getBatchMaker().addRecord(record, new String[0]);
      }

      this.context.processBatch(this.batchContext);
      if (!channelInactive) {
         this.batchCompletedAckVars.addVariable("batchSize", batchSize);
         this.evaluateElAndSendResponse(this.batchCompletedAckEval, this.batchCompletedAckVars, this.batchCompletedAckExpr, ctx, this.ackResponseCharset, false, "batch completed", lastRecord);
      }

      this.batchContext = this.context.startBatch();
   }

   private void evaluateElAndSendResponse(ELEval eval, ELVars vars, String expression, ChannelHandlerContext ctx, Charset charset, boolean recordLevel, String expressionDescription, Record lastRecord) {
      if (!Strings.isNullOrEmpty(expression)) {
         if (lastRecord != null) {
            RecordEL.setRecordInContext(vars, lastRecord);
         }

         Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.timeZoneId)));
         TimeEL.setCalendarInContext(vars, calendar);
         TimeNowEL.setTimeNowInContext(vars, Date.from(ZonedDateTime.now().toInstant()));

         try {
            String elResult = (String)eval.eval(vars, expression, String.class);
            ctx.writeAndFlush(Unpooled.copiedBuffer(elResult, charset));
         } catch (ELEvalException var13) {
            if (LOG.isErrorEnabled()) {
               LOG.error(String.format("ELEvalException caught attempting to evaluate %s expression", expressionDescription), var13);
            }

            if (recordLevel) {
               switch (this.context.getOnErrorRecord()) {
                  case DISCARD:
                  default:
                     break;
                  case STOP_PIPELINE:
                     if (LOG.isErrorEnabled()) {
                        LOG.error(String.format("ELEvalException caught when evaluating %s expression to send client response; failing pipeline %s as per stage configuration: %s", expressionDescription, this.context.getPipelineId(), var13.getMessage()), var13);
                     }

                     this.stopPipelineHandler.stopPipeline(this.context.getPipelineId(), var13);
                     break;
                  case TO_ERROR:
                     Record errorRecord = lastRecord != null ? lastRecord : this.context.createRecord(this.generateRecordId());
                     this.batchContext.toError(errorRecord, Errors.TCP_36, new Object[]{expressionDescription, var13});
               }
            } else {
               this.context.reportError(Errors.TCP_35, new Object[]{expressionDescription, var13.getMessage(), var13});
            }
         }

      }
   }

   public void exceptionCaught(ChannelHandlerContext ctx, Throwable t) {
      Throwable exception = t;
      if (t instanceof ReadTimeoutException) {
         LOG.debug("ReadTimeoutException caught in TCPObjectToRecordHandler. Closing connection due to read timeout. ", t);
         ctx.writeAndFlush("Closing connection due to read timeout\n").addListener(ChannelFutureListener.CLOSE);
      } else {
         ctx.writeAndFlush("Closing channel due to exception was thrown\n");
         if (t instanceof DecoderException) {
            exception = t.getCause();
         }

         if (exception instanceof IOException && StringUtils.contains(((Throwable)exception).getMessage(), "Connection reset by peer")) {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Client at {} (established at {}) sent RST to server; disconnecting", ctx.channel().remoteAddress().toString(), (new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).format(new Date(this.lastChannelStart)));
            }

            ctx.close();
            return;
         }

         if (exception instanceof DataParserException) {
            exception = new OnRecordErrorException(Errors.TCP_08, new Object[]{((Throwable)exception).getMessage(), exception});
         }

         LOG.error("exceptionCaught in TCPObjectToRecordHandler", (Throwable)exception);
         if (exception instanceof OnRecordErrorException) {
            OnRecordErrorException errorEx = (OnRecordErrorException)exception;
            switch (this.context.getOnErrorRecord()) {
               case DISCARD:
               default:
                  break;
               case STOP_PIPELINE:
                  if (LOG.isErrorEnabled()) {
                     LOG.error(String.format("OnRecordErrorException caught when parsing TCP data; failing pipeline %s as per stage configuration: %s", this.context.getPipelineId(), ((Throwable)exception).getMessage()), (Throwable)exception);
                  }

                  this.stopPipelineHandler.stopPipeline(this.context.getPipelineId(), errorEx);
                  break;
               case TO_ERROR:
                  this.batchContext.toError(this.context.createRecord(this.generateRecordId()), errorEx);
            }
         } else {
            this.context.reportError(Errors.TCP_07, new Object[]{exception.getClass().getName(), ((Throwable)exception).getMessage(), exception});
         }

         ctx.close();
      }

   }

   private String generateRecordId() {
      return String.format("TcpOrigin_%s_%d-%d", this.context.getPipelineId(), this.lastChannelStart, Long.valueOf((long)(this.totalRecordCount++)));
   }

   @VisibleForTesting
   long getCurrentTime() {
      return Clock.systemUTC().millis();
   }

   private class TimeoutBatchRunnable implements Runnable {
      private final ChannelHandlerContext context;
      private volatile boolean skip;
      private volatile boolean stopScheduling;

      public TimeoutBatchRunnable(ChannelHandlerContext context) {
         this.context = context;
         this.skip = false;
         this.stopScheduling = false;
      }

      public void skip() {
         this.skip = true;
      }

      public boolean stoppedScheduling() {
         return this.stopScheduling;
      }

      public void stopScheduling() {
         this.stopScheduling = true;
      }

      public void run() {
         synchronized(TCPObjectToRecordHandler.this) {
            if (!this.skip) {
               TCPObjectToRecordHandler.this.newBatch(this.context, false);
            } else {
               TCPObjectToRecordHandler.LOG.debug("Skipping scheduled timeout newBatch(). It can be due to running it in addRecord as max batch size was reached or channel innactive was called");
            }

            if (!TCPObjectToRecordHandler.this.timeoutBatchRunnable.stoppedScheduling()) {
               TCPObjectToRecordHandler.this.timeoutBatchRunnable = TCPObjectToRecordHandler.this.scheduleTimeoutBatch(this.context, TCPObjectToRecordHandler.this.maxWaitTime);
            }

         }
      }
   }
}
