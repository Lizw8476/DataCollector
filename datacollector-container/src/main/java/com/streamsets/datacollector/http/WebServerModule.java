package com.streamsets.datacollector.http;

import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.jmx.JmxReporter;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.publicrestapi.PublicRestAPI;
import com.streamsets.datacollector.restapi.RestAPI;
import com.streamsets.datacollector.restapi.configuration.RestAPIResourceConfig;
import com.streamsets.datacollector.restapi.rbean.json.RJson;
import com.streamsets.datacollector.restapi.rbean.rest.RestResourceContextFilter;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.task.TaskWrapper;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.websockets.SDCWebSocketServlet;
import com.streamsets.pipeline.http.MDCFilter;
import dagger.Module;
import dagger.Provides;
import dagger.Provides.Type;
import io.swagger.util.Json;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.servlet.DispatcherType;
import org.eclipse.jetty.server.handler.gzip.GzipHandler;
import org.eclipse.jetty.servlet.FilterHolder;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.eclipse.jetty.servlets.CrossOriginFilter;
import org.eclipse.jetty.servlets.HeaderFilter;
import org.glassfish.jersey.servlet.ServletContainer;

@Module(
   injects = {TaskWrapper.class, Manager.class},
   library = true,
   complete = false
)
public class WebServerModule {
   private final Manager mgr;
   private final String SWAGGER_PACKAGE = "io.swagger.jaxrs.listing";

   public WebServerModule(Manager pipelineManager) {
      this.mgr = pipelineManager;
   }

   @Provides
   public Manager provideManager() {
      return this.mgr;
   }

