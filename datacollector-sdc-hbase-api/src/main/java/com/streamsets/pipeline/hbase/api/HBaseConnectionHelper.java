package com.streamsets.pipeline.hbase.api;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.security.UserGroupInformation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public interface HBaseConnectionHelper {
   Logger LOG = LoggerFactory.getLogger(HBaseConnectionHelper.class);

   void createHBaseConfiguration(List var1, Stage.Context var2, String var3, String var4, String var5, Map var6);

   Configuration getHBaseConfiguration();

   void validateSecurityConfigs(List var1, Stage.Context var2, String var3, String var4, boolean var5);

   void setConfigurationIntProperty(String var1, Integer var2);

   UserGroupInformation getUGI();

   HTableDescriptor checkConnectionAndTableExistence(List var1, Stage.Context var2, String var3, String var4);

   HBaseColumn getColumn(String var1);

   static void validateQuorumConfigs(List issues, Stage.Context context, String hbaseName, String zookeeperQuorum, String zookeeperParentZNode, int clientPort) {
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
}
