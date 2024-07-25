package com.streamsets.pipeline.stage.origin.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.util.concurrent.RateLimiter;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.upgrade.UpgraderUtils;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CommonSourceConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(CommonSourceConfigBean.class);
   public static final String DEFAULT_QUERIES_PER_SECONDS = "10";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      defaultValue = "10",
      label = "Queries Per Second",
      description = "Number of queries that can be run per second by this source.  Set to zero for no limit.",
      displayPosition = 60,
      group = "JDBC"
   )
   public String queriesPerSecond;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (Records)",
      displayPosition = 140,
      group = "JDBC",
      min = 0L
   )
   public int maxBatchSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Clob Size (Characters)",
      displayPosition = 150,
      group = "JDBC",
      min = 0L
   )
   public int maxClobSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Blob Size (Bytes)",
      displayPosition = 151,
      group = "JDBC",
      min = 0L
   )
   public int maxBlobSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Number of Retries on SQL Error",
      description = "The number of retries upon a SQL Error.  To allow for the possibility of handling transient errors (ex: connection issues, deadlock, etc.), provide a positive value here.  After the specified number of retries is reached, the stage will fail upon the next error and pipeline error handling behavior will take over.",
      min = 0L,
      displayPosition = 160,
      group = "JDBC"
   )
   public int numSQLErrorRetries;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Allow Late Tables",
      displayPosition = 170,
      group = "JDBC",
      defaultValue = "false"
   )
   public boolean allowLateTable;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "${10 * SECONDS}",
      label = "New Table Discovery Interval",
      displayPosition = 171,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      group = "JDBC",
      dependsOn = "allowLateTable",
      triggeredByValue = {"true"}
   )
   public long newTableQueryInterval;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Enable Schema Changes Event",
      displayPosition = 172,
      group = "JDBC"
   )
   public boolean enableSchemaChanges;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Maximum Transaction Length",
      description = "Time window to look for changes within a transaction before commit (in seconds)",
      displayPosition = 173,
      group = "JDBC",
      elDefs = {TimeEL.class},
      defaultValue = "-1"
   )
   public int txnWindow;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "No-more-data Event Generation Delay (seconds)",
      description = "Number of seconds to delay when all rows have been processed, before generating the no-more-data event.  Used if you want other events to show up in the event stream first.",
      displayPosition = 201,
      min = 0L,
      group = "JDBC"
   )
   public int noMoreDataEventDelay;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Convert Timestamp To String",
      description = "Rather then representing timestamps as Data Collector DATETIME type, use String.",
      displayPosition = 210,
      group = "JDBC"
   )
   public boolean convertTimestampToString;
   private static final String QUERIES_PER_SECOND = "queriesPerSecond";
   public static final String NUM_SQL_ERROR_RETRIES = "numSQLErrorRetries";
   public static final String COMMON_SOURCE_CONFIG_BEAN_PREFIX = "commonSourceConfigBean.";

   public CommonSourceConfigBean() {
      this.queriesPerSecond = "10";
      this.allowLateTable = false;
   }

   @VisibleForTesting
   public CommonSourceConfigBean(String queriesPerSecond, int maxBatchSize, int maxClobSize, int maxBlobSize) {
      this(queriesPerSecond, maxBatchSize, maxClobSize, maxBlobSize, false);
   }

   @VisibleForTesting
   public CommonSourceConfigBean(String queriesPerSecond, int maxBatchSize, int maxClobSize, int maxBlobSize, boolean convertTimestampToString) {
      this.queriesPerSecond = "10";
      this.allowLateTable = false;
      this.queriesPerSecond = queriesPerSecond;
      this.maxBatchSize = maxBatchSize;
      this.maxClobSize = maxClobSize;
      this.maxBlobSize = maxBlobSize;
      this.convertTimestampToString = convertTimestampToString;
      this.numSQLErrorRetries = 0;
   }

   public List validateConfigs(Stage.Context context) {
      List issues = new ArrayList();
      if (!NumberUtils.isNumber(this.queriesPerSecond)) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "commonSourceConfigBean.queriesPerSecond", JdbcInitErrors.JDBC_INIT_29, new Object[]{this.queriesPerSecond}));
      }

      return issues;
   }

   public RateLimiter creatQueryRateLimiter() {
      BigDecimal rateLimit = new BigDecimal(this.queriesPerSecond);
      return rateLimit.signum() < 1 ? null : RateLimiter.create(rateLimit.doubleValue());
   }

   public static void upgradeRateLimitConfigs(List configs, String pathToCommonSourceConfigBean, int numThreads) {
      String queryIntervalField = String.format("%s.queryInterval", pathToCommonSourceConfigBean);
      String queriesPerSecondField = String.format("%s.queriesPerSecond", pathToCommonSourceConfigBean);
      Config queryIntervalConfig = UpgraderUtils.getAndRemoveConfigWithName(configs, queryIntervalField);
      if (queryIntervalConfig == null) {
         throw new IllegalStateException(String.format("Did not find %s in configs: %s", queryIntervalField, configs));
      } else {
         Object queryIntervalValue = queryIntervalConfig.getValue();
         BigDecimal queriesPerSecond = getQueriesPerSecondFromInterval(queryIntervalValue, numThreads, queriesPerSecondField, queryIntervalField);
         configs.add(new Config(queriesPerSecondField, queriesPerSecond.toPlainString()));
      }
   }

   public static BigDecimal getQueriesPerSecondFromInterval(Object queryIntervalValue, int numThreads, String queriesPerSecondField, String queryIntervalField) {
      if (numThreads <= 0) {
         LOG.warn("numThreads was given as {} in query rate limit upgrade; switching to default value of 1", numThreads);
         numThreads = 1;
      }

      BigDecimal queriesPerSecond = new BigDecimal("10");
      Long intervalSeconds = null;
      if (queryIntervalValue instanceof String) {
         String queryIntervalExpr = (String)queryIntervalValue;
         String secondsElExpr = "^\\s*\\$\\{\\s*([0-9]*)\\s*\\*\\s*SECONDS\\s*\\}\\s*$";
         Matcher matcher = Pattern.compile("^\\s*\\$\\{\\s*([0-9]*)\\s*\\*\\s*SECONDS\\s*\\}\\s*$").matcher(queryIntervalExpr);
         if (matcher.matches()) {
            String secondsStr = matcher.group(1);
            intervalSeconds = Long.valueOf(secondsStr);
         } else if (StringUtils.isNumeric(queryIntervalExpr)) {
            intervalSeconds = Long.valueOf(queryIntervalExpr);
         } else {
            LOG.warn("{} was a String, but was not a recognized format (either EL expression like '${N * SECONDS}' or simply an integral number, so could not automatically convert it; will use a default value", queryIntervalValue);
         }
      } else if (queryIntervalValue instanceof Integer) {
         intervalSeconds = (long)(Integer)queryIntervalValue;
      } else if (queryIntervalValue instanceof Long) {
         intervalSeconds = (Long)queryIntervalValue;
      }

      if (intervalSeconds != null) {
         if (intervalSeconds > 0L) {
            queriesPerSecond = BigDecimal.valueOf((double)numThreads / (double)intervalSeconds);
            LOG.info("Calculated a {} value of {} from {} of {} and numThreads of {}", new Object[]{queriesPerSecondField, queriesPerSecond, queryIntervalField, queryIntervalValue, numThreads});
         } else {
            queriesPerSecond = BigDecimal.ZERO;
            LOG.warn("{} value of {} was not positive, so had to use a value of {} for {}, which means unlimited", new Object[]{queryIntervalField, queryIntervalValue, queriesPerSecondField, queriesPerSecond});
         }
      } else {
         LOG.warn("Could not calculate a {} value, so using a default value of {}", queriesPerSecondField, queriesPerSecond);
      }

      return queriesPerSecond;
   }
}
