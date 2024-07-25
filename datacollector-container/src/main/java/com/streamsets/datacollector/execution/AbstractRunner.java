package com.streamsets.datacollector.execution;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.event.binding.MessagingDtoJsonMapper;
import com.streamsets.datacollector.event.binding.MessagingJsonToFromDto;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.event.json.PipelineStartEventJson;
import com.streamsets.datacollector.execution.alerts.EmailNotifier;
import com.streamsets.datacollector.execution.alerts.WebHookNotifier;
import com.streamsets.datacollector.execution.runner.common.PipelineRunnerException;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.AclStoreTask;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.lib.security.acl.dto.Acl;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractRunner implements Runner {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractRunner.class);
   public static final String RUNTIME_PARAMETERS_ATTR = "RUNTIME_PARAMETERS";
   public static final String INTERCEPTOR_CONFIGS_ATTR = "INTERCEPTOR_CONFIGS";
   public static final String ANTENNA_DOCTOR_MESSAGES_ATTR = "ANTENNA_DOCTOR_MESSAGES";
   public static final String ERROR_STACKTRACE_ATTR = "ERROR_STACKTRACE";
   public static final String ERROR_MESSAGE_ATTR = "ERROR_MESSAGE";
   public static final String ERROR_CODE_ATTR = "ERROR_CODE";
   private final String name;
   private final String rev;
   private final HashMap connections;
   @Inject
   AclStoreTask aclStoreTask;
   @Inject
   EventListenerManager eventListenerManager;
   @Inject
   PipelineStoreTask pipelineStore;

   public FragmentStoreTask getFragmentStore() {
      return fragmentStore;
   }

   public void setFragmentStore(FragmentStoreTask fragmentStore) {
      this.fragmentStore = fragmentStore;
   }

   @Inject
   FragmentStoreTask fragmentStore;
   @Inject
   PipelineStateStore pipelineStateStore;
   @Inject
   StageLibraryTask stageLibrary;
   @Inject
   CredentialStoresTask credentialStoresTask;
   @Inject
   RuntimeInfo runtimeInfo;
   @Inject
   BuildInfo buildInfo;
   @Inject
   Configuration configuration;
   private Runner.StartPipelineContext startPipelineContext;

   public AbstractRunner(String name, String rev) {
      this.name = name;
      this.rev = rev;
      this.connections = new HashMap();
   }

   protected AbstractRunner(String name, String rev, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, PipelineStateStore pipelineStateStore, PipelineStoreTask pipelineStore, FragmentStoreTask fragmentStore, StageLibraryTask stageLibrary, EventListenerManager eventListenerManager, AclStoreTask aclStore) {
      this(name, rev);
      this.aclStoreTask = aclStore;
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.pipelineStateStore = pipelineStateStore;
      this.pipelineStore = pipelineStore;
      this.fragmentStore = fragmentStore;
      this.stageLibrary = stageLibrary;
      this.eventListenerManager = eventListenerManager;
   }

   public String getName() {
      return this.name;
   }

   public String getRev() {
      return this.rev;
   }

   public Map getConnections() {
      return this.connections;
   }

   protected AclStoreTask getAclStore() {
      return this.aclStoreTask;
   }

   protected EventListenerManager getEventListenerManager() {
      return this.eventListenerManager;
   }

   protected PipelineStoreTask getPipelineStore() {
      return this.pipelineStore;
   }

   protected PipelineStateStore getPipelineStateStore() {
      return this.pipelineStateStore;
   }

   protected StageLibraryTask getStageLibrary() {
      return this.stageLibrary;
   }

   protected CredentialStoresTask getCredentialStores() {
      return this.credentialStoresTask;
   }

   protected RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   protected BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   protected Configuration getConfiguration() {
      return this.configuration;
   }

   public PipelineConfiguration getPipelineConfiguration(String user) throws PipelineException {
      return this.getPipelineConf(this.getName(), this.getRev(), user);
   }

   public PipelineConfiguration getPipelineConfigurationWithoutValidation() throws PipelineException {
      return this.getPipelineConfWithoutValidation(this.getName(), this.getRev());
   }

   public PipelineState getState() throws PipelineStoreException {
      return this.pipelineStateStore.getState(this.getName(), this.getRev());
   }

   public List getHistory() throws PipelineStoreException {
      return this.pipelineStateStore.getHistory(this.getName(), this.getRev(), false);
   }

   public void deleteHistory() {
      this.pipelineStateStore.deleteHistory(this.getName(), this.getRev());
   }

   public Map createStateAttributes() throws PipelineStoreException {
      Map attributes = new HashMap(this.getState().getAttributes());
      if (this.startPipelineContext != null) {
         attributes.put("RUNTIME_PARAMETERS", this.startPipelineContext.getRuntimeParameters());
      }

      List interceptors = new ArrayList();

      try {
         Iterator var3 = this.startPipelineContext.getInterceptorConfigurations().iterator();

         while(var3.hasNext()) {
            PipelineStartEvent.InterceptorConfiguration config = (PipelineStartEvent.InterceptorConfiguration)var3.next();
            interceptors.add(MessagingJsonToFromDto.INSTANCE.serialize(MessagingDtoJsonMapper.INSTANCE.toInterceptorConfigurationJson(config)));
         }
      } catch (JsonProcessingException var5) {
         throw new PipelineStoreException(ContainerError.CONTAINER_0214, new Object[]{var5});
      }

      attributes.put("INTERCEPTOR_CONFIGS", interceptors);
      return attributes;
   }

   public Map createNewStateAttributes() throws PipelineStoreException {
      Map attributes = this.createStateAttributes();
      attributes.remove("ANTENNA_DOCTOR_MESSAGES");
      attributes.remove("ERROR_STACKTRACE");
      attributes.remove("ERROR_MESSAGE");
      attributes.remove("ERROR_CODE");
      return attributes;
   }

   protected void setStartPipelineContext(Runner.StartPipelineContext context) {
      this.startPipelineContext = context;
   }

   @VisibleForTesting
   public Runner.StartPipelineContext getStartPipelineContext() {
      return this.startPipelineContext;
   }

   @VisibleForTesting
   public Runner.StartPipelineContext loadStartPipelineContextFromState(String user, List groups) throws PipelineStoreException {
      PipelineState pipelineState = this.getState();
      Map attributes = pipelineState.getAttributes();
      Map runtimeParameters = null;
      List interceptors = null;
      if (attributes != null && attributes.containsKey("RUNTIME_PARAMETERS")) {
         runtimeParameters = (Map)attributes.get("RUNTIME_PARAMETERS");
      }

      if (attributes != null && attributes.containsKey("INTERCEPTOR_CONFIGS")) {
         TypeReference<PipelineStartEventJson.InterceptorConfigurationJson> typeRef = new TypeReference<PipelineStartEventJson.InterceptorConfigurationJson>() {
         };
         try {
            interceptors = new ArrayList();
            Iterator var8 = ((List)attributes.get("INTERCEPTOR_CONFIGS")).iterator();

            while(var8.hasNext()) {
               String jsonConfig = (String)var8.next();
               PipelineStartEventJson.InterceptorConfigurationJson config = (PipelineStartEventJson.InterceptorConfigurationJson)MessagingJsonToFromDto.INSTANCE.deserialize(jsonConfig, typeRef);
               interceptors.add(MessagingDtoJsonMapper.INSTANCE.asInterceptorConfigurationDto(config));
            }
         } catch (IOException var11) {
            throw new PipelineStoreException(ContainerError.CONTAINER_0214, new Object[]{var11});
         }
      }

      Runner.StartPipelineContext newContext = (new StartPipelineContextBuilder(user)).withGroups(groups).withRuntimeParameters(runtimeParameters).withInterceptorConfigurations(interceptors).build();
      this.setStartPipelineContext(newContext);
      return newContext;
   }

   protected PipelineConfiguration getPipelineConfWithoutValidation(String name, String rev) throws PipelineException {
      return this.pipelineStore.load(name, rev);
   }

   protected PipelineConfiguration getPipelineConf(String name, String rev, String user) throws PipelineException {
      PipelineConfiguration load = this.pipelineStore.load(name, rev);
      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLibrary).setBuildInfo(this.buildInfo).setName(name).setPipelineConfiguration(load).setUser(user).setConnections(this.connections).build();
      PipelineConfiguration validate = validator.validate();
      if (!validator.getIssues().hasIssues()) {
         return validate;
      } else {
         LOG.error("Can't run pipeline due to issues: {}", validator.getIssues().getIssueCount());
         Iterator var7 = validator.getIssues().getIssues().iterator();

         while(var7.hasNext()) {
            Issue issue = (Issue)var7.next();
            LOG.error("Pipeline validation error: {}", issue);
         }

         throw new PipelineRunnerException(ContainerError.CONTAINER_0158, new Object[]{validator.getIssues().getIssues().size()});
      }
   }

   protected Acl getAcl(String name) throws PipelineException {
      return this.aclStoreTask.getAcl(name);
   }

   protected void registerEmailNotifierIfRequired(PipelineConfigBean pipelineConfigBean, String pipelineId, String pipelineTitle, String rev) {
      StateEventListener toRemove = null;
      List stateEventListenerList = this.eventListenerManager.getStateEventListenerList();
      Iterator var7 = stateEventListenerList.iterator();

      while(var7.hasNext()) {
         StateEventListener s = (StateEventListener)var7.next();
         if (s instanceof EmailNotifier && ((EmailNotifier)s).getPipelineId().equals(pipelineId) && ((EmailNotifier)s).getRev().equals(rev)) {
            toRemove = s;
         }
      }

      if (toRemove != null) {
         this.eventListenerManager.removeStateEventListener(toRemove);
      }

      if (pipelineConfigBean.notifyOnStates != null && !pipelineConfigBean.notifyOnStates.isEmpty() && pipelineConfigBean.emailIDs != null && !pipelineConfigBean.emailIDs.isEmpty()) {
         Set states = new HashSet();
         Iterator var11 = pipelineConfigBean.notifyOnStates.iterator();

         while(var11.hasNext()) {
            com.streamsets.datacollector.config.PipelineState s = (com.streamsets.datacollector.config.PipelineState)var11.next();
            states.add(s.name());
         }

         EmailNotifier emailNotifier = new EmailNotifier(pipelineId, pipelineTitle, rev, this.runtimeInfo, new EmailSender(this.configuration), pipelineConfigBean.emailIDs, states, pipelineConfigBean.errorInformationLevel);
         this.eventListenerManager.addStateEventListener(emailNotifier);
      }

   }

   protected void registerWebhookNotifierIfRequired(PipelineConfigBean pipelineConfigBean, String pipelineId, String pipelineTitle, String rev) {
      StateEventListener toRemove = null;
      List stateEventListenerList = this.eventListenerManager.getStateEventListenerList();
      Iterator var7 = stateEventListenerList.iterator();

      while(var7.hasNext()) {
         StateEventListener s = (StateEventListener)var7.next();
         if (s instanceof WebHookNotifier && ((WebHookNotifier)s).getPipelineId().equals(pipelineId) && ((WebHookNotifier)s).getRev().equals(rev)) {
            toRemove = s;
         }
      }

      if (toRemove != null) {
         this.eventListenerManager.removeStateEventListener(toRemove);
      }

      if (pipelineConfigBean.notifyOnStates != null && !pipelineConfigBean.notifyOnStates.isEmpty() && pipelineConfigBean.webhookConfigs != null && !pipelineConfigBean.webhookConfigs.isEmpty()) {
         WebHookNotifier webHookNotifier = new WebHookNotifier(pipelineId, pipelineTitle, rev, pipelineConfigBean, this.runtimeInfo, this.startPipelineContext.getRuntimeParameters());
         this.eventListenerManager.addStateEventListener(webHookNotifier);
      }

   }

   protected boolean isRemotePipeline() throws PipelineStoreException {
      Object isRemote = this.getState().getAttributes().get("IS_REMOTE_PIPELINE");
      return isRemote != null && (Boolean)isRemote;
   }

   protected ScheduledFuture scheduleForRetries(ScheduledExecutorService runnerExecutor) throws PipelineStoreException {
      long delay = 0L;
      long retryTimeStamp = this.getState().getNextRetryTimeStamp();
      long currentTime = System.currentTimeMillis();
      if (retryTimeStamp > currentTime) {
         delay = retryTimeStamp - currentTime;
      }

      Preconditions.checkNotNull(this.startPipelineContext, "Can't retry pipeline, previous start context was not saved");
      LOG.info("Scheduling retry in '{}' milliseconds", delay);
      return runnerExecutor.schedule(() -> {
         LOG.info("Starting the runner now");
         this.prepareForStart(this.startPipelineContext);
         this.start(this.startPipelineContext);
         return null;
      }, delay, TimeUnit.MILLISECONDS);
   }
}
