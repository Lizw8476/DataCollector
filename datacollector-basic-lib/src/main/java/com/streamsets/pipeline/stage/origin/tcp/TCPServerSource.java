package com.streamsets.pipeline.stage.origin.tcp;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.net.DataFormatParserDecoder;
import com.streamsets.pipeline.lib.parser.net.DelimitedLengthFieldBasedFrameDecoder;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowCommonDecoder;
import com.streamsets.pipeline.lib.parser.net.netflow.NetflowDataParserFactory;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogDecoder;
import com.streamsets.pipeline.lib.parser.net.syslog.SyslogFramingMode;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.origin.tcp.flumeavroipc.SDCFlumeAvroIpcProtocolHandler;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.DelimiterBasedFrameDecoder;
import io.netty.handler.ssl.SslHandler;
import io.netty.handler.timeout.ReadTimeoutHandler;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.Charset;
import java.nio.charset.UnsupportedCharsetException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.apache.avro.ipc.netty.NettyServer;
import org.apache.avro.ipc.specific.SpecificResponder;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.flume.source.avro.AvroSourceProtocol;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TCPServerSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(TCPServerSource.class);
   public static final String RECORD_PROCESSED_EL_NAME = "recordProcessedAckMessage";
   public static final String BATCH_COMPLETED_EL_NAME = "batchCompletedAckMessage";
   private static final String CONF_PREFIX = "conf.";
   private final List addresses = new LinkedList();
   private TCPConsumingServer tcpServer;
   private NettyServer avroIpcServer;
   private boolean privilegedPortUsage;
   private DataParserFactory parserFactory;
   private final TCPServerSourceConfig config;
   private final ConcurrentMap pipelineIdsToFail = new ConcurrentHashMap();
   private static final long PRODUCE_LOOP_INTERVAL_MS = 1000L;

   public TCPServerSource(TCPServerSourceConfig config) {
      this.config = config;
   }

   protected List init() {
      List issues = new ArrayList();
      this.config.dataFormatConfig.stringBuilderPoolSize = this.config.numThreads;
      if (this.config.enableEpoll && !Epoll.isAvailable()) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.enableEpoll", Errors.TCP_05, new Object[0]));
      }

      String portsField = "ports";
      if (this.config.ports.isEmpty()) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "ports", Errors.TCP_02, new Object[0]));
      } else {
         Iterator var3 = this.config.ports.iterator();

         while(var3.hasNext()) {
            String candidatePort = (String)var3.next();

            try {
               int port = Integer.parseInt(candidatePort.trim());
               if (port > 0 && port < 65536) {
                  if (port < 1024) {
                     this.privilegedPortUsage = true;
                  }

                  this.addresses.add(new InetSocketAddress(port));
               } else {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "ports", Errors.TCP_03, new Object[]{port}));
               }
            } catch (NumberFormatException var8) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "ports", Errors.TCP_03, new Object[]{candidatePort}));
            }
         }
      }

      if (issues.isEmpty()) {
         if (this.addresses.isEmpty()) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "ports", Errors.TCP_09, new Object[0]));
         } else {
            boolean elValid;
            if (this.config.tlsConfigBean.isEnabled()) {
               elValid = this.config.tlsConfigBean.init(this.getContext(), Groups.TLS.name(), "conf.tlsConfigBean.", issues);
               if (!elValid) {
                  return issues;
               }
            }

            elValid = this.validateEls(issues);
            if (!elValid) {
               return issues;
            }

            this.validateTcpConfigs(issues);
            if (issues.size() > 0) {
               return issues;
            }

            if (this.config.tcpMode == TCPMode.FLUME_AVRO_IPC) {
               this.config.dataFormatConfig.init(this.getContext(), this.config.dataFormat, Groups.TCP.name(), "conf.dataFormatConfig", this.config.maxMessageSize, issues);
               this.parserFactory = this.config.dataFormatConfig.getParserFactory();
               int avroIpcPort = Integer.parseInt((String)this.config.ports.get(0));
               PushSource.Context var10005 = (PushSource.Context)this.getContext();
               DataParserFactory var10006 = this.parserFactory;
               ConcurrentMap var10007 = this.pipelineIdsToFail;
               Objects.requireNonNull(var10007);
               SpecificResponder avroIpcResponder = new SpecificResponder(AvroSourceProtocol.class, new SDCFlumeAvroIpcProtocolHandler(var10005, var10006, var10007::put));

               try {
                  this.avroIpcServer = new NettyServer(avroIpcResponder, new InetSocketAddress(this.config.bindAddress, avroIpcPort));
               } catch (InterruptedException var7) {
                  throw new RuntimeException("Interruption while creating NettyServer: " + var7.getMessage());
               }

               this.avroIpcServer.start();
            } else {
               this.createAndStartTCPServer(issues, "ports");
            }
         }
      }

      return issues;
   }

   private void createAndStartTCPServer(final List issues, String portsField) {
      this.tcpServer = new TCPConsumingServer(this.config.enableEpoll, this.config.numThreads, this.addresses, new ChannelInitializer<SocketChannel>() {
         public void initChannel(SocketChannel ch) throws Exception {
            if (TCPServerSource.this.config.tlsConfigBean.isEnabled()) {
               ch.pipeline().addFirst("TLS", new SslHandler(TCPServerSource.this.config.tlsConfigBean.createSslEngine()));
            }

            ch.pipeline().addLast((ChannelHandler[])TCPServerSource.this.buildByteBufToMessageDecoderChain(issues).toArray(new ChannelHandler[0]));
            if (TCPServerSource.this.config.readTimeout > 0) {
               ch.pipeline().addLast(new ChannelHandler[]{new ReadTimeoutHandler(TCPServerSource.this.config.readTimeout)});
            }

            ChannelPipeline var10000 = ch.pipeline();
            ChannelHandler[] var10001 = new ChannelHandler[1];
            PushSource.Context var10006 = (PushSource.Context)TCPServerSource.this.getContext();
            int var10007 = TCPServerSource.this.config.batchSize;
            long var10008 = (long)TCPServerSource.this.config.maxWaitTime;
            ConcurrentMap var10009 = TCPServerSource.this.pipelineIdsToFail;
            Objects.requireNonNull(var10009);
            var10001[0] = new TCPObjectToRecordHandler(var10006, var10007, var10008, var10009::put, ((PushSource.Context)TCPServerSource.this.getContext()).createELEval("recordProcessedAckMessage"), ((PushSource.Context)TCPServerSource.this.getContext()).createELVars(), TCPServerSource.this.config.recordProcessedAckMessage, ((PushSource.Context)TCPServerSource.this.getContext()).createELEval("batchCompletedAckMessage"), ((PushSource.Context)TCPServerSource.this.getContext()).createELVars(), TCPServerSource.this.config.batchCompletedAckMessage, TCPServerSource.this.config.timeZoneID, Charset.forName(TCPServerSource.this.config.ackMessageCharset));
            var10000.addLast(var10001);
         }
      });
      if (issues.isEmpty()) {
         try {
            this.tcpServer.listen();
            this.tcpServer.start();
         } catch (Exception var4) {
            this.tcpServer.destroy();
            this.tcpServer = null;
            if (var4 instanceof SocketException && this.privilegedPortUsage) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), portsField, Errors.TCP_04, new Object[]{this.config.ports, var4}));
            } else {
               LOG.debug("Caught exception while starting up TCP server: ", var4);
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(null, null, Errors.TCP_00, new Object[]{this.addresses.toString(), var4.toString(), var4}));
            }
         }
      }

   }

   private boolean validateEls(List issues) {
      int numStartingIssues = issues.size();
      ELEval eval;
      Calendar calendar;
      ELVars vars;
      Record validationRecord;
      if (!Strings.isNullOrEmpty(this.config.recordProcessedAckMessage)) {
         eval = ((PushSource.Context)this.getContext()).createELEval("recordProcessedAckMessage");
         calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.config.timeZoneID)));
         TimeEL.setCalendarInContext(((PushSource.Context)this.getContext()).createELVars(), calendar);
         vars = ((PushSource.Context)this.getContext()).createELVars();
         validationRecord = ((PushSource.Context)this.getContext()).createRecord("recordProcessedAckMessageValidationRecord");
         RecordEL.setRecordInContext(vars, validationRecord);
         ELUtils.validateExpression(this.config.recordProcessedAckMessage, this.getContext(), Groups.TCP.name(), "conf.recordProcessedAckMessage", Errors.TCP_30, issues);
      }

      if (!Strings.isNullOrEmpty(this.config.batchCompletedAckMessage)) {
         eval = ((PushSource.Context)this.getContext()).createELEval("batchCompletedAckMessage");
         calendar = Calendar.getInstance(TimeZone.getTimeZone(ZoneId.of(this.config.timeZoneID)));
         TimeEL.setCalendarInContext(((PushSource.Context)this.getContext()).createELVars(), calendar);
         vars = ((PushSource.Context)this.getContext()).createELVars();
         vars.addVariable("batchSize", 0);
         validationRecord = ((PushSource.Context)this.getContext()).createRecord("batchCompletedAckMessageValidationRecord");
         RecordEL.setRecordInContext(vars, validationRecord);
         ELUtils.validateExpression(this.config.batchCompletedAckMessage, this.getContext(), Groups.TCP.name(), "conf.batchCompletedAckMessage", Errors.TCP_31, issues);
      }

      return issues.size() == numStartingIssues;
   }

   @VisibleForTesting
   void validateTcpConfigs(List issues) {
      switch (this.config.tcpMode) {
         case NETFLOW:
            NetflowDataParserFactory.validateConfigs(this.getContext(), issues, Groups.NETFLOW_V9.name(), "conf.", this.config.maxTemplateCacheSize, this.config.templateCacheTimeoutMs);
            break;
         case SYSLOG:
            try {
               Charset.forName(this.config.syslogCharset);
            } catch (UnsupportedCharsetException var4) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.syslogCharset", Errors.TCP_10, new Object[]{this.config.syslogCharset}));
            }

            if (this.config.syslogFramingMode != SyslogFramingMode.OCTET_COUNTING) {
               if (this.config.syslogFramingMode == SyslogFramingMode.NON_TRANSPARENT_FRAMING) {
                  this.validateDelimiterBasedFrameDecoder(issues, this.config.nonTransparentFramingSeparatorCharStr, "nonTransparentFramingSeparatorCharStr");
               } else {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.syslogFramingMode", Errors.TCP_20, new Object[]{this.config.syslogFramingMode.name()}));
               }
            }
            break;
         case DELIMITED_RECORDS:
            this.validateDelimiterBasedFrameDecoder(issues, this.config.recordSeparatorStr, "recordSeparatorStr");
            if (issues.isEmpty()) {
               this.config.dataFormatConfig.init(this.getContext(), this.config.dataFormat, Groups.TCP.name(), "conf.dataFormatConfig", this.config.maxMessageSize, issues);
            }
            break;
         case CHARACTER_BASED_LENGTH_FIELD:
            try {
               Charset.forName(this.config.lengthFieldCharset);
            } catch (UnsupportedCharsetException var3) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.lengthFieldCharset", Errors.TCP_10, new Object[]{this.config.lengthFieldCharset}));
            }

            if (issues.isEmpty()) {
               this.config.dataFormatConfig.init(this.getContext(), this.config.dataFormat, Groups.TCP.name(), "conf.dataFormatConfig", this.config.maxMessageSize, issues);
            }
            break;
         case FLUME_AVRO_IPC:
            if (this.config.ports.size() != 1) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.ports", Errors.TCP_300, new Object[0]));
            }

            this.config.dataFormatConfig.init(this.getContext(), this.config.dataFormat, Groups.TCP.name(), "conf.dataFormatConfig", this.config.maxMessageSize, issues);
            break;
         default:
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.tcpMode", Errors.TCP_01, new Object[]{this.config.tcpMode}));
      }

   }

   @VisibleForTesting
   List buildByteBufToMessageDecoderChain(List issues) {
      List decoderChain = new LinkedList();
      switch (this.config.tcpMode) {
         case NETFLOW:
            decoderChain.add(new NetflowCommonDecoder(this.config.netflowOutputValuesMode, this.config.maxTemplateCacheSize, this.config.templateCacheTimeoutMs));
            break;
         case SYSLOG:
            Charset syslogCharset = Charset.forName(this.config.syslogCharset);
            if (this.config.syslogFramingMode == SyslogFramingMode.OCTET_COUNTING) {
               decoderChain.add(this.buildDelimitedLengthFieldBasedFrameDecoder(syslogCharset));
               decoderChain.add(new SyslogDecoder(syslogCharset));
            } else {
               if (this.config.syslogFramingMode != SyslogFramingMode.NON_TRANSPARENT_FRAMING) {
                  throw new IllegalStateException("Unrecognized SyslogFramingMode: " + this.config.syslogFramingMode.name());
               }

               decoderChain.add(this.buildDelimiterBasedFrameDecoder(this.config.nonTransparentFramingSeparatorCharStr));
               decoderChain.add(new SyslogDecoder(syslogCharset));
            }
            break;
         case DELIMITED_RECORDS:
            this.parserFactory = this.config.dataFormatConfig.getParserFactory();
            decoderChain.add(this.buildDelimiterBasedFrameDecoder(this.config.recordSeparatorStr));
            decoderChain.add(new DataFormatParserDecoder(this.parserFactory, this.getContext()));
            break;
         case CHARACTER_BASED_LENGTH_FIELD:
            Charset lengthFieldCharset = Charset.forName(this.config.lengthFieldCharset);
            decoderChain.add(this.buildDelimitedLengthFieldBasedFrameDecoder(lengthFieldCharset));
            this.parserFactory = this.config.dataFormatConfig.getParserFactory();
            decoderChain.add(new DataFormatParserDecoder(this.parserFactory, this.getContext()));
            break;
         case FLUME_AVRO_IPC:
            throw new IllegalStateException("FLUME_AVRO_IPC should not be handled within here");
         default:
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf.tcpMode", Errors.TCP_01, new Object[]{this.config.tcpMode}));
      }

      return decoderChain;
   }

   private void validateDelimiterBasedFrameDecoder(List issues, String recordSeparatorStr, String recordSeparatorStrField) {
      if (recordSeparatorStr == null) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf." + recordSeparatorStrField, Errors.TCP_41, new Object[0]));
      } else {
         byte[] delimiterBytes = StringEscapeUtils.unescapeJava(recordSeparatorStr).getBytes();
         if (delimiterBytes.length == 0) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.TCP.name(), "conf." + recordSeparatorStrField, Errors.TCP_40, new Object[0]));
         }

      }
   }

   private DelimiterBasedFrameDecoder buildDelimiterBasedFrameDecoder(String recordSeparatorStr) {
      byte[] delimiterBytes = StringEscapeUtils.unescapeJava(recordSeparatorStr).getBytes();
      return new DelimiterBasedFrameDecoder(this.config.maxMessageSize, true, Unpooled.copiedBuffer(delimiterBytes));
   }

   private DelimitedLengthFieldBasedFrameDecoder buildDelimitedLengthFieldBasedFrameDecoder(Charset charset) {
      return new DelimitedLengthFieldBasedFrameDecoder(this.config.maxMessageSize, 0, false, Unpooled.copiedBuffer(" ", charset), charset, true);
   }

   public void destroy() {
      if (this.tcpServer != null) {
         this.tcpServer.destroy();
      }

      if (this.avroIpcServer != null) {
         this.avroIpcServer.close();

         try {
            this.avroIpcServer.join();
         } catch (InterruptedException var2) {
            LOG.warn("InterruptedException attempting to join avroIpcServer after calling stop", var2);
            Thread.currentThread().interrupt();
         }
      }

      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      this.tcpServer = null;
      this.avroIpcServer = null;
      this.parserFactory = null;
      super.destroy();
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      while(!((PushSource.Context)this.getContext()).isStopped()) {
         this.stopPipelinesIfError();
         ThreadUtil.sleep(1000L);
      }

      if (this.tcpServer != null) {
         this.tcpServer.close();
      }

   }

   public void stopPipelinesIfError() throws StageException {
      Iterator var1 = this.pipelineIdsToFail.entrySet().iterator();

      while(var1.hasNext()) {
         Map.Entry pipelineIdToError = (Map.Entry)var1.next();
         String pipelineId = (String)pipelineIdToError.getKey();
         if (pipelineId.equals(((PushSource.Context)this.getContext()).getPipelineId())) {
            Exception error = (Exception)pipelineIdToError.getValue();
            throw new StageException(Errors.TCP_06, new Object[]{error.getMessage(), error});
         }

         LOG.error("Unexpected pipeline ID {} requested stopped by a TCP server running in pipeline ID {}", pipelineId, ((PushSource.Context)this.getContext()).getPipelineId());
      }

   }

   public int getNumberOfThreads() {
      return this.config.numThreads;
   }
}
