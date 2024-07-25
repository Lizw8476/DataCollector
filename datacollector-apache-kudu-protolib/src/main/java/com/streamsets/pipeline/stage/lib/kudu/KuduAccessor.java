package com.streamsets.pipeline.stage.lib.kudu;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.common.kudu.KuduConnection;
import com.streamsets.pipeline.stage.destination.kudu.Groups;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.apache.kudu.client.AsyncKuduClient;
import org.apache.kudu.client.AsyncKuduSession;
import org.apache.kudu.client.KuduClient;
import org.apache.kudu.client.KuduException;
import org.apache.kudu.client.KuduSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KuduAccessor {
   private static final Logger LOG = LoggerFactory.getLogger(KuduAccessor.class);
   private final KuduConnection connection;
   private KuduClient client;
   private AsyncKuduClient asyncClient;
   private final ConcurrentLinkedQueue sessions = new ConcurrentLinkedQueue();
   private final ConcurrentLinkedQueue asyncSessions = new ConcurrentLinkedQueue();

   public KuduAccessor(KuduConnection connection) {
      this.connection = connection;
   }

   public List verify(Stage.Context context) {
      List issues = new ArrayList();

      try {
         this.verify();
      } catch (KuduException var4) {
         issues.add(context.createConfigIssue(Groups.KUDU.name(), "kuduConfigBean.connection.kuduMaster", Errors.KUDU_00, new Object[]{this.connection.kuduMaster}));
      }

      return issues;
   }

   public void verify() throws KuduException {
      try {
         this.getKuduClient().getTablesList();
      } catch (KuduException var4) {
         if (this.client != null || this.asyncClient != null) {
            try {
               this.close();
            } catch (Exception var3) {
               LOG.info("Unable to close Kudu clients. No problem as still the invoking stage will fail...", var3);
            }
         }

         throw var4;
      }
   }

   public synchronized KuduClient getKuduClient() {
      if (this.client != null) {
         return this.client;
      } else {
         KuduClient.KuduClientBuilder builder = (new KuduClient.KuduClientBuilder(this.connection.kuduMaster)).defaultOperationTimeoutMs((long)this.connection.operationTimeout).defaultAdminOperationTimeoutMs((long)this.connection.adminOperationTimeout);
         if (this.connection.numWorkers > 0) {
            builder.workerCount(this.connection.numWorkers);
         }

         this.client = builder.build();
         return this.client;
      }
   }

   public synchronized KuduSession newSession() {
      if (this.client == null) {
         this.getKuduClient();
      }

      KuduSession session = this.client.newSession();
      this.sessions.add(session);
      return session;
   }

   public synchronized AsyncKuduClient getAsyncKuduClient() {
      if (this.asyncClient != null) {
         return this.asyncClient;
      } else {
         AsyncKuduClient.AsyncKuduClientBuilder builder = (new AsyncKuduClient.AsyncKuduClientBuilder(this.connection.kuduMaster)).defaultOperationTimeoutMs((long)this.connection.operationTimeout).defaultAdminOperationTimeoutMs((long)this.connection.adminOperationTimeout);
         if (this.connection.numWorkers > 0) {
            builder.workerCount(this.connection.numWorkers);
         }

         this.asyncClient = builder.build();
         return this.asyncClient;
      }
   }

   public synchronized AsyncKuduSession newAsyncSession() {
      if (this.asyncClient == null) {
         this.getAsyncKuduClient();
      }

      AsyncKuduSession session = this.asyncClient.newSession();
      this.asyncSessions.add(session);
      return session;
   }

   public synchronized void close() {
      this.sessions.forEach((kuduSession) -> {
         try {
            if (!kuduSession.isClosed()) {
               kuduSession.flush();
               kuduSession.close();
            }
         } catch (KuduException var2) {
            LOG.error("Unexpected Kudu exception closing Kudu session", var2);
         }

      });
      this.asyncSessions.forEach((kuduSession) -> {
         try {
            if (!kuduSession.isClosed()) {
               kuduSession.flush();
               List responses = (List)kuduSession.close().join();
               responses.forEach((response) -> {
                  if (response.hasRowError()) {
                     throw new RuntimeException("Unexpected response from Kudu async session close: " + response.getRowError().toString());
                  }
               });
            }
         } catch (InterruptedException var2) {
            LOG.error("Interrupted while closing async Kudu session", var2);
         } catch (Exception var3) {
            LOG.error("Unexpected exception closing Kudu async session", var3);
         }

      });
      if (this.client != null) {
         try {
            this.client.close();
         } catch (IllegalStateException var19) {
            LOG.warn("Kudu client was already closed", var19);
         } catch (KuduException var20) {
            if (var20.getCause() != null && var20.getCause() instanceof IllegalStateException) {
               LOG.warn("Unexpected exception closing Kudu client", var20);
               LOG.warn("Kudu client was already closed", var20.getCause());
            } else {
               LOG.error("Unexpected exception closing Kudu client", var20);
            }
         } finally {
            this.client = null;
         }
      }

      if (this.asyncClient != null) {
         try {
            this.asyncClient.close();
         } catch (IllegalStateException var16) {
            LOG.warn("Kudu async client was already closed", var16);
         } catch (Exception var17) {
            if (var17.getCause() != null && var17.getCause() instanceof IllegalStateException) {
               LOG.warn("Unexpected exception closing Kudu async client", var17);
               LOG.warn("Kudu async client was already closed", var17.getCause());
            } else {
               LOG.error("Unexpected exception closing Kudu async client", var17);
            }
         } finally {
            this.asyncClient = null;
         }
      }

   }
}
