package com.streamsets.pipeline.stage.destination.websocket;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketClose;
import org.eclipse.jetty.websocket.api.annotations.OnWebSocketConnect;
import org.eclipse.jetty.websocket.api.annotations.WebSocket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@WebSocket
public class WebSocketTargetSocket {
   private static final Logger LOG = LoggerFactory.getLogger(WebSocketTargetSocket.class);
   private final WebSocketTargetConfig conf;
   private final DataGeneratorFactory generatorFactory;
   private final ErrorRecordHandler errorRecordHandler;
   private final CountDownLatch closeLatch;
   private final Batch batch;

   WebSocketTargetSocket(WebSocketTargetConfig conf, DataGeneratorFactory generatorFactory, ErrorRecordHandler errorRecordHandler, Batch batch) {
      this.conf = conf;
      this.generatorFactory = generatorFactory;
      this.errorRecordHandler = errorRecordHandler;
      this.batch = batch;
      this.closeLatch = new CountDownLatch(1);
   }

   boolean awaitClose(long duration, TimeUnit unit) throws InterruptedException {
      return this.closeLatch.await(duration, unit);
   }

   @OnWebSocketClose
   public void onClose(int statusCode, String reason) {
      if (statusCode != 1000) {
         LOG.error(Utils.format("WebSocket Connection closed: {} - {}", new Object[]{statusCode, reason}));
      }

      this.closeLatch.countDown();
   }

   @OnWebSocketConnect
   public void onConnect(Session session) {
      try {
         List responses = new ArrayList();
         Iterator records = this.batch.getRecords();

         while(records.hasNext()) {
            Record record = (Record)records.next();
            ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();
            DataGenerator dataGenerator = this.generatorFactory.getGenerator(byteBufferOutputStream);

            try {
               dataGenerator.write(record);
               dataGenerator.flush();
               if (this.conf.dataFormat == DataFormat.TEXT) {
                  responses.add(session.getRemote().sendStringByFuture(byteBufferOutputStream.toString()));
               } else {
                  responses.add(session.getRemote().sendBytesByFuture(ByteBuffer.wrap(byteBufferOutputStream.toByteArray())));
               }
            } catch (Throwable var29) {
               if (dataGenerator != null) {
                  try {
                     dataGenerator.close();
                  } catch (Throwable var26) {
                     var29.addSuppressed(var26);
                  }
               }

               throw var29;
            }

            if (dataGenerator != null) {
               dataGenerator.close();
            }
         }

         records = this.batch.getRecords();
         int recordNum = 0;

         while(records.hasNext()) {
            Record record = (Record)records.next();

            try {
               ((Future)responses.get(recordNum)).get(this.conf.maxRequestCompletionSecs, TimeUnit.SECONDS);
            } catch (Exception var27) {
               LOG.error(Errors.HTTP_50.getMessage(), var27.toString(), var27);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HTTP_50, new Object[]{var27.toString()}));
            } finally {
               ++recordNum;
            }
         }
      } catch (Throwable var30) {
         Throwable t = var30;
         LOG.error(Errors.HTTP_50.getMessage(), var30.toString(), var30);

         try {
            this.errorRecordHandler.onError(Errors.HTTP_50, new Object[]{t, t});
         } catch (StageException var25) {
            LOG.error("Error when triggering StageException");
         }
      } finally {
         session.close(1000, "Batch Completed");
      }

   }
}
