package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.api.impl.Utils;
import io.airlift.compress.snappy.SnappyFramedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IpcServlet extends HttpServlet {
   private static final Logger LOG = LoggerFactory.getLogger(IpcServlet.class);
   private final Stage.Context context;
   private final Configs configs;
   private final int maxObjectLen;
   private final BlockingQueue queue;
   private volatile boolean batchDone;
   private volatile boolean batchCancelled;
   private volatile boolean shuttingDown;
   private volatile boolean inPost;

   public IpcServlet(Stage.Context context, Configs configs, BlockingQueue queue) {
      this.context = context;
      this.configs = configs;
      this.maxObjectLen = this.configs.maxRecordSize * 1000 * 1000;
      this.queue = queue;
   }

   private String resolveAppId() throws IOException {
      try {
         return this.configs.appId.get();
      } catch (StageException var2) {
         throw new IOException("Cant resolve credential value", var2);
      }
   }

   protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      String appId = req.getHeader("X-SDC-APPLICATION-ID");
      if (!this.resolveAppId().equals(appId)) {
         LOG.warn("Validation from '{}' invalid appId '{}', rejected", req.getRemoteAddr(), appId);
         resp.sendError(403, "Invalid 'appId'");
      } else {
         LOG.debug("Validation from '{}', OK", req.getRemoteAddr());
         resp.setHeader("X-SDC-PING", "ping");
         resp.setStatus(200);
      }

   }

   protected synchronized void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      this.inPost = true;
      LOG.debug("Got connection from '{}'", req.getRemoteAddr());

      try {
         if (this.shuttingDown) {
            LOG.debug("Shutting down, discarding incoming request");
            resp.setStatus(410);
         } else {
            String appId = req.getHeader("X-SDC-APPLICATION-ID");
            String compression = req.getHeader("X-SDC-COMPRESSION");
            String contentType = req.getContentType();
            if (!"application/binary".equals(contentType)) {
               resp.sendError(400, Utils.format("Wrong content-type '{}', expected '{}'", new Object[]{contentType, "application/binary"}));
            } else if (!this.resolveAppId().equals(appId)) {
               LOG.warn("IPC from '{}' invalid appId '{}', rejected", req.getRemoteAddr(), appId);
               resp.sendError(403, "Invalid 'appId'");
            } else {
               try {
                  InputStream in = req.getInputStream();

                  try {
                     InputStream is = in;
                     boolean processRequest = true;
                     if (compression != null) {
                        switch (compression) {
                           case "snappy":
                              is = new SnappyFramedInputStream(in, true);
                              break;
                           default:
                              LOG.warn("Invalid compression '{}' in request, returning error", compression);
                              resp.sendError(415, "Unsupported compression: " + compression);
                              processRequest = false;
                        }
                     }

                     if (processRequest) {
                        RecordReader reader = ((ContextExtensions)this.context).createRecordReader((InputStream)is, 0L, this.maxObjectLen);
                        List records = new ArrayList();

                        for(Record record = reader.readRecord(); record != null; record = reader.readRecord()) {
                           records.add(record);
                        }

                        LOG.debug("Got '{}' records from '{}'", records.size(), req.getRemoteAddr());
                        this.batchDone = false;
                        this.batchCancelled = false;
                        this.queue.add(records);
                        synchronized(this.queue) {
                           LOG.debug("Waiting for signal of batch completion");

                           while(!this.batchDone && !this.batchCancelled) {
                              this.queue.wait();
                           }

                           if (this.batchDone) {
                              LOG.debug("Batch done");
                              resp.setStatus(200);
                           } else {
                              LOG.debug("Batch cancelled: {}", this.batchCancelled);
                              resp.setStatus(410);
                           }
                        }
                     }
                  } catch (Throwable var23) {
                     if (in != null) {
                        try {
                           in.close();
                        } catch (Throwable var21) {
                           var23.addSuppressed(var21);
                        }
                     }

                     throw var23;
                  }

                  if (in != null) {
                     in.close();
                  }
               } catch (IOException var24) {
                  LOG.warn("Error while reading records: {}", var24.toString(), var24);
                  resp.sendError(500, var24.toString());
               } catch (InterruptedException var25) {
                  LOG.warn("Pipeline stopped while waiting for completion for batch from '{}'", req.getRemoteAddr());
                  resp.sendError(500, "Pipeline stopped while waiting for batch completion");
                  Thread.currentThread().interrupt();
               }
            }
         }
      } finally {
         this.inPost = false;
      }

   }

   public void setShuttingDown() {
      this.shuttingDown = true;
   }

   public void batchDone() {
      this.batchDone = true;
   }

   public void batchCancelled() {
      this.batchCancelled = true;
   }

   public boolean isInPost() {
      return this.inPost;
   }
}
