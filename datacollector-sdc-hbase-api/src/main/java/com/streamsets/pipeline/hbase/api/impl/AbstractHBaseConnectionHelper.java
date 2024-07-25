package com.streamsets.pipeline.hbase.api.impl;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.hbase.api.HBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.HConstants;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.client.RetriesExhaustedWithDetailsException;
import org.apache.hadoop.hbase.client.Row;
import org.apache.hadoop.hbase.regionserver.NoSuchColumnFamilyException;
import org.apache.hadoop.hbase.util.Bytes;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.security.UserGroupInformation.AuthenticationMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractHBaseConnectionHelper implements HBaseConnectionHelper {
   public static final String TABLE_NAME = "tableName";
   private static final Logger LOG = LoggerFactory.getLogger(AbstractHBaseConnectionHelper.class);
   private static final String MASTER_KERBEROS_PRINCIPAL = "hbase.master.kerberos.principal";
   private static final String REGIONSERVER_KERBEROS_PRINCIPAL = "hbase.regionserver.kerberos.principal";
   private static final String HBASE_CONF_DIR_CONFIG = "hbaseConfDir";
   protected static final String FAMILY_DELIMITER = ":";
   private UserGroupInformation loginUgi;
   private UserGroupInformation userUgi;
   protected static Configuration hbaseConfiguration;

   public abstract HTableDescriptor checkConnectionAndTableExistence(List var1, Stage.Context var2, String var3, String var4);

   public abstract HBaseColumn getColumn(String var1);

   public void createHBaseConfiguration(List issues, Stage.Context context, String hbaseName, String hbaseConfDir, String tableName, Map hbaseConfigs) {
      hbaseConfiguration = this.initialHBaseConfiguration(issues, context, hbaseName, hbaseConfDir, tableName, hbaseConfigs);
   }

   public Configuration getHBaseConfiguration() {
      return hbaseConfiguration;
   }

   public void setConfigurationIntProperty(String propertyName, Integer value) {
      hbaseConfiguration.setInt(propertyName, value);
   }

   private Configuration initialHBaseConfiguration(List issues, Stage.Context context, String hbaseName, String hbaseConfDir, String tableName, Map hbaseConfigs) {
      Configuration hbaseConf = HBaseConfiguration.create();
      if (hbaseConfDir != null && !hbaseConfDir.isEmpty()) {
         File hbaseConfigDir = new File(hbaseConfDir);
         if ((context.getExecutionMode() == ExecutionMode.CLUSTER_BATCH || context.getExecutionMode() == ExecutionMode.CLUSTER_YARN_STREAMING) && hbaseConfigDir.isAbsolute()) {
            issues.add(context.createConfigIssue(hbaseName, "hbaseConfDir", Errors.HBASE_24, new Object[]{hbaseConfDir}));
         } else {
            if (!hbaseConfigDir.isAbsolute()) {
               hbaseConfigDir = (new File(context.getResourcesDirectory(), hbaseConfDir)).getAbsoluteFile();
            }

            if (!hbaseConfigDir.exists()) {
               issues.add(context.createConfigIssue(hbaseName, "hbaseConfDir", Errors.HBASE_19, new Object[]{hbaseConfDir}));
            } else if (!hbaseConfigDir.isDirectory()) {
               issues.add(context.createConfigIssue(hbaseName, "hbaseConfDir", Errors.HBASE_20, new Object[]{hbaseConfDir}));
            } else {
               File hbaseSiteXml = new File(hbaseConfigDir, "hbase-site.xml");
               if (hbaseSiteXml.exists()) {
                  if (!hbaseSiteXml.isFile()) {
                     issues.add(context.createConfigIssue(hbaseName, "hbaseConfDir", Errors.HBASE_21, new Object[]{hbaseConfDir, "hbase-site.xml"}));
                  }

                  hbaseConf.addResource(new Path(hbaseSiteXml.getAbsolutePath()));
               }
            }
         }
      }

      Iterator var10 = hbaseConfigs.entrySet().iterator();

      while(var10.hasNext()) {
         Map.Entry config = (Map.Entry)var10.next();
         hbaseConf.set((String)config.getKey(), (String)config.getValue());
      }

      if (context.isPreview()) {
         LOG.debug("Setting HBase client retries to 3 for preview");
         hbaseConf.set(HConstants.HBASE_CLIENT_RETRIES_NUMBER, "3");
      }

      if (tableName == null || tableName.isEmpty()) {
         issues.add(context.createConfigIssue(hbaseName, "tableName", Errors.HBASE_05, new Object[0]));
      }

      return hbaseConf;
   }

   public static void validateQuorumConfigs(List issues, Stage.Context context, String hbaseName, String zookeeperQuorum, String zookeeperParentZNode, int clientPort) {
      if (zookeeperQuorum != null && !zookeeperQuorum.isEmpty()) {
         List zkQuorumList = Lists.newArrayList(Splitter.on(",").trimResults().omitEmptyStrings().split(zookeeperQuorum));
         Iterator var7 = zkQuorumList.iterator();

         while(var7.hasNext()) {
            String hostName = (String)var7.next();

            try {
               InetAddress.getByName(hostName);
            } catch (UnknownHostException var10) {
               LOG.warn(Utils.format("Cannot resolve host: '{}' from zookeeper quorum '{}', error: '{}'", new Object[]{hostName, zookeeperQuorum, var10}), var10);
               issues.add(context.createConfigIssue(hbaseName, "zookeeperQuorum", Errors.HBASE_39, new Object[]{hostName}));
            }
         }
      } else {
         issues.add(context.createConfigIssue(hbaseName, "zookeeperQuorum", Errors.HBASE_04, new Object[0]));
      }

      if (zookeeperParentZNode == null || zookeeperParentZNode.isEmpty()) {
         issues.add(context.createConfigIssue(hbaseName, "zookeeperBaseDir", Errors.HBASE_09, new Object[0]));
      }

      if (clientPort == 0) {
         issues.add(context.createConfigIssue(hbaseName, "clientPort", Errors.HBASE_13, new Object[0]));
      }

   }

   public void validateSecurityConfigs(List issues, Stage.Context context, String hbaseName, String hbaseUser, boolean kerberosAuth) {
      try {
         if (kerberosAuth) {
            hbaseConfiguration.set("hbase.security.authentication", AuthenticationMethod.KERBEROS.name());
            hbaseConfiguration.set("hadoop.security.authentication", AuthenticationMethod.KERBEROS.name());
            String defaultRealm = null;
            if (hbaseConfiguration.get("hbase.master.kerberos.principal") == null) {
               try {
                  defaultRealm = HadoopSecurityUtil.getDefaultRealm();
               } catch (Exception var9) {
                  LOG.error(Errors.HBASE_22.getMessage(), var9.toString(), var9);
                  issues.add(context.createConfigIssue(hbaseName, "masterPrincipal", Errors.HBASE_22, new Object[]{var9.toString()}));
               }

               hbaseConfiguration.set("hbase.master.kerberos.principal", "hbase/_HOST@" + defaultRealm);
            }

            if (hbaseConfiguration.get("hbase.regionserver.kerberos.principal") == null) {
               try {
                  if (defaultRealm == null) {
                     defaultRealm = HadoopSecurityUtil.getDefaultRealm();
                  }
               } catch (Exception var8) {
                  LOG.error(Errors.HBASE_23.getMessage(), var8.toString(), var8);
                  issues.add(context.createConfigIssue(hbaseName, "regionServerPrincipal", Errors.HBASE_23, new Object[]{var8.toString()}));
               }

               hbaseConfiguration.set("hbase.regionserver.kerberos.principal", "hbase/_HOST@" + defaultRealm);
            }
         }

         this.loginUgi = HadoopSecurityUtil.getLoginUser(hbaseConfiguration);
         this.userUgi = HadoopSecurityUtil.getProxyUser(hbaseUser, context, this.loginUgi, issues, hbaseName, "hbaseUser");
         StringBuilder logMessage = new StringBuilder();
         if (kerberosAuth) {
            logMessage.append("Using Kerberos");
            if (this.loginUgi.getAuthenticationMethod() != AuthenticationMethod.KERBEROS) {
               issues.add(context.createConfigIssue(hbaseName, "kerberosAuth", Errors.HBASE_16, new Object[]{this.loginUgi.getAuthenticationMethod()}));
            }
         } else {
            logMessage.append("Using Simple");
            hbaseConfiguration.set("hadoop.security.authentication", AuthenticationMethod.SIMPLE.name());
         }

         LOG.info("Authentication Config: " + logMessage);
      } catch (Exception var10) {
         LOG.info("Error validating security configuration: " + var10, var10);
         issues.add(context.createConfigIssue(hbaseName, null, Errors.HBASE_17, new Object[]{var10.toString(), var10}));
      }

   }

   public UserGroupInformation getUGI() {
      return this.userUgi;
   }

   public static void handleHBaseException(Throwable t, Iterator records, ErrorRecordHandler errorRecordHandler) throws StageException {
      Throwable cause;
      for(cause = t; (cause instanceof UncheckedExecutionException || cause instanceof UndeclaredThrowableException || cause instanceof ExecutionException) && cause.getCause() != null; cause = cause.getCause()) {
      }

      if (!(cause instanceof NullPointerException) && !(cause instanceof NoSuchColumnFamilyException)) {
         LOG.error(Errors.HBASE_36.getMessage(), cause.toString(), cause);
         throw new StageException(Errors.HBASE_36, new Object[]{cause.toString(), cause});
      } else {
         while(records.hasNext()) {
            Record record = (Record)records.next();
            errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HBASE_37, new Object[]{cause}));
         }

      }
   }

   public static void handleHBaseException(RetriesExhaustedWithDetailsException rex, Record record, Map rowKeyToRecord, ErrorRecordHandler errorRecordHandler) throws StageException {
      for(int i = 0; i < rex.getNumExceptions(); ++i) {
         if (!(rex.getCause(i) instanceof NoSuchColumnFamilyException)) {
            throw new StageException(Errors.HBASE_02, new Object[]{rex});
         }

         Row r = rex.getRow(i);
         Record errorRecord = record != null ? record : (Record)rowKeyToRecord.get(Bytes.toString(r.getRow()));
         OnRecordErrorException exception = new OnRecordErrorException(errorRecord, Errors.HBASE_10, new Object[]{getErrorDescription(rex.getCause(i), r, rex.getHostnamePort(i))});
         errorRecordHandler.onError(exception);
      }

   }

   public static void setIfNotNull(String property, String value) {
      if (value != null) {
         hbaseConfiguration.set(property, value);
      }

   }

   private static String getErrorDescription(Throwable t, Row row, String server) {
      StringWriter errorWriter = new StringWriter();
      PrintWriter pw = new PrintWriter(errorWriter);
      pw.append("Exception from ").append(server).append(" for ").append(Bytes.toStringBinary(row.getRow()));
      if (t != null) {
         pw.println();
         t.printStackTrace(pw);
      }

      pw.flush();
      return errorWriter.toString();
   }
}
