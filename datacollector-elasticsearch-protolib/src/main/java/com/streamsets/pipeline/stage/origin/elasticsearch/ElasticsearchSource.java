package com.streamsets.pipeline.stage.origin.elasticsearch;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Charsets;
import com.google.common.base.Joiner;
import com.google.common.base.Throwables;
import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.config.JsonMode;
import com.streamsets.pipeline.lib.elasticsearch.ElasticSearchUtils;
import com.streamsets.pipeline.lib.elasticsearch.ElasticsearchStageDelegate;
import com.streamsets.pipeline.lib.elasticsearch.PathEscape;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.DataParserFactoryBuilder;
import com.streamsets.pipeline.lib.parser.DataParserFormat;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.config.elasticsearch.ElasticsearchSourceConfig;
import com.streamsets.pipeline.stage.config.elasticsearch.Errors;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.http.HttpEntity;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.elasticsearch.client.Response;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticsearchSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(ElasticsearchSource.class);
   private static final Joiner URL_JOINER = Joiner.on("/").skipNulls();
   private static final Gson GSON;
   private static final JsonParser JSON_PARSER;
   private static final String OFFSET_PLACEHOLDER = "\\$\\{offset}";
   private final ElasticsearchSourceConfig conf;
   private final Map params = new HashMap();
   private DataParserFactory parserFactory;
   private ElasticsearchStageDelegate delegate;
   private int batchSize;
   private String index;
   private String mapping;
   private int requestTries;

   public ElasticsearchSource(ElasticsearchSourceConfig conf) {
      this.conf = conf;
      if (conf.params != null) {
         this.params.putAll(conf.params);
      }

      this.params.put("scroll", conf.cursorTimeout);
   }

   protected List init() {
      List issues = super.init();
      this.parserFactory = ((DataParserFactoryBuilder)((DataParserFactoryBuilder)((DataParserFactoryBuilder)(new DataParserFactoryBuilder(this.getContext(), DataParserFormat.JSON)).setCharset(Charsets.UTF_8)).setMaxDataLen(-1)).setMode(JsonMode.ARRAY_OBJECTS)).build();
      if (this.conf.isIncrementalMode && !this.conf.query.contains("${offset}")) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "conf.query", Errors.ELASTICSEARCH_25, new Object[0]));
      }

      this.delegate = new ElasticsearchStageDelegate(this.getContext(), this.conf);
      issues = this.delegate.init("conf", issues);
      PathEscape pathEscape = this.loadPathEscape();
      this.index = this.escapePath(pathEscape, this.conf.index, "conf", "index", issues);
      this.mapping = this.escapePath(pathEscape, this.conf.mapping, "conf", "mapping", issues);
      this.delegate.validateQuery("conf", this.index, this.conf.query, this.conf.isIncrementalMode, "\\$\\{offset}", this.conf.initialOffset, issues);

      try {
         long cursorTimeout = ElasticSearchUtils.durationToNanos(this.conf.cursorTimeout);
         long timeout = TimeUnit.MILLISECONDS.toNanos((long)this.delegate.getResponseTimeoutMillis());
         this.requestTries = (int)Math.ceil((double)cursorTimeout / (double)timeout);
      } catch (IllegalArgumentException var7) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "conf.cursorTimeout", Errors.ELASTICSEARCH_55, new Object[]{var7.getMessage()}));
      }

      return issues;
   }

   @VisibleForTesting
   PathEscape loadPathEscape() {
      ServiceLoader loader = ServiceLoader.load(PathEscape.class);
      Iterator it = loader.iterator();
      if (!it.hasNext()) {
         throw new StageException(Errors.ELASTICSEARCH_51, new Object[0]);
      } else {
         PathEscape pathEscape = (PathEscape)it.next();
         if (it.hasNext()) {
            throw new StageException(Errors.ELASTICSEARCH_52, new Object[0]);
         } else {
            return pathEscape;
         }
      }
   }

   private String escapePath(PathEscape pathEscape, String path, String prefix, String conf, List issues) {
      String result = path;

      try {
         result = pathEscape.escape(path);
      } catch (URISyntaxException var8) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), prefix + "." + conf, Errors.ELASTICSEARCH_50, new Object[]{path, var8.getMessage()}));
      }

      return result;
   }

   public void destroy() {
      this.delegate.destroy();
      super.destroy();
   }

   public int getNumberOfThreads() {
      return this.conf.numSlices;
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      this.batchSize = Math.min(this.conf.maxBatchSize, maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.ELASTICSEARCH_35, new Object[]{maxBatchSize});
      }

      ExecutorService executor = Executors.newFixedThreadPool(this.getNumberOfThreads());
      CompletionService completionService = new ExecutorCompletionService(executor);
      Map latestOffsets = this.prepareOffsets(lastOffsets);

      int i;
      for(i = 0; i < this.getNumberOfThreads(); ++i) {
         ElasticsearchSourceOffset lastOffset = (ElasticsearchSourceOffset)latestOffsets.get(String.valueOf(i));
         if (lastOffset == null) {
            lastOffset = new ElasticsearchSourceOffset();
         }

         if (this.conf.isIncrementalMode && lastOffset.getTimeOffset() == null) {
            lastOffset.setTimeOffset(this.conf.initialOffset);
         }

         completionService.submit(new ElasticsearchTask(i, lastOffset), null);
      }

      i = this.getNumberOfThreads();

      try {
         while(!((PushSource.Context)this.getContext()).isStopped() && i-- > 0) {
            completionService.take().get();
         }
      } catch (InterruptedException var13) {
         LOG.error("Interrupted data generation thread", var13);
         Thread.currentThread().interrupt();
      } catch (ExecutionException var14) {
         Throwable cause = Throwables.getRootCause(var14);
         Throwables.propagateIfInstanceOf(cause, StageException.class);
         throw new StageException(Errors.ELASTICSEARCH_22, new Object[]{Optional.ofNullable(cause.getMessage()).orElse("no details provided"), cause});
      } finally {
         LOG.info("Shutting down executor service");
         executor.shutdownNow();
      }

   }

   private @NotNull Map prepareOffsets(Map lastOffsets) throws StageException {
      if (lastOffsets.containsKey("$com.streamsets.datacollector.pollsource.offset$")) {
         ((PushSource.Context)this.getContext()).commitOffset("$com.streamsets.datacollector.pollsource.offset$", null);
      }

      Map latestOffsets = (Map)lastOffsets.entrySet().stream().filter(Objects::nonNull).filter((entry) -> {
         return !((String)entry.getKey()).equals("$com.streamsets.datacollector.pollsource.offset$");
      }).collect(Collectors.toMap(Map.Entry::getKey, (e) -> {
         return (ElasticsearchSourceOffset)GSON.fromJson((String)e.getValue(), ElasticsearchSourceOffset.class);
      }));
      if (latestOffsets.size() > 0 && latestOffsets.size() != this.getNumberOfThreads()) {
         throw new StageException(Errors.ELASTICSEARCH_26, new Object[]{latestOffsets.size(), this.getNumberOfThreads()});
      } else {
         return latestOffsets;
      }
   }

   static {
      GSON = (new GsonBuilder()).setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
      JSON_PARSER = new JsonParser();
   }

   public class ElasticsearchTask implements Runnable {
      private static final String SCROLL_ID = "_scroll_id";
      private static final String HITS = "hits";
      private static final String SOURCE_FIELD = "/_source/";
      private final int threadId;
      private final int maxSlices;
      private ElasticsearchSourceOffset offset;

      ElasticsearchTask(int threadId, ElasticsearchSourceOffset offset) {
         this.threadId = threadId;
         this.maxSlices = ElasticsearchSource.this.getNumberOfThreads();
         this.offset = offset;
      }

      public void run() {
         Thread.currentThread().setName("ElasticsearchTask-" + this.threadId);

         while(!((PushSource.Context)ElasticsearchSource.this.getContext()).isStopped()) {
            long nextIncrementalExecution = System.currentTimeMillis() + ElasticsearchSource.this.conf.queryInterval * 1000L;
            BatchContext batchContext = ((PushSource.Context)ElasticsearchSource.this.getContext()).startBatch();
            BatchMaker batchMaker = batchContext.getBatchMaker();

            while(true) {
               try {
                  this.produceBatch(batchMaker);
                  break;
               } catch (IOException var6) {
                  ElasticsearchSource.LOG.error(Errors.ELASTICSEARCH_22.getMessage(), var6);
                  throw Throwables.propagate(new StageException(Errors.ELASTICSEARCH_22, new Object[]{Optional.ofNullable(var6.getMessage()).orElse("no details provided"), var6}));
               } catch (StageException var7) {
                  if (var7.getErrorCode() != Errors.ELASTICSEARCH_23 || !ElasticsearchSource.this.conf.deleteCursor) {
                     throw Throwables.propagate(var7);
                  }

                  ElasticsearchSource.LOG.warn("Cursor expired, automatically resetting since delete cursor is enabled.");
                  this.offset.setScrollId(null);
               }
            }

            ((PushSource.Context)ElasticsearchSource.this.getContext()).processBatch(batchContext, String.valueOf(this.threadId), ElasticsearchSource.GSON.toJson(this.offset));
            if (this.isFinished(nextIncrementalExecution)) {
               break;
            }
         }

         this.cleanup();
      }

      private boolean isFinished(long nextIncrementalExecution) {
         if (this.offset.getScrollId() == null) {
            if (!ElasticsearchSource.this.conf.isIncrementalMode) {
               return true;
            }

            while(System.currentTimeMillis() < nextIncrementalExecution && !((PushSource.Context)ElasticsearchSource.this.getContext()).isStopped()) {
               if (!ThreadUtil.sleep(100L)) {
                  Thread.currentThread().interrupt();
                  break;
               }
            }
         }

         return false;
      }

      private void cleanup() {
         if (((PushSource.Context)ElasticsearchSource.this.getContext()).isPreview() || ElasticsearchSource.this.conf.deleteCursor) {
            try {
               this.deleteScroll(this.offset.getScrollId());
            } catch (StageException | IOException var2) {
               ElasticsearchSource.LOG.warn("Error deleting cursor, will expire automatically.", var2);
            }
         }

      }

      private void produceBatch(BatchMaker batchMaker) throws IOException, StageException {
         JsonObject response;
         if (this.offset.getScrollId() == null) {
            response = this.getInitialResponse(ElasticsearchSource.this.batchSize, this.offset.getTimeOffset());
         } else {
            response = this.getResults(this.offset.getScrollId());
         }

         if (!response.has("_scroll_id")) {
            ((PushSource.Context)ElasticsearchSource.this.getContext()).reportError(Errors.ELASTICSEARCH_21, new Object[0]);
         }

         this.offset.setScrollId(response.get("_scroll_id").getAsString());
         JsonArray hits = response.getAsJsonObject("hits").getAsJsonArray("hits");
         if (hits.size() == 0) {
            ElasticsearchSource.LOG.debug("Worker {}: Hits empty, worker finished.", this.threadId);
            this.deleteScroll(this.offset.getScrollId());
            this.offset.setScrollId(null);
         } else {
            ElasticsearchSource.LOG.trace("Worker {}: Hits: '{}'", this.threadId, hits.size());
            DataParser parser = ElasticsearchSource.this.parserFactory.getParser(this.offset.getScrollId(), ElasticsearchSource.GSON.toJson(hits));

            Record record;
            try {
               while((record = parser.parse()) != null) {
                  this.offset = this.updateTimeOffset(this.offset, record);
                  batchMaker.addRecord(record, new String[0]);
               }
            } catch (Throwable var8) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (parser != null) {
               parser.close();
            }
         }

      }

      private ElasticsearchSourceOffset updateTimeOffset(ElasticsearchSourceOffset offset, Record record) {
         if (!ElasticsearchSource.this.conf.isIncrementalMode) {
            return offset;
         } else {
            String offsetFieldPath = "/_source/" + ElasticsearchSource.this.conf.offsetField.replaceAll("\\.", "/");
            if (!record.has(offsetFieldPath)) {
               ((PushSource.Context)ElasticsearchSource.this.getContext()).reportError(Errors.ELASTICSEARCH_24, new Object[]{offsetFieldPath});
            }

            offset.setTimeOffset(record.get(offsetFieldPath).getValueAsString());
            return offset;
         }
      }

      private JsonObject getInitialResponse(int batchSize, String timeOffset) throws IOException, StageException {
         String requestBodyString = ElasticsearchSource.this.conf.query;
         if (ElasticsearchSource.this.conf.isIncrementalMode) {
            try {
               Long.parseLong(timeOffset);
               requestBodyString = ElasticsearchSource.this.conf.query.replaceAll("\\$\\{offset}", timeOffset);
            } catch (NumberFormatException var10) {
               requestBodyString = ElasticsearchSource.this.conf.query.replaceAll("\\$\\{offset}", '"' + timeOffset + '"');
            }
         }

         JsonObject requestBody = ElasticsearchSource.JSON_PARSER.parse(requestBodyString).getAsJsonObject();
         requestBody.addProperty("size", batchSize);
         if (this.maxSlices > 1) {
            JsonObject slice = new JsonObject();
            slice.addProperty("id", this.threadId);
            slice.addProperty("max", this.maxSlices);
            requestBody.add("slice", slice);
         }

         String requestBodyJson = ElasticsearchSource.GSON.toJson(requestBody);
         ElasticsearchSource.LOG.debug("Request Body: '{}'", requestBodyJson);
         HttpEntity entity = new StringEntity(requestBodyJson, ContentType.APPLICATION_JSON);
         String endpoint = ElasticsearchSource.URL_JOINER.join("", ElasticsearchSource.this.index != null && ElasticsearchSource.this.index.trim().isEmpty() ? null : ElasticsearchSource.this.index, new Object[]{ElasticsearchSource.this.mapping != null && ElasticsearchSource.this.mapping.trim().isEmpty() ? null : ElasticsearchSource.this.mapping, "_search"});
         ElasticsearchSource.LOG.debug("Built endpoint path: '{}'", endpoint);
         Response response = ElasticsearchSource.this.delegate.performRequest("POST", endpoint, ElasticsearchSource.this.params, entity, ElasticsearchSource.this.delegate.getAuthenticationHeader(ElasticsearchSource.this.conf.connection.securityConfig.securityUser.get(), ElasticsearchSource.this.conf.connection.securityConfig.securityPassword.get()));
         Reader reader = new InputStreamReader(response.getEntity().getContent());
         return ElasticsearchSource.JSON_PARSER.parse(reader).getAsJsonObject();
      }

      private JsonObject getResults(String scrollId) throws StageException {
         HttpEntity entity = new StringEntity(String.format("{\"scroll\":\"%s\",\"scroll_id\":\"%s\"}", ElasticsearchSource.this.conf.cursorTimeout, scrollId), ContentType.APPLICATION_JSON);
         int count = 0;

         while(true) {
            try {
               Response response = ElasticsearchSource.this.delegate.performRequest("POST", "/_search/scroll", ElasticsearchSource.this.conf.params, entity, ElasticsearchSource.this.delegate.getAuthenticationHeader(ElasticsearchSource.this.conf.connection.securityConfig.securityUser.get(), ElasticsearchSource.this.conf.connection.securityConfig.securityPassword.get()));
               return this.parseEntity(response.getEntity());
            } catch (IOException var5) {
               ++count;
               if (count >= ElasticsearchSource.this.requestTries) {
                  ElasticsearchSource.LOG.debug("Expired scroll_id: '{}'. Request failed after {} retries", scrollId, ElasticsearchSource.this.requestTries);
                  ElasticsearchSource.LOG.error(Errors.ELASTICSEARCH_23.getMessage(), var5);
                  throw new StageException(Errors.ELASTICSEARCH_23, new Object[0]);
               }

               ElasticsearchSource.LOG.warn("Retry scrolling results from ES: {}/{}", count, ElasticsearchSource.this.requestTries - 1);
            }
         }
      }

      private void deleteScroll(String scrollId) throws IOException, StageException {
         if (scrollId != null) {
            HttpEntity entity = new StringEntity(String.format("{\"scroll_id\":[\"%s\"]}", scrollId), ContentType.APPLICATION_JSON);
            ElasticsearchSource.this.delegate.performRequest("DELETE", "/_search/scroll", ElasticsearchSource.this.conf.params, entity, ElasticsearchSource.this.delegate.getAuthenticationHeader(ElasticsearchSource.this.conf.connection.securityConfig.securityUser.get(), ElasticsearchSource.this.conf.connection.securityConfig.securityPassword.get()));
         }
      }

      private JsonObject parseEntity(HttpEntity entity) throws IOException {
         Reader reader = new InputStreamReader(entity.getContent());
         return ElasticsearchSource.JSON_PARSER.parse(reader).getAsJsonObject();
      }
   }
}
