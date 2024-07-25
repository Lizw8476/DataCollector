package com.streamsets.datacollector.pipeline.executor.spark;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.pipeline.executor.spark.yarn.YarnAppLauncher;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.lib.event.EventCreator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.apache.spark.launcher.SparkAppHandle;
import org.apache.spark.launcher.SparkAppHandle.State;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SparkExecutor extends BaseExecutor {
   private static final Logger LOG = LoggerFactory.getLogger(SparkExecutor.class);
   public static final String APP_SUBMITTED_EVENT = "AppSubmittedEvent";
   public static final String APP_ID = "app-id";
   public static final String SUBMITTER = "submitter";
   public static final String TIMESTAMP = "timestamp";
   private final SparkExecutorConfigBean configBean;
   private AppLauncher appLauncher;
   private static final String DEFAULT_USER = "default user (sdc)";
   private String user;
   public static final EventCreator JOB_CREATED = (new EventCreator.Builder("AppSubmittedEvent", 2)).withOptionalField("app-id").withRequiredField("submitter").withRequiredField("timestamp").build();

   public SparkExecutor(SparkExecutorConfigBean conf) {
      this.configBean = conf;
   }

   public List init() {
      List issues = super.init();
      this.appLauncher = this.getLauncher();
      Optional var10000 = Optional.ofNullable(this.appLauncher.init(this.getContext(), this.configBean));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      this.user = this.configBean.yarnConfigBean.proxyUser.isEmpty() ? "default user (sdc)" : this.configBean.yarnConfigBean.proxyUser;
      return issues;
   }

   public void destroy() {
      this.appLauncher.close();
   }

   public void write(Batch batch) throws StageException {
      Iterator records = batch.getRecords();

      while(records.hasNext()) {
         Record record = (Record)records.next();

         try {
            SparkAppHandle handle = this.appLauncher.launchApp(record);
            SparkAppHandle.State currentState = handle.getState();
            long currentTime = System.currentTimeMillis();

            for(long waitforSubmissionUntil = currentTime + this.configBean.yarnConfigBean.submitTimeout * 1000L; (currentState == State.UNKNOWN || currentState == State.CONNECTED) && currentTime < waitforSubmissionUntil; currentTime = System.currentTimeMillis()) {
               Thread.sleep(200L);
               currentState = handle.getState();
            }

            LOG.debug("Spark application state is '{}'", handle.getState());
            EventCreator.EventBuilder event = JOB_CREATED.create((Target.Context)this.getContext()).with("submitter", this.user).with("timestamp", System.currentTimeMillis());
            String appId = handle.getAppId();
            if (appId != null) {
               LOG.debug("Spark application was launched with app id: '{}'", appId);
               event.with("app-id", appId);
            } else {
               LOG.debug("Not able to retrieve app id for Spark application:");
               event.with("app-id", null);
            }

            if (!this.appLauncher.waitForCompletion()) {
               LOG.info("Spark app has been submitted, but it has not completed yet");
            }

            event.createAndSend();
         } catch (ApplicationLaunchFailureException var12) {
            throw new StageException(Errors.SPARK_EXEC_00, new Object[]{var12.getMessage(), var12});
         } catch (InterruptedException var13) {
            LOG.error(Errors.SPARK_EXEC_06.getMessage(), var13);
            throw new StageException(Errors.SPARK_EXEC_06, new Object[]{var13.getMessage(), var13});
         }
      }

   }

   @VisibleForTesting
   protected AppLauncher getLauncher() {
      return new YarnAppLauncher();
   }
}
