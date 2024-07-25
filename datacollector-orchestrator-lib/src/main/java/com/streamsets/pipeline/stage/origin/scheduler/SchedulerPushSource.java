package com.streamsets.pipeline.stage.origin.scheduler;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TimeZone;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import org.quartz.CronScheduleBuilder;
import org.quartz.CronTrigger;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SchedulerFactory;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchedulerPushSource implements PushSource {
   private static final Logger LOG = LoggerFactory.getLogger(SchedulerPushSource.class);
   static final String PUSH_SOURCE_CONTEXT = "pushSourceContext";
   private final SchedulerConfig conf;
   private PushSource.Context context;
   private Scheduler scheduler;
   private CronTrigger cronTrigger;
   private BlockingQueue errorQueue;
   private List errorList;

   SchedulerPushSource(SchedulerConfig conf) {
      this.conf = conf;
   }

   public int getNumberOfThreads() {
      return 1;
   }

   public List init(Stage.Info info, PushSource.Context context) {
      List issues = new ArrayList();
      this.context = context;
      this.errorQueue = new ArrayBlockingQueue(100);
      this.errorList = new ArrayList(100);

      try {
         Properties properties = new Properties();
         properties.setProperty("org.quartz.scheduler.instanceName", context.getPipelineId());
         properties.setProperty("org.quartz.scheduler.rmi.export", "false");
         properties.setProperty("org.quartz.scheduler.rmi.proxy", "false");
         properties.setProperty("org.quartz.scheduler.wrapJobExecutionInUserTransaction", "false");
         properties.setProperty("org.quartz.threadPool.class", "org.quartz.simpl.SimpleThreadPool");
         properties.setProperty("org.quartz.threadPool.threadCount", "10");
         properties.setProperty("org.quartz.threadPool.threadPriority", "5");
         properties.setProperty("org.quartz.threadPool.threadsInheritContextClassLoaderOfInitializingThread", "true");
         properties.setProperty("org.quartz.jobStore.misfireThreshold", "60000");
         properties.setProperty("org.quartz.jobStore.class", "org.quartz.simpl.RAMJobStore");
         SchedulerFactory schedulerFactory = new StdSchedulerFactory(properties);
         this.scheduler = schedulerFactory.getScheduler();
      } catch (Exception var6) {
         LOG.error(var6.toString(), var6);
         issues.add(context.createConfigIssue(Groups.CRON.getLabel(), "conf.cronExpression", Errors.SCHEDULER_01, new Object[]{var6.getMessage(), var6}));
      }

      return issues;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      try {
         JobDetail job = JobBuilder.newJob(SchedulerJob.class).withIdentity(this.context.getPipelineId(), "dataCollectorJobGroup").build();
         CronScheduleBuilder cronScheduleBuilder = CronScheduleBuilder.cronSchedule(this.conf.cronExpression).inTimeZone(TimeZone.getTimeZone(ZoneId.of(this.conf.timeZoneID)));
         this.cronTrigger = (CronTrigger)TriggerBuilder.newTrigger().withIdentity(this.context.getPipelineId(), "dataCollectorJobGroup").withSchedule(cronScheduleBuilder).build();
         this.scheduler.getContext().put("pushSourceContext", this.context);
         this.scheduler.scheduleJob(job, this.cronTrigger);
         this.scheduler.start();

         while(!this.context.isStopped()) {
            this.dispatchErrors();
         }
      } catch (Exception var5) {
         LOG.error(var5.getMessage(), var5);
         this.context.reportError(var5);
      }

   }

   private void dispatchErrors() {
      try {
         Thread.sleep(100L);
      } catch (InterruptedException var3) {
      }

      this.errorList.clear();
      this.errorQueue.drainTo(this.errorList);
      Iterator var1 = this.errorList.iterator();

      while(var1.hasNext()) {
         Exception exception = (Exception)var1.next();
         this.context.reportError(exception);
      }

   }

   public void destroy() {
      if (this.scheduler != null) {
         try {
            if (this.cronTrigger != null) {
               this.scheduler.unscheduleJob(this.cronTrigger.getKey());
            }

            this.scheduler.shutdown(true);
         } catch (SchedulerException var2) {
            LOG.error(var2.getMessage(), var2);
            this.context.reportError(var2);
         }
      }

   }
}
