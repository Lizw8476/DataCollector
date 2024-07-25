package com.streamsets.pipeline.stage.executor.databricks;

import com.fasterxml.jackson.jaxrs.json.JacksonJsonProvider;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.lib.http.GrizzlyClientCustomizer;
import com.streamsets.pipeline.lib.http.HttpProxyConfigBean;
import com.streamsets.pipeline.lib.http.JerseyClientUtil;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.ClientRequestFilter;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.grizzly.connector.GrizzlyConnectorProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabricksJobExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(DatabricksJobExecutor.class);
   private final DatabricksConfigBean databricksConfigBean;
   private Client client;
   private static final String SPARK_GROUP = "SPARK";
   private static final String APPLICATION_GROUP = "APPLICATION";
   private static final String PREFIX = "conf.";
   private static final String RUN_NOW_URL = "/api/2.0/jobs/run-now";
   private static final String LIST_URL = "/api/2.0/jobs/get";
   public static final String APP_SUBMITTED_EVENT = "AppSubmittedEvent";
   public static final String APP_ID = "app-id";
   public static final EventCreator JOB_CREATED = (new EventCreator.Builder("AppSubmittedEvent", 1)).withRequiredField("app-id").build();
   private String baseUrl;

   public DatabricksJobExecutor(DatabricksConfigBean configs) {
      this.databricksConfigBean = configs;
   }

   public List init() {
      List issues = new ArrayList();
      Optional.ofNullable(databricksConfigBean.init(getContext(), PREFIX)).ifPresent(issues::addAll);

      this.baseUrl = this.databricksConfigBean.baseUrl.endsWith("/") ? this.databricksConfigBean.baseUrl.substring(0, this.databricksConfigBean.baseUrl.length() - 1) : this.databricksConfigBean.baseUrl;
      HttpProxyConfigBean proxyConf = this.databricksConfigBean.proxyConfigBean;
      String proxyUsername = null;
      String proxyPassword = null;
      if (this.databricksConfigBean.useProxy) {
         proxyUsername = proxyConf.resolveUsername(this.getContext(), "PROXY", "conf.proxyConfigBean.", issues);
         proxyPassword = proxyConf.resolvePassword(this.getContext(), "PROXY", "conf.proxyConfigBean.", issues);
      }

      if (issues.isEmpty()) {
         ClientConfig clientConfig = (new ClientConfig()).property("jersey.config.client.async.threadPoolSize", 1).property("jersey.config.client.request.entity.processing", RequestEntityProcessing.BUFFERED);
         if (this.databricksConfigBean.useProxy) {
            clientConfig = clientConfig.connectorProvider(new GrizzlyConnectorProvider(new GrizzlyClientCustomizer(true, proxyUsername, proxyPassword)));
         }

         ClientBuilder builder = (ClientBuilder)this.getClientBuilder().withConfig(clientConfig).register(JacksonJsonProvider.class);
         HttpAuthenticationFeature auth = null;
         String username;
         if (this.databricksConfigBean.credentialsConfigBean.credentialType == CredentialType.PASSWORD) {
            username = this.databricksConfigBean.credentialsConfigBean.resolveUsername(this.getContext(), "CREDENTIALS", "conf.credentialsConfigBean.", issues);
            String password = this.databricksConfigBean.credentialsConfigBean.resolvePassword(this.getContext(), "CREDENTIALS", "conf.credentialsConfigBean.", issues);
            auth = HttpAuthenticationFeature.basic(username, password);
            builder.register(auth);
         } else {
            username = this.databricksConfigBean.credentialsConfigBean.resolveToken(this.getContext(), "CREDENTIALS", "conf.credentialsConfigBean.", issues);
            builder.register((ClientRequestFilter)(requestContext) -> {
               requestContext.getHeaders().add("Authorization", "Bearer " + username);
            });
         }

         JerseyClientUtil.configureSslContext(this.databricksConfigBean.tlsConfigBean, builder);
         if (this.databricksConfigBean.useProxy) {
            JerseyClientUtil.configureProxy(proxyConf.uri, proxyUsername, proxyPassword, builder);
         }

         this.client = builder.build();
         this.validateWithDatabricks(this.getContext(), issues);
         this.publishLineageEvent();
      }

      return issues;
   }

   @VisibleForTesting
   protected ClientBuilder getClientBuilder() {
      return ClientBuilder.newBuilder();
   }

   private void validateWithDatabricks(Stage.Context context, List issues) {
      try {
         Response listResponse = this.client.target(this.baseUrl + "/api/2.0/jobs/get").queryParam("job_id", new Object[]{this.databricksConfigBean.jobId}).request(new MediaType[]{MediaType.APPLICATION_JSON_TYPE}).buildGet().invoke();
         switch (listResponse.getStatus()) {
            case 200:
               this.verifyTaskType(context, issues, listResponse);
               break;
            case 400:
               issues.add(context.createConfigIssue("APPLICATION", "conf.jobId", Errors.DATABRICKS_01, new Object[]{this.databricksConfigBean.jobId}));
               break;
            case 401:
            case 403:
               String credentialField = this.databricksConfigBean.credentialsConfigBean.credentialType == CredentialType.PASSWORD ? "conf.credentialsConfigBean.username" : "conf.credentialsConfigBean.token";
               issues.add(context.createConfigIssue("CREDENTIALS", credentialField, Errors.DATABRICKS_05, new Object[]{this.databricksConfigBean.jobId}));
               break;
            default:
               issues.add(context.createConfigIssue("APPLICATION", "conf.jobId", Errors.DATABRICKS_03, new Object[0]));
         }
      } catch (Exception var5) {
         LOG.error("Error while listing job id", var5);
         issues.add(context.createConfigIssue("SPARK", "conf.baseUrl", Errors.DATABRICKS_02, new Object[0]));
      }

   }

   private void verifyTaskType(Stage.Context context, List issues, Response listResponse) {
      listResponse.bufferEntity();
      Map result = (Map)listResponse.readEntity(Map.class);
      Map settings = (Map)result.get("settings");
      if (this.databricksConfigBean.jobType == JobType.JAR && !this.verifyJarTask(settings) || this.databricksConfigBean.jobType == JobType.NOTEBOOK && !this.verifyNotebookTask(settings)) {
         JobType expected = this.databricksConfigBean.jobType;
         JobType actual = expected == JobType.JAR ? JobType.NOTEBOOK : JobType.JAR;
         issues.add(context.createConfigIssue("APPLICATION", "conf.jobType", Errors.DATABRICKS_04, new Object[]{this.databricksConfigBean.jobId, expected.getLabel(), actual.getLabel()}));
      }

   }

   private boolean verifyJarTask(Map settings) {
      return settings.containsKey("spark_jar_task");
   }

   private boolean verifyNotebookTask(Map settings) {
      return settings.containsKey("notebook_task");
   }

   public void write(Batch batch) throws StageException {
      Iterator batchIterator = batch.getRecords();

      while(batchIterator.hasNext()) {
         Record record = (Record)batchIterator.next();
         Entity jobJson;
         if (this.databricksConfigBean.jobType == JobType.JAR) {
            List params = this.databricksConfigBean.evaluateJarELs(record);
            jobJson = Entity.json(new RunJarJobJson(this.databricksConfigBean.jobId, params));
         } else {
            Map params = this.databricksConfigBean.evaluateNotebookELs(record);
            jobJson = Entity.json(new RunNotebookJobJson(this.databricksConfigBean.jobId, params));
         }

         Response response = this.client.target(this.baseUrl + "/api/2.0/jobs/run-now").request().buildPost(jobJson).invoke();
         if (response.getStatus() != 200) {
            throw new StageException(Errors.DATABRICKS_06, new Object[]{this.databricksConfigBean.jobId, response.readEntity(String.class)});
         }

         RunJobResponseJson responseJson = (RunJobResponseJson)response.readEntity(RunJobResponseJson.class);
         LOG.info("Job launched. The sequence number of this run among all runs of the job is: {}", responseJson.getNumberInJob());
         long runId = responseJson.getRunId();
         LOG.info("Spark application launched with app id: '{}'", runId);
         JOB_CREATED.create((Target.Context)this.getContext()).with("app-id", runId).createAndSend();
      }

   }

   void publishLineageEvent() {
      LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_WRITTEN);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.DATABRICKS.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, ((Target.Context)this.getContext()).getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.baseUrl);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), "Databricks Job");
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), "Databricks Job");
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), LineageEventValueType.NONE.getLabel());
      event.setProperties(props);
      ((Target.Context)this.getContext()).publishLineageEvent(event);
   }
}
