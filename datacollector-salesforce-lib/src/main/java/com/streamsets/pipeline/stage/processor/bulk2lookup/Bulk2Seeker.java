package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2Constants;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.Bulk2LookupProcessorEnvironment;
import com.streamsets.pipeline.lib.salesforce.bulkapiv2.domain.LookupAnswer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bulk2Seeker {
   private static final Logger LOG = LoggerFactory.getLogger(Bulk2Seeker.class);
   private final AtomicInteger position = new AtomicInteger(0);
   private final Bulk2LookupConfigBean configuration;
   private final Bulk2LookupProcessorEnvironment environment;
   private final ExecutorService executorService;
   private final List answers = new ArrayList();

   public Bulk2Seeker(Bulk2LookupConfigBean configuration, Bulk2LookupProcessorEnvironment environment) {
      this.configuration = configuration;
      this.environment = environment;
      this.executorService = Executors.newFixedThreadPool(5);
   }

   public void openBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, Processor.Context context) {
   }

   public void produce(Bulk2LookupProcessorCollector collector, int maxBatchSize, Record record) {
      try {
         collector.init();
         collector.getAnswer().setPosition(this.position.getAndIncrement());
         collector.getAnswer().setRecord(record);
         collector.getAnswer().setQuery(collector.prepareQuery(record));
         LookupAnswer answer = this.configuration.cacheConfig.enabled ? (LookupAnswer)this.environment.getCache().getIfPresent(collector.getAnswer().getQuery()) : null;
         if (answer == null) {
            collector.getAnswer().setFuture(CompletableFuture.supplyAsync(new Bulk2LookupProcessorSupplier(this.configuration, this.environment, collector, record, maxBatchSize), this.executorService).exceptionally((throwable) -> {
               collector.getAnswer().setThrowable(throwable);
               return "ko";
            }));
         } else {
            collector.getAnswer().getRows().addAll(answer.getRows());
         }

         this.answers.add(collector.getAnswer());
         if (collector.isDestroyed()) {
            throw new StageException(collector.isPreview() ? Errors.FORCE_25 : Errors.FORCE_26, new Object[0]);
         }
      } catch (ELEvalException var5) {
         LOG.error(Errors.FORCE_16.getMessage(), this.configuration.soqlQuery, var5);
         throw new OnRecordErrorException(record, Errors.FORCE_16, new Object[]{this.configuration.soqlQuery});
      } catch (OnRecordErrorException var6) {
         this.environment.getErrorRecordHandler().onError(new OnRecordErrorException(record, var6.getErrorCode(), var6.getParams()));
      } catch (Throwable var7) {
         throw new StageException(Errors.FORCE_65, new Object[]{var7});
      }

   }

   public void closeBatch(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, Processor.Context context) {
      long cached = this.answers.stream().filter((answer) -> {
         return answer.getFuture() == null;
      }).count();
      long loaded = this.answers.stream().filter((answer) -> {
         return answer.getFuture() != null;
      }).count();
      LOG.debug("Dispatched {} single query jobs. Cached: {} - Loaded: {}. Waiting for them to complete.", new Object[]{cached, loaded, this.answers.size()});
      this.answers.forEach((answer) -> {
         LOG.debug("Checking single query job: {} ", answer.getPosition());
         String outcome = null;

         while(outcome == null && !context.isStopped()) {
            try {
               if (answer.getFuture() == null) {
                  outcome = "ok";
               } else {
                  outcome = (String)answer.getFuture().get(60L, TimeUnit.SECONDS);
               }

               LOG.debug("Checked single query job: {} - {} - {}", new Object[]{answer.getPosition(), answer.getRows().size(), outcome});
            } catch (InterruptedException var8) {
               throw new StageException(Errors.FORCE_56, new Object[]{var8});
            } catch (ExecutionException var9) {
               throw new StageException(Errors.FORCE_55, new Object[]{var9});
            } catch (TimeoutException var10) {
               LOG.debug("Waiting for next check of single query job: {} - {} - {} - {}", new Object[]{answer.getPosition(), answer.getRows().size(), outcome, Bulk2Constants.FUTURE_GET_SLEEP});

               try {
                  Thread.sleep(Bulk2Constants.FUTURE_GET_SLEEP);
               } catch (InterruptedException var7) {
                  throw new StageException(Errors.FORCE_56, new Object[0]);
               }
            }
         }

         if (!context.isStopped()) {
            this.processAnswer(batchMaker, context, answer);
         }

      });
      LOG.debug("All single query jobs have finished! Moving on...");
   }

   private void processAnswer(SingleLaneProcessor.SingleLaneBatchMaker batchMaker, Processor.Context context, LookupAnswer answer) {
      if (answer.getThrowable() != null) {
         try {
            throw answer.getThrowable();
         } catch (ELEvalException var8) {
            LOG.error(Errors.FORCE_16.getMessage(), this.configuration.soqlQuery, var8);
            throw new OnRecordErrorException(answer.getRecord(), Errors.FORCE_16, new Object[]{this.configuration.soqlQuery});
         } catch (ExecutionException var9) {
            Throwables.propagateIfPossible(var9.getCause(), StageException.class);
            throw new IllegalStateException(var9);
         } catch (OnRecordErrorException var10) {
            this.environment.getErrorRecordHandler().onError(new OnRecordErrorException(answer.getRecord(), var10.getErrorCode(), var10.getParams()));
         } catch (Throwable var11) {
            throw new StageException(Errors.FORCE_65, new Object[]{var11});
         }
      } else if (answer.getRows().isEmpty()) {
         switch (this.configuration.missingValuesBehavior) {
            case SEND_TO_ERROR:
               LOG.error(Errors.FORCE_15.getMessage(), answer.getQuery());
               this.environment.getErrorRecordHandler().onError(new OnRecordErrorException(answer.getRecord(), Errors.FORCE_15, new Object[]{answer.getQuery()}));
               break;
            case PASS_RECORD_ON:
               batchMaker.addRecord(answer.getRecord());
               break;
            default:
               throw new IllegalStateException("Unknown missing value behavior: " + this.configuration.missingValuesBehavior);
         }
      } else {
         switch (this.configuration.multipleValuesBehavior) {
            case FIRST_ONLY:
               ForceUtils.setFieldsInRecordFromDescriptor(answer.getRecord(), (Map)answer.getRows().stream().findFirst().get(), this.environment.getFieldsDescriptors());
               batchMaker.addRecord(answer.getRecord());
               break;
            case SPLIT_INTO_MULTIPLE_RECORDS:
               int i = 0;
               Iterator var12 = answer.getRows().iterator();

               while(var12.hasNext()) {
                  Map lookupItem = (Map)var12.next();
                  Record record = context.cloneRecord(answer.getRecord(), String.valueOf(i++));
                  ForceUtils.setFieldsInRecordFromDescriptor(record, lookupItem, this.environment.getFieldsDescriptors());
                  batchMaker.addRecord(record);
               }

               return;
            case ALL_AS_LIST:
               Map valuesMap = new LinkedHashMap();
               Iterator var6 = answer.getRows().iterator();

               while(var6.hasNext()) {
                  Map lookupItem = (Map)var6.next();
                  lookupItem.forEach((fieldName, fieldValue) -> {
                     valuesMap.putIfAbsent(fieldName, new ArrayList());
                     ((List)valuesMap.get(fieldName)).add(fieldValue);
                  });
               }

               Map fieldsMap = new HashMap();
               valuesMap.forEach((fieldName, fieldValue) -> {
                  fieldsMap.put(fieldName, Field.create(fieldValue));
               });
               ForceUtils.setFieldsInRecordFromDescriptor(answer.getRecord(), fieldsMap, this.environment.getFieldsDescriptors());
               batchMaker.addRecord(answer.getRecord());
               break;
            default:
               throw new IllegalStateException("Unknown multiple value behavior: " + this.configuration.multipleValuesBehavior);
         }
      }

   }

   public void destroy() {
      this.executorService.shutdownNow();
   }
}
