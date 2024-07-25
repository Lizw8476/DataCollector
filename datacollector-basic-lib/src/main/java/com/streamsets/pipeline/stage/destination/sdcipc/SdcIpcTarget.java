package com.streamsets.pipeline.stage.destination.sdcipc;

import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.RecordWriter;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import io.airlift.compress.snappy.SnappyFramedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SdcIpcTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(SdcIpcTarget.class);
   private final Configs config;
   private ErrorRecordHandler errorRecordHandler;
   final List standByHostPorts;
   final List activeHostPorts;
   int lastActive;

   public SdcIpcTarget(Configs config) {
      this.config = config;
      this.standByHostPorts = new ArrayList();
      this.activeHostPorts = new ArrayList();
      this.lastActive = -1;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      issues.addAll(this.config.init(this.getContext()));
      if (issues.isEmpty()) {
         this.initializeHostPortsLists();
      }

      return issues;
   }

   int getActiveConnectionsNumber() {
      int count = (int)Math.log((double)this.config.hostPorts.size()) + 1;
      return count < 2 ? 2 : count;
   }

   void initializeHostPortsLists() {
      if (this.config.hostPorts.size() == 1) {
         this.lastActive = 0;
         this.activeHostPorts.addAll(this.config.hostPorts);
         LOG.debug("There is only one hostPort '{}'", this.activeHostPorts.get(0));
      } else {
         List hostsPorts = this.config.hostPorts;
         Collections.shuffle(hostsPorts);
         int active = this.getActiveConnectionsNumber();

         for(int i = 0; i < hostsPorts.size(); ++i) {
            if (i < active) {
               this.activeHostPorts.add((String)hostsPorts.get(i));
            } else {
               this.standByHostPorts.add((String)hostsPorts.get(i));
            }
         }

         LOG.debug("Active hostPorts: {}", this.activeHostPorts);
         LOG.debug("Standby hostPorts: {}", this.standByHostPorts);
      }

   }

   String getHostPort(boolean previousOneHadError) {
      if (this.activeHostPorts.size() == 1) {
         return (String)this.activeHostPorts.get(0);
      } else {
         String hostPort;
         if (previousOneHadError && !this.standByHostPorts.isEmpty()) {
            hostPort = (String)this.standByHostPorts.remove(0);
            String goingOut = (String)this.activeHostPorts.set(this.lastActive, hostPort);
            this.standByHostPorts.add(goingOut);
            LOG.debug("Sending '{}' hostPort to standby and activating '{}' hostPost", goingOut, hostPort);
            LOG.debug("Active hostPorts: {}", this.activeHostPorts);
            LOG.debug("Standby hostPorts: {}", this.standByHostPorts);
         } else {
            this.lastActive = (this.lastActive + 1) % this.activeHostPorts.size();
         }

         hostPort = (String)this.activeHostPorts.get(this.lastActive);
         LOG.debug("Selecting hostPort '{}'", hostPort);
         return hostPort;
      }
   }

   HttpURLConnection createWriteConnection(boolean isRetry) throws IOException, StageException {
      HttpURLConnection conn = this.config.createConnection(this.getHostPort(isRetry));
      conn.setRequestMethod("POST");
      conn.setRequestProperty("Content-Type", "application/binary");
      conn.setRequestProperty("X-SDC-JSON1-FRAGMENTABLE", "true");
      conn.setDefaultUseCaches(false);
      conn.setDoOutput(true);
      conn.setDoInput(true);
      return conn;
   }

   public void write(Batch batch) throws StageException {
      ContextExtensions ext = (ContextExtensions)this.getContext();
      boolean ok = false;
      int retryCount = 0;
      String errorReason = null;

      for(HttpURLConnection conn = null; !ok && retryCount <= this.config.retriesPerBatch; ++retryCount) {
         LOG.debug("Writing out batch for entity '{}' and offset '{}' retry '{}'", new Object[]{batch.getSourceEntity(), batch.getSourceOffset(), retryCount});
         this.config.backOffWait(retryCount);

         try {
            conn = this.createWriteConnection(retryCount > 0);
            if (this.config.compression) {
               conn.setRequestProperty("X-SDC-COMPRESSION", "snappy");
            }

            OutputStream os = conn.getOutputStream();
            if (this.config.compression) {
               os = new SnappyFramedOutputStream((OutputStream)os);
            }

            RecordWriter writer = ext.createRecordWriter((OutputStream)os);
            Iterator it = batch.getRecords();

            while(it.hasNext()) {
               Record record = (Record)it.next();
               writer.write(record);
            }

            writer.close();
            ((OutputStream)os).close();
            ok = conn.getResponseCode() == 200;
            if (!ok) {
               errorReason = conn.getResponseMessage();
               LOG.warn("Batch for entity '{}' and offset '{}' could not be written out: {}", new Object[]{batch.getSourceEntity(), batch.getSourceOffset(), errorReason});
            } else {
               LOG.debug("Batch for entity '{}' and offset '{}' written out on retry '{}'", new Object[]{batch.getSourceEntity(), batch.getSourceOffset(), retryCount});
            }
         } catch (IOException var11) {
            errorReason = var11.toString();
            LOG.warn("Batch for entity '{}' and offset '{}' could not be written out: {}", new Object[]{batch.getSourceEntity(), batch.getSourceOffset(), errorReason, var11});
            if (conn != null) {
               conn.disconnect();
            }
         }
      }

      if (!ok) {
         OnRecordError onErrorRecord = ((Target.Context)this.getContext()).getOnErrorRecord();
         if (onErrorRecord == null) {
            throw new StageException(Errors.IPC_DEST_20, new Object[]{errorReason});
         }

         this.errorRecordHandler.onError(Lists.newArrayList(batch.getRecords()), new StageException(Errors.IPC_DEST_20, new Object[]{errorReason}));
      }

   }
}
