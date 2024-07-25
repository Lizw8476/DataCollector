package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.bundles.SupportBundleManager;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.event.handler.EventHandlerTask;
import com.streamsets.datacollector.execution.Manager;
import com.streamsets.datacollector.execution.SnapshotStore;
import com.streamsets.datacollector.http.RolesAnnotationFilter;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.RestAPI;
import com.streamsets.datacollector.restapi.rbean.rest.PaginationInfoInjectorBinder;
import com.streamsets.datacollector.security.usermgnt.UsersManager;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import io.swagger.jaxrs.config.BeanConfig;
import io.swagger.jaxrs.listing.ApiListingResource;
import io.swagger.jaxrs.listing.SwaggerSerializers;
import io.swagger.models.Info;
import java.net.URI;
import java.security.Principal;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.server.ResourceConfig;

public class RestAPIResourceConfig extends ResourceConfig {
   public RestAPIResourceConfig() {
      this.register(new AbstractBinder() {
         protected void configure() {
            this.bindFactory(FragmentStoreInjector.class).to(FragmentStoreTask.class);
            this.bindFactory(PipelineStoreInjector.class).to(PipelineStoreTask.class);
            this.bindFactory(AclStoreInjector.class).to(AclStoreTask.class);
            this.bindFactory(StageLibraryInjector.class).to(StageLibraryTask.class);
            this.bindFactory(PrincipalInjector.class).to(Principal.class);
            this.bindFactory(URIInjector.class).to(URI.class);
            this.bindFactory(ConfigurationInjector.class).to(Configuration.class);
            this.bindFactory(RuntimeInfoInjector.class).to(RuntimeInfo.class);
            this.bindFactory(BuildInfoInjector.class).to(BuildInfo.class);
            this.bindFactory(StatsCollectorInjector.class).to(StatsCollector.class);
            this.bindFactory(StandAndClusterManagerInjector.class).to(Manager.class);
            this.bindFactory(SupportBundleInjector.class).to(SupportBundleManager.class);
            this.bindFactory(EventHandlerTaskInjector.class).to(EventHandlerTask.class);
            this.bindFactory(BlobStoreTaskInjector.class).to(BlobStoreTask.class);
            this.bindFactory(CredentialStoreTaskInjector.class).to(CredentialStoresTask.class);
            this.bindFactory(SnapshotStoreInjector.class).to(SnapshotStore.class);
            this.bindFactory(UserGroupManagerInjector.class).to(UserGroupManager.class);
            this.bindFactory(UsersManagerInjector.class).to(UsersManager.class);
            this.bindFactory(ActivationInjector.class).to(Activation.class);
         }
      });
      this.register(new PaginationInfoInjectorBinder());
      this.register(RolesAnnotationFilter.class);
      this.register(CustomCsrfProtectionFilter.class);
      this.register(MultiPartFeature.class);
      this.register(ApiListingResource.class);
      this.register(SwaggerSerializers.class);
      this.register(RestResponseFilter.class);
      BeanConfig beanConfig = new BeanConfig();
      beanConfig.setVersion("1.0.0");
      beanConfig.setBasePath("/rest");
      beanConfig.setResourcePackage(RestAPI.class.getPackage().getName());
      beanConfig.setScan(true);
      beanConfig.setTitle("Data Collector RESTful API");
      Info info = new Info();
      info.setTitle("Data Collector RESTful API");
      info.setDescription("An Enterprise-Grade Approach to Managing Big Data in Motion");
      info.setVersion("1.0.0");
      beanConfig.setInfo(info);
   }
}
