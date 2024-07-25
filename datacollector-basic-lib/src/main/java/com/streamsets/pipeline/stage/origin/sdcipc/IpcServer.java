package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import javax.servlet.DispatcherType;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.eclipse.jetty.server.ConnectionFactory;
import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.SecureRequestCustomizer;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.SslConnectionFactory;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.util.thread.QueuedThreadPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IpcServer {
   private static final Logger LOG = LoggerFactory.getLogger(IpcServer.class);
   private final Stage.Context context;
   private final Configs configs;
   private Server httpServer;
   private final BlockingQueue queue;
   private IpcServlet servlet;

   public IpcServer(Stage.Context context, Configs configs) {
      this.context = context;
      this.configs = configs;
      this.queue = new SynchronousQueue();
   }

   private int getJettyServerMinimumThreads() {
      int cores = Runtime.getRuntime().availableProcessors();
      int acceptors = Math.max(1, Math.min(4, cores / 8));
      int selectors = cores + 1;
      return acceptors + selectors + 1;
   }

   public void start() throws Exception {
      int numberOfThreads = this.getJettyServerMinimumThreads();
      QueuedThreadPool threadPool = new QueuedThreadPool(numberOfThreads, numberOfThreads, 60000, new ArrayBlockingQueue(20));
      threadPool.setName("sdcipc-server");
      threadPool.setDaemon(true);
      Server server = new Server(threadPool);
      ServerConnector connector;
      if (this.configs.tlsConfigBean.isEnabled()) {
         LOG.debug("Configuring over HTTPS");
         HttpConfiguration httpsConf = new HttpConfiguration();
         httpsConf.addCustomizer(new SecureRequestCustomizer());
         SslContextFactory sslContextFactory = new SslContextFactory.Server();
         TlsConfigBean tlsConfig = this.configs.getTlsConfigBean();
         sslContextFactory.setKeyStore(tlsConfig.getKeyStore());
         sslContextFactory.setKeyStorePassword(tlsConfig.keyStorePassword.get());
         sslContextFactory.setKeyManagerPassword(tlsConfig.keyStorePassword.get());
         sslContextFactory.setSslContext(tlsConfig.getSslContext());
         sslContextFactory.setIncludeProtocols(tlsConfig.getFinalProtocols());
         sslContextFactory.setIncludeCipherSuites(tlsConfig.getFinalCipherSuites());
         connector = new ServerConnector(server, new ConnectionFactory[]{new SslConnectionFactory(sslContextFactory, "http/1.1"), new HttpConnectionFactory(httpsConf)});
      } else {
         LOG.debug("Configuring over HTTP");
         connector = new ServerConnector(server);
      }

      connector.setPort(this.configs.port);
      server.setConnectors(new Connector[]{connector});
      this.servlet = new IpcServlet(this.context, this.configs, this.queue);
      ServletContextHandler contextHandler = new ServletContextHandler();
      contextHandler.addFilter(DisableTraceFilter.class, "/*", EnumSet.allOf(DispatcherType.class));
      contextHandler.addServlet(new ServletHolder(new PingServlet()), "/ping");
      contextHandler.addServlet(new ServletHolder(this.servlet), "/ipc/v1");
      contextHandler.setContextPath("/");
      server.setHandler(contextHandler);
      server.start();
      LOG.info("Running, port '{}', TLS '{}'", this.configs.port, this.configs.tlsConfigBean.isEnabled());
      this.httpServer = server;
   }

   public void stop() {
      LOG.info("Shutting down, port '{}', TLS '{}'", this.configs.port, this.configs.tlsConfigBean.isEnabled());
      if (this.httpServer != null) {
         try {
            this.servlet.setShuttingDown();

            try {
               long start = System.currentTimeMillis();

               while(this.servlet.isInPost() && System.currentTimeMillis() - start < 30000L) {
                  Thread.sleep(50L);
               }

               if (this.servlet.isInPost()) {
                  this.cancelBatch();
                  LOG.warn("Servlet not completing POST after 30secs, forcing a shutdown");
               }
            } catch (InterruptedException var3) {
               Thread.currentThread().interrupt();
            }

            this.httpServer.stop();
         } catch (Exception var4) {
            LOG.warn("Error while shutting down: {}", var4.toString(), var4);
         }

         this.httpServer = null;
      }

   }

   public List poll(long secs) throws InterruptedException {
      return (List)this.queue.poll(secs, TimeUnit.SECONDS);
   }

   public void cancelBatch() {
      LOG.debug("Cancel batch");
      this.servlet.batchCancelled();
      synchronized(this.queue) {
         this.queue.notify();
      }
   }

   public void doneWithBatch() {
      LOG.debug("Done with batch");
      this.servlet.batchDone();
      synchronized(this.queue) {
         this.queue.notify();
      }
   }

   public static class DisableTraceFilter implements Filter {
      public void init(FilterConfig filterConfig) throws ServletException {
      }

      public void doFilter(ServletRequest request, ServletResponse response, FilterChain filterChain) throws IOException, ServletException {
         HttpServletRequest httpRequest = (HttpServletRequest)request;
         HttpServletResponse httpResponse = (HttpServletResponse)response;
         if ("TRACE".equals(httpRequest.getMethod())) {
            httpResponse.setStatus(403);
         } else {
            filterChain.doFilter(request, response);
         }

      }

      public void destroy() {
      }
   }
}
