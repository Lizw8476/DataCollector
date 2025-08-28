package com.streamsets.pipeline.stage.origin.mysql;

import com.github.shyiko.mysql.binlog.BinaryLogClient;
import com.github.shyiko.mysql.binlog.network.ServerException;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.origin.mysql.metrics.MySQLBinLogSourceErrorCounters;
import com.streamsets.pipeline.stage.origin.mysql.metrics.MySQLBinLogSourceState;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import net.jcip.annotations.GuardedBy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MySQLSourceFailureHandler {
   public static final SimpleDateFormat timeFormat;
   private static final int ONE_MILLISECOND = 1000;
   private static final Logger LOG;
   private final int maxTotalEventsSeconds = 300;
   private final int maxTotalEventsTime = 300000;
   private final int maxTotalConnectionEvents = 600;
   private final int maxTotalConnectionErrors = 50;
   private final int maxTotalBinLogErrors = 150;
   private final Lock errorEventListLock = new ReentrantLock();
   @GuardedBy("errorEventListLock")
   private final List<ErrorEvent> errorEventList = new ArrayList();
   public boolean connectedOnce = false;
   public boolean unrecoverableError = false;
   public boolean forceDisconnect = false;
   private MySQLBinLogSourceState state;

   public MySQLSourceFailureHandler(MySQLBinLogSourceState state) {
      this.state = state;
   }

   public void onConnect(BinaryLogClient client) {
      LOG.info("Connect event. Task is now in healthy status");
      this.connectedOnce = true;
      this.state.onConnectTotal();
      this.handleErrorEvent(ErrorEventType.CONNECT, client, null);
   }

   public void onConnectionFailure(BinaryLogClient client, Exception exception) {
      LOG.info("Connection failure event. Task entered into auto-recovery mode. Please wait...");
      this.state.onConnectionFailureTotal();
      this.handleErrorEvent(ErrorEventType.CONNECTION_FAILURE, client, exception);
      this.disconnectClient(client);
   }

   public void onCommunicationFailure(BinaryLogClient client, Exception exception) {
      LOG.info("Communication failure event. Task entered into auto-recovery mode. Please wait...");
      this.state.onCommunicationFailureTotal();
      this.handleErrorEvent(ErrorEventType.COMMUNICATION_FAILURE, client, exception);
   }

   public void onEventDeserializationFailure(BinaryLogClient client, Exception exception) {
      LOG.info("Deserialization failure event. Task entered into auto-recovery mode. Please wait...");
      this.state.onEventDeserializationFailureTotal();
      this.handleErrorEvent(ErrorEventType.EVENT_DESERIALIZATION_FAILURE, client, exception);
   }

   public void onDisconnect(BinaryLogClient client) {
      LOG.info("Disconnect failure event. Task entered into auto-recovery mode. Please wait...");
      this.state.onDisconnectTotal();
      this.handleErrorEvent(ErrorEventType.DISCONNECT, client, null);
   }

   private void handleErrorEvent(ErrorEventType errorEventType, BinaryLogClient client, Exception exception) {
      if (!this.unrecoverableError) {
         long currentErrorTime = System.currentTimeMillis();
         if (exception != null) {
            if (this.isUnrecoverableException(exception)) {
               this.unrecoverableError = true;
            } else {
               this.forceDisconnect = true;
            }
         }

         this.errorEventListLock.lock();

         try {
            this.errorEventList.add(new ErrorEvent(currentErrorTime, errorEventType, exception, client));
         } finally {
            this.errorEventListLock.unlock();
         }

         this.trimErrorEventList();
      }
   }

   public void trimErrorEventList() {
      long currentErrorTime = System.currentTimeMillis();
      long startErrorTime = currentErrorTime - 300000L;
      this.errorEventListLock.lock();

      try {
         if (!this.unrecoverableError) {
            this.errorEventList.removeIf((error) -> {
               return  error.getEventInstant() < startErrorTime;
            });
         }

         this.state.resetPartial();
         ((Map)this.errorEventList.stream().collect(Collectors.groupingBy((errorEvent) -> {
            return errorEvent.getErrorEvent();
         }, Collectors.counting()))).forEach((errorEvent, count) -> {
            this.onPartialEvent((ErrorEventType) errorEvent, (Long) count);
         });
      } finally {
         this.errorEventListLock.unlock();
      }

   }

   public void onPartialEvent(ErrorEventType errorEventType, long count) {
      switch (errorEventType) {
         case CONNECT:
            this.state.onConnectPartial(count);
            break;
         case CONNECTION_FAILURE:
            this.state.onConnectionFailurePartial(count);
            break;
         case DISCONNECT:
            this.state.onDisconnectPartial(count);
            break;
         case COMMUNICATION_FAILURE:
            this.state.onCommunicationFailurePartial(count);
            break;
         case EVENT_DESERIALIZATION_FAILURE:
            this.state.onEventDeserializationFailurePartial(count);
            break;
         default:
            throw new StageException(Errors.MYSQL_015, new Object[]{errorEventType.name()});
      }

   }

   public void handleErrorEventsList() {
      this.errorEventListLock.lock();

      try {
         MySQLBinLogSourceErrorCounters counters = new MySQLBinLogSourceErrorCounters();
         ((Map)this.errorEventList.stream().collect(Collectors.groupingBy((errorEventx) -> {
            return errorEventx.getErrorEvent();
         }, Collectors.counting()))).forEach((errorEventx, count) -> {
            counters.update((ErrorEventType) errorEventx, (Long) count);
         });
         if (!this.isHealthy(counters)) {
            Iterator var8 = this.errorEventList.iterator();

            while(var8.hasNext()) {
               ErrorEvent errorEvent = (ErrorEvent)var8.next();
               if (this.printEvent(errorEvent, counters)) {
                  String errorMessage = Utils.format(errorEvent.getErrorEvent().getMessage(), new Object[]{timeFormat.format(new Date(errorEvent.getEventInstant())), errorEvent.getServerId() != -1L ? errorEvent.getServerId() : "<not set>", errorEvent.getBinlogFilename() != null ? errorEvent.getBinlogFilename() : "<not set>", errorEvent.getBinlogPosition() != -1L ? errorEvent.getBinlogPosition() : "<not set>"});
                  if (errorEvent.getException() == null) {
                     LOG.error(errorMessage);
                  } else {
                     LOG.error(errorMessage, errorEvent.getException());
                  }
               }
            }

            if (this.unrecoverableError) {
               throw new StageException(Errors.MYSQL_006, new Object[0]);
            }

            if (counters.getBinlogErrors() > 150L) {
               throw new StageException(Errors.MYSQL_012, new Object[]{150, counters.getBinlogErrors()});
            }

            if (counters.getConnectionErrors() > 50L) {
               throw new StageException(Errors.MYSQL_016, new Object[]{50, counters.getConnectionErrors()});
            }

            if (counters.getConnectionEvents() <= 600L) {
               return;
            }

            throw new StageException(Errors.MYSQL_017, new Object[]{600, counters.getConnectionEvents()});
         }

         if (!this.errorEventList.isEmpty()) {
            ListIterator iterator = this.errorEventList.listIterator(this.errorEventList.size() - 1);
            int totalErrors = 0;
            ErrorEvent errorEvent = null;

            while(true) {
               if (iterator.hasPrevious()) {
                  errorEvent = (ErrorEvent)iterator.previous();
                  if (errorEvent.getErrorEvent() == ErrorEventType.COMMUNICATION_FAILURE || errorEvent.getErrorEvent() == ErrorEventType.EVENT_DESERIALIZATION_FAILURE) {
                     ++totalErrors;
                     continue;
                  }
               }

               if (totalErrors > 150) {
                  this.forceDisconnect = true;
               }

               return;
            }
         }
      } finally {
         this.errorEventListLock.unlock();
      }

   }

   private boolean isHealthy(MySQLBinLogSourceErrorCounters counters) {
      return !this.unrecoverableError && counters.getConnectionEvents() <= 600L && counters.getConnectionErrors() <= 50L && counters.getBinlogErrors() <= 150L;
   }

   private boolean printEvent(ErrorEvent errorEvent, MySQLBinLogSourceErrorCounters counters) {
      if (counters.getConnectionEvents() > 600L) {
         return true;
      } else {
         return errorEvent.getErrorEvent() != ErrorEventType.CONNECT && errorEvent.getErrorEvent() != ErrorEventType.DISCONNECT;
      }
   }

   public boolean isUnrecoverableException(Exception exception) {
      if (exception != null && exception instanceof ServerException) {
         ServerException serverException = (ServerException)exception;
         if (!MySQLErrorCode.MYSQL_1236.same(serverException.getSqlState(), serverException.getErrorCode(), serverException.getMessage())) {
            return true;
         }
      }

      return false;
   }

   private void disconnectClient(BinaryLogClient client) {
      try {
         client.disconnect();
      } catch (IOException var3) {
         LOG.warn("Error disconnecting MySql client. Ignoring as this is just a cleanup action", var3);
      }

      while(client != null && client.isConnected()) {
         this.sleepCurrentThread(1000);
      }

   }

   private void sleepCurrentThread(int milliseconds) {
      try {
         Thread.sleep((long)milliseconds);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }

   }

   static {
      timeFormat = new SimpleDateFormat("yyyy-M-dd HH:mm:ss,SSS", Locale.ENGLISH);
      LOG = LoggerFactory.getLogger(MySQLSourceFailureHandler.class);
   }
}
