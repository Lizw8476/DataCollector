package com.streamsets.pipeline.hbase.impl;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.hbase.api.impl.AbstractHBaseConnectionHelper;
import java.util.List;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.KeyValue;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.HBaseAdmin;
import org.apache.hadoop.hbase.util.Bytes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HBaseConnectionHelper0_98 extends AbstractHBaseConnectionHelper {
   private static final Logger LOG = LoggerFactory.getLogger(HBaseConnectionHelper0_98.class);

   public HTableDescriptor checkConnectionAndTableExistence(List issues, Stage.Context context, String hbaseName, String tableName) {
      LOG.debug("Validating connection to hbase cluster and whether table " + tableName + " exists and is enabled");
      HTableDescriptor hTableDescriptor = null;

      try {
         HBaseAdmin hbaseAdmin = new HBaseAdmin(hbaseConfiguration);

         try {
            if (!hbaseAdmin.tableExists(tableName)) {
               issues.add(context.createConfigIssue(hbaseName, "tableName", Errors.HBASE_07, new Object[]{tableName}));
            } else if (!hbaseAdmin.isTableEnabled(tableName)) {
               issues.add(context.createConfigIssue(hbaseName, "tableName", Errors.HBASE_08, new Object[]{tableName}));
            } else {
               hTableDescriptor = hbaseAdmin.getTableDescriptor(TableName.valueOf(tableName));
            }
         } catch (Throwable var10) {
            try {
               hbaseAdmin.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         hbaseAdmin.close();
      } catch (Exception var11) {
         LOG.warn("Received exception while connecting to cluster: ", var11);
         issues.add(context.createConfigIssue(hbaseName, null, Errors.HBASE_06, new Object[]{var11.toString(), var11}));
      }

      return hTableDescriptor;
   }

   public HBaseColumn getColumn(String column) {
      HBaseColumn result = new HBaseColumn();
      byte[][] parts = KeyValue.parseColumn(Bytes.toBytes(column));
      if (parts.length == 2) {
         result.setCf(parts[0]);
         result.setQualifier(parts[1]);
      }

      return result;
   }
}