   @Provides(
      type = Type.SET_VALUES
   )
   Set<WebAppProvider> provideWebApps() {
      return Collections.emptySet();
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideStaticWeb(final RuntimeInfo runtimeInfo, final Configuration conf) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            ServletHolder servlet = new ServletHolder(new StaticWebServlet(runtimeInfo, conf));
            servlet.setInitParameter("dirAllowed", "false");
            servlet.setInitParameter("resourceBase", runtimeInfo.getStaticWebDir());
            servlet.setInitParameter("cacheControl", "max-age=0,public");
            context.addServlet(servlet, "/*");
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideGzipHandler() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setGzipHandler(new GzipHandler());
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideMDCFilter() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder filter = new FilterHolder(new MDCFilter());
            context.addFilter(filter, "/*", EnumSet.of(DispatcherType.REQUEST));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideHeaderFilter(final Configuration conf) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder filter = new FilterHolder(new HeaderFilter());
            StringBuilder headerConfigVal = new StringBuilder("set X-Frame-Options: DENY");
            boolean isHstsRequired = conf.get("https.require.hsts", false);
            int httpsPort = conf.get("https.port", -1);
            if (httpsPort != -1 && isHstsRequired) {
               headerConfigVal.append(",");
               headerConfigVal.append(System.getProperty("line.separator"));
               headerConfigVal.append("set Strict-Transport-Security: max-age=15768000");
            }

            filter.setInitParameter("headerConfig", headerConfigVal.toString());
            context.addFilter(filter, "/*", EnumSet.of(DispatcherType.FORWARD, DispatcherType.REQUEST, DispatcherType.INCLUDE, DispatcherType.ASYNC, DispatcherType.ERROR));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideLocaleDetector() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder filter = new FilterHolder(new LocaleDetectorFilter());
            context.addFilter(filter, "/rest/*", EnumSet.of(DispatcherType.REQUEST));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideJMX(final MetricRegistry metrics) {
      return new ContextConfigurator() {
         private JmxReporter reporter;

         public void init(ServletContextHandler context) {
            context.setAttribute("com.codahale.metrics.servlets.MetricsServlet.registry", metrics);
            ServletHolder servlet = new ServletHolder(new JMXJsonServlet());
            context.addServlet(servlet, "/rest/v1/system/jmx");
         }

         public void start() {
            this.reporter = JmxReporter.forRegistry(metrics).build();
            this.reporter.start();
         }

         public void stop() {
            if (this.reporter != null) {
               this.reporter.stop();
               this.reporter.close();
            }

         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideLoginServlet() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            ServletHolder holderEvents = new ServletHolder(new LoginServlet());
            context.addServlet(holderEvents, "/login");
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideCrossOriginFilter(final Configuration conf) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder crossOriginFilter = new FilterHolder(CrossOriginFilter.class);
            Map params = new HashMap();
            params.put("allowedOrigins", conf.get("http.access.control.allow.origin", "*"));
            params.put("allowedMethods", conf.get("http.access.control.allow.methods", "GET, POST, PUT, DELETE, OPTIONS, HEAD"));
            params.put("allowedHeaders", conf.get("http.access.control.allow.headers", "origin, content-type, cache-control, accept, authorization, x-requested-by, x-ss-user-auth-token, x-ss-rest-call"));
            params.put("exposedHeaders", conf.get("http.access.control.exposed.headers", "X-SDC-LOG-PREVIOUS-OFFSET, content-disposition"));
            crossOriginFilter.setInitParameters(params);
            context.addFilter(crossOriginFilter, "/*", EnumSet.of(DispatcherType.REQUEST));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideWebSocketServlet(final Configuration configuration, final RuntimeInfo runtimeInfo, final EventListenerManager eventListenerManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            ServletHolder holderEvents = new ServletHolder(new SDCWebSocketServlet(configuration, runtimeInfo, eventListenerManager));
            context.addServlet(holderEvents, "/rest/v1/webSocket");
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideNoAuthenticationRoles(final Configuration configuration, final RuntimeInfo runtimeInfo) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            if (configuration.get("http.authentication", "none").equals("none") && !runtimeInfo.isDPMEnabled()) {
               FilterHolder filter = new FilterHolder(new AlwaysAllRolesFilter());
               context.addFilter(filter, "/*", EnumSet.of(DispatcherType.REQUEST));
            }

         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideRestResourceContext() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder filter = new FilterHolder(new RestResourceContextFilter());
            context.addFilter(filter, "/rest/*", EnumSet.of(DispatcherType.REQUEST));
            context.addFilter(filter, "/public-rest/*", EnumSet.of(DispatcherType.REQUEST));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideJersey() {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            ServletHolder protectedRest = new ServletHolder(new ServletContainer());
            protectedRest.setInitParameter("jersey.config.server.provider.packages", "io.swagger.jaxrs.listing," + RestAPI.class.getPackage().getName());
            protectedRest.setInitParameter("javax.ws.rs.Application", RestAPIResourceConfig.class.getName());
            context.addServlet(protectedRest, "/rest/*");
            RJson.configureRJsonForSwagger(Json.mapper());
            ServletHolder publicRest = new ServletHolder(new ServletContainer());
            publicRest.setInitParameter("jersey.config.server.provider.packages", PublicRestAPI.class.getPackage().getName());
            publicRest.setInitParameter("javax.ws.rs.Application", RestAPIResourceConfig.class.getName());
            context.addServlet(publicRest, "/public-rest/*");
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator providePipelineStore(final PipelineStoreTask pipelineStore) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("pipeline-store", pipelineStore);
         }
      };
   }

   @Provides(
           type = Type.SET
   )
   ContextConfigurator provideFragmentStore(final FragmentStoreTask fragmentStore) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("fragment-store", fragmentStore);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideAclStore(final AclStoreTask aclStore) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("acl-store", aclStore);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideSupportBundleManager(final SupportBundleManager supportBundleManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("support-bundle-manager", supportBundleManager);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideRemoteEventHandlerTask(final EventHandlerTask eventHandlerTask) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("event-handler-task", eventHandlerTask);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideBlobStoreTask(final BlobStoreTask blobStoreTask) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("blob-store-task", blobStoreTask);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideCredentialStoreTask(final CredentialStoresTask credentialStoreTask) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("credential-store-task", credentialStoreTask);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideStageLibrary(final StageLibraryTask stageLibrary) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("stage-library", stageLibrary);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideConfiguration(final Configuration configuration) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("configuration", configuration);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator providePipelineStateManager(final Manager pipelineManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("pipeline-manager", pipelineManager);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideActivation(final Activation activation) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("activation", activation);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideRuntimeInfo(final RuntimeInfo runtimeInfo) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("runtime-info", runtimeInfo);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideBuildInfo(final BuildInfo buildInfo) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("build-info", buildInfo);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideStatsInfo(final StatsCollector statsCollector) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("stats-collector", statsCollector);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideUserGroupManager(final UserGroupManager userGroupManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("user-group-manager", userGroupManager);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideUsersManager(final UsersManager usersManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("users-manager", usersManager);
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideSubjectInContext(UserGroupManager userGroupManager) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            FilterHolder filter = new FilterHolder(new GroupsInScopeFilter());
            context.addFilter(filter, "/*", EnumSet.of(DispatcherType.REQUEST));
         }
      };
   }

   @Provides(
      type = Type.SET
   )
   ContextConfigurator provideSnapshotStore(final SnapshotStore snapshotStore) {
      return new ContextConfigurator() {
         public void init(ServletContextHandler context) {
            context.setAttribute("snapshot-store", snapshotStore);
         }
      };
   }
}
