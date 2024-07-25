package com.streamsets.pipeline.stage.origin.jdbc.cdc.definition;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.DependencyException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.description.OracleCDCOriginConfigurationBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.StartModeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.WindowModeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.delver.DelverEventHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class OracleCDCOrigin extends BasePushSource {
   private final OracleCDCOriginConfigurationBean configuration;
   private OracleCDCOriginRealm realm;

   public OracleCDCOrigin(OracleCDCOriginConfigurationBean configuration) {
      this.configuration = configuration;
   }

   protected List init() {
      List issues = new ArrayList();

      try {
         issues.addAll(super.init());

         try {
            this.setRealm(new OracleCDCOriginRealm(this.getInfo(), (PushSource.Context)this.getContext(), this.getConfiguration()));
         } catch (DependencyException var7) {
            Iterator var3 = var7.getErrorCodes().iterator();

            while(var3.hasNext()) {
               ErrorCode errorCode = (ErrorCode)var3.next();
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.CONNECTION.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), errorCode, new Object[0]));
            }
         } catch (Exception var8) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.CONNECTION.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0000, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var8)}));
         }

         LogVault.info("Initializing Oracle CDC Origin (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
         issues.addAll(this.getConfiguration().init(this.getContext()));
         if (this.getRealm() != null && this.getRealm().isActive()) {
            if (this.getRealm().getDataHandler() != null) {
               issues.addAll(this.getRealm().getDataHandler().init());

               try {
                  this.getRealm().init();
               } catch (StageError var5) {
                  issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), var5.getErrorCode(), var5.getParameters()));
               } catch (Exception var6) {
                  issues.add(this.getRealm().getContext().createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_1149, new Object[]{var6.getMessage(), var6.getClass().getName(), var6}));
               }
            } else {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.CONNECTION.getLabel(), OracleCDCOriginSetting.CONNECTION_TYPE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0026, new Object[0]));
            }
         } else {
            LogVault.info("Skipping data handler initialization as pipeline is stopping");
         }

         if (this.getRealm() != null && this.getRealm().isActive()) {
            if (this.getConfiguration().oracle.startMode == StartModeValues.INSTANT) {
               if (this.getRealm().getDatabaseDayLightSavingTimeAnalysis() != null) {
                  if (this.getRealm().getDatabaseDayLightSavingTimeAnalysis().isCriticalZone()) {
                     issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.START_MODE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0032, new Object[0]));
                  }
               } else {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.START_MODE.getLabel(), OracleCDCOriginError.ORACLE_CDC_1153, new Object[0]));
               }
            }

            if (this.getConfiguration().oracle.windowMode == WindowModeValues.TIME) {
               if (this.getRealm().getDatabaseDayLightSavingTimeAnalysis() != null) {
                  if (this.getRealm().getDatabaseDayLightSavingTimeAnalysis().isCriticalZone()) {
                     issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.WINDOW_MODE.getLabel(), OracleCDCOriginError.ORACLE_CDC_0033, new Object[0]));
                  }
               } else {
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(OracleCDCOriginGroup.ORACLE.getLabel(), OracleCDCOriginSetting.START_MODE.getLabel(), OracleCDCOriginError.ORACLE_CDC_1154, new Object[0]));
               }
            }
         } else {
            LogVault.info("Skipping daylight saving time status check as pipeline is stopping");
         }

         LogVault.info((String)"Initialization of Oracle CDC Origin (identified by {}) finished with {} issues", (Object)(this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance()), (Object)issues.size());
      } catch (StageException var9) {
         if (issues.isEmpty()) {
            throw var9;
         }
      }

      return issues;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      LogVault.info((String)"Starting Oracle CDC Origin (identified by {}) batch processing", (Object)this.getRealm().getInstance());
      this.getRealm().getProducing().set(true);
      this.getRealm().setMaxBatchSize(((PushSource.Context)this.getContext()).isPreview() ? 10 : Math.min(this.getConfiguration().tuning.maxBatchSize, maxBatchSize));
      this.getRealm().setMaxBatchWaitTime(((PushSource.Context)this.getContext()).isPreview() ? 5000 : this.getConfiguration().tuning.maxBatchWaitTime);

      try {
         this.readOffset(lastOffsets);
         boolean keepChecking = true;
         Future delveWork = (new DelverEventHandler(this.getRealm())).delve();
         Future interpretWork = this.getRealm().getDataHandler().interpret();

         while(this.worksAreAlive(delveWork, interpretWork) || keepChecking) {
            try {
               this.fireDisruptorException();
               this.pingWorks(delveWork, interpretWork);
               keepChecking = false;
            } catch (TimeoutException var16) {
               this.fireDisruptorException();
               this.getRealm().getSummary().populateGauges();
            } catch (InterruptedException var17) {
               this.fireDisruptorException();
               if (this.getRealm().isActive()) {
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_1000, new Object[]{var17});
               }
            } catch (ExecutionException var18) {
               this.fireDisruptorException();
               StageException stageException = DataCollectorErrorResolver.getStageException(var18);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(OracleCDCOriginError.ORACLE_CDC_1001, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var18), var18});
            }
         }
      } catch (StageException var19) {
         this.fireDisruptorException();
         throw var19;
      } catch (Exception var20) {
         this.fireDisruptorException();
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1059, new Object[]{Thread.currentThread().getName(), DataCollectorErrorResolver.getExceptionMessage(var20), var20});
      } catch (Throwable var21) {
         this.fireDisruptorException();
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1060, new Object[]{Thread.currentThread().getName(), DataCollectorErrorResolver.getExceptionMessage(var21), var21});
      } finally {
         this.showOffset();
         LogVault.info((String)"Oracle CDC Origin (identified by {}) finished batch processing", (Object)this.getRealm().getInstance());
      }

   }

   public void pingWorks(Future... works) throws ExecutionException, InterruptedException, TimeoutException {
      TimeoutException exception = null;
      Future[] var3 = works;
      int var4 = works.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Future work = var3[var5];

         try {
            work.get((long)this.getRealm().getConfiguration().tuning.summaryUpdateFrequency, TimeUnit.MILLISECONDS);
         } catch (TimeoutException var8) {
            if (exception == null) {
               exception = var8;
            }
         }
      }

      if (exception != null) {
         throw exception;
      }
   }

   private boolean worksAreAlive(Future... works) {
      boolean alive = this.getRealm().isActive() && this.getRealm().isProducing();
      Future[] var3 = works;
      int var4 = works.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         Future work = var3[var5];
         alive = alive && !work.isDone();
      }

      return alive;
   }

   private void fireDisruptorException() {
      if (this.getRealm().getDisruptorError() != null) {
         StageException stageException = DataCollectorErrorResolver.getStageException(this.getRealm().getDisruptorError().getThrowable());
         if (stageException != null) {
            throw stageException;
         } else {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1003, new Object[]{this.getRealm().getDisruptorError().getThread(), DataCollectorErrorResolver.getExceptionMessage(this.getRealm().getDisruptorError().getThrowable()), this.getRealm().getDisruptorError().getThrowable()});
         }
      }
   }

   private void readOffset(Map lastOffsets) {
      this.getRealm().setLastOffsets(lastOffsets);
      if (lastOffsets != null && !lastOffsets.isEmpty()) {
         this.getRealm().getOffsetManager().deserialize((String)lastOffsets.get("offset"));
      } else {
         this.getRealm().getOffsetManager().deserialize(null);
      }

      if (LogVault.isDebugEnabled()) {
         LogVault.info((String)"Input offset (string): {}", (Object)this.getRealm().getOffsetManager().getCurrentOffsetString());
         LogVault.info((String)"Input offset (entity): {}", (Object)(this.getRealm().getOffsetManager().getCurrentOffsetEntity() == null ? "<null>" : ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).toString()));
      }

   }

   private void showOffset() {
      this.getRealm().getOffsetManager().serialize();
      if (LogVault.isDebugEnabled()) {
         LogVault.info((String)"Output offset (entity): {}", (Object)(this.getRealm().getOffsetManager().getCurrentOffsetEntity() == null ? "<null>" : ((OracleCDCOriginOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).toString()));
         LogVault.info((String)"Output offset (string): {}", (Object)this.getRealm().getOffsetManager().getCurrentOffsetString());
      }

   }

   public void destroy() {
      LogVault.info("Destroying Oracle CDC Origin (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
      if (this.getRealm() != null) {
         this.getRealm().getProducing().set(false);
         this.getRealm().getShutdown().set(true);
         if (this.getRealm().getLogMinerResultQueueDDL() != null) {
            try {
               this.getRealm().getLogMinerResultQueueDDL().close();
            } catch (Throwable var3) {
            }
         }

         if (this.getRealm().getLogMinerResultQueueDML() != null) {
            try {
               this.getRealm().getLogMinerResultQueueDML().close();
            } catch (Throwable var2) {
            }
         }

         this.getRealm().teardown();
      }

      super.destroy();
      LogVault.info("Oracle CDC Origin (identified by {}) destroyed successfully", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
   }

   protected Stage.Info getInfo() {
      return super.getInfo();
   }

   public int getNumberOfThreads() {
      return 1;
   }

   public OracleCDCOriginConfigurationBean getConfiguration() {
      return this.configuration;
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public OracleCDCOrigin setRealm(OracleCDCOriginRealm realm) {
      this.realm = realm;
      return this;
   }
}
