package com.streamsets.pipeline.stage.webclient.common.context;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientException;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryRepository;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientBatchOrchestrator;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.domain.AuthenticationSchemeValues;
import com.streamsets.pipeline.stage.webclient.common.handler.crafting.RecordCrafter;
import com.streamsets.pipeline.stage.webclient.common.handler.crafting.RecordCrafterFactory;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.publishing.EventCaster;
import com.streamsets.pipeline.stage.webclient.common.handler.publishing.EventPublisher;
import com.streamsets.pipeline.stage.webclient.common.handler.reporting.ReportingHandler;
import com.streamsets.pipeline.stage.webclient.common.model.RequestSpecification;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;
import com.streamsets.pipeline.stage.webclient.common.monitor.summary.WebClientMeasures;
import com.streamsets.pipeline.stage.webclient.common.monitor.summary.WebClientSummary;
import com.streamsets.pipeline.stage.webclient.common.offset.WebClientOffset;
import com.streamsets.pipeline.stage.webclient.common.pagination.PaginatorProvider;
import com.streamsets.pipeline.stage.webclient.common.pagination.PaginatorProviderFactory;
import com.streamsets.pipeline.stage.webclient.common.proxy.WebClientProxyFactory;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientBasicCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientBearerCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientDigestCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientNoneCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientOAuth1Credentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientOAuth2Credentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientProxyCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientSSLFactory;
import com.streamsets.pipeline.stage.webclient.common.threading.ThreadUncaughtExceptionHandler;
import com.streamsets.pipeline.stage.webclient.service.adapter.WebClientAdapter;
import com.streamsets.pipeline.stage.webclient.service.loader.WebClientAdapterLoader;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientRealm {
   private static final Logger logger = LoggerFactory.getLogger(WebClientRealm.class);
   private static final Map CREDENTIALS;
   private final Class stageClass;
   private final WebClientStageSource source;
   private final AtomicBoolean producing = new AtomicBoolean(false);
   private final AtomicBoolean shutdown = new AtomicBoolean(false);
   private WebClientAdapter adapter;
   private UUID instance;
   private final Stage.Info info;
   private final Stage.Context context;
   private final WebClientConfiguration configuration;
   private OffsetManager offsetManager;
   private Map offset;
   private int maxBatchSize;
   private int maxBatchWaitTime;
   private WebClientSummary summary;
   private WebClientMeasures measures;
   private ReportingHandler reportingHandler;
   private ExecutorService questGatheringHandler;
   private ExecutorService workGatheringHandler;
   private ExecutorService planGatheringHandler;
   private ExecutorService taskGatheringHandler;
   private final WebClientBatchOrchestrator batchOrchestrator;
   private RecordCrafter recordCrafter;
   private EventPublisher eventPublisher;
   private ErrorRecordHandler errorRecordHandler;
   private RetryRepository retryRepository;
   private DataParserFactory parserFactory;
   private WebClientQuest quest;
   private RequestSpecification requestSpecification;
   private PaginatorProvider paginatorProvider;
   private Lock recordELLock;

   public WebClientRealm(Class stageClass, WebClientStageSource source, Stage.Info info, Stage.Context context, WebClientConfiguration configuration, WebClientBatchOrchestrator batchOrchestrator) throws WebClientException {
      this.stageClass = stageClass;
      this.source = source;
      this.info = info;
      this.context = context;
      this.configuration = configuration;
      this.batchOrchestrator = batchOrchestrator;
      this.setup();
   }

   public void setup() throws WebClientException {
      this.setupInstance();
      this.setupOffsetManager();
      this.setupPaginatorProvider();
      this.setupMeasures();
      this.setupSummary();
      this.setupReportingHandler();
      this.setupQuestGathererHandler();
      this.setupWorkGathererHandler();
      this.setupPlanGathererHandler();
      this.setupTaskGathererHandler();
      this.setupBatchOrchestrator();
      this.setupRecordCrafter();
      this.setupEventPublisher();
      this.setupErrorRecordHandler();
      this.setupRequestSpecification();
      this.setupLocks();
   }

   public void prepare() throws WebClientException {
      this.setupRetryRepository();
      this.setupAdapter();
      this.setupParserFactory();
   }

   public void teardown() {
      this.teardownTaskGathererHandler();
      this.teardownPlanGathererHandler();
      this.teardownWorkGathererHandler();
      this.teardownQuestGathererHandler();
      this.teardownReportingHandler();
      this.teardownParserFactory();
   }

   private void setupInstance() {
      this.instance = UUID.randomUUID();
   }

   private void setupOffsetManager() throws WebClientException {
      Map offsetParameters = new HashMap();
      this.offsetManager = new OffsetManager(WebClientOffset.class, this.stageClass, offsetParameters);
   }

   private void setupMeasures() {
      this.measures = new WebClientMeasures();
   }

   private void setupSummary() {
      this.summary = new WebClientSummary();
   }

   private void setupReportingHandler() {
      this.reportingHandler = new ReportingHandler(this);
   }

   private ThreadFactory makeThreadFactory() {
      return (new ThreadFactoryBuilder()).setUncaughtExceptionHandler(new ThreadUncaughtExceptionHandler(this)).setDaemon(true).build();
   }

   private int makeNumberOfThreads() {
      return this.configuration.request().requestThreads() > 0 ? this.configuration.request().requestThreads() : Runtime.getRuntime().availableProcessors() * Math.abs(this.configuration.request().requestThreads());
   }

   private void setupQuestGathererHandler() {
      this.questGatheringHandler = Executors.newFixedThreadPool(this.makeNumberOfThreads(), this.makeThreadFactory());
   }

   private void setupWorkGathererHandler() {
      this.workGatheringHandler = Executors.newFixedThreadPool(this.makeNumberOfThreads(), this.makeThreadFactory());
   }

   private void setupPlanGathererHandler() {
      this.planGatheringHandler = Executors.newFixedThreadPool(this.makeNumberOfThreads(), this.makeThreadFactory());
   }

   private void setupTaskGathererHandler() {
      this.taskGatheringHandler = Executors.newFixedThreadPool(this.makeNumberOfThreads(), this.makeThreadFactory());
   }

   private void setupBatchOrchestrator() {
      this.batchOrchestrator.setRealm(this);
   }

   private void setupRecordCrafter() {
      this.recordCrafter = RecordCrafterFactory.build(this);
   }

   private void setupErrorRecordHandler() {
      switch (this.getSource()) {
         case Origin:
            this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
            break;
         case Processor:
            this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
            break;
         case Destination:
            this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      }

   }

   private void setupEventPublisher() {
      this.eventPublisher = new EventCaster(this);
   }

   private void setupRetryRepository() {
      this.retryRepository = new RetryRepository(this);
   }

   private void setupParserFactory() {
      this.parserFactory = this.configuration.responseData().dataFormatConfiguration().getParserFactory();
   }

   private void setupPaginatorProvider() {
      this.paginatorProvider = PaginatorProviderFactory.build(this);
   }

   private void setupRequestSpecification() {
      this.requestSpecification = new RequestSpecification(this);
   }

   private void setupLocks() {
      this.recordELLock = new ReentrantLock();
   }

   private void teardownReportingHandler() {
      if (this.reportingHandler != null) {
         this.reportingHandler.teardown();
      }

   }

   private void teardownTaskGathererHandler() {
      if (this.taskGatheringHandler != null) {
         try {
            this.taskGatheringHandler.shutdownNow();
         } catch (Exception var2) {
            logger.error("Error shutting down task gathering handler. You can safely ignore this error.", var2);
         }
      }

   }

   private void teardownPlanGathererHandler() {
      if (this.planGatheringHandler != null) {
         try {
            this.planGatheringHandler.shutdownNow();
         } catch (Exception var2) {
            logger.error("Error shutting down plan gathering handler. You can safely ignore this error.", var2);
         }
      }

   }

   private void teardownWorkGathererHandler() {
      if (this.workGatheringHandler != null) {
         try {
            this.workGatheringHandler.shutdownNow();
         } catch (Exception var2) {
            logger.error("Error shutting down work gathering handler. You can safely ignore this error.", var2);
         }
      }

   }

   private void teardownQuestGathererHandler() {
      if (this.questGatheringHandler != null) {
         try {
            this.questGatheringHandler.shutdownNow();
         } catch (Exception var2) {
            logger.error("Error shutting down quest gathering handler. You can safely ignore this error.", var2);
         }
      }

   }

   private void teardownParserFactory() {
      if (this.parserFactory != null) {
         try {
            this.parserFactory.destroy();
         } catch (Exception var2) {
            logger.error("Error destroying parser factory. You can safely ignore this error.", var2);
         }
      }

   }

   public boolean eventsEnabled() {
      return !this.getContext().isPreview();
   }

   public boolean isActive() {
      return !this.isInactive();
   }

   public boolean isInactive() {
      return this.isStopped() || this.isShutdown();
   }

   public boolean isStopped() {
      return this.getContext().isStopped();
   }

   public WebClientStageSource getSource() {
      return this.source;
   }

   public AtomicBoolean getProducing() {
      return this.producing;
   }

   public boolean isProducing() {
      return this.producing.get();
   }

   public AtomicBoolean getShutdown() {
      return this.shutdown;
   }

   public boolean isShutdown() {
      return this.shutdown.get();
   }

   public WebClientAdapter getAdapter() {
      return this.adapter;
   }

   public UUID getInstance() {
      return this.instance;
   }

   public Stage.Info getInfo() {
      return this.info;
   }

   public Stage.Context getContext() {
      return this.context;
   }

   public WebClientConfiguration getConfiguration() {
      return this.configuration;
   }

   public OffsetManager getOffsetManager() {
      return this.offsetManager;
   }

   public Map getOffset() {
      return this.offset;
   }

   public void setOffset(Map offset) {
      this.offset = offset;
   }

   public void setOffset(String offset) {
      this.setOffset((Map)(new LinkedHashMap()));
      this.getOffset().put("offset", offset);
   }

   public int getMaxBatchSize() {
      return this.maxBatchSize;
   }

   public WebClientRealm setMaxBatchSize(int maxBatchSize) {
      this.maxBatchSize = maxBatchSize;
      return this;
   }

   public int getMaxBatchWaitTime() {
      return this.maxBatchWaitTime;
   }

   public WebClientRealm setMaxBatchWaitTime(int maxBatchWaitTime) {
      this.maxBatchWaitTime = maxBatchWaitTime;
      return this;
   }

   public WebClientMeasures getMeasures() {
      return this.measures;
   }

   public WebClientSummary getSummary() {
      return this.summary;
   }

   public ReportingHandler getReportingHandler() {
      return this.reportingHandler;
   }

   public ExecutorService getQuestGatheringHandler() {
      return this.questGatheringHandler;
   }

   public ExecutorService getWorkGatheringHandler() {
      return this.workGatheringHandler;
   }

   public ExecutorService getPlanGatheringHandler() {
      return this.planGatheringHandler;
   }

   public ExecutorService getTaskGatheringHandler() {
      return this.taskGatheringHandler;
   }

   public WebClientBatchOrchestrator getBatchOrchestrator() {
      return this.batchOrchestrator;
   }

   public WebClientQuest getQuest() {
      return this.quest;
   }

   public RecordCrafter getRecordCrafter() {
      return this.recordCrafter;
   }

   public EventPublisher getEventPublisher() {
      return this.eventPublisher;
   }

   public ErrorRecordHandler getErrorRecordHandler() {
      return this.errorRecordHandler;
   }

   public RetryRepository getRetryRepository() {
      return this.retryRepository;
   }

   public PaginatorProvider getPaginatorProvider() {
      return this.paginatorProvider;
   }

   public RequestSpecification getRequestSpecification() {
      return this.requestSpecification;
   }

   public Lock getRecordELLock() {
      return this.recordELLock;
   }

   private void setupAdapter() {
      WebClientAdapter.Builder builder = WebClientAdapterLoader.adapter().builder().withCredentials((WebClientCredentials)((Function)CREDENTIALS.get(this.getConfiguration().connection().authenticationScheme())).apply(this));
      Optional var10000 = (new WebClientSSLFactory(this)).get();
      Objects.requireNonNull(builder);
      var10000.ifPresent(builder::withSSL);
      (new WebClientProxyFactory(this)).create().ifPresent((proxy) -> {
         builder.withProxy(proxy, new WebClientProxyCredentials(this));
      });
      this.adapter = builder.build(this);
   }

   public DataParserFactory getParserFactory() {
      return this.parserFactory;
   }

   public void setQuest(WebClientQuest quest) {
      this.quest = quest;
   }

   @VisibleForTesting
   public static boolean checkCredentials() {
      Stream var10000 = Arrays.stream(AuthenticationSchemeValues.values());
      Map var10001 = CREDENTIALS;
      Objects.requireNonNull(var10001);
      if (!var10000.allMatch(var10001::containsKey)) {
         throw new IllegalStateException("Unmapped AuthenticationSchemeValue found");
      } else {
         return true;
      }
   }

   static {
      CREDENTIALS = ImmutableMap.of(AuthenticationSchemeValues.None, (realm) -> {
         return new WebClientNoneCredentials();
      }, AuthenticationSchemeValues.Basic, WebClientBasicCredentials::new, AuthenticationSchemeValues.Bearer, WebClientBearerCredentials::new, AuthenticationSchemeValues.Digest, WebClientDigestCredentials::new, AuthenticationSchemeValues.OAuth1, WebClientOAuth1Credentials::new, AuthenticationSchemeValues.OAuth2, WebClientOAuth2Credentials::new);

      assert checkCredentials();

   }
}
