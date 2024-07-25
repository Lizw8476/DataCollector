package com.streamsets.pipeline.lib.http;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Strings;
import com.streamsets.lib.security.http.LimitedMethodServer;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import javax.servlet.DispatcherType;
import org.eclipse.jetty.server.ConnectionFactory;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.SslConnectionFactory;
import org.eclipse.jetty.servlet.FilterHolder;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlets.CrossOriginFilter;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractHttpReceiverServer {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractHttpReceiverServer.class);
   protected final HttpConfigs configs;
   protected final BlockingQueue errorQueue;
   private Server httpServer;

   public AbstractHttpReceiverServer(HttpConfigs configs, BlockingQueue errorQueue) {
      this.configs = configs;
      this.errorQueue = errorQueue;
   }

   @VisibleForTesting
   int getJettyServerThreads(int maxConcurrentRequests) {
      int cores = Runtime.getRuntime().availableProcessors();
      int acceptors = Math.max(1, Math.min(4, cores / 8));
      int selectors = cores + 1;
      return acceptors + selectors + maxConcurrentRequests;
   }

   @VisibleForTesting
   int getJettyServerMinThreads() {
      return Math.max(this.configs.getMaxConcurrentRequests() / 2, this.getJettyServerThreads(1));
   }

   @VisibleForTesting
   int getJettyServerMaxThreads() {
      return this.getJettyServerThreads(this.configs.getMaxConcurrentRequests());
   }

   public List init(Stage.Context context) {
      List issues = new ArrayList();
      int maxThreads = this.getJettyServerMaxThreads();
      int minThreads = this.getJettyServerMinThreads();
      QueuedThreadPool threadPool = new QueuedThreadPool(maxThreads, minThreads, 60000, new ArrayBlockingQueue(maxThreads));
      threadPool.setName("http-receiver-server:" + ((Stage.Info)context.getPipelineInfo().get(0)).getInstanceName());
      threadPool.setDaemon(true);
      Server server = new LimitedMethodServer(threadPool);
      ServerConnector connector;
      if (this.configs.isTlsEnabled()) {
         LOG.debug("Configuring HTTPS");
         HttpConfiguration httpsConf = new HttpConfiguration();
         httpsConf.addCustomizer(new SecureRequestCustomizer());
         SslContextFactory sslContextFactory = new SslContextFactory.Server();
         TlsConfigBean tlsConfig = this.configs.getTlsConfigBean();

         try {
            if (tlsConfig.getKeyStore() != null) {
               sslContextFactory.setKeyStore(tlsConfig.getKeyStore());
            } else {
               sslContextFactory.setKeyStorePath(this.resolvePath(tlsConfig.keyStoreFilePath, context));
               sslContextFactory.setKeyStoreType(tlsConfig.keyStoreType.getJavaValue());
            }

            sslContextFactory.setKeyStorePassword(tlsConfig.keyStorePassword.get());
            sslContextFactory.setKeyManagerPassword(tlsConfig.keyStorePassword.get());
            sslContextFactory.setIncludeProtocols(tlsConfig.getFinalProtocols());
            sslContextFactory.setIncludeCipherSuites(tlsConfig.getFinalCipherSuites());
            if (this.configs.getNeedClientAuth()) {
               sslContextFactory.setNeedClientAuth(true);
               if (tlsConfig.getTrustStore() != null) {
                  sslContextFactory.setTrustStore(tlsConfig.getTrustStore());
               } else {
                  sslContextFactory.setTrustStorePath(this.resolvePath(tlsConfig.trustStoreFilePath, context));
                  sslContextFactory.setTrustStoreType(tlsConfig.trustStoreType.getJavaValue());
               }

               sslContextFactory.setTrustStorePassword(tlsConfig.trustStorePassword.get());
               sslContextFactory.setTrustManagerFactoryAlgorithm(tlsConfig.trustStoreAlgorithm);
            }
         } catch (Exception var12) {
            issues.add(context.createConfigIssue("HTTP", "", HttpServerErrors.HTTP_SERVER_ORIG_12, new Object[]{var12.getMessage()}));
         }

         connector = new ServerConnector(server, new ConnectionFactory[]{new SslConnectionFactory(sslContextFactory, "http/1.1"), new HttpConnectionFactory(httpsConf)});
      } else {
         LOG.debug("Configuring HTTP");
         connector = new ServerConnector(server);
      }

      connector.setPort(this.configs.getPort());
      server.setConnectors(new Connector[]{connector});
      ServletContextHandler contextHandler = new ServletContextHandler();
      FilterHolder crossOriginFilter = new FilterHolder(CrossOriginFilter.class);
      Map params = new HashMap();
      params.put("allowedOrigins", "*");
      params.put("allowedHeaders", "*");
      crossOriginFilter.setInitParameters(params);
      contextHandler.addFilter(crossOriginFilter, "/*", EnumSet.of(DispatcherType.REQUEST));
      this.addReceiverServlet(context, contextHandler);
      contextHandler.setContextPath("/");
      server.setHandler(contextHandler);
      this.httpServer = server;
      return issues;
   }

   public String startServer() throws StageException {
      try {
         this.httpServer.start();
         LOG.debug("Running, port '{}', TLS '{}'", this.configs.getPort(), this.configs.isTlsEnabled());
         return this.httpServer.getURI().toString();
      } catch (Exception var2) {
         throw new StageException(HttpServerErrors.HTTP_SERVER_ORIG_20, new Object[]{var2.getMessage()});
      }
   }

   public boolean isRunning() throws StageException {
      return this.httpServer.isRunning();
   }

   public void destroy() {
      LOG.debug("Shutting down, port '{}', TLS '{}'", this.configs.getPort(), this.configs.isTlsEnabled());
      if (this.httpServer != null) {
         try {
            this.setShuttingDown();
            this.httpServer.stop();
         } catch (Exception var2) {
            LOG.warn("Error while shutting down: {}", var2.toString(), var2);
         }

         this.httpServer = null;
      }

   }

   public abstract void addReceiverServlet(Stage.Context var1, ServletContextHandler var2);

   public abstract void setShuttingDown();

   private String resolvePath(String path, Stage.Context context) {
      if (Strings.isNullOrEmpty(path)) {
         return null;
      } else {
         Path p = Paths.get(path);
         if (!p.isAbsolute()) {
            p = Paths.get(context.getResourcesDirectory(), p.toString());
         }

         return p.toString();
      }
   }
}
